import 'dart:math' as math;

import 'package:flutter/material.dart';

import '../state/app_state.dart';
import '../theme/tokens.dart';
import 'pet_dog.dart';

/// 完成记录后的「通关」庆祝层
/// 编排：小狗跳 → 飘字 stagger → 升级光晕 → 爪印粒子 → 温暖文案
class CelebrationOverlay extends StatefulWidget {
  final RecordResult result;
  final VoidCallback onDone;

  const CelebrationOverlay({
    super.key,
    required this.result,
    required this.onDone,
  });

  @override
  State<CelebrationOverlay> createState() => _CelebrationOverlayState();
}

class _CelebrationOverlayState extends State<CelebrationOverlay>
    with TickerProviderStateMixin {
  late final AnimationController _main = AnimationController(
    vsync: this,
    duration: AppTokens.celebrate,
  );
  late final AnimationController _particles = AnimationController(
    vsync: this,
    duration: const Duration(milliseconds: 1400),
  );
  late final List<Animation<double>> _floaters;
  late final Animation<double> _halo;
  late final Animation<double> _fade;

  @override
  void initState() {
    super.initState();
    final reduced = MediaQuery.maybeOf(context)?.accessibleNavigation ?? false;

    _floaters = List.generate(3, (i) {
      return CurvedAnimation(
        parent: _main,
        curve: Interval(
          0.10 + i * 0.08,
          0.75 + i * 0.08,
          curve: Curves.easeOutBack,
        ),
      );
    });
    _halo = CurvedAnimation(
      parent: _main,
      curve: const Interval(0.2, 0.8, curve: Curves.easeOut),
    );
    _fade = CurvedAnimation(
      parent: _main,
      curve: const Interval(0.82, 1.0, curve: Curves.easeIn),
    );

    if (reduced) {
      _main.value = 1;
      _particles.value = 1;
      WidgetsBinding.instance.addPostFrameCallback((_) => widget.onDone());
    } else {
      if (widget.result.leveledUp) _particles.forward();
      _main.forward().then((_) {
        Future.delayed(const Duration(milliseconds: 200), widget.onDone);
      });
    }
  }

  @override
  void dispose() {
    _main.dispose();
    _particles.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final dark = Theme.of(context).brightness == Brightness.dark;
    final items = <_FloatItem>[
      _FloatItem('+${widget.result.expGained} 经验', Icons.star_rounded,
          dark ? AppTokens.amberDark : AppTokens.amber),
      _FloatItem('+${widget.result.coinsGained} 金币', Icons.monetization_on_rounded,
          dark ? AppTokens.greenDark : AppTokens.healGreen),
      _FloatItem('🔥 连续 ${widget.result.streak} 天', Icons.local_fire_department_rounded,
          const Color(0xFFF97316)),
    ];

    return PopScope(
      canPop: false,
      child: AnimatedBuilder(
        animation: Listenable.merge([_main, _particles]),
        builder: (context, _) {
          return Container(
            color: (dark ? Colors.black : const Color(0xFF6B4A1F))
                .withValues(alpha: 0.55 * (1 - _fade.value)),
            child: Stack(
              alignment: Alignment.center,
              children: [
                // 升级光晕
                if (widget.result.leveledUp)
                  Transform.scale(
                    scale: 0.6 + _halo.value * 1.6,
                    child: Container(
                      width: 260,
                      height: 260,
                      decoration: BoxDecoration(
                        shape: BoxShape.circle,
                        border: Border.all(
                          color: (dark ? AppTokens.amberDark : AppTokens.honey)
                              .withValues(alpha: 0.6 * (1 - _halo.value)),
                          width: 8,
                        ),
                      ),
                    ),
                  ),
                // 爪印粒子
                if (widget.result.leveledUp)
                  CustomPaint(
                    size: const Size(320, 320),
                    painter: _PawParticles(_particles.value),
                  ),
                // 中央内容
                Opacity(
                  opacity: 1 - _fade.value,
                  child: Transform.translate(
                    offset: Offset(0, -16 * _main.value),
                    child: Column(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        // 飘字
                        for (int i = 0; i < items.length; i++)
                          Opacity(
                            opacity: (1 - _floaters[i].value) *
                                (_floaters[i].value < 0.02 ? 0 : 1),
                            child: Transform.translate(
                              offset: Offset(0, -64 * _floaters[i].value),
                              child: Transform.scale(
                                scale: 0.7 + _floaters[i].value * 0.5,
                                child: Row(
                                  mainAxisSize: MainAxisSize.min,
                                  children: [
                                    Icon(items[i].icon,
                                        size: 22, color: items[i].color),
                                    const SizedBox(width: 6),
                                    Text(
                                      items[i].label,
                                      style: TextStyle(
                                        fontSize: 20,
                                        fontWeight: FontWeight.w900,
                                        color: items[i].color,
                                      ),
                                    ),
                                  ],
                                ),
                              ),
                            ),
                          ),
                        const SizedBox(height: 4),
                        // ---- 摇尾巴的小狗（绝对主角）----
                        SizedBox(
                          height: 190,
                          width: 190,
                          child: Stack(
                            alignment: Alignment.bottomCenter,
                            children: [
                              // 地面影子
                              Container(
                                margin: const EdgeInsets.only(bottom: 10),
                                width: 92,
                                height: 14,
                                decoration: BoxDecoration(
                                  color: Colors.black.withValues(alpha: 0.16),
                                  borderRadius: BorderRadius.circular(50),
                                ),
                              ),
                              // 原地摇尾巴（PetDog 自带摇尾动画）
                              PetDog(
                                mood: Mood.happy,
                                size: 190,
                                animate: true,
                              ),
                            ],
                          ),
                        ),
                        const SizedBox(height: 4),
                        // 徽章式完成文案
                        Container(
                          margin: const EdgeInsets.symmetric(horizontal: 40),
                          padding: const EdgeInsets.symmetric(
                              horizontal: 20, vertical: 14),
                          decoration: BoxDecoration(
                            color: dark ? AppTokens.darkCard : Colors.white,
                            borderRadius:
                                BorderRadius.circular(AppTokens.radiusLg),
                            border: AppTokens.clayBorder(dark: dark),
                            boxShadow: AppTokens.clayShadow(
                                dark: dark, raised: true),
                          ),
                          child: Column(
                            children: [
                              Text(
                                widget.result.leveledUp
                                    ? '升级啦！Lv.${widget.result.newLevel}'
                                    : widget.result.todayCount > 1
                                        ? '第 ${widget.result.todayCount} 次投喂完成！'
                                        : '今天也喂过啦！',
                                textAlign: TextAlign.center,
                                style: TextStyle(
                                  fontSize: 19,
                                  fontWeight: FontWeight.w900,
                                  color: dark
                                      ? AppTokens.darkInk
                                      : AppTokens.ink,
                                ),
                              ),
                              const SizedBox(height: 5),
                              Text(
                                widget.result.message,
                                textAlign: TextAlign.center,
                                style: TextStyle(
                                  fontSize: 13,
                                  color: dark
                                      ? AppTokens.darkMutedInk
                                      : AppTokens.mutedInk,
                                  height: 1.4,
                                ),
                              ),
                            ],
                          ),
                        ),
                      ],
                    ),
                  ),
                ),
              ],
            ),
          );
        },
      ),
    );
  }
}

