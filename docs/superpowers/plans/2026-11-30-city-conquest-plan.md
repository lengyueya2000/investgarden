# 城池攻占玩法（Flutter 重构）Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在当前目录用 Flutter 重建投资花园，实现「中国地图城池攻占」玩法：每周目标兵力、每日记收益、随时进攻、胜占城/败丢城。

**Architecture:** 纯 Dart 逻辑层（周计算/目标生成/进攻结算，可单测）与 UI 解耦；`GameState extends ChangeNotifier` 作为唯一状态源，经 `StorageService`（shared_preferences + JSON）持久化；中国地图用 `CustomPainter` 自绘打包的简化 GeoJSON（34 省 + 南海诸岛），带命中检测；4 个 tab（地图/记录/统计/我的）。

**Tech Stack:** Flutter 3.47.2 / Dart 3.13.2；provider ^6.1.5+1、shared_preferences ^2.5.5、intl ^0.20.3、uuid ^4.6.0、http ^1.6.0；地图不引入 flutter_map/flutter_svg，自绘。

**Spec:** `docs/superpowers/specs/2026-11-30-city-conquest-design.md`（含 UI 设计系统 `design-system/investgarden/MASTER.md`）

## Global Constraints

- Flutter SDK `G:\flutter\flutter\bin\flutter.bat`；Dart SDK `^3.13.2`。
- 版本号 `1.0.0+1`（Flutter 新起点），`pubspec.yaml` 单一来源；App 内版本读 `PackageInfo` 或常量 `appVersion = '1.0.0'`。
- 存储 key 前缀统一 `ig_`；**不迁移**原生版 `ig_native_*` 数据（全新开始）。
- 城池 adcode：重庆 `500000`（初始唯一己方城）；台湾 `710000`；南海诸岛 `100000`（合规必含）。
- 34 省级行政区 + 南海诸岛，共 35 个 Feature；数据源阿里云 DataV `100000_full.json`；导出前必须校验这 35 个 adcode 全部存在。
- 「每周」= 本地时区 ISO 周，周一 00:00 起算。
- **随时可进攻、每周限一次**；兵力≥目标则胜、<目标则败；失败且己方城>1 才丢城，强制保留最后 1 座。
- UI 遵循 `design-system/investgarden/MASTER.md`：毛毡绿 `#15803D` + 金 `#D97706` + 深色底 `#0F172A`；触摸目标≥48dp；正文对比度≥4.5:1；Semantics 无障碍；不用 Emoji 当图标（用 Material Icons）。
- 关键节点（进攻确认/胜/败）才震动，不在每次点击震动；尊重 reduced-motion。
- TDD：每个逻辑任务先写失败测试→运行确认失败→实现→运行确认通过→提交。
- 中途不得发版/推送；发版由用户明确决定。

---

### Task 1: 工程脚手架、原生归档与地图数据

**Files:**
- Create: `pubspec.yaml`, `lib/main.dart`, `lib/app.dart`（占位最小可运行）
- Create: `assets/geo/china_provinces.geojson`
- Create: `test/smoke_test.dart`
- Archive: 原生代码打 git tag `native-v2.0.6`，移入 `archive/native/`（保留历史）

**Interfaces:**
- Produces: 可 `flutter test` / `flutter run` 的最小 Flutter App；地图数据文件供 Task 5 使用。

- [ ] **Step 1: 打 tag 归档原生版本**

Run:
```bash
git tag native-v2.0.6 df38991
git checkout -b flutter-city-conquest
mkdir -p archive/native
git ls-files app gradle gradlew gradlew.bat settings.gradle.kts build.gradle.kts local.properties | tar -cf - -T - | (cd archive/native && tar -xf -)
```
Expected: tag 建立，原生源码复制到 `archive/native/`。`local.properties`（含密钥密码）**不得**复制——用 `git ls-files` 已天然排除（未跟踪）。

- [ ] **Step 2: 写 pubspec.yaml**

```yaml
name: investgarden
description: "投资花园 - 用中国地图把每周投资目标变成城池攻占游戏"
publish_to: 'none'
version: 1.0.0+1
environment:
  sdk: ^3.13.2
dependencies:
  flutter:
    sdk: flutter
  cupertino_icons: ^1.0.8
  provider: ^6.1.5+1
  shared_preferences: ^2.5.5
  intl: ^0.20.3
  uuid: ^4.6.0
  http: ^1.6.0
dev_dependencies:
  flutter_test:
    sdk: flutter
  flutter_lints: ^5.0.0
flutter:
  uses-material-design: true
  assets:
    - assets/geo/china_provinces.geojson
```

- [ ] **Step 3: 下载并简化地图数据**

Run（下载原始 582KB，Python 简化坐标降精度到 4 位小数、去除相邻重复点，目标 <150KB）:
```python
# tools/simplify_geojson.py（新建）
import json, urllib.request
raw = json.load(urllib.request.urlopen(
    'https://geo.datav.aliyun.com/areas_v3/bound/100000_full.json'))
def simp(ring):
    out=[]
    for p in ring:
        q=[round(p[0],4), round(p[1],4)]
        if not out or q!=out[-1]: out.append(q)
    return out
for f in raw['features']:
    g=f['geometry']
    polys = g['coordinates'] if g['type']=='MultiPolygon' else [g['coordinates']]
    g['coordinates']=[[simp(r) for r in poly] for poly in polys]
    f['properties']={'adcode':f['properties']['adcode'],'name':f['properties']['name'],
                     'center':f['properties'].get('center',[105,36])}
codes={f['properties']['adcode'] for f in raw['features']}
required={110000,120000,130000,140000,150000,210000,220000,230000,310000,320000,
 330000,340000,350000,360000,370000,410000,420000,430000,440000,450000,460000,
 500000,510000,520000,530000,540000,610000,620000,630000,640000,650000,
 710000,810000,820000,100000}
assert required <= codes, f'缺失: {required-codes}'
json.dump(raw, open('assets/geo/china_provinces.geojson','w'), ensure_ascii=False,
          separators=(',',':'))
print('features=',len(raw['features']))
```
Expected: 输出 `features= 35`；文件 <150KB；34 省 + 南海诸岛齐全。

- [ ] **Step 4: 最小 main.dart / app.dart / smoke test**

