import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:investgarden/models/game_data.dart';
import 'package:investgarden/services/storage.dart';
import 'package:investgarden/services/update_service.dart';
import 'package:investgarden/state/gamification.dart';
import 'package:investgarden/state/game_state.dart';
import 'package:investgarden/pages/map_page.dart' as map_page;

Future<StorageService> freshStorage([Map<String, Object> values = const {}]) async {
  SharedPreferences.setMockInitialValues(values);
  return StorageService.create();
}

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  group('StorageService', () {
    test('无数据时返回初始 GameData', () async {
      final s = await freshStorage();
      final g = s.readGameData();
      expect(g.records, isEmpty);
      expect(g.ownedCodes, {'500000'});
    });

    test('写入使用 ig_ 前缀', () async {
      final s = await freshStorage();
      await s.writeGameData(GameData.initial());
      final p = await SharedPreferences.getInstance();
      expect(p.getKeys(), contains('ig_game_data'));
    });

    test('writeGameData / readGameData 往返保留城池与目标', () async {
      final s = await freshStorage();
      final g = GameData(records: [], ownedCodes: {'500000', '510000'},
        campaigns: [], manualTargetOverride: 800);
      await s.writeGameData(g);
      final back = s.readGameData();
      expect(back.ownedCodes, {'500000', '510000'});
      expect(back.manualTargetOverride, 800);
    });

    test('设置项默认值与读写', () async {
      final s = await freshStorage();
      expect(s.repoOwner, 'lengyueya2000');
      expect(s.repoName, 'investgarden');
      expect(s.autoCheck, false);
      expect(s.lastCheck, null);
      await s.setAutoCheck(true);
      final t = DateTime(2026, 11, 30, 10, 30);
      await s.setLastCheck(t);
      expect(s.autoCheck, true);
      expect(s.lastCheck, t);
    });
  });

  group('GameState', () {
    test('load 生成首周战役并通知', () async {
      final s = await freshStorage();
      final gs = GameState(s);
      var notified = 0;
      gs.addListener(() => notified++);
      await gs.load();
      expect(gs.campaign.weekKey, isoWeekKey(DateTime.now()));
      expect(gs.data.ownedCodes, {'500000'});
      expect(notified, 1);
    });

    test('addRecord 记录本周收益并持久化', () async {
      final s = await freshStorage();
      final gs = GameState(s);
      await gs.load();
      await gs.addRecord(assets: 100, profit: 600, note: 'test');
      expect(gs.data.records.length, 1);
      expect(gs.data.records.first.profit, 600);
      expect(gs.weekProfit, 600);
      expect(s.readGameData().records.length, 1);
    });

    test('setManualTarget 更新战役目标并持久化', () async {
      final s = await freshStorage();
      final gs = GameState(s);
      await gs.load();
      await gs.setManualTarget(800);
      expect(gs.campaign.targetAmount, 800);
      expect(s.readGameData().manualTargetOverride, 800);
    });

    test('attack 胜：占领目标城且本周不可再攻', () async {
      final s = await freshStorage();
      final gs = GameState(s);
      await gs.load();
      gs.setAllCodes({'500000', '510000', '710000'});
      await gs.setManualTarget(500);
      await gs.addRecord(assets: 100, profit: 600, note: 'win');
      expect(await gs.attack('510000', '500000'), 'win');
      expect(gs.data.ownedCodes, {'500000', '510000'});
      expect(gs.campaign.attacked, true);
      expect(gs.campaign.targetCityCode, '510000');
      expect(await gs.attack('710000', '500000'), '本周已进攻过');
      expect(gs.data.ownedCodes, {'500000', '510000'});
    });

    test('attack 败：兵力不足且己方多城才丢选中城，保留最后一座', () async {
      final s = await freshStorage();
      final g = GameData(records: [], ownedCodes: {'500000', '510000'}, campaigns: []);
      await s.writeGameData(g);
      final gs = GameState(s);
      await gs.load();
      gs.setAllCodes({'500000', '510000', '710000'});
      await gs.setManualTarget(500);
      expect(await gs.attack('710000', '510000'), 'lose');
      expect(gs.data.ownedCodes, {'500000'});
      expect(gs.campaign.attacked, true);
      expect(gs.campaign.lostCityCode, '510000');
    });

    test('attack 败：仅剩一城时不丢城', () async {
      final s = await freshStorage();
      final gs = GameState(s);
      await gs.load();
      gs.setAllCodes({'500000', '510000', '710000'});
      await gs.setManualTarget(500);
      expect(await gs.attack('510000', '500000'), 'lose');
      expect(gs.data.ownedCodes, {'500000'});
    });

    test('setDark / setSound 切换并通知', () async {
      final s = await freshStorage();
      final gs = GameState(s);
      var notified = 0;
      gs.addListener(() => notified++);
      gs.setDark(true);
      gs.setSound(true);
      expect(gs.dark, true);
      expect(gs.soundOn, true);
      expect(notified, 2);
    });

    test('repoOwner / repoName 从存储透出', () async {
      final s = await freshStorage({
        'ig_repo_owner': 'testowner',
        'ig_repo_name': 'testrepo',
      });
      final gs = GameState(s);
      expect(gs.repoOwner, 'testowner');
      expect(gs.repoName, 'testrepo');
    });

    test('autoCheck 读写存储并通知', () async {
      final s = await freshStorage();
      final gs = GameState(s);
      expect(gs.autoCheck, false);
      var notified = 0;
      gs.addListener(() => notified++);
      await gs.setAutoCheck(true);
      expect(gs.autoCheck, true);
      expect(s.autoCheck, true);
      expect(notified, 1);
    });

    test('checkingUpdate 切换并通知', () async {
      final s = await freshStorage();
      final gs = GameState(s);
      var notified = 0;
      gs.addListener(() => notified++);
      gs.setCheckingUpdate(true);
      expect(gs.checkingUpdate, true);
      gs.setCheckingUpdate(false);
      expect(gs.checkingUpdate, false);
      expect(notified, 2);
    });

    test('autoCheckOnStartup 关闭时跳过检查', () async {
      final s = await freshStorage();
      final gs = GameState(s);
      var calls = 0;
      gs.updateChecker = () async {
        calls++;
        return (UpdateCheckResult.upToDate, null);
      };
      await gs.autoCheckOnStartup();
      expect(calls, 0);
      expect(s.lastCheck, null);
    });

    test('autoCheckOnStartup 开启且超过24h时检查并记录 lastCheck', () async {
      final s = await freshStorage({
        'ig_auto_check': true,
        'ig_last_check': DateTime.now()
            .subtract(const Duration(hours: 25))
            .toIso8601String(),
      });
      final gs = GameState(s);
      var calls = 0;
      gs.updateChecker = () async {
        calls++;
        return (UpdateCheckResult.upToDate, null);
      };
      await gs.autoCheckOnStartup();
      expect(calls, 1);
      expect(s.lastCheck, isNotNull);
    });

    test('autoCheckOnStartup 开启但上次检查不足24h时跳过', () async {
      final recent = DateTime.now().subtract(const Duration(hours: 1));
      final s = await freshStorage({
        'ig_auto_check': true,
        'ig_last_check': recent.toIso8601String(),
      });
      final gs = GameState(s);
      var calls = 0;
      gs.updateChecker = () async {
        calls++;
        return (UpdateCheckResult.upToDate, null);
      };
      await gs.autoCheckOnStartup();
      expect(calls, 0);
      expect(s.lastCheck, recent);
    });

    test('autoCheckOnStartup 开启但从未检查过时执行检查', () async {
      final s = await freshStorage({'ig_auto_check': true});
      final gs = GameState(s);
      var calls = 0;
      gs.updateChecker = () async {
        calls++;
        return (UpdateCheckResult.noSource, null);
      };
      await gs.autoCheckOnStartup();
      expect(calls, 1);
      expect(s.lastCheck, isNotNull);
    });

    test('autoCheckOnStartup 检查失败时不记录 lastCheck', () async {
      final s = await freshStorage({'ig_auto_check': true});
      final gs = GameState(s);
      gs.updateChecker = () async => (UpdateCheckResult.failed, null);
      await gs.autoCheckOnStartup();
      expect(s.lastCheck, null);
    });
  });

  group('parseManualTarget', () {
    test('有效正数字符串解析为 double', () {
      expect(map_page.parseManualTarget('800'), 800.0);
      expect(map_page.parseManualTarget(' 12.5 '), 12.5);
    });

    test('空白与非数字返回 null', () {
      expect(map_page.parseManualTarget(''), null);
      expect(map_page.parseManualTarget('   '), null);
      expect(map_page.parseManualTarget('abc'), null);
    });

    test('零与负数返回 null', () {
      expect(map_page.parseManualTarget('0'), null);
      expect(map_page.parseManualTarget('-5'), null);
    });
  });
}
