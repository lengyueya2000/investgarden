import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import 'app.dart';
import 'services/storage.dart';
import 'state/app_state.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  final storage = await StorageService.create();
  final state = AppState(storage);
  await state.load();
  await state.initPrefs();

  runApp(
    ChangeNotifierProvider<AppState>.value(
      value: state,
      child: const InvestGardenApp(),
    ),
  );
}