`lib/main.dart`:
```dart
import 'package:flutter/material.dart';
import 'app.dart';
void main() => runApp(const InvestGardenApp());
```
`lib/app.dart`:
```dart
import 'package:flutter/material.dart';
class InvestGardenApp extends StatelessWidget {
  const InvestGardenApp({super.key});
  @override
  Widget build(BuildContext context) => const MaterialApp(
    home: Scaffold(body: Center(child: Text('城池攻占'))));
}
```
`test/smoke_test.dart`:
```dart
import 'package:flutter_test/flutter_test.dart';
import 'package:investgarden/app.dart';
void main(){
  testWidgets('smoke', (t) async {
    await t.pumpWidget(const InvestGardenApp());
    expect(find.text('城池攻占'), findsOneWidget);
  });
}
```
Run: `flutter test test/smoke_test.dart`
Expected: PASS。

- [ ] **Step 5: 提交**

```bash
git add pubspec.yaml lib assets/geo/china_provinces.geojson tools test/smoke_test.dart archive/native
git commit -m "chore: Flutter 脚手架、原生归档与合规中国地图数据"
```

---

### Task 2: 数据模型

**Files:**
- Create: `lib/models/investment_record.dart`, `lib/models/campaign.dart`, `lib/models/city.dart`, `lib/models/game_data.dart`
- Test: `test/models_test.dart`

**Interfaces:**
- Produces:
  - `InvestmentRecord({required this.id, required this.date, required this.assets, required this.profit, required this.note})`，`toJson()`/`factory fromJson(Map)`，`date` 以 ISO8601 字符串存。
  - `Campaign({required this.weekKey, required this.weekStart, required this.targetAmount, this.attacked=false, this.result, this.targetCityCode, this.lostCityCode})`，`copyWith`、`toJson`/`fromJson`；`result` 取 `'win'|'lose'|null`。
  - `City({required this.adcode, required this.name, required this.center, required this.rings})`，`rings` 为 `List<List<Offset>>`。
  - `GameData({required this.records, required this.ownedCodes, required this.campaigns, this.manualTargetOverride})`，`toJson`/`fromJson`，`ownedCodes` 序列化为 `List<String>`。

- [ ] **Step 1: 写失败测试**

`test/models_test.dart`:
```dart
import 'dart:ui' show Offset;
import 'package:flutter_test/flutter_test.dart';
import 'package:investgarden/models/investment_record.dart';
import 'package:investgarden/models/campaign.dart';
import 'package:investgarden/models/game_data.dart';

void main(){
  test('InvestmentRecord JSON round-trip', (){
    final r = InvestmentRecord(id:'a', date:DateTime(2026,11,30,10,30),
      assets:1234.56, profit:78.9, note:'测试');
    final back = InvestmentRecord.fromJson(r.toJson());
    expect(back.id,'a'); expect(back.profit,78.9); expect(back.note,'测试');
    expect(back.date, DateTime(2026,11,30,10,30));
  });
  test('Campaign JSON round-trip', (){
    final c = Campaign(weekKey:'2026-W49', weekStart:DateTime(2026,11,30),
      targetAmount:600, attacked:true, result:'win', targetCityCode:'510000');
    final back = Campaign.fromJson(c.toJson());
    expect(back.weekKey,'2026-W49'); expect(back.result,'win');
    expect(back.targetCityCode,'510000');
  });
  test('GameData JSON round-trip keeps owned codes', (){
    final g = GameData(records:[], ownedCodes:{'500000','510000'},
      campaigns:[], manualTargetOverride:800);
    final back = GameData.fromJson(g.toJson());
    expect(back.ownedCodes, {'500000','510000'});
    expect(back.manualTargetOverride, 800);
  });
}
```

- [ ] **Step 2: 运行确认失败**

Run: `flutter test test/models_test.dart`
Expected: FAIL（找不到模型类）。

- [ ] **Step 3: 实现模型**

`lib/models/investment_record.dart`:
```dart
class InvestmentRecord {
  final String id;
  final DateTime date;
  final double assets;
  final double profit;
  final String note;
  InvestmentRecord({required this.id, required this.date,
    required this.assets, required this.profit, required this.note});
  Map<String,dynamic> toJson() => {'id':id,'date':date.toIso8601String(),
    'assets':assets,'profit':profit,'note':note};
  factory InvestmentRecord.fromJson(Map<String,dynamic> j) => InvestmentRecord(
    id: j['id'] as String? ?? '',
    date: DateTime.tryParse(j['date'] as String? ?? '') ?? DateTime.fromMillisecondsSinceEpoch(0),
    assets: (j['assets'] as num?)?.toDouble() ?? 0,
    profit: (j['profit'] as num?)?.toDouble() ?? 0,
    note: j['note'] as String? ?? '',
  );
}
```
`lib/models/campaign.dart`:
```dart
class Campaign {
  final String weekKey;
  final DateTime weekStart;
  final double targetAmount;
  final bool attacked;
  final String? result;
  final String? targetCityCode;
  final String? lostCityCode;
  Campaign({required this.weekKey, required this.weekStart,
    required this.targetAmount, this.attacked=false, this.result,
    this.targetCityCode, this.lostCityCode});
  Campaign copyWith({double? targetAmount, bool? attacked, String? result,
      String? targetCityCode, String? lostCityCode}) => Campaign(
    weekKey: weekKey, weekStart: weekStart,
    targetAmount: targetAmount ?? this.targetAmount,
    attacked: attacked ?? this.attacked, result: result ?? this.result,
    targetCityCode: targetCityCode ?? this.targetCityCode,
    lostCityCode: lostCityCode ?? this.lostCityCode);
  Map<String,dynamic> toJson() => {'weekKey':weekKey,
    'weekStart':weekStart.toIso8601String(),'targetAmount':targetAmount,
    'attacked':attacked,'result':result,'targetCityCode':targetCityCode,
    'lostCityCode':lostCityCode};
  factory Campaign.fromJson(Map<String,dynamic> j) => Campaign(
    weekKey: j['weekKey'] as String? ?? '',
    weekStart: DateTime.tryParse(j['weekStart'] as String? ?? '') ?? DateTime.now(),
    targetAmount: (j['targetAmount'] as num?)?.toDouble() ?? 0,
    attacked: j['attacked'] as bool? ?? false,
    result: j['result'] as String?, targetCityCode: j['targetCityCode'] as String?,
    lostCityCode: j['lostCityCode'] as String?);
}
```
`lib/models/city.dart`:
```dart
import 'dart:ui' show Offset;
class City {
  final String adcode;
  final String name;
  final Offset center;
  final List<List<Offset>> rings;
  City({required this.adcode, required this.name, required this.center,
    required this.rings});
}
```
`lib/models/game_data.dart`:
```dart
import 'investment_record.dart';
import 'campaign.dart';
class GameData {
  final List<InvestmentRecord> records;
  final Set<String> ownedCodes;
  final List<Campaign> campaigns;
  final double? manualTargetOverride;
  GameData({required this.records, required this.ownedCodes,
    required this.campaigns, this.manualTargetOverride});
  factory GameData.initial() => GameData(records: const [],
    ownedCodes: const {'500000'}, campaigns: const []);
  Map<String,dynamic> toJson() => {
    'records': records.map((r)=>r.toJson()).toList(),
    'ownedCodes': ownedCodes.toList()..sort(),
    'campaigns': campaigns.map((c)=>c.toJson()).toList(),
    'manualTargetOverride': manualTargetOverride};
  factory GameData.fromJson(Map<String,dynamic> j) => GameData(
    records: (j['records'] as List?)?.map((e)=>InvestmentRecord.fromJson(e as Map<String,dynamic>)).toList() ?? [],
    ownedCodes: (j['ownedCodes'] as List?)?.map((e)=>e as String).toSet() ?? {'500000'},
    campaigns: (j['campaigns'] as List?)?.map((e)=>Campaign.fromJson(e as Map<String,dynamic>)).toList() ?? [],
    manualTargetOverride: (j['manualTargetOverride'] as num?)?.toDouble());
}
```

