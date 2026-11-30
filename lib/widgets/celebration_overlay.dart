import 'package:flutter/material.dart';
import '../theme/tokens.dart';

/// 胜负庆祝层。尊重系统减弱动画设置（disableAnimations / reduce motion）：
/// 开启时跳过缩放/淡入动画，直接显示静态卡片。
class CelebrationOverlay extends StatelessWidget {
  final bool win;
  final VoidCallback onDismiss;
  /// 可选标题覆盖：仅剩一座城池且防守成功时用 "守住最后的重庆！"。
  final String? title;
  const CelebrationOverlay({super.key, required this.win, required this.onDismiss, this.title});

  @override
  Widget build(BuildContext context) {
    final reduce = MediaQuery.of(context).disableAnimations;
    final icon = Icon(win ? Icons.emoji_events : Icons.gpp_bad, size: 56,
      color: win ? AppTokens.green : AppTokens.destructive);
    final card = Card(child: Padding(padding: const EdgeInsets.all(24), child: Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        icon,
        Text(title ?? (win ? '攻城成功！拿下新城池' : '进攻失利，失去一座城池')),
        const SizedBox(height: 12),
        SizedBox(height: 48, child: ElevatedButton(onPressed: onDismiss,
          child: const Text('继续'))),
      ],
    )));
    return Stack(children: [
      Positioned.fill(child: Container(color: Colors.black54)),
      Center(child: reduce
        ? card
        : _PulseIn(child: card)),
    ]);
  }
}

/// 非减弱动画设置下的进场缩放/淡入动画。
class _PulseIn extends StatefulWidget {
  final Widget child;
  const _PulseIn({required this.child});
  @override
  State<_PulseIn> createState() => _PulseInState();
}

class _PulseInState extends State<_PulseIn> with SingleTickerProviderStateMixin {
  late final AnimationController _c = AnimationController(
    vsync: this, duration: const Duration(milliseconds: 400))..forward();
  @override
  void dispose() {
    _c.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => FadeTransition(
    opacity: CurvedAnimation(parent: _c, curve: Curves.easeOut),
    child: ScaleTransition(
      scale: Tween(begin: 0.85, end: 1.0).animate(
        CurvedAnimation(parent: _c, curve: Curves.easeOutBack)),
      child: widget.child,
    ),
  );
}
