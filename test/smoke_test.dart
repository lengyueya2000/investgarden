import 'package:flutter_test/flutter_test.dart';
import 'package:provider/provider.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:investgarden/app.dart';
import 'package:investgarden/services/storage.dart';
import 'package:investgarden/state/game_state.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();
  testWidgets('smoke', (t) async {
    SharedPreferences.setMockInitialValues({});
    final gs = GameState(await StorageService.create());
    await gs.load();
    await t.pumpWidget(ChangeNotifierProvider<GameState>.value(
      value: gs,
      child: const InvestGardenApp(),
    ));
    expect(find.textContaining('城池攻占'), findsWidgets);
  });
}