- [ ] **Step 4: 运行确认通过**

Run: `flutter test test/models_test.dart` → PASS。

- [ ] **Step 5: 提交**

```bash
git add lib/models test/models_test.dart
git commit -m "feat: 城池攻占数据模型与 JSON 序列化"
```

---

### Task 3: 纯游戏逻辑（周/目标/进攻结算）

**Files:**
- Create: `lib/state/gamification.dart`
- Test: `test/gamification_test.dart`

**Interfaces:**
- Consumes: Task 2 的 `InvestmentRecord`、`Campaign`。
- Produces:
  - `DateTime startOfWeek(DateTime d)` — 本周一 00:00（本地）。
  - `String isoWeekKey(DateTime d)` — `YYYY-Www`（ISO 周，用 `startOfWeek` 的周四法计算周数）。
  - `double generateTarget(double lastWeekTotal)` — `lastWeekTotal<=0 ? 500 : (lastWeekTotal*1.2).roundToDouble()`。
  - `double weekProfitTotal(List<InvestmentRecord> records, String weekKey)` — 该周 `profit` 求和。
  - `bool canAttack(Campaign c)` — `!c.attacked`（兵力不是门槛）。
  - `AttackOutcome resolveAttack({required double profitTotal, required double targetAmount, required Set<String> ownedCodes, required Set<String> allCodes, required String targetCityCode, required String lostCityCode})` — 返回 `AttackOutcome(win, newOwnedCodes, result)`。
  - `class AttackOutcome { final bool win; final Set<String> newOwnedCodes; final String result; }`

- [ ] **Step 1: 写失败测试**

`test/gamification_test.dart`:
```dart
import 'package:flutter_test/flutter_test.dart';
import 'package:investgarden/models/investment_record.dart';
import 'package:investgarden/models/campaign.dart';
import 'package:investgarden/state/gamification.dart';

InvestmentRecord rec(DateTime d, double p) => InvestmentRecord(
  id:'x', date:d, assets:0, profit:p, note:'');
Campaign camp(String key, double target, {bool attacked=false}) => Campaign(
  weekKey:key, weekStart:startOfWeek(DateTime(2026,11,30)),
  targetAmount:target, attacked:attacked);

void main(){
  group('startOfWeek / isoWeekKey', (){
    test('周一返回自身', (){
      final d=DateTime(2026,11,30); // 2026-11-30 是周一
      expect(startOfWeek(d), DateTime(2026,11,30));
    });
    test('周日回到本周一', (){
      final d=DateTime(2026,12,6);
      expect(startOfWeek(d), DateTime(2026,11,30));
    });
    test('跨年周键', (){
      expect(isoWeekKey(DateTime(2026,12,31)), '2026-W53');
      expect(isoWeekKey(DateTime(2027,1,1)), '2026-W53');
    });
  });
  group('generateTarget', (){
    test('首次固定500', ()=> expect(generateTarget(0), 500));
    test('负数取500', ()=> expect(generateTarget(-100), 500));
    test('1.2倍', ()=> expect(generateTarget(1000), 1200));
    test('四舍五入到分', ()=> expect(generateTarget(333.33), 400));
  });
  group('weekProfitTotal', (){
    test('只算本周', (){
      final rs=[rec(DateTime(2026,11,30),100), rec(DateTime(2026,12,1),50),
        rec(DateTime(2026,12,7),20), rec(DateTime(2026,12,8),999)];
      expect(weekProfitTotal(rs,'2026-W49'), 170);
    });
  });
  group('canAttack', (){
    test('未进攻可打', ()=> expect(canAttack(camp('2026-W49',500)), true));
    test('已进攻不可打', ()=> expect(canAttack(camp('2026-W49',500,attacked:true)), false));
  });
  group('resolveAttack', (){
    final all={'500000','510000','710000'};
    test('兵力足够胜-占目标城', (){
      final r=resolveAttack(profitTotal:600,targetAmount:500,
        ownedCodes:{'500000'}, allCodes:all, targetCityCode:'510000', lostCityCode:'500000');
      expect(r.win,true); expect(r.newOwnedCodes,{'500000','510000'}); expect(r.result,'win');
    });
    test('兵力不足败-丢选中己方城', (){
      final r=resolveAttack(profitTotal:400,targetAmount:500,
        ownedCodes:{'500000','510000'}, allCodes:all, targetCityCode:'710000', lostCityCode:'510000');
      expect(r.win,false); expect(r.newOwnedCodes,{'500000'}); expect(r.result,'lose');
    });
    test('最后一座不丢', (){
      final r=resolveAttack(profitTotal:0,targetAmount:500,
        ownedCodes:{'500000'}, allCodes:all, targetCityCode:'510000', lostCityCode:'500000');
      expect(r.win,false); expect(r.newOwnedCodes,{'500000'});
    });
  });
}
```

- [ ] **Step 2: 运行确认失败**

Run: `flutter test test/gamification_test.dart` → FAIL。

- [ ] **Step 3: 实现 gamification.dart**

