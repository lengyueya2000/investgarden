import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../models/profile.dart';
import '../state/app_state.dart';
import '../theme/tokens.dart';
import '../widgets/clay.dart';

class AchievementsPage extends StatelessWidget {
  const AchievementsPage({super.key});

  static final Map<String, IconData> _badgeIcons = {
    'first': Icons.pets,
    'streak7': Icons.local_fire_department_rounded,
    'profit': Icons.trending_up_rounded,
    'days30': Icons.calendar_month_rounded,
  };

  @override
  Widget build(BuildContext context) {
    final state = context.watch<AppState>();
    final dark = Theme.of(context).brightness == Brightness.dark;
    final p = state.profile;

    return Scaffold(
      body: SafeArea(
        child: ListView(
          padding:
              const EdgeInsets.symmetric(horizontal: AppTokens.space16, vertical: 12),
          children: [
            ClayCard(
              dark: dark,
              raised: true,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      Text(
                        '理财学徒 · Lv.${p.level}',
                        style: Theme.of(context).textTheme.titleMedium,
                      ),
                      Container(
                        padding: const EdgeInsets.symmetric(
                            horizontal: 12, vertical: 5),
                        decoration: BoxDecoration(
                          gradient: LinearGradient(colors: [
                            dark ? AppTokens.amberDark : AppTokens.honey,
                            dark ? AppTokens.amber : AppTokens.amber,
                          ]),
                          borderRadius: BorderRadius.circular(AppTokens.radiusPill),
                          boxShadow: const [
                            BoxShadow(
                                color: Color(0xFFB45309), offset: Offset(0, 3)),
                          ],
                        ),
                        child: Text(
                          '⭐ ${p.exp} / ${p.expToNext}',
                          style: const TextStyle(
                              color: Colors.white,
                              fontWeight: FontWeight.w900,
                              fontSize: 12),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: AppTokens.space12),
                  ClipRRect(
                    borderRadius: BorderRadius.circular(AppTokens.radiusPill),
                    child: Container(
                      height: 14,
                      decoration: BoxDecoration(
                        color: dark ? AppTokens.darkBg : AppTokens.muted,
                        border: AppTokens.clayBorder(dark: dark),
                        borderRadius:
                            BorderRadius.circular(AppTokens.radiusPill),
                      ),
                      child: FractionallySizedBox(
                        alignment: Alignment.centerLeft,
                        widthFactor: p.levelProgress.clamp(0.0, 1.0),
                        child: Container(
                          decoration: const BoxDecoration(
                            gradient: LinearGradient(colors: [
                              Color(0xFFFDE68A),
                              AppTokens.honey,
                            ]),
                          ),
                        ),
                      ),
                    ),
                  ),
                  const SizedBox(height: AppTokens.space8),
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      Text('当前经验 ${p.exp}', style: _capStyle(dark)),
                      Text('距下一级 ${p.expToNext - p.exp}',
                          style: _capStyle(dark)),
                    ],
                  ),
                ],
              ),
            ),
            const SizedBox(height: AppTokens.space16),
            Text('我的勋章', style: Theme.of(context).textTheme.titleMedium),
            const SizedBox(height: AppTokens.space8),
            GridView.count(
              shrinkWrap: true,
              physics: const NeverScrollableScrollPhysics(),
              crossAxisCount: 2,
              mainAxisSpacing: AppTokens.space12,
              crossAxisSpacing: AppTokens.space12,
              childAspectRatio: 1.25,
              children: kBadges.map((b) => _badge(b, p, dark)).toList(),
            ),
            const SizedBox(height: AppTokens.space16),
            Text('养成小贴士', style: Theme.of(context).textTheme.titleMedium),
            const SizedBox(height: AppTokens.space8),
            ClayCard(
              dark: dark,
              child: Text(
                '每天记一笔，小狗就长大一点。\n连续打卡会点亮火焰，断签也没关系，\n回来就好，慢慢来比较快 🌱',
                style: TextStyle(
                  fontSize: 12,
                  fontWeight: FontWeight.w700,
                  height: 1.7,
                  color: dark ? AppTokens.darkMutedInk : AppTokens.mutedInk,
                ),
              ),
            ),
            const SizedBox(height: AppTokens.space24),
          ],
        ),
      ),
    );
  }

  TextStyle _capStyle(bool dark) => TextStyle(
        fontSize: 10,
        fontWeight: FontWeight.w800,
        color: dark ? AppTokens.darkMutedInk : AppTokens.mutedInk,
      );

  Widget _badge(BadgeDef b, Profile p, bool dark) {
    final got = p.hasBadge(b.id);
    return ClayCard(
      dark: dark,
      padding: const EdgeInsets.symmetric(vertical: AppTokens.space12, horizontal: 8),
      child: Opacity(
        opacity: got ? 1.0 : 0.6,
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Container(
              width: 46,
              height: 46,
              decoration: BoxDecoration(
                gradient: got
                    ? const LinearGradient(
                        colors: [Color(0xFFFDE68A), AppTokens.honey])
                    : null,
                color: got ? null : (dark ? AppTokens.darkBg : const Color(0xFFF3E7CC)),
                borderRadius: BorderRadius.circular(AppTokens.radiusSm),
                border: AppTokens.clayBorder(dark: dark),
                boxShadow: got
                    ? const [BoxShadow(color: AppTokens.amber, offset: Offset(0, 4))]
                    : null,
              ),
              child: Icon(
                _badgeIcons[b.id] ?? Icons.emoji_events_rounded,
                size: 24,
                color: got
                    ? Colors.white
                    : (dark ? AppTokens.darkMutedInk : const Color(0xFFB9A88C)),
              ),
            ),
            const SizedBox(height: AppTokens.space8),
            Text(
              b.name,
              style: TextStyle(
                  fontSize: 11,
                  fontWeight: FontWeight.w900,
                  color: dark ? AppTokens.darkInk : AppTokens.ink),
            ),
            const SizedBox(height: 3),
            Text(
              b.description,
              style: TextStyle(
                  fontSize: 9,
                  fontWeight: FontWeight.w700,
                  color: dark ? AppTokens.darkMutedInk : AppTokens.mutedInk),
            ),
          ],
        ),
      ),
    );
  }
}
