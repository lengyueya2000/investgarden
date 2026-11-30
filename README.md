# 投资花园 InvestGarden

用中国地图把「每周投资目标」变成一场城池攻占游戏：每天记录收益攒兵力，周末向目标城池发起进攻。

## 玩法

- **城池地图**：以中国 34 个省级行政区（含台湾省与南海诸岛）为城池，开局占领重庆。
- **每周目标**：系统按「上周累计收益 × 1.2」生成本周目标兵力（首周 ¥500），可在地图页手动调整。
- **每日记录**：记下当天盈亏，累计为本周兵力。
- **进攻结算**：每周可进攻一次，自选要攻的敌方城池；本周兵力 ≥ 目标即胜、否则败。
  - 胜：占领目标城池；
  - 败：自选丢失一座己方城池，但永远保留最后一座。
- **统计与设置**：累计收益、攻城战绩（占领数/进攻数/胜场）；深色模式、震动反馈、自动/手动检查更新。

## 技术栈

- Flutter 3.47.2 / Dart 3.13.2
- provider（状态管理）+ shared_preferences（本地持久化）
- 中国地图：阿里云 DataV GeoJSON + CustomPainter 自绘（无地图 SDK 依赖），数据合规包含台湾省与南海诸岛
- GitHub Releases API 更新检查；正式 release 签名

## 构建

```
flutter pub get --no-example   # 国内可用 PUB_HOSTED_URL=https://pub.flutter-io.cn
flutter test
flutter build apk --release
```

APK 输出：`build/app/outputs/flutter-apk/app-release.apk`

原生 Kotlin/Compose 版本已归档：`native-v2.0.6` tag 与 `archive/native/` 目录。

## 版本

- 3.0.0 — Flutter 重构 · 城池攻占玩法（正式签名，versionCode 11）
- 2.0.x — 原生 Kotlin/Compose（装扮小屋 / 少女的日常）
- 1.x — 初代 Flutter 版