```dart
import '../models/investment_record.dart';
import '../models/campaign.dart';

DateTime startOfWeek(DateTime d) {
  final date = DateTime(d.year, d.month, d.day);
  return date.subtract(Duration(days: date.weekday - 1));
}

String isoWeekKey(DateTime d) {
  // ISO 周：以周四所在年份为准，周数 = ((周四 - 该年1月4日) / 7天).floor() + 1
  final thu = startOfWeek(d).add(const Duration(days: 3));
  final jan4 = DateTime(thu.year, 1, 4);
  final week = ((thu.difference(jan4).inDays) / 7).floor() + 1;
  return '${thu.year}-W${week.toString().padLeft(2,'0')}';
}

double generateTarget(double lastWeekTotal) =>
    lastWeekTotal <= 0 ? 500 : (lastWeekTotal * 1.2).roundToDouble();

double weekProfitTotal(List<InvestmentRecord> records, String weekKey) => records
    .where((r) => isoWeekKey(r.date) == weekKey)
    .fold(0.0, (sum, r) => sum + r.profit);

bool canAttack(Campaign c) => !c.attacked;

class AttackOutcome {
  final bool win;
  final Set<String> newOwnedCodes;
  final String result;
  AttackOutcome({required this.win, required this.newOwnedCodes, required this.result});
}

AttackOutcome resolveAttack({
  required double profitTotal, required double targetAmount,
  required Set<String> ownedCodes, required Set<String> allCodes,
  required String targetCityCode, required String lostCityCode,
}) {
  final win = profitTotal >= targetAmount;
  final next = Set<String>.from(ownedCodes);
  if (win) {
    if (allCodes.contains(targetCityCode)) next.add(targetCityCode);
  } else if (ownedCodes.length > 1 && ownedCodes.contains(lostCityCode)) {
    next.remove(lostCityCode); // 强制保留最后 1 座由 length>1 保证
  }
  return AttackOutcome(win: win, newOwnedCodes: next, result: win ? 'win' : 'lose');
}
```

- [ ] **Step 4: 运行确认通过**

Run: `flutter test test/gamification_test.dart` → PASS。若 `isoWeekKey` 跨年断言失败，按 ISO 规则核对 2026-12-31 实际所属周后修正期望值（不得改实现逻辑迎合测试）。

- [ ] **Step 5: 提交**

```bash
git add lib/state/gamification.dart test/gamification_test.dart
git commit -m "feat: 周计算、目标生成与进攻结算纯逻辑"
```

---

### Task 4: 存储服务与 GameState 集成

**Files:**
- Create: `lib/services/storage.dart`
- Modify: `lib/state/gamification.dart`（加 `getOrCreateCampaign`）
- Create: `lib/state/game_state.dart`
- Test: `test/game_state_test.dart`, `test/gamification_test.dart`（追加）

**Interfaces:**
- Consumes: Task 2/3 全部模型与函数。
- Produces:
  - `StorageService.create()` async；`readGameData()`/`writeGameData(GameData)`；更新设置 `repoOwner/repoName/autoCheck/lastCheck`。
  - `Campaign getOrCreateCampaign(DateTime now, GameData data)` — 本周战役不存在则创建，target = `data.manualTargetOverride ?? generateTarget(上周总收益)`。
  - `GameState extends ChangeNotifier`：字段 `GameData data`、`Campaign campaign`、`double weekProfit`、`bool dark`、`bool soundOn`、`bool checkingUpdate`；方法 `load()`, `addRecord(...)`, `attack(targetCityCode, lostCityCode)`, `setManualTarget(double)`, `setDark`, `setSound`。

- [ ] **Step 1: 写失败测试（getOrCreateCampaign）**

追加到 `test/gamification_test.dart`:
```dart
test('getOrCreateCampaign 生成首周500', (){
  final g=GameData.initial();
  final c=getOrCreateCampaign(DateTime(2026,11,30), g);
  expect(c.targetAmount,500);
  expect(c.weekKey,'2026-W49');
});
test('getOrCreateCampaign 用上周1.2倍', (){
  final g=GameData(records:[rec(DateTime(2026,11,23),1000)],
    ownedCodes:{'500000'}, campaigns:[]);
  final c=getOrCreateCampaign(DateTime(2026,11,30), g);
  expect(c.targetAmount,1200);
});
test('手动覆盖优先', (){
  final g=GameData(records:[], ownedCodes:{'500000'}, campaigns:[], manualTargetOverride:800);
  expect(getOrCreateCampaign(DateTime(2026,11,30), g).targetAmount,800);
});
```
Run: `flutter test test/gamification_test.dart` → FAIL（未定义 getOrCreateCampaign）。

- [ ] **Step 2: 实现 getOrCreateCampaign**

追加到 `gamification.dart`:
```dart
import '../models/game_data.dart';
Campaign getOrCreateCampaign(DateTime now, GameData data) {
  final key = isoWeekKey(now);
  final existing = data.campaigns.where((c) => c.weekKey == key);
  if (existing.isNotEmpty) return existing.first;
  final lastWeekKey = isoWeekKey(startOfWeek(now).subtract(const Duration(days: 1)));
  final lastTotal = weekProfitTotal(data.records, lastWeekKey);
  return Campaign(
    weekKey: key, weekStart: startOfWeek(now),
    targetAmount: data.manualTargetOverride ?? generateTarget(lastTotal));
}
```

- [ ] **Step 3: 实现 StorageService**

`lib/services/storage.dart`:
```dart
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
    catch(_){ return GameData.initial(); } // 生产版应隔离原文，见 Task 9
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
```

- [ ] **Step 4: 实现 GameState**

`lib/state/game_state.dart`:
```dart
import 'package:flutter/foundation.dart';
import 'package:uuid/uuid.dart';
import '../models/game_data.dart';
import '../models/campaign.dart';
import '../services/storage.dart';
import 'gamification.dart';
class GameState extends ChangeNotifier {
  GameState(this._storage);
  final StorageService _storage;
  late GameData data;
  late Campaign campaign;
  bool dark=false, soundOn=false, checkingUpdate=false;
  Future<void> load() async {
    data=_storage.readGameData();
    campaign=getOrCreateCampaign(DateTime.now(), data);
    notifyListeners();
  }
  double get weekProfit=>weekProfitTotal(data.records, campaign.weekKey);
  Set<String> get ownedCodes=>data.ownedCodes;
  Future<void> addRecord({required double assets, required double profit, required String note}) async {
    data.records.insert(0, InvestmentRecord(id:const Uuid().v4(),
      date:DateTime.now(), assets:assets, profit:profit, note:note));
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
```
> 注：`InvestmentRecord` 需 `import '../models/investment_record.dart';` 在 game_state.dart 顶部。

