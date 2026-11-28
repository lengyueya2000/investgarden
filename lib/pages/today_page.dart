import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:provider/provider.dart';

import '../state/app_state.dart';
import '../theme/tokens.dart';
import '../widgets/clay.dart';
import '../widgets/celebration_overlay.dart';
import '../widgets/pet_dog.dart';

class TodayPage extends StatefulWidget {
  const TodayPage({super.key});

  @override
  State<TodayPage> createState() => _TodayPageState();
}

class _TodayPageState extends State<TodayPage> {
  final _assetsController = TextEditingController();
  final _profitController = TextEditingController();
  final _noteController = TextEditingController();
  RecordResult? _celebration;

  @override
  void dispose() {
    _assetsController.dispose();
    _profitController.dispose();
    _noteController.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    final state = context.read<AppState>();
    if (state.recordedToday) return;

    final assets = double.tryParse(_assetsController.text.trim()) ?? 0;
    final profit = double.tryParse(_profitController.text.trim()) ?? 0;
    final note = _noteController.text.trim();

    FocusScope.of(context).unfocus();
    final result = await state.addRecord(
      assets: assets,
      profit: profit,
      note: note,
    );
    if (state.soundOn) HapticFeedback.mediumImpact();

    _assetsController.clear();
    _profitController.clear();
    _noteController.clear();

    if (mounted) setState(() => _celebration = result);
  }

  @override
  Widget build(BuildContext context) {
    final state = context.watch<AppState>();
    final dark = Theme.of(context).brightness == Brightness.dark;
    final recorded = state.recordedToday;
    final mood = recorded ? Mood.happy : Mood.content;

    return Stack(
      children: [
        Scaffold(
          body: SafeArea(
            child: Column(
              children: [
                const SizedBox(height: AppTokens.space8),
                _buildChips(state, dark),
                const SizedBox(height: AppTokens.space12),
                Expanded(
                  child: ListView(
                    padding: const EdgeInsets.symmetric(
                        horizontal: AppTokens.space16, vertical: 4),
                    children: [
                      _buildGarden(state, dark, mood),
                      const SizedBox(height: AppTokens.space8),
                      _buildForm(state, dark, recorded),
                    ],
                  ),
                ),
              ],
            ),
          ),
        ),
        if (_celebration != null)
          Positioned.fill(
            child: CelebrationOverlay(
              result: _celebration!,
              onDone: () {
                if (mounted) setState(() => _celebration = null);
              },
            ),
          ),
      ],
    );
  }

  Widget _buildChips(AppState state, bool dark) {
    return Wrap(
      spacing: AppTokens.space8,
      alignment: WrapAlignment.center,
      children: [
        ClayChip(
          icon: Icons.star_rounded,
          label: 'Lv.${state.profile.level}',
          color: dark ? AppTokens.amberDark : AppTokens.amber,
          dark: dark,
        ),
        ClayChip(
          icon: Icons.monetization_on_rounded,
          label: '${state.profile.coins}',
          color: dark ? AppTokens.greenDark : AppTokens.healGreen,
          dark: dark,
        ),
        ClayChip(
          icon: Icons.local_fire_department_rounded,
          label: '连续 ${state.profile.streak} 天',
          color: const Color(0xFFF97316),
          dark: dark,
        ),
      ],
    );
  }

