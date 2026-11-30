import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'state/game_state.dart';
import 'theme/tokens.dart';
import 'pages/map_page.dart';
import 'pages/record_page.dart';
import 'pages/stats_page.dart';
import 'pages/profile_page.dart';

class InvestGardenApp extends StatefulWidget {
  const InvestGardenApp({super.key});
  @override
  State<InvestGardenApp> createState() => _InvestGardenAppState();
}

class _InvestGardenAppState extends State<InvestGardenApp> {
  int _i = 0;
  final SnackbarHostState _snackbar = SnackbarHostState();
  @override
  Widget build(BuildContext context) {
    final dark = context.watch<GameState>().dark;
    final pages = <Widget>[
      const MapPage(),
      const RecordPage(),
      const StatsPage(),
      ProfilePage(snackbar: _snackbar),
    ];
    return MaterialApp(theme: AppTokens.theme(dark),
      home: ScaffoldMessenger(key: _snackbar.key, child: Scaffold(
        body: pages[_i],
        bottomNavigationBar: NavigationBar(
          selectedIndex: _i, onDestinationSelected: (i) => setState(() => _i = i),
          destinations: const [
            NavigationDestination(icon: Icon(Icons.map), label: '地图'),
            NavigationDestination(icon: Icon(Icons.add_circle_outline), label: '记录'),
            NavigationDestination(icon: Icon(Icons.bar_chart), label: '统计'),
            NavigationDestination(icon: Icon(Icons.settings), label: '我的')]))));
  }
}