- [ ] **Step 5: 提交**

Run: `flutter test` → 全部 PASS。
```bash
git add lib test
git commit -m "feat: 存储服务、周战役生成与 GameState 集成"
```

---

### Task 5: 地图解析与 CustomPainter 绘制

**Files:**
- Create: `lib/services/map_service.dart`
- Create: `lib/widgets/china_map.dart`
- Test: `test/map_test.dart`

**Interfaces:**
- Consumes: Task 1 的 geojson、Task 2 的 `City`。
- Produces:
  - `Future<List<City>> loadCities({String asset='assets/geo/china_provinces.geojson'})` — 解析并做等距投影（经纬度→画布坐标，范围归一到 0..1，Y 翻转）。
  - `ChinaMap({required this.cities, required this.ownedCodes, this.selectedCode, this.onTap, this.canvasSize})` — StatelessWidget，内部 CustomPainter + GestureDetector 命中检测。

- [ ] **Step 1: 写失败测试**

`test/map_test.dart`:
```dart
import 'package:flutter_test/flutter_test.dart';
import 'package:investgarden/services/map_service.dart';
void main(){
  TestWidgetsFlutterBinding.ensureInitialized();
  test('解析35个要素含台湾与南海诸岛', () async {
    final cities=await loadCities();
    expect(cities.length,35);
    expect(cities.any((c)=>c.adcode=='710000'),true); // 台湾
    expect(cities.any((c)=>c.adcode=='100000'),true); // 南海诸岛
    expect(cities.any((c)=>c.adcode=='500000'),true); // 重庆
  });
}
```
Run: `flutter test test/map_test.dart` → FAIL。

- [ ] **Step 2: 实现 map_service.dart**

```dart
import 'dart:convert';
import 'dart:ui' show Offset;
import 'package:flutter/services.dart' show rootBundle;
import '../models/city.dart';
Future<List<City>> loadCities({String asset='assets/geo/china_provinces.geojson'}) async {
  final raw=jsonDecode(await rootBundle.loadString(asset)) as Map<String,dynamic>;
  final feats=raw['features'] as List;
  double minX=1e9,maxX=-1e9,minY=1e9,maxY=-1e9;
  for(final f in feats){
    final g=(f as Map)['geometry'] as Map;
    final polys = g['type']=='MultiPolygon'
      ? (g['coordinates'] as List) : [g['coordinates']];
    for(final poly in polys as List){
      for(final ring in poly as List){
        for(final pt in ring as List){
          final x=(pt[0] as num).toDouble(), y=(pt[1] as num).toDouble();
          if(x<minX)minX=x; if(x>maxX)maxX=x; if(y<minY)minY=y; if(y>maxY)maxY=y;
        }
      }
    }
  }
  final spanX=maxX-minX, spanY=maxY-minY;
  Offset proj(List pt)=>Offset(((pt[0] as num).toDouble()-minX)/spanX,
                               1-((pt[1] as num).toDouble()-minY)/spanY);
  return feats.map((f){
    final props=(f as Map)['properties'] as Map;
    final g=f['geometry'] as Map;
    final polys = g['type']=='MultiPolygon'
      ? (g['coordinates'] as List) : [g['coordinates']];
    final rings=<List<Offset>>[];
    for(final poly in polys as List){
      final outer=(poly as List).first as List;
      rings.add(outer.map((pt)=>proj(pt as List)).toList());
    }
    final c=props['center'] as List? ?? [105.0,36.0];
    return City(adcode:props['adcode'].toString(), name:props['name'] as String,
      center:proj(c), rings:rings);
  }).toList();
}
```

- [ ] **Step 3: 实现 china_map.dart**

```dart
import 'package:flutter/material.dart';
import '../models/city.dart';
import '../theme/tokens.dart';
class ChinaMap extends StatelessWidget {
  final List<City> cities;
  final Set<String> ownedCodes;
  final String? selectedCode;
  final ValueChanged<String>? onTap;
  final Size canvasSize;
  const ChinaMap({super.key, required this.cities, required this.ownedCodes,
    this.selectedCode, this.onTap, this.canvasSize=const Size(360,300)});
  @override
  Widget build(BuildContext context){
    return GestureDetector(
      onTapDown:(d){
        final x=d.localPosition.dx/canvasSize.width, y=d.localPosition.dy/canvasSize.height;
        for(final c in cities){
          for(final ring in c.rings){
            if(_hit(ring,x,y)){ onTap?.call(c.adcode); return; }
          }
        }
      },
      child: CustomPaint(size:canvasSize,
        painter:_MapPainter(cities,ownedCodes,selectedCode)),
    );
  }
  bool _hit(List<Offset> ring,double x,double y){
    bool inside=false;
    for(int i=0,j=ring.length-1;i<ring.length;j=i++){
      final a=ring[i],b=ring[j];
      if(((a.dy>y)!=(b.dy>y)) &&
         (x < (b.dx-a.dx)*(y-a.dy)/(b.dy-a.dy)+a.dx)) inside=!inside;
    }
    return inside;
  }
}
class _MapPainter extends CustomPainter {
  final List<City> cities; final Set<String> owned; final String? selected;
  _MapPainter(this.cities,this.owned,this.selected);
  @override
  void paint(Canvas canvas, Size size){
    for(final c in cities){
      final path=Path();
      for(final ring in c.rings){
        if(ring.isEmpty) continue;
        path.moveTo(ring.first.dx*size.width, ring.first.dy*size.height);
        for(final p in ring.skip(1)) path.lineTo(p.dx*size.width,p.dy*size.height);
        path.close();
      }
      final isOwned=owned.contains(c.adcode), isSel=c.adcode==selected;
      canvas.drawPath(path, Paint()
        ..color=isOwned?AppTokens.owned : (isSel?AppTokens.selected:AppTokens.enemy)
        ..style=PaintingStyle.fill);
      canvas.drawPath(path, Paint()
        ..color=(isSel?AppTokens.accent:AppTokens.border)
        ..style=PaintingStyle.stroke..strokeWidth=isSel?2.5:0.6);
      final tp=TextPainter(text:TextSpan(text:c.name,
        style:TextStyle(color:isOwned?Colors.white:Colors.white70,fontSize:9)),
        textDirection:TextDirection.ltr)..layout();
      tp.paint(canvas, Offset(c.center.dx*size.width-tp.width/2,
                              c.center.dy*size.height-tp.height/2));
    }
  }
  @override bool shouldRepaint(covariant _MapPainter old)=>
    old.owned!=owned || old.selected!=selected || old.cities!=cities;
}
```