  Widget _buildGarden(AppState state, bool dark, Mood mood) {
    return ClayCard(
      dark: dark,
      padding: const EdgeInsets.all(AppTokens.space8),
      child: Column(
        children: [
          Container(
            height: 196,
            width: double.infinity,
            decoration: BoxDecoration(
              borderRadius: BorderRadius.circular(AppTokens.radiusMd),
              gradient: LinearGradient(
                begin: Alignment.topCenter,
                end: Alignment.bottomCenter,
                colors: dark
                    ? [const Color(0xFF3A3021), const Color(0xFF2B2620)]
                    : [const Color(0xFFFFF3CF), const Color(0xFFFBE7BC)],
              ),
              border: AppTokens.clayBorder(dark: dark),
            ),
            child: Stack(
              alignment: Alignment.center,
              children: [
                const Positioned(
                  top: 12,
                  right: 18,
                  child: Icon(Icons.wb_sunny_rounded,
                      size: 30, color: Color(0xFFFBBF24)),
                ),
                const Positioned(
                  top: 18,
                  left: 16,
                  child: Icon(Icons.cloud_rounded,
                      size: 28, color: Color(0xFFBFD8E8)),
                ),
                PetDog(mood: mood, size: 160),
                Positioned(
                  bottom: 0,
                  left: 0,
                  right: 0,
                  height: 44,
                  child: Container(
                    decoration: BoxDecoration(
                      color: dark ? const Color(0xFF4A6B3D) : const Color(0xFFBFE3A0),
                      borderRadius: const BorderRadius.vertical(
                        top: Radius.elliptical(180, 26),
                      ),
                    ),
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: AppTokens.space8),
          Text(
            state.recordedToday
                ? '今天小家伙吃得很满足，明天再来吧 🐾'
                : '小家伙摇着尾巴，等你来喂食 🐾',
            style: TextStyle(
              fontSize: 12,
              fontWeight: FontWeight.w800,
              color: dark ? AppTokens.darkMutedInk : AppTokens.mutedInk,
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildForm(AppState state, bool dark, bool recorded) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        Row(
          children: [
            Expanded(
              child: _field(
                label: '当前资产 (¥)',
                controller: _assetsController,
                hint: '128,500',
                icon: Icons.account_balance_wallet_rounded,
                dark: dark,
                enabled: !recorded,
              ),
            ),
            const SizedBox(width: AppTokens.space12),
            Expanded(
              child: _field(
                label: '今日盈亏 (¥)',
                controller: _profitController,
                hint: '+ 320',
                icon: Icons.trending_up_rounded,
                dark: dark,
                enabled: !recorded,
              ),
            ),
          ],
        ),
        const SizedBox(height: AppTokens.space12),
        _field(
          label: '今日小结',
          controller: _noteController,
          hint: '写点什么给未来的自己…',
          icon: Icons.edit_note_rounded,
          dark: dark,
          enabled: !recorded,
        ),
        const SizedBox(height: AppTokens.space16),
        if (recorded)
          ClayCard(
            dark: dark,
            color: dark ? AppTokens.darkCard : const Color(0xFFECFDF5),
            padding: const EdgeInsets.symmetric(vertical: AppTokens.space16),
            child: Row(
              mainAxisAlignment: MainAxisAlignment.center,
              children: [
                Icon(Icons.check_circle_rounded,
                    size: AppTokens.iconMd,
                    color: dark ? AppTokens.greenDark : AppTokens.healGreen),
                const SizedBox(width: AppTokens.space8),
                Text(
                  '今天已喂过啦，明天见 🐾',
                  style: TextStyle(
                    fontSize: 16,
                    fontWeight: FontWeight.w800,
                    color: dark ? AppTokens.greenDark : AppTokens.healGreen,
                  ),
                ),
              ],
            ),
          )
        else
          ClayButton(
            label: '完成今日记录',
            icon: Icons.pets_rounded,
            dark: dark,
            onPressed: _submit,
          ),
        const SizedBox(height: AppTokens.space8),
      ],
    );
  }

  Widget _field({
    required String label,
    required TextEditingController controller,
    required String hint,
    required IconData icon,
    required bool dark,
    required bool enabled,
  }) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Padding(
          padding: const EdgeInsets.only(left: 4, bottom: 5),
          child: Text(
            label,
            style: TextStyle(
              fontSize: 11,
              fontWeight: FontWeight.w800,
              color: dark ? AppTokens.darkMutedInk : AppTokens.mutedInk,
            ),
          ),
        ),
        TextField(
          controller: controller,
          enabled: enabled,
          keyboardType: label.contains('¥')
              ? const TextInputType.numberWithOptions(decimal: true)
              : TextInputType.text,
          inputFormatters: label.contains('¥')
              ? [FilteringTextInputFormatter.allow(RegExp(r'[0-9+\-.]'))]
              : null,
          style: TextStyle(
            fontWeight: FontWeight.w800,
            fontSize: 14,
            color: dark ? AppTokens.darkInk : AppTokens.ink,
          ),
          decoration: InputDecoration(
            hintText: hint,
            prefixIcon: Icon(icon,
                size: AppTokens.iconSm,
                color: dark ? AppTokens.darkMutedInk : AppTokens.mutedInk),
          ),
        ),
      ],
    );
  }

}
