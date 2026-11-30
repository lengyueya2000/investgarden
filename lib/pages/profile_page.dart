import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../services/update_service.dart';
import '../state/game_state.dart';

/// Flutter 版的 snackbar 宿主（沿用设计稿 Compose 的命名）。
/// 内部通过 ScaffoldMessengerState 展示消息；由 app.dart 持有并挂到 ScaffoldMessenger。
class SnackbarHostState {
  SnackbarHostState();
  final GlobalKey<ScaffoldMessengerState> key = GlobalKey<ScaffoldMessengerState>();
  void showSnackBar(SnackBar bar) => key.currentState?.showSnackBar(bar);
}

class ProfilePage extends StatelessWidget {
  const ProfilePage({super.key, required this.snackbar});

  final SnackbarHostState snackbar;

  @override
  Widget build(BuildContext context) {
    final gs = context.watch<GameState>();
    return ListView(padding: const EdgeInsets.all(16), children: [
      SwitchListTile(title: const Text('深色模式'), value: gs.dark, onChanged: gs.setDark),
      SwitchListTile(title: const Text('完成震动反馈'), value: gs.soundOn, onChanged: gs.setSound),
      SwitchListTile(
        title: const Text('启动时自动检查更新'),
        value: gs.autoCheck,
        onChanged: (v) => gs.setAutoCheck(v),
      ),
      ListTile(
        title: const Text('检查更新'),
        subtitle: const Text('前往 GitHub Releases 获取最新版本'),
        trailing: gs.checkingUpdate
            ? const SizedBox(
                width: 20, height: 20, child: CircularProgressIndicator(strokeWidth: 2))
            : const Icon(Icons.update),
        onTap: gs.checkingUpdate ? null : () => _checkUpdate(gs),
      ),
      const ListTile(title: Text('版本'), subtitle: Text('3.0.0')),
    ]);
  }

  Future<void> _checkUpdate(GameState gs) async {
    gs.setCheckingUpdate(true);
    try {
      final (result, info) =
          await UpdateService(owner: gs.repoOwner, repo: gs.repoName).check();
      switch (result) {
        case UpdateCheckResult.available:
          snackbar.showSnackBar(SnackBar(
            content: Text('发现新版本 v${info!.version}，可前往 GitHub Releases 下载')));
        case UpdateCheckResult.upToDate:
          snackbar.showSnackBar(const SnackBar(content: Text('已是最新版本')));
        case UpdateCheckResult.noSource:
          snackbar.showSnackBar(const SnackBar(content: Text('未配置更新源')));
        case UpdateCheckResult.failed:
          snackbar.showSnackBar(const SnackBar(content: Text('检查失败，请检查网络')));
      }
    } finally {
      gs.setCheckingUpdate(false);
    }
  }
}