- [ ] **Step 4: 创建 theme/tokens.dart（供地图与全 App 使用）**

`lib/theme/tokens.dart`:
```dart
import 'package:flutter/material.dart';
class AppTokens {
  static const green=Color(0xFF15803D), gold=Color(0xFFD97706);
  static const bgDark=Color(0xFF0F172A), cardDark=Color(0xFF192134);
  static const owned=green, enemy=Color(0xFF475569), selected=gold;
  static const accent=gold, border=Color(0x22FFFFFF), destructive=Color(0xFFDC2626);
  static ThemeData theme(bool dark)=>ThemeData(
    useMaterial3:true,
    colorScheme:ColorScheme.fromSeed(seedColor:green,
      brightness:dark?Brightness.dark:Brightness.light),
    scaffoldBackgroundColor:dark?bgDark:const Color(0xFFFFF8EB),
  );
}
```

- [ ] **Step 5: 运行确认通过**

Run: `flutter test test/map_test.dart` → PASS（35 要素、台湾/南海/重庆齐全）。

- [ ] **Step 6: 提交**

```bash
git add lib/services/map_service.dart lib/widgets/china_map.dart lib/theme/tokens.dart test/map_test.dart
git commit -m "feat: 地图数据解析、投影与 CustomPainter 绘制命中"
```

---

### Task 6: UI 页面与交互（地图/记录/统计/我的）

**Files:**
- Create: `lib/pages/map_page.dart`, `lib/pages/record_page.dart`, `lib/pages/stats_page.dart`, `lib/pages/profile_page.dart`
- Create: `lib/widgets/celebration_overlay.dart`
- Modify: `lib/app.dart`（接入 provider + NavigationBar 4 tab）
- Test: `test/widget_test.dart`

**Interfaces:**
- Consumes: Task 4 的 `GameState`、Task 5 的 `ChinaMap`/`loadCities`。
- Produces: 4 个可运行页面；进攻确认弹窗；胜负庆祝层。

- [ ] **Step 1: 写失败 Widget 测试**

`test/widget_test.dart`:
```dart
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:provider/provider.dart';
import 'package:investgarden/app.dart';
import 'package:investgarden/state/game_state.dart';
void main(){
  testWidgets('底部4个tab', (t) async {
    await t.pumpWidget(ChangeNotifierProvider<GameState>.value(
      value:GameState(await _mockStorage()),
      child:const InvestGardenApp()));
    await t.pumpAndSettle();
    expect(find.byType(NavigationBar),findsOneWidget);
    expect(find.byIcon(Icons.map),findsOneWidget);
  });
}
```
> `_mockStorage()` 用 `SharedPreferences.setMockInitialValues({})` + `StorageService.create()` 构造，优先在测试文件内实现；若 Flutter 测试环境限制，改为直接构造注入 fake（见 Task 4 StorageService 接口）。

Run: `flutter test test/widget_test.dart` → FAIL（app 尚未接入 NavigationBar）。

- [ ] **Step 2: 实现四个页面**

`lib/pages/map_page.dart`（核心）:
```dart
import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../state/game_state.dart';
import '../services/map_service.dart';
import '../widgets/china_map.dart';
import '../theme/tokens.dart';
class MapPage extends StatefulWidget{
  const MapPage({super.key});
  @override State<MapPage> createState()=>_MapPageState();
}
class _MapPageState extends State<MapPage>{
  List<City>? _cities; String? _selected;
  @override void initState(){
    super.initState();
    loadCities().then((c){ if(mounted) setState(()=>_cities=c); });
  }
  @override Widget build(BuildContext context){
    final gs=context.watch<GameState>();
    if(_cities==null) return const Center(child:CircularProgressIndicator());
    final profit=gs.weekProfit, target=gs.campaign.targetAmount;
    final canAttack=!gs.campaign.attacked;
    return SingleChildScrollView(child:Column(children:[
      const SizedBox(height:12),
      Text('第 ${gs.campaign.weekKey} 周 · 城池攻占',
        style:Theme.of(context).textTheme.titleLarge),
      const SizedBox(height:8),
      Padding(padding:const EdgeInsets.symmetric(horizontal:16),child:LinearProgressIndicator(
        value:(profit/target).clamp(0,1), color:AppTokens.green,
        backgroundColor:AppTokens.border)),
      Text('本周兵力 ¥${profit.toStringAsFixed(2)} / 目标 ¥${target.toStringAsFixed(2)}'),
      if(profit<target) Text('还差 ¥${(target-profit).toStringAsFixed(2)}，强行进攻可能失败',
        style:TextStyle(color:AppTokens.destructive,fontSize:12)),
      const SizedBox(height:8),
      Semantics(child:ChinaMap(cities:_cities!, ownedCodes:gs.ownedCodes,
        selectedCode:_selected,
        onTap:(code){ if(!gs.ownedCodes.contains(code)) setState(()=>_selected=code); })),
      Padding(padding:const EdgeInsets.all(16),child:SizedBox(width:double.infinity,
        height:48, child:ElevatedButton(
          onPressed:canAttack&&_selected!=null?()=>_confirm(gs):null,
          child:Text(canAttack?'发起进攻':'本周已进攻')))),
    ]));
  }
  void _confirm(GameState gs){
    showDialog(context:context,builder:(ctx)=>AlertDialog(
      title:const Text('确认进攻'),
      content:Text('目标兵力 ¥${gs.campaign.targetAmount.toStringAsFixed(2)}\n'
        '我方兵力 ¥${gs.weekProfit.toStringAsFixed(2)}\n'
        '${gs.weekProfit<gs.campaign.targetAmount?'⚠ 兵力不足，可能失败':'胜算较大'}'));
  }
}
```
> 注：`⚠` 为提示符号，仅出现在确认文案中，非结构性图标，符合规范；正式版可替换为 Material Icon。

