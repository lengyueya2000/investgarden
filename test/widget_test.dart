import 'package:flutter_test/flutter_test.dart';

import 'package:investgarden/models/profile.dart';
import 'package:investgarden/models/record.dart';
import 'package:investgarden/services/update_service.dart';
import 'package:investgarden/state/gamification.dart';

void main() {
  group('连击计算', () {
    test('首次记录连击为 1', () {
      final p = Profile();
      final r = InvestmentRecord(assets: 100, profit: 0);
      final next = applyRecord(p, r, now: DateTime(2026, 11, 28));
      expect(next.streak, 1);
      expect(next.bestStreak, 1);
    });

    test('连续两天连击递增', () {
      final p = Profile(
        streak: 3,
        bestStreak: 3,
        lastRecordDate: DateTime(2026, 11, 27),
      );
      final r = InvestmentRecord(assets: 100, profit: 0);
      final next = applyRecord(p, r, now: DateTime(2026, 11, 28));
      expect(next.streak, 4);
      expect(next.bestStreak, 4);
    });

    test('断签后连击重置为 1', () {
      final p = Profile(
        streak: 7,
        bestStreak: 7,
        lastRecordDate: DateTime(2026, 11, 20),
      );
      final r = InvestmentRecord(assets: 100, profit: 0);
      final next = applyRecord(p, r, now: DateTime(2026, 11, 28));
      expect(next.streak, 1);
      expect(next.bestStreak, 7);
    });

    test('同一天重复记录连击不增加', () {
      final p = Profile(
        streak: 5,
        bestStreak: 5,
        lastRecordDate: DateTime(2026, 11, 28),
      );
      final r = InvestmentRecord(assets: 100, profit: 0);
      final next = applyRecord(p, r, now: DateTime(2026, 11, 28));
      expect(next.streak, 5);
    });
  });

  group('经验与升级', () {
    test('每次记录 +10 经验 +5 金币', () {
      final p = Profile();
      final r = InvestmentRecord(assets: 100, profit: 0);
      final next = applyRecord(p, r);
      expect(next.exp, 10);
      expect(next.coins, 5);
    });

    test('经验达到阈值后升级并结转', () {
      final p = Profile(level: 1, exp: 95);
      final r = InvestmentRecord(assets: 100, profit: 0);
      final next = applyRecord(p, r);
      expect(next.level, 2);
      expect(next.exp, 5);
    });
  });

  group('勋章', () {
    test('首次记录点亮初次相遇', () {
      final next = applyRecord(
        Profile(),
        InvestmentRecord(assets: 100, profit: 0),
      );
      expect(next.hasBadge('first'), true);
    });

    test('连续 7 天点亮七日之约', () {
      final p = Profile(
        streak: 6,
        lastRecordDate: DateTime(2026, 11, 27),
      );
      final next = applyRecord(
        p,
        InvestmentRecord(assets: 100, profit: 0),
        now: DateTime(2026, 11, 28),
      );
      expect(next.streak, 7);
      expect(next.hasBadge('streak7'), true);
    });

    test('30 天勋章由累计天数判定', () {
      final badges = applyDayCountBadges(<String>{'first'}, 30);
      expect(badges.contains('days30'), true);
    });
  });

  group('模型序列化', () {
    test('记录 JSON 往返', () {
      final r = InvestmentRecord(
        date: DateTime(2026, 11, 28, 10, 30),
        assets: 128500,
        profit: 320,
        note: '加仓',
      );
      final restored = InvestmentRecord.fromJson(r.toJson());
      expect(restored.id, r.id);
      expect(restored.assets, r.assets);
      expect(restored.profit, r.profit);
      expect(restored.note, r.note);
      expect(restored.date, r.date);
    });

    test('档案 JSON 往返', () {
      final p = Profile(
        level: 3,
        exp: 40,
        coins: 125,
        streak: 12,
        bestStreak: 20,
        badges: {'first', 'streak7'},
        darkMode: true,
      );
      final restored = Profile.fromJson(p.toJson());
      expect(restored.level, 3);
      expect(restored.exp, 40);
      expect(restored.streak, 12);
      expect(restored.bestStreak, 20);
      expect(restored.badges, {'first', 'streak7'});
      expect(restored.darkMode, true);
    });
  });

  group('更新检测', () {
    final service = UpdateService(
      currentVersion: '1.0.0',
      owner: UpdateService.defaultOwner,
      repo: UpdateService.defaultRepo,
    );

    test('更高版本判定为有新版本', () {
      expect(service.isNewer('1.1.0'), true);
      expect(service.isNewer('2.0.0'), true);
      expect(service.isNewer('1.0.1'), true);
    });

    test('相同或更低版本判定为无更新', () {
      expect(service.isNewer('1.0.0'), false);
      expect(service.isNewer('0.9.0'), false);
    });

    test('解析 GitHub Release JSON', () {
      final info = UpdateInfo.fromJson({
        'tag_name': 'v1.2.0',
        'body': '新功能',
        'assets': [
          {
            'name': 'app-release.apk',
            'browser_download_url': 'https://example.com/app.apk',
          }
        ],
      });
      expect(info.version, '1.2.0');
      expect(info.tagName, 'v1.2.0');
      expect(info.changelog, '新功能');
      expect(info.downloadUrl, 'https://example.com/app.apk');
    });
  });

  group('一天多次投喂', () {
    test('同一天的多条记录都被计入', () {
      final records = [
        InvestmentRecord(
            date: DateTime(2026, 11, 28, 8), assets: 100, profit: 10),
        InvestmentRecord(
            date: DateTime(2026, 11, 28, 12), assets: 110, profit: 20),
        InvestmentRecord(
            date: DateTime(2026, 11, 28, 18), assets: 120, profit: 30),
        InvestmentRecord(
            date: DateTime(2026, 11, 27, 18), assets: 90, profit: 5),
      ];
      final today = recordsToday(records, now: DateTime(2026, 11, 28));
      expect(today.length, 3);
      expect(hasRecordedToday(records, now: DateTime(2026, 11, 28)), true);
    });

    test('同一天再次投喂仍给经验与金币，连击不重复增加', () {
      final p = Profile(
        streak: 4,
        bestStreak: 4,
        exp: 30,
        coins: 20,
        lastRecordDate: DateTime(2026, 11, 28),
      );
      final r = InvestmentRecord(assets: 100, profit: 0);
      final next = applyRecord(p, r, now: DateTime(2026, 11, 28));
      expect(next.exp, 40);
      expect(next.coins, 25);
      expect(next.streak, 4);
    });
  });
}
