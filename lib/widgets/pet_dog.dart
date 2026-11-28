import 'dart:math' as math;

import 'package:flutter/material.dart';

import '../theme/tokens.dart';

/// 宠物狗心情
enum Mood { hungry, content, happy }

/// 自绘黏土小狗：随记录状态 / 连击改变表情与动作
class PetDog extends StatefulWidget {
  final Mood mood;
  final double size;
  final bool animate;

  const PetDog({
    super.key,
    this.mood = Mood.content,
    this.size = 180,
    this.animate = true,
  });

  @override
  State<PetDog> createState() => _PetDogState();
}

class _PetDogState extends State<PetDog> with SingleTickerProviderStateMixin {
  late final AnimationController _c = AnimationController(
    vsync: this,
    duration: const Duration(milliseconds: 1600),
  )..repeat(reverse: true);

  @override
  void dispose() {
    _c.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final dark = Theme.of(context).brightness == Brightness.dark;
    final coat = dark ? const Color(0xFFE8B96A) : const Color(0xFFD9A441);
    const lightCoat = Color(0xFFF6D9A0);

    return AnimatedBuilder(
      animation: _c,
      builder: (context, _) {
        final t = widget.animate ? _c.value : 0.0;
        // 不再跳跃：原地摇尾巴（心情愉悦时摆幅更大）
        const double hop = 0.0;
        final wagAmplitude = widget.mood == Mood.happy ? 0.55 : 0.35;
        final tailSwing = math.sin(t * 2 * math.pi) * wagAmplitude;

        return CustomPaint(
          size: Size(widget.size, widget.size),
          painter: _DogPainter(
            coat: coat,
            lightCoat: lightCoat,
            mood: widget.mood,
            hop: hop,
            tailSwing: tailSwing,
            dark: dark,
          ),
        );
      },
    );
  }
}

class _DogPainter extends CustomPainter {
  final Color coat;
  final Color lightCoat;
  final Mood mood;
  final double hop;
  final double tailSwing;
  final bool dark;

  _DogPainter({
    required this.coat,
    required this.lightCoat,
    required this.mood,
    required this.hop,
    required this.tailSwing,
    required this.dark,
  });