class _FloatItem {
  final String label;
  final IconData icon;
  final Color color;

  const _FloatItem(this.label, this.icon, this.color);
}

/// 爪印粒子（无第三方包，纯 CustomPainter）
class _PawParticles extends CustomPainter {
  final double progress;
  _PawParticles(this.progress);

  @override
  void paint(Canvas canvas, Size size) {
    final random = math.Random(42);
    final cx = size.width / 2;
    final cy = size.height / 2;
    final paint = Paint()
      ..color = const Color(0xFFF59E0B).withValues(alpha: 0.7 * (1 - progress));

    for (int i = 0; i < 10; i++) {
      final angle = (i / 10) * math.pi * 2;
      final dist = 30 + progress * (100 + random.nextInt(40));
      final x = cx + math.cos(angle) * dist;
      final y = cy - progress * 120 + math.sin(angle) * dist * 0.5;
      canvas.drawCircle(Offset(x, y), (3 + random.nextInt(3)) * (1 - progress * 0.5), paint);
      for (final o in [-8.0, 0.0, 8.0]) {
        canvas.drawCircle(
          Offset(x + o, y - 8), 2.5 * (1 - progress * 0.5), paint);
      }
    }
  }

  @override
  bool shouldRepaint(covariant _PawParticles old) => old.progress != progress;
}
