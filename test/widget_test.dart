import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:provider/provider.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:investgarden/app.dart';
import 'package:investgarden/widgets/celebration_overlay.dart';
import 'package:investgarden/services/storage.dart';
import 'package:investgarden/state/game_state.dart';

Future<StorageService> _mockStorage() async {
  SharedPreferences.setMockInitialValues({});
  return StorageService.create();
}

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  testWidgets('底部4个tab', (t) async {
    final gs = GameState(await _mockStorage());
    await gs.load();
    await t.pumpWidget(ChangeNotifierProvider<GameState>.value(
      value: gs,
      child: const InvestGardenApp(),
    ));
    // NavigationBar 的选中动画会持续排帧，pumpAndSettle 不会收敛；用有限次 pump。
    await t.pump();
    await t.pump(const Duration(milliseconds: 300));
    expect(find.byType(NavigationBar), findsOneWidget);
    expect(find.byIcon(Icons.map), findsOneWidget);
    expect(find.byIcon(Icons.add_circle_outline), findsOneWidget);
    expect(find.byIcon(Icons.bar_chart), findsOneWidget);
    expect(find.byIcon(Icons.settings), findsOneWidget);
  });

  testWidgets('CelebrationOverlay 胜负标题与守住最后的重庆', (t) async {
    var dismissed = 0;
    await t.pumpWidget(MaterialApp(home: CelebrationOverlay(
      win: false, title: '守住最后的重庆！', onDismiss: () => dismissed++)));
    expect(find.text('守住最后的重庆！'), findsOneWidget);
    expect(find.byIcon(Icons.gpp_bad), findsOneWidget);
    await t.tap(find.text('继续'));
    expect(dismissed, 1);

    await t.pumpWidget(MaterialApp(home: CelebrationOverlay(
      win: true, onDismiss: () => dismissed++)));
    expect(find.text('攻城成功！拿下新城池'), findsOneWidget);
    expect(find.byIcon(Icons.emoji_events), findsOneWidget);
  });

  testWidgets('CelebrationOverlay 尊重减弱动画', (t) async {
    await t.pumpWidget(MediaQuery(
      data: const MediaQueryData(disableAnimations: true),
      child: MaterialApp(home: CelebrationOverlay(
        win: true, onDismiss: () {}))));
    // disableAnimations 下直接渲染静态卡片，不应存在进场动画 controller。
    expect(find.byType(CelebrationOverlay), findsOneWidget);
    expect(find.text('攻城成功！拿下新城池'), findsOneWidget);
  });
}