  @override
  void paint(Canvas canvas, Size size) {
    final s = size.shortestSide;
    final cx = size.width / 2;
    final cy = size.height / 2 + hop;
    final unit = s / 200;

    final outline = Paint()
      ..color = dark ? AppTokens.darkBorder : const Color(0xFF8A5E22)
      ..style = PaintingStyle.stroke
      ..strokeWidth = 4 * unit;

    void clayShape(Path path, Color color) {
      canvas
        ..drawShadow(path, Colors.black26, 6 * unit, true)
        ..drawPath(path, Paint()..color = color)
        ..drawPath(path, outline);
    }

    canvas.save();
    canvas.translate(cx, cy);

    // ---- 影子 ----
    canvas.drawOval(
      Rect.fromCenter(
          center: Offset(0, 68 * unit), width: 96 * unit, height: 18 * unit),
      Paint()..color = Colors.black.withValues(alpha: 0.12),
    );

    // ---- 尾巴（摇摆）----
    final tail = Path()
      ..moveTo(46 * unit, 20 * unit)
      ..quadraticBezierTo(
        78 * unit,
        (10 + tailSwing * 30) * unit,
        70 * unit,
        (-20 + tailSwing * 30) * unit,
      );
    canvas.drawPath(
      tail,
      Paint()
        ..color = coat
        ..style = PaintingStyle.stroke
        ..strokeWidth = 14 * unit
        ..strokeCap = StrokeCap.round,
    );

    // ---- 身体 ----
    final body = Path()
      ..moveTo(-52 * unit, 60 * unit)
      ..quadraticBezierTo(-60 * unit, -8 * unit, -20 * unit, -18 * unit)
      ..quadraticBezierTo(30 * unit, -28 * unit, 52 * unit, 10 * unit)
      ..quadraticBezierTo(66 * unit, 60 * unit, 30 * unit, 66 * unit)
      ..close();
    clayShape(body, coat);

    // 肚皮
    final belly = Path()
      ..moveTo(-24 * unit, 58 * unit)
      ..quadraticBezierTo(-28 * unit, 14 * unit, 4 * unit, 10 * unit)
      ..quadraticBezierTo(34 * unit, 16 * unit, 30 * unit, 58 * unit)
      ..close();
    canvas.drawPath(belly, Paint()..color = lightCoat);

    // ---- 脚 ----
    for (final x in [-30.0, 22.0]) {
      final paw = Path()
        ..addOval(Rect.fromCenter(
            center: Offset(x * unit, 64 * unit),
            width: 30 * unit,
            height: 22 * unit));
      clayShape(paw, lightCoat);
    }

    // ---- 头 ----
    final head = Path()
      ..addOval(Rect.fromCenter(
          center: Offset(-6 * unit, -44 * unit),
          width: 88 * unit,
          height: 80 * unit));
    clayShape(head, coat);

    // ---- 耳朵（垂耳）----
    for (final sign in [-1.0, 1.0]) {
      final ear = Path()
        ..moveTo((-6 + sign * 34) * unit, -70 * unit)
        ..quadraticBezierTo(
          (-6 + sign * 58) * unit,
          -66 * unit,
          (-6 + sign * 44) * unit,
          -30 * unit,
        )
        ..quadraticBezierTo(
          (-6 + sign * 26) * unit,
          -34 * unit,
          (-6 + sign * 34) * unit,
          -70 * unit,
        )
        ..close();
      clayShape(ear, const Color(0xFFB87C2E));
    }

    // ---- 脸部 ----
    // 口鼻
    final muzzle = Path()
      ..addOval(Rect.fromCenter(
          center: Offset(-6 * unit, -30 * unit),
          width: 44 * unit,
          height: 30 * unit));
    canvas.drawPath(muzzle, Paint()..color = lightCoat);
    // 鼻子
    canvas.drawOval(
      Rect.fromCenter(
          center: Offset(-6 * unit, -38 * unit),
          width: 14 * unit,
          height: 10 * unit),
      Paint()..color = const Color(0xFF4A3320),
    );
    // 眼睛
    final eyePaint = Paint()..color = const Color(0xFF4A3320);
    for (final x in [-26.0, 14.0]) {
      if (mood == Mood.happy) {
        // 眯眼笑
        final arc = Path()
          ..moveTo((x - 7) * unit, -52 * unit)
          ..quadraticBezierTo(x * unit, -60 * unit, (x + 7) * unit, -52 * unit);
        canvas.drawPath(
          arc,
          Paint()
            ..color = const Color(0xFF4A3320)
            ..style = PaintingStyle.stroke
            ..strokeWidth = 3 * unit
            ..strokeCap = StrokeCap.round,
        );
      } else {
        canvas.drawOval(
          Rect.fromCenter(
              center: Offset(x * unit, -52 * unit),
              width: 8 * unit,
              height: mood == Mood.hungry ? 6 * unit : 9 * unit),
          eyePaint,
        );
      }
    }
    // 嘴巴
    final mouth = Path()
      ..moveTo(-6 * unit, -32 * unit)
      ..lineTo(-6 * unit, -26 * unit)
      ..quadraticBezierTo(-14 * unit, -18 * unit, -20 * unit, -24 * unit);
    canvas.drawPath(
      mouth,
      Paint()
        ..color = const Color(0xFF4A3320)
        ..style = PaintingStyle.stroke
        ..strokeWidth = 2.5 * unit
        ..strokeCap = StrokeCap.round,
    );
    final mouth2 = Path()
      ..moveTo(-6 * unit, -26 * unit)
      ..quadraticBezierTo(2 * unit, -18 * unit, 8 * unit, -24 * unit);
    canvas.drawPath(
      mouth2,
      Paint()
        ..color = const Color(0xFF4A3320)
        ..style = PaintingStyle.stroke
        ..strokeWidth = 2.5 * unit
        ..strokeCap = StrokeCap.round,
    );

    // 舌头（开心时）
    if (mood == Mood.happy) {
      canvas.drawRRect(
        RRect.fromRectAndRadius(
          Rect.fromCenter(
              center: Offset(-6 * unit, -20 * unit),
              width: 12 * unit,
              height: 10 * unit),
          Radius.circular(5 * unit),
        ),
        Paint()..color = const Color(0xFFF4728A),
      );
    }

    // 腮红
    for (final x in [-34.0, 22.0]) {
      canvas.drawOval(
        Rect.fromCenter(
            center: Offset(x * unit, -38 * unit),
            width: 12 * unit,
            height: 8 * unit),
        Paint()..color = Colors.pink.withValues(alpha: 0.35),
      );
    }

    canvas.restore();
  }

  @override
  bool shouldRepaint(covariant _DogPainter old) =>
      old.mood != mood ||
      old.hop != hop ||
      old.tailSwing != tailSwing ||
      old.dark != dark;
}
