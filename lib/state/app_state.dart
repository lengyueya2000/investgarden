import 'package:flutter/foundation.dart';

import '../models/profile.dart';
import '../models/record.dart';
import '../services/storage.dart';
import '../services/update_service.dart';
import 'gamification.dart';

/// 一次完成的结算结果，供庆祝动画使用
class RecordResult {
  final int expGained;
  final int coinsGained;
  final int streak;
  final bool leveledUp;
  final int newLevel;
  final String message;
  /// 今天累计投喂次数（含本次）
  final int todayCount;

  const RecordResult({
    required this.expGained,
    required this.coinsGained,
    required this.streak,
    required this.leveledUp,
    required this.newLevel,
    required this.message,
    required this.todayCount,
  });
}

class AppState extends ChangeNotifier {
  AppState(this._storage);

  final StorageService _storage;

  late List<InvestmentRecord> _records;
  late Profile _profile;

  static const List<String> _warmMessages = [
    '今天也为小家伙加了餐，它摇着尾巴谢谢你 🐾',
    '又和用户一起走了一天，稳稳的感觉真好',
    '记录不是负担，是给未来的自己留的一盏灯',
    '小家伙吃得好开心，明天也要来哦',
    '你和小狗都更稳了一点，继续慢慢来',
  ];

  Future<void> load() async {
    _records = _storage.readRecords();
    _profile = _storage.readProfile();
    notifyListeners();
  }

  List<InvestmentRecord> get records => List.unmodifiable(_records);
  Profile get profile => _profile;

  bool get recordedToday => hasRecordedToday(_records);

  /// 今天的投喂次数（一天可多次）
  int get todayCount => recordsToday(_records).length;

  int get uniqueDays {
    final days = <DateTime>{};
    for (final r in _records) {
      days.add(DateTime(r.date.year, r.date.month, r.date.day));
    }
    return days.length;
  }

  double get totalProfitValue => totalProfit(_records);

  bool isDark = false;
  bool soundOn = false;

  // ---- 更新检测（GitHub Releases）----
  String get repoOwner => _storage.repoOwner;
  String get repoName => _storage.repoName;
  bool get autoCheck => _storage.autoCheck;

  UpdateService _buildUpdateService() => UpdateService(
        currentVersion: UpdateService.appVersion,
        owner: _storage.repoOwner,
        repo: _storage.repoName,
      );

  /// 启动时调用：仅当开启自动检查且距上次检查超过 1 天时静默检查
  Future<UpdateInfo?> autoCheckOnStartup() async {
    if (!autoCheck) return null;
    final last = _storage.lastCheck;
    if (last != null && DateTime.now().difference(last).inHours < 24) {
      return null;
    }
    await _storage.setLastCheck(DateTime.now());
    final (result, info) = await _buildUpdateService().check();
    return result == UpdateCheckResult.available ? info : null;
  }

  /// 手动检查（设置页调用）
  Future<(UpdateCheckResult, UpdateInfo?)> checkForUpdate() async {
    final result = await _buildUpdateService().check();
    await _storage.setLastCheck(DateTime.now());
    notifyListeners();
    return result;
  }

  Future<void> setRepoOwner(String value) async {
    await _storage.setRepoOwner(value);
    notifyListeners();
  }

  Future<void> setRepoName(String value) async {
    await _storage.setRepoName(value);
    notifyListeners();
  }

  Future<void> setAutoCheck(bool value) async {
    await _storage.setAutoCheck(value);
    notifyListeners();
  }

  Future<void> initPrefs() async {
    isDark = _profile.darkMode;
    soundOn = _profile.soundOn;
    notifyListeners();
  }

  Future<void> setDarkMode(bool value) async {
    isDark = value;
    _profile = _profile.copyWith(darkMode: value);
    await _storage.writeProfile(_profile);
    notifyListeners();
  }

  Future<void> setSound(bool value) async {
    soundOn = value;
    _profile = _profile.copyWith(soundOn: value);
    await _storage.writeProfile(_profile);
    notifyListeners();
  }

  /// 记录一笔投资，返回结算结果用于庆祝动画
  Future<RecordResult> addRecord({
    required double assets,
    required double profit,
    required String note,
  }) async {
    final now = DateTime.now();
    final record = InvestmentRecord(
      date: now,
      assets: assets,
      profit: profit,
      note: note,
    );

    final oldLevel = _profile.level;
    final newProfile = applyRecord(_profile, record, now: now);
    final badges = applyDayCountBadges(newProfile.badges, uniqueDays + 1);
    final finalProfile = newProfile.copyWith(badges: badges);

    _records = [record, ..._records];
    _profile = finalProfile;

    await _storage.writeRecords(_records);
    await _storage.writeProfile(_profile);
    notifyListeners();

    final leveledUp = finalProfile.level > oldLevel;
    final count = recordsToday(_records).length;
    final message = _warmMessages[(record.day.day + count - 1) %
        _warmMessages.length];

    return RecordResult(
      expGained: kExpPerRecord,
      coinsGained: kCoinsPerRecord,
      streak: finalProfile.streak,
      leveledUp: leveledUp,
      newLevel: finalProfile.level,
      message: message,
      todayCount: count,
    );
  }
}