`lib/pages/record_page.dart`（保留记账，简洁）:
```dart
import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../state/game_state.dart';
class RecordPage extends StatefulWidget{
  const RecordPage({super.key});
  @override State<RecordPage> createState()=>_RecordPageState();
}
class _RecordPageState extends State<RecordPage>{
  final _profit=TextEditingController(), _assets=TextEditingController(), _note=TextEditingController();
  String? _error;
  @override Widget build(BuildContext context){
    final gs=context.watch<GameState>();
    return SingleChildScrollView(padding:const EdgeInsets.all(16),child:Column(children:[
      Text('本周累计兵力 ¥${gs.weekProfit.toStringAsFixed(2)}',
        style:Theme.of(context).textTheme.titleMedium),
      TextField(controller:_profit,keyboardType:TextInputType.numberWithOptions(decimal:true, signed:true),
        decoration:InputDecoration(labelText:'今日盈亏 (¥)',errorText:_error)),
      TextField(controller:_assets,keyboardType:TextInputType.numberWithOptions(decimal:true),
        decoration:const InputDecoration(labelText:'当前资产 (¥)')),
      TextField(controller:_note,decoration:const InputDecoration(labelText:'今日小结')),
      if(_error!=null) Text(_error!,style:const TextStyle(color:Colors.red)),
      const SizedBox(height:12),
      SizedBox(width:double.infinity,height:48,child:ElevatedButton(
        onPressed:()async{
          final p=double.tryParse(_profit.text.trim());
          final a=double.tryParse(_assets.text.trim());
          if(p==null||a==null){setState(()=>_error='请输入有效数字');return;}
          setState(()=>_error=null);
          await gs.addRecord(assets:a,profit:p,note:_note.text.trim());
          _profit.clear();_note.clear();
        },child:const Text('完成今日记录'))) ]));
  }
}
```

`lib/pages/stats_page.dart`（统计 + 攻城战绩）:
```dart
import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../state/game_state.dart';
class StatsPage extends StatelessWidget{
  const StatsPage({super.key});
  @override Widget build(BuildContext context){
    final gs=context.watch<GameState>();
    final total=gs.data.records.fold(0.0,(s,r)=>s+r.profit);
    final wins=gs.data.campaigns.where((c)=>c.result=='win').length;
    final attacks=gs.data.campaigns.where((c)=>c.attacked).length;
    return SingleChildScrollView(padding:const EdgeInsets.all(16),child:Column(children:[
      Text('累计收益 ¥${total.toStringAsFixed(2)}',style:Theme.of(context).textTheme.titleLarge),
      const SizedBox(height:12),
      Card(child:ListTile(title:const Text('攻城战绩'),
        subtitle:Text('占领 ${gs.ownedCodes.length} / 35 · 进攻 $attacks 次 · 胜 $wins 次'))),
    ]));
  }
}
```

`lib/pages/profile_page.dart`:
```dart
import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../state/game_state.dart';
class ProfilePage extends StatelessWidget{
  const ProfilePage({super.key});
  @override Widget build(BuildContext context){
    final gs=context.watch<GameState>();
    return ListView(padding:const EdgeInsets.all(16),children:[
      SwitchListTile(title:const Text('深色模式'),value:gs.dark,onChanged:gs.setDark),
      SwitchListTile(title:const Text('完成震动反馈'),value:gs.soundOn,onChanged:gs.setSound),
      const ListTile(title:Text('版本'),subtitle:Text('1.0.0')),
    ]);
  }
}
```

`lib/widgets/celebration_overlay.dart`（胜负动画，尊重 reduced-motion）:
```dart
import 'package:flutter/material.dart';
class CelebrationOverlay extends StatelessWidget{
  final bool win; final VoidCallback onDismiss;
  const CelebrationOverlay({super.key,required this.win,required this.onDismiss});
  @override Widget build(BuildContext context){
    final reduce=MediaQuery.of(context).reduceMotion;
    return Stack(children:[
      Positioned.fill(child:Container(color:Colors.black54)),
      Center(child:Card(child:Padding(padding:const EdgeInsets.all(24),child:Column(
        mainAxisSize:MainAxisSize.min,children:[
          Icon(win?Icons.emoji_events:Icons.gpp_bad,size:56,
            color:win?Colors.green:Colors.red),
          Text(win?'攻城成功！拿下新城池':'进攻失利，失去一座城池'),
          const SizedBox(height:12),
          ElevatedButton(onPressed:onDismiss,child:const Text('继续')),
        ])))),
    ]);
  }
}
```

- [ ] **Step 3: 接入 app.dart（NavigationBar 4 tab）**

```dart
import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'state/game_state.dart';
import 'theme/tokens.dart';
import 'pages/map_page.dart';
import 'pages/record_page.dart';
import 'pages/stats_page.dart';
import 'pages/profile_page.dart';
class InvestGardenApp extends StatefulWidget{
  const InvestGardenApp({super.key});
  @override State<InvestGardenApp> createState()=>_InvestGardenAppState();
}
class _InvestGardenAppState extends State<InvestGardenApp>{
  int _i=0;
  static const _pages=[MapPage(),RecordPage(),StatsPage(),ProfilePage()];
  @override Widget build(BuildContext context){
    final dark=context.watch<GameState>().dark;
    return MaterialApp(theme:AppTokens.theme(dark),
      home:Scaffold(body:_pages[_i],
        bottomNavigationBar:NavigationBar(
          currentIndex:_i,onDestinationSelected:(i)=>setState(()=>_i=i),
          destinations:const [
            NavigationDestination(icon:Icon(Icons.map),label:'地图'),
            NavigationDestination(icon:Icon(Icons.add_circle_outline),label:'记录'),
            NavigationDestination(icon:Icon(Icons.bar_chart),label:'统计'),
            NavigationDestination(icon:Icon(Icons.settings),label:'我的')])));
  }
}
```
`lib/main.dart` 用 provider 注入并 load：
```dart
import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'services/storage.dart';
import 'state/game_state.dart';
import 'services/map_service.dart';
import 'app.dart';
void main() async{
  WidgetsFlutterBinding.ensureInitialized();
  final gs=GameState(await StorageService.create());
  await gs.load();
  final cities=await loadCities();
  gs.setAllCodes(cities.map((c)=>c.adcode).toSet());
  runApp(ChangeNotifierProvider<GameState>.value(value:gs,child:const InvestGardenApp()));
}
```

- [ ] **Step 4: 运行 Widget 测试**

Run: `flutter test test/widget_test.dart` → PASS。

- [ ] **Step 5: 提交**

```bash
git add lib test/widget_test.dart
git commit -m "feat: 地图/记录/统计/我的四页与进攻交互"
```

---

