import 'package:flutter/material.dart';
import 'package:intl/intl.dart';
import 'package:provider/provider.dart';

import '../services/update_service.dart';
import '../state/app_state.dart';
import '../theme/tokens.dart';
import '../widgets/clay.dart';
import '../widgets/update_dialog.dart';

class ProfilePage extends StatefulWidget {
  const ProfilePage({super.key});

  @override
  State<ProfilePage> createState() => _ProfilePageState();
}

class _ProfilePageState extends State<ProfilePage> {
  bool _checking = false;

  Future<void> _manualCheck() async {
    if (_checking) return;
    setState(() => _checking = true);
    final state = context.read<AppState>();
    final (result, info) = await state.checkForUpdate();
    if (!mounted) return;
    setState(() => _checking = false);

    final dark = Theme.of(context).brightness == Brightness.dark;
    switch (result) {
      case UpdateCheckResult.available:
        showDialog<void>(
          context: context,
          builder: (_) => UpdateDialog(info: info!, onLater: () {}),
        );
        break;
      case UpdateCheckResult.upToDate:
        _toast(dark, '已是最新版本 🐾', AppTokens.healGreen);
        break;
      case UpdateCheckResult.noSource:
        _toast(dark, '未配置更新源', AppTokens.mutedInk);
        break;
      case UpdateCheckResult.failed:
        _toast(dark, '检查失败，请检查网络', AppTokens.danger);
        break;
    }
  }

  void _toast(bool dark, String msg, Color color) {
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(msg,
            style: const TextStyle(fontWeight: FontWeight.w800)),
        backgroundColor: dark ? AppTokens.darkCard : color.withValues(alpha: 0.92),
        behavior: SnackBarBehavior.floating,
        shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(AppTokens.radiusMd)),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final state = context.watch<AppState>();
    final dark = Theme.of(context).brightness == Brightness.dark;
    final p = state.profile;
    final fmt = NumberFormat('#,##0');

