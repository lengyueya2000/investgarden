import 'package:flutter/foundation.dart';
import 'package:uuid/uuid.dart';
import '../models/game_data.dart';
import '../models/investment_record.dart';
import '../models/campaign.dart';
import '../services/storage.dart';
import '../services/update_service.dart';
import 'gamification.dart';
class GameState extends ChangeNotifier {
  GameState(this._storage);
  final StorageService _storage;
  late GameData data;
  late Campaign campaign;
  bool dark=false, soundOn=false, checkingUpdate=false;

  // 更新检查器：生产用真实 UpdateService，测试可替换为确定性实现。
  Future<(UpdateCheckResult,UpdateInfo?)> Function()? updateChecker;

  String get repoOwner => _storage.repoOwner;
  String get repoName => _storage.repoName;
  bool get autoCheck => _storage.autoCheck;
  Future<void> setAutoCheck(bool v) async {
    await _storage.setAutoCheck(v);
    notifyListeners();
  }
  void setCheckingUpdate(bool v) {
    if (checkingUpdate == v) return;
    checkingUpdate = v;
    notifyListeners();
  }

  // 启动时自动检查：仅在开启且距上次成功检查超过 24 小时时执行。
  // 结果只用于刷新 lastCheck，不抛异常，避免影响应用启动。
  Future<void> autoCheckOnStartup() async {
    if (!autoCheck) {
      return;
    }
    final last = _storage.lastCheck;
    if (last != null &&
        DateTime.now().difference(last) < const Duration(hours: 24)) {
      return;
    }
    setCheckingUpdate(true);
    try {
      final checker = updateChecker ??
          () => UpdateService(owner: repoOwner, repo: repoName).check();
      final (result, _) = await checker();
      if (result != UpdateCheckResult.failed) {
        await _storage.setLastCheck(DateTime.now());
      }
    } catch (_) {
      // 自动检查为尽力而为：失败时静默跳过，不阻断启动。
    } finally {
      setCheckingUpdate(false);
    }
  }
  Future<void> load() async {
    data=_storage.readGameData();
    campaign=getOrCreateCampaign(DateTime.now(), data);
    notifyListeners();
  }
  double get weekProfit=>weekProfitTotal(data.records, campaign.weekKey);
  Set<String> get ownedCodes=>data.ownedCodes;
  Future<void> addRecord({required double assets, required double profit, required String note}) async {
    // 修复：GameData.initial().records 是 const []，直接 insert 会在全新安装时抛
    // Unsupported operation。改为构造可变列表的新 GameData（brief 原文为 insert）。
    final record = InvestmentRecord(id:const Uuid().v4(),
      date:DateTime.now(), assets:assets, profit:profit, note:note);
    data = GameData(records: [record, ...data.records],
      ownedCodes: data.ownedCodes, campaigns: data.campaigns,
      manualTargetOverride: data.manualTargetOverride);
    await _persist();
  }
  Future<void> setManualTarget(double v) async {
    data=GameData(records:data.records, ownedCodes:data.ownedCodes,
      campaigns:data.campaigns, manualTargetOverride:v);
    campaign=campaign.copyWith(targetAmount:v);
    await _persist();
  }
  Future<String> attack(String targetCityCode, String lostCityCode) async {
    if(!canAttack(campaign)) return '本周已进攻过';
    final outcome=resolveAttack(profitTotal:weekProfit,
      targetAmount:campaign.targetAmount, ownedCodes:data.ownedCodes,
      allCodes:_allCodes, targetCityCode:targetCityCode, lostCityCode:lostCityCode);
    final updated=campaign.copyWith(attacked:true, result:outcome.result,
      targetCityCode:outcome.win?targetCityCode:null,
      lostCityCode:outcome.win?null:lostCityCode);
    data=GameData(records:data.records, ownedCodes:outcome.newOwnedCodes,
      campaigns:data.campaigns.where((c)=>c.weekKey!=campaign.weekKey).toList()..add(updated),
      manualTargetOverride:data.manualTargetOverride);
    campaign=updated;
    await _persist();
    return outcome.result;
  }
  Future<void> _persist() async { await _storage.writeGameData(data); notifyListeners(); }
  // allCodes 在 Task 5 地图服务加载后注入；此处用占位全集，保证逻辑可测
  Set<String> _allCodes={'500000','510000','710000'};
  void setAllCodes(Set<String> codes)=>_allCodes=codes;
  void setDark(bool v){dark=v; notifyListeners();}
  void setSound(bool v){soundOn=v; notifyListeners();}
}