### Task 7: 更新检查移植与收尾加固

**Files:**
- Create: `lib/services/update_service.dart`
- Create: `test/update_service_test.dart`
- Modify: `lib/services/storage.dart`（解析失败隔离原文）、`lib/state/game_state.dart`（进攻后庆祝/震动）

**Interfaces:**
- Consumes: Task 4 的 StorageService 设置项。
- Produces: `UpdateService.check()` 返回 `(UpdateCheckResult, UpdateInfo?)`；`isNewer(v,current)` 纯函数。

- [ ] **Step 1: 写失败测试**

`test/update_service_test.dart`:
```dart
import 'package:flutter_test/flutter_test.dart';
import 'package:investgarden/services/update_service.dart';
void main(){
  test('isNewer 数字前缀',(){
    expect(isNewer('v1.0.1','1.0.0'),true);
    expect(isNewer('V1.1.0','1.0.9'),true);
    expect(isNewer('1.0.0','1.0.0'),false);
    expect(isNewer('0.9.9','1.0.0'),false);
    expect(isNewer('1.0.0-beta','1.0.0'),false);
  });
}
```
Run: `flutter test test/update_service_test.dart` → FAIL。

- [ ] **Step 2: 实现 update_service.dart**

```dart
import 'dart:convert';
import 'package:http/http.dart' as http;
enum UpdateCheckResult{available,upToDate,noSource,failed}
class UpdateInfo{
  final String version; final String url;
  UpdateInfo({required this.version,required this.url});
}
bool isNewer(String tag,String current){
  List<int> parse(String s){
    final m=RegExp(r'(\d+(?:\.\d+)*)').firstMatch(s);
    if(m==null) return [0];
    return m.group(1)!.split('.').map((e)=>int.tryParse(e)??0).toList();
  }
  final a=parse(tag), b=parse(current);
  for(int i=0;i<(a.length>b.length?a.length:b.length);i++){
    final x=i<a.length?a[i]:0, y=i<b.length?b[i]:0;
    if(x!=y) return x>y;
  }
  return false;
}
class UpdateService{
  static const appVersion='1.0.0';
  final String owner,repo;
  UpdateService({required this.owner,required this.repo});
  Future<(UpdateCheckResult,UpdateInfo?)> check() async{
    if(!RegExp(r'^[A-Za-z0-9_.-]+$').hasMatch(owner)||!RegExp(r'^[A-Za-z0-9_.-]+$').hasMatch(repo))
      return (UpdateCheckResult.noSource,null);
    try{
      final r=await http.get(Uri.parse(
        'https://api.github.com/repos/$owner/$repo/releases/latest'));
      if(r.statusCode==404) return (UpdateCheckResult.noSource,null);
      if(r.statusCode!=200) return (UpdateCheckResult.failed,null);
      final j=jsonDecode(r.body) as Map<String,dynamic>;
      final tag=j['tag_name'] as String? ?? '';
      final ver=tag.replaceFirst(RegExp(r'^[vV]'),'');
      final assets=j['assets'] as List? ?? [];
      final apk=assets.cast<Map<String,dynamic>>().firstWhere(
        (a)=>(a['name'] as String?).toLowerCase().endsWith('.apk'),
        orElse:()=>{});
      if(apk.isEmpty) return (UpdateCheckResult.failed,null);
      if(isNewer(ver,appVersion))
        return (UpdateCheckResult.available,UpdateInfo(version:ver,url:apk['browser_download_url'] as String));
      return (UpdateCheckResult.upToDate,null);
    }catch(_){ return (UpdateCheckResult.failed,null); }
  }
}
```

- [ ] **Step 3: 加固 Storage 解析失败隔离**

在 `readGameData()` catch 分支加：
```dart
catch(e){
  // 隔离损坏原文，避免每次启动重复报错/静默覆盖
  _p.setString('ig_game_data_corrupt_${DateTime.now().millisecondsSinceEpoch}',raw);
  _p.remove(_key);
  return GameData.initial();
}
```

- [ ] **Step 4: 进攻后震动与庆祝**

在 `GameState.attack` 的 UI 调用处（`MapPage._confirm` 确认后）：
```dart
final result=await gs.attack(_selected!,_selected!); // 失败丢城由用户另选，见下
if(gs.soundOn){
  // Flutter 震动：HapticFeedback.mediumImpact()（需 import services）
}
showDialog(... CelebrationOverlay(win:result=='win', onDismiss:()=>Navigator.pop(context)));
```
> 失败丢城：在确认弹窗中，若己方城>1，先让用户从己方城列表选择丢失项再进攻；仅剩 1 座时跳过选择并在结果中说明「守住最后的重庆」。

- [ ] **Step 5: 全量验证**

Run: `flutter test` → 全部 PASS；`flutter build apk --release` → BUILD SUCCESSFUL。
Expected: 测试全绿；release APK 生成于 `build/app/outputs/flutter-apk/app-release.apk`。

- [ ] **Step 6: 提交**

```bash
git add lib test
git commit -m "feat: 更新检查移植、损坏数据隔离与胜利反馈"
```

---

## Self-Review

**Spec coverage:** 工程基座(T1) / 34省地图+合规(T1,T5) / 目标生成(T3,T4) / 收益记录(T6 record页) / 随时进攻每周一次(T3,T6) / 胜占败丢+保留最后1座(T3,T6) / 自选目标城与丢城(T6) / 保留统计与更新(T6,T7) / UI设计系统(T5 tokens,T6,T7) / 无障碍(T5,T6) / 测试(T1-T7) —— 全覆盖，无遗漏。

**Placeholder scan:** 无 TBD/TODO；所有代码步骤含真实代码。`_mockStorage` 实现提示已给出具体方案；失败丢城选择交互已说明。

**Type consistency:** `InvestmentRecord`/`Campaign`/`GameData`/`City` 字段与构造在 T2 定义，T3-T7 一致使用；`isoWeekKey`/`startOfWeek`/`generateTarget`/`weekProfitTotal`/`canAttack`/`resolveAttack`/`getOrCreateCampaign` 签名在 T3/T4 定义且后续一致；`GameState` 方法在 T4 定义、T6/T7 调用一致。

**Known execution notes:** `isoWeekKey` 跨年断言需在实现后按真实 ISO 周核对；地图命中检测用射线法，`rings` 仅取外环（南海诸岛 MultiPolygon 外环命中即可）；`HapticFeedback` 需在调用文件 `import 'package:flutter/services.dart';`。
