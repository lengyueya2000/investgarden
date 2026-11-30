import 'package:flutter/material.dart';
import 'package:flutter/services.dart' show HapticFeedback, FilteringTextInputFormatter;
import 'package:provider/provider.dart';
import '../state/game_state.dart';
import '../models/city.dart';
import '../services/map_service.dart';
import '../widgets/china_map.dart';
import '../theme/tokens.dart';
import '../widgets/celebration_overlay.dart';

/// 解析用户手动输入的目标：空白、非数字、≤0 均视为无效。
double? parseManualTarget(String raw) {
  final v = double.tryParse(raw.trim());
  if (v == null || v <= 0 || v.isNaN || v.isInfinite) return null;
  return v;
}

class MapPage extends StatefulWidget {
  const MapPage({super.key});
  @override
  State<MapPage> createState() => _MapPageState();
}

class _MapPageState extends State<MapPage> {
  List<City>? _cities;
  String? _selected;
  @override
  void initState() {
    super.initState();
    loadCities().then((c) {
      if (mounted) setState(() => _cities = c);
    });
  }

  @override
  Widget build(BuildContext context) {
    final gs = context.watch<GameState>();
    final profit = gs.weekProfit, target = gs.campaign.targetAmount;
    final canAttack = !gs.campaign.attacked;
    return SingleChildScrollView(child: Column(children: [
      const SizedBox(height: 12),
      Text('第 ${gs.campaign.weekKey} 周 · 城池攻占',
        style: Theme.of(context).textTheme.titleLarge),
      const SizedBox(height: 8),
      Padding(padding: const EdgeInsets.symmetric(horizontal: 16), child: LinearProgressIndicator(
        value: (profit / target).clamp(0, 1), color: AppTokens.green,
        backgroundColor: AppTokens.border)),
      Row(mainAxisAlignment: MainAxisAlignment.center, children: [
        Text('本周兵力 ¥${profit.toStringAsFixed(2)} / 目标 ¥${target.toStringAsFixed(2)}'),
        IconButton(
          icon: const Icon(Icons.tune, size: 18),
          tooltip: '调整本周目标',
          onPressed: () => _adjustTarget(gs),
        ),
      ]),
      if (profit < target) Text('还差 ¥${(target - profit).toStringAsFixed(2)}，强行进攻可能失败',
        style: const TextStyle(color: AppTokens.destructive, fontSize: 12)),
      const SizedBox(height: 8),
      if (_cities == null)
        const Center(child: CircularProgressIndicator())
      else
        Semantics(child: ChinaMap(cities: _cities!, ownedCodes: gs.ownedCodes,
          selectedCode: _selected,
          onTap: (code) { if (!gs.ownedCodes.contains(code)) setState(() => _selected = code); })),
      Padding(padding: const EdgeInsets.all(16), child: SizedBox(width: double.infinity,
        height: 48, child: ElevatedButton(
          onPressed: canAttack && _selected != null ? () => _confirm(gs) : null,
          child: Text(canAttack ? '发起进攻' : '本周已进攻')))),
    ]));
  }

  // 手动调整本周目标：预填当前目标，校验空白/非数字/≤0 后写回 GameState。
  void _adjustTarget(GameState gs) {
    final controller = TextEditingController(
      text: gs.campaign.targetAmount.toStringAsFixed(2));
    String? error;
    showDialog<void>(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setDialogState) => AlertDialog(
          title: const Text('调整本周目标'),
          content: TextField(
            controller: controller,
            autofocus: true,
            keyboardType: const TextInputType.numberWithOptions(decimal: true),
            inputFormatters: [
              FilteringTextInputFormatter.allow(RegExp(r'^\d*\.?\d*')),
            ],
            decoration: InputDecoration(
              labelText: '目标金额（¥）',
              errorText: error,
            ),
            onChanged: (_) {
              if (error != null) setDialogState(() => error = null);
            },
          ),
          actions: [
            TextButton(onPressed: () => Navigator.of(ctx).pop(),
              child: const Text('取消')),
            TextButton(
              onPressed: () {
                final value = parseManualTarget(controller.text);
                if (value == null) {
                  setDialogState(() => error = '请输入大于 0 的金额');
                  return;
                }
                Navigator.of(ctx).pop();
                gs.setManualTarget(value);
              },
              child: const Text('确定'),
            ),
          ],
        ),
      ),
    );
  }

  // 控制器裁定（覆盖 brief 简化版）：失败时若拥有多座城池，让用户在自己的城池中
  // 选择要丢失的城；仅剩一座时跳过选择器，由 attack() 的守卫保住最后一座。
  void _confirm(GameState gs) {
    final target = _selected!;
    final owned = gs.ownedCodes.toList()..sort();
    String? loss;
    final chooseLoss = owned.length > 1;
    if (!chooseLoss) loss = owned.isNotEmpty ? owned.first : target;

    showDialog<void>(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setDialogState) => AlertDialog(
          title: const Text('确认进攻'),
          content: SingleChildScrollView(child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text('目标兵力 ¥${gs.campaign.targetAmount.toStringAsFixed(2)}\n'
                '我方兵力 ¥${gs.weekProfit.toStringAsFixed(2)}\n'
                '${gs.weekProfit < gs.campaign.targetAmount ? '⚠ 兵力不足，可能失败' : '胜算较大'}'),
              if (chooseLoss) ...[
                const SizedBox(height: 12),
                const Text('若进攻失利，请选择要丢失的己方城池：'),
                const SizedBox(height: 8),
                DropdownButton<String>(
                  value: loss,
                  isExpanded: true,
                  itemHeight: 48,
                  hint: const Text('请选择要丢失的城池'),
                  items: [
                    for (final code in owned)
                      DropdownMenuItem<String>(
                        value: code,
                        child: Text(_cityName(code)),
                      ),
                  ],
                  onChanged: (v) => setDialogState(() => loss = v),
                ),
              ],
            ],
          )),
          actions: [
            TextButton(onPressed: () => Navigator.of(ctx).pop(),
              child: const Text('取消')),
            TextButton(
              onPressed: () async {
                if (chooseLoss && loss == null) return;
                final chosenLoss = loss ?? target;
                Navigator.of(ctx).pop();
                final result = await gs.attack(target, chosenLoss);
                if (result == 'win' || result == 'lose') {
                  if (gs.soundOn) HapticFeedback.mediumImpact();
                  if (!mounted) return;
                  showDialog<void>(
                    context: context,
                    builder: (_) => CelebrationOverlay(
                      win: result == 'win',
                      title: result == 'lose' && owned.length == 1
                          ? '守住最后的重庆！'
                          : null,
                      onDismiss: () {
                        final nav = Navigator.of(context);
                        if (nav.canPop()) nav.pop();
                      },
                    ),
                  );
                }
              },
              child: const Text('确认'),
            ),
          ],
        ),
      ),
    );
  }

  String _cityName(String code) {
    for (final c in _cities!) {
      if (c.adcode == code) return c.name;
    }
    return code;
  }
}
