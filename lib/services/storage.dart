import 'dart:convert';

import 'package:shared_preferences/shared_preferences.dart';

import '../models/profile.dart';
import '../models/record.dart';

/// 本地持久化：shared_preferences
class StorageService {
  static const String _recordsKey = 'investgarden_records';
  static const String _profileKey = 'investgarden_profile';
  static const String repoOwnerKey = 'investgarden_repo_owner';
  static const String repoNameKey = 'investgarden_repo_name';
  static const String autoCheckKey = 'investgarden_auto_check';
  static const String lastCheckKey = 'investgarden_last_check';

  final SharedPreferences _prefs;

  StorageService(this._prefs);

  static Future<StorageService> create() async {
    final prefs = await SharedPreferences.getInstance();
    return StorageService(prefs);
  }

  List<InvestmentRecord> readRecords() {
    final raw = _prefs.getStringList(_recordsKey) ?? <String>[];
    return raw
        .map((s) => InvestmentRecord.fromJson(
              jsonDecode(s) as Map<String, dynamic>,
            ))
        .toList()
      ..sort((a, b) => b.date.compareTo(a.date));
  }

  Future<void> writeRecords(List<InvestmentRecord> records) async {
    final raw = records
        .map((r) => jsonEncode(r.toJson()))
        .toList(growable: false);
    await _prefs.setStringList(_recordsKey, raw);
  }

  Profile readProfile() {
    final raw = _prefs.getString(_profileKey);
    if (raw == null) return Profile();
    return Profile.fromJson(jsonDecode(raw) as Map<String, dynamic>);
  }

  Future<void> writeProfile(Profile profile) async {
    await _prefs.setString(_profileKey, jsonEncode(profile.toJson()));
  }

  // ---- 更新检测设置（GitHub Releases）----
  String get repoOwner =>
      _prefs.getString(repoOwnerKey) ?? 'lengyueya2000';
  Future<void> setRepoOwner(String value) =>
      _prefs.setString(repoOwnerKey, value.trim());

  String get repoName =>
      _prefs.getString(repoNameKey) ?? 'investgarden';
  Future<void> setRepoName(String value) =>
      _prefs.setString(repoNameKey, value.trim());

  bool get autoCheck => _prefs.getBool(autoCheckKey) ?? false;
  Future<void> setAutoCheck(bool value) =>
      _prefs.setBool(autoCheckKey, value);

  DateTime? get lastCheck {
    final raw = _prefs.getString(lastCheckKey);
    if (raw == null) return null;
    return DateTime.tryParse(raw);
  }

  Future<void> setLastCheck(DateTime time) =>
      _prefs.setString(lastCheckKey, time.toIso8601String());
}
