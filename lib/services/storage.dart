import 'dart:convert';
import 'package:shared_preferences/shared_preferences.dart';
import '../models/game_data.dart';
class StorageService {
  static const _key='ig_game_data';
  static const _ownerKey='ig_repo_owner', _repoKey='ig_repo_name';
  static const _autoKey='ig_auto_check', _lastKey='ig_last_check';
  final SharedPreferences _p;
  StorageService(this._p);
  static Future<StorageService> create() async =>
      StorageService(await SharedPreferences.getInstance());
  GameData readGameData(){
    final raw=_p.getString(_key);
    if(raw==null) return GameData.initial();
    try { return GameData.fromJson(jsonDecode(raw) as Map<String,dynamic>); }
    catch(e){
      // 隔离损坏原文，避免每次启动重复报错/静默覆盖
      _p.setString('ig_game_data_corrupt_${DateTime.now().millisecondsSinceEpoch}',raw);
      _p.remove(_key);
      return GameData.initial();
    }
  }
  Future<void> writeGameData(GameData d) =>
      _p.setString(_key, jsonEncode(d.toJson()));
  String get repoOwner=>_p.getString(_ownerKey)??'lengyueya2000';
  String get repoName=>_p.getString(_repoKey)??'investgarden';
  bool get autoCheck=>_p.getBool(_autoKey)??false;
  Future<void> setAutoCheck(bool v)=>_p.setBool(_autoKey,v);
  DateTime? get lastCheck{
    final s=_p.getString(_lastKey);
    return s==null?null:DateTime.tryParse(s);
  }
  Future<void> setLastCheck(DateTime t)=>_p.setString(_lastKey,t.toIso8601String());
}
