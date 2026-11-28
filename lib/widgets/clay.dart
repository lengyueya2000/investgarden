import 'package:flutter/material.dart';

import '../theme/tokens.dart';

/// 黏土卡片：圆角 + 3px 描边 + 内外双重阴影
class ClayCard extends StatelessWidget {
  final Widget child;
  final EdgeInsetsGeometry? padding;
  final double radius;
  final bool raised;
  final Color? color;
  final VoidCallback? onTap;
  final bool dark;

  const ClayCard({
    super.key,
    required this.child,
    this.padding,
    this.radius = AppTokens.radiusMd,
    this.raised = false,
    this.color,
    this.onTap,
    required this.dark,
  });

  @override
  Widget build(BuildContext context) {
    final card = AnimatedContainer(
      duration: AppTokens.press,
      padding: padding ?? const EdgeInsets.all(AppTokens.space16),
      decoration: BoxDecoration(
        color: color ?? (dark ? AppTokens.darkCard : AppTokens.card),
        borderRadius: BorderRadius.circular(radius),
        border: AppTokens.clayBorder(dark: dark),
        boxShadow: AppTokens.clayShadow(dark: dark, raised: raised),
      ),
      child: child,
    );
    if (onTap == null) return card;
    return Semantics(
      button: true,
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(radius),
        child: card,
      ),
    );
  }
}

/// 黏土按钮：带按压弹性反馈（不位移布局）
class ClayButton extends StatefulWidget {
  final String label;
  final IconData? icon;
  final VoidCallback? onPressed;
  final Color? background;
  final Color? foreground;
  final bool enabled;
  final bool dark;

  const ClayButton({
    super.key,
    required this.label,
    this.icon,
    this.onPressed,
    this.background,
    this.foreground,
    this.enabled = true,
    required this.dark,
  });

  @override
  State<ClayButton> createState() => _ClayButtonState();
}

class _ClayButtonState extends State<ClayButton> {
  bool _pressed = false;

  @override
  Widget build(BuildContext context) {
    final bg = widget.background ??
        (widget.dark ? AppTokens.amberDark : AppTokens.amber);
    final fg = widget.foreground ??
        (widget.dark ? AppTokens.ink : Colors.white);
    final enabled = widget.enabled && widget.onPressed != null;

    return Semantics(
      button: true,
      enabled: enabled,
      child: GestureDetector(
        behavior: HitTestBehavior.opaque,
        onTapDown: enabled ? (_) => setState(() => _pressed = true) : null,
        onTapUp: enabled ? (_) => setState(() => _pressed = false) : null,
        onTapCancel: enabled ? () => setState(() => _pressed = false) : null,
        onTap: enabled ? widget.onPressed : null,
        child: AnimatedScale(
          scale: _pressed ? 0.96 : 1.0,
          duration: AppTokens.press,
          curve: Curves.easeOut,
          child: AnimatedOpacity(
            opacity: enabled ? 1.0 : 0.55,
            duration: AppTokens.press,
            child: Container(
              height: 56,
              alignment: Alignment.center,
              decoration: BoxDecoration(
                color: bg,
                borderRadius: BorderRadius.circular(AppTokens.radiusMd),
                border: Border.all(
                  color: widget.dark ? AppTokens.darkBorder : AppTokens.border,
                  width: 3,
                ),
                boxShadow: AppTokens.clayShadow(
                    dark: widget.dark, raised: !_pressed),
              ),
              child: Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  if (widget.icon != null) ...[
                    Icon(widget.icon, size: AppTokens.iconMd, color: fg),
                    const SizedBox(width: AppTokens.space8),
                  ],
                  Text(
                    widget.label,
                    style: TextStyle(
                      fontSize: 17,
                      fontWeight: FontWeight.w800,
                      color: fg,
                    ),
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}

/// 黏土质感的小徽章（经验 / 金币 / 连击）
class ClayChip extends StatelessWidget {
  final IconData icon;
  final String label;
  final Color color;
  final bool dark;

  const ClayChip({
    super.key,
    required this.icon,
    required this.label,
    required this.color,
    required this.dark,
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(
        horizontal: AppTokens.space12,
        vertical: AppTokens.space8,
      ),
      decoration: BoxDecoration(
        color: dark ? AppTokens.darkCard : AppTokens.card,
        borderRadius: BorderRadius.circular(AppTokens.radiusPill),
        border: AppTokens.clayBorder(dark: dark),
        boxShadow: AppTokens.clayShadow(dark: dark),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(icon, size: AppTokens.iconSm, color: color),
          const SizedBox(width: 6),
          Text(
            label,
            style: TextStyle(fontWeight: FontWeight.w800, color: color),
          ),
        ],
      ),
    );
  }
}