    return Scaffold(
      body: SafeArea(
        child: ListView(
          padding:
              const EdgeInsets.symmetric(horizontal: AppTokens.space16, vertical: 12),
          children: [
            ClayCard(
              dark: dark,
              raised: true,
              child: Row(
                children: [
                  Container(
                    width: 64,
                    height: 64,
                    decoration: BoxDecoration(
                      gradient: const LinearGradient(
                          colors: [Color(0xFFFDE68A), AppTokens.honey]),
                      borderRadius: BorderRadius.circular(AppTokens.radiusMd),
                      border: AppTokens.clayBorder(dark: dark),
                    ),
                    child: const Icon(Icons.pets_rounded,
                        size: 36, color: Colors.white),
                  ),
                  const SizedBox(width: AppTokens.space16),
                  Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('我的投资花园',
                          style: Theme.of(context).textTheme.titleLarge),
                      const SizedBox(height: 4),
                      Text(
                        '和你的小狗一起，慢慢变好 🐾',
                        style: TextStyle(
                            fontSize: 12,
                            fontWeight: FontWeight.w700,
                            color: dark
                                ? AppTokens.darkMutedInk
                                : AppTokens.mutedInk),
                      ),
                    ],
                  ),
                ],
              ),
            ),
            const SizedBox(height: AppTokens.space16),
            ClayCard(
              dark: dark,
              child: Row(
                mainAxisAlignment: MainAxisAlignment.spaceAround,
                children: [
                  _mini('${p.streak}', '当前连击',
                      dark ? AppTokens.amberDark : AppTokens.amber, dark),
                  _mini('${p.bestStreak}', '最佳连击',
                      dark ? AppTokens.greenDark : AppTokens.healGreen, dark),
                  _mini('¥${fmt.format(state.totalProfitValue.round())}', '累计收益',
                      dark ? AppTokens.greenDark : AppTokens.healGreen, dark),
                ],
              ),
            ),
            const SizedBox(height: AppTokens.space16),
            Text('偏好设置', style: Theme.of(context).textTheme.titleMedium),
            const SizedBox(height: AppTokens.space8),
            ClayCard(
              dark: dark,
              padding: EdgeInsets.zero,
              child: Column(
                children: [
                  SwitchListTile(
                    secondary: Icon(Icons.dark_mode_rounded,
                        color: dark ? AppTokens.amberDark : AppTokens.amber),
                    title: Text('深色模式',
                        style: TextStyle(
                            fontWeight: FontWeight.w800,
                            color: dark ? AppTokens.darkInk : AppTokens.ink)),
                    value: state.isDark,
                    onChanged: (v) => state.setDarkMode(v),
                  ),
                  Divider(
                      height: 1,
                      color: dark ? AppTokens.darkBorder : AppTokens.border),
                  SwitchListTile(
                    secondary: Icon(Icons.vibration_rounded,
                        color: dark ? AppTokens.greenDark : AppTokens.healGreen),
                    title: Text('完成震动反馈',
                        style: TextStyle(
                            fontWeight: FontWeight.w800,
                            color: dark ? AppTokens.darkInk : AppTokens.ink)),
                    value: state.soundOn,
                    onChanged: (v) => state.setSound(v),
                  ),
                ],
              ),
            ),
            const SizedBox(height: AppTokens.space16),
            Text('检查更新', style: Theme.of(context).textTheme.titleMedium),
            const SizedBox(height: AppTokens.space8),
            ClayCard(
              dark: dark,
              child: Column(
                children: [
                  SwitchListTile(
                    secondary: Icon(Icons.auto_mode_rounded,
                        color: dark ? AppTokens.amberDark : AppTokens.amber),
                    title: Text('启动时自动检查',
                        style: TextStyle(
                            fontWeight: FontWeight.w800,
                            color: dark ? AppTokens.darkInk : AppTokens.ink)),
                    subtitle: Text('通过 GitHub Releases 检测新版本',
                        style: TextStyle(
                            fontSize: 11,
                            color: dark
                                ? AppTokens.darkMutedInk
                                : AppTokens.mutedInk)),
                    value: state.autoCheck,
                    onChanged: (v) => state.setAutoCheck(v),
                  ),
                  Divider(
                      height: 1,
                      color: dark ? AppTokens.darkBorder : AppTokens.border),
                  ListTile(
                    leading: Icon(Icons.system_update_rounded,
                        color: dark ? AppTokens.greenDark : AppTokens.healGreen),
                    title: Text('检查更新',
                        style: TextStyle(
                            fontWeight: FontWeight.w800,
                            color: dark ? AppTokens.darkInk : AppTokens.ink)),
                    subtitle: Text('当前版本 v${UpdateService.appVersion}',
                        style: TextStyle(
                            fontSize: 11,
                            color: dark
                                ? AppTokens.darkMutedInk
                                : AppTokens.mutedInk)),
                    trailing: _checking
                        ? const SizedBox(
                            width: 20,
                            height: 20,
                            child: CircularProgressIndicator(strokeWidth: 2.5),
                          )
                        : const Icon(Icons.chevron_right_rounded),
                    onTap: _manualCheck,
                  ),
                ],
              ),
            ),
            const SizedBox(height: AppTokens.space16),
            ClayCard(
              dark: dark,
              color: dark ? AppTokens.darkCard : const Color(0xFFF3E7CC),
              child: Text(
                '数据仅保存在本机，不会上传。\n单位：人民币（¥）。慢慢来，比较快。',
                style: TextStyle(
                  fontSize: 12,
                  fontWeight: FontWeight.w700,
                  height: 1.6,
                  color: dark ? AppTokens.darkMutedInk : const Color(0xFF8A5E22),
                ),
              ),
            ),
            const SizedBox(height: AppTokens.space24),
          ],
        ),
      ),
    );
  }

  Widget _mini(String value, String label, Color color, bool dark) {
    return Column(
      children: [
        Text(value,
            style: TextStyle(
                fontSize: 16, fontWeight: FontWeight.w900, color: color)),
        const SizedBox(height: 2),
        Text(label,
            style: TextStyle(
                fontSize: 10,
                fontWeight: FontWeight.w700,
                color: dark ? AppTokens.darkMutedInk : AppTokens.mutedInk)),
      ],
    );
  }
}
