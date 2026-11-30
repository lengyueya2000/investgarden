import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'services/storage.dart';
import 'state/game_state.dart';
import 'services/map_service.dart';
import 'app.dart';

void main() async {
  WidgetsFlutterBinding.ensureInitialized();
  final gs = GameState(await StorageService.create());
  await gs.load();
  await gs.autoCheckOnStartup();
  final cities = await loadCities();
  gs.setAllCodes(cities.map((c) => c.adcode).toSet());
  runApp(ChangeNotifierProvider<GameState>.value(value: gs,
    child: const InvestGardenApp()));
}
