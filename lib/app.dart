import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import 'pages/achievements_page.dart';
import 'pages/profile_page.dart';
import 'pages/stats_page.dart';
import 'pages/today_page.dart';
import 'state/app_state.dart';
import 'theme/tokens.dart';
import 'widgets/update_dialog.dart';

class InvestGardenApp extends StatefulWidget {
  const InvestGardenApp({super.key});

  @override
  State<InvestGardenApp> createState() => _InvestGardenAppState();
}

class _InvestGardenAppState extends State<InvestGardenApp> {
  int _index = 0;
  static const _pages = [
    TodayPage(),
    StatsPage(),
    AchievementsPage(),
    ProfilePage(),
  ];

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) => _autoCheck());
  }

  Future<void> _autoCheck() async {
    if (!mounted) return;
    final state = context.read<AppState>();
    final info = await state.autoCheckOnStartup();
    if (info == null || !mounted) return;
    showDialog<void>(
      context: context,
      builder: (_) => UpdateDialog(
        info: info,
        onLater: () {},
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final state = context.watch<AppState>();
    return MaterialApp(
      title: '投资花园',
      debugShowCheckedModeBanner: false,
      theme: AppTokens.lightTheme(),
      darkTheme: AppTokens.darkTheme(),
      themeMode: state.isDark ? ThemeMode.dark : ThemeMode.light,
      home: Scaffold(
        body: SafeArea(
          bottom: false,
          child: IndexedStack(index: _index, children: _pages),
        ),
        bottomNavigationBar: BottomNavigationBar(
          currentIndex: _index,
          onTap: (i) => setState(() => _index = i),
          items: const [
            BottomNavigationBarItem(
                icon: Icon(Icons.home_rounded), label: '今日'),
            BottomNavigationBarItem(
                icon: Icon(Icons.bar_chart_rounded), label: '统计'),
            BottomNavigationBarItem(
                icon: Icon(Icons.emoji_events_rounded), label: '成就'),
            BottomNavigationBarItem(
                icon: Icon(Icons.settings_rounded), label: '我的'),
          ],
        ),
      ),
    );
  }
}
