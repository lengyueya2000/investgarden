import 'package:flutter/material.dart';

import '../services/update_service.dart';
import '../services/url_helper.dart';
import '../theme/tokens.dart';
import 'clay.dart';

/// 发现新版本时的黏土风提示弹窗
class UpdateDialog extends StatelessWidget {
  final UpdateInfo info;
  final VoidCallback onLater;

  const UpdateDialog({
    super.key,
    required this.info,
    required this.onLater,
  });

  @override
  Widget build(BuildContext context) {
    final dark = Theme.of(context).brightness == Brightness.dark;
    return Dialog(
      backgroundColor: Colors.transparent,
      insetPadding:
          const EdgeInsets.symmetric(horizontal: 28, vertical: 24),
      child: ClayCard(
        dark: dark,
        raised: true,
        radius: AppTokens.radiusLg,
        padding: const EdgeInsets.all(AppTokens.space24),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Container(
              width: 56,
              height: 56,
              decoration: BoxDecoration(
                gradient: const LinearGradient(
                    colors: [AppTokens.honey, AppTokens.amber]),
                borderRadius: BorderRadius.circular(AppTokens.radiusMd),
                boxShadow: const [
                  BoxShadow(color: AppTokens.amber, offset: Offset(0, 4)),
                ],
              ),
              child: const Icon(Icons.system_update_rounded,
                  size: 30, color: Colors.white),
            ),
            const SizedBox(height: AppTokens.space16),
            Text(
              '发现新版本 v${info.version}',
              style: TextStyle(
                  fontSize: 19,
                  fontWeight: FontWeight.w900,
                  color: dark ? AppTokens.darkInk : AppTokens.ink),
            ),
            const SizedBox(height: AppTokens.space8),
            if (info.changelog.isNotEmpty)
              ConstrainedBox(
                constraints: const BoxConstraints(maxHeight: 160),
                child: SingleChildScrollView(
                  child: Text(
                    info.changelog,
                    style: TextStyle(
                      fontSize: 13,
                      height: 1.5,
                      color: dark
                          ? AppTokens.darkMutedInk
                          : AppTokens.mutedInk,
                    ),
                  ),
                ),
              ),
            const SizedBox(height: AppTokens.space24),
            if (info.downloadUrl.isNotEmpty)
              ClayButton(
                label: '前往下载',
                icon: Icons.download_rounded,
                dark: dark,
                onPressed: () {
                  openExternalUrl(info.downloadUrl);
                  Navigator.of(context).pop();
                },
              ),
            const SizedBox(height: AppTokens.space8),
            SizedBox(
              width: double.infinity,
              height: 44,
              child: TextButton(
                onPressed: () {
                  Navigator.of(context).pop();
                  onLater();
                },
                child: Text(
                  '稍后再说',
                  style: TextStyle(
                    fontWeight: FontWeight.w800,
                    color: dark ? AppTokens.darkMutedInk : AppTokens.mutedInk,
                  ),
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
