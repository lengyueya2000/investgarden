# 投资花园 InvestGarden — 原生重构设计规格

- 日期：2026-11-29
- 状态：已获用户批准
- 技术栈：Kotlin 2.x + Jetpack Compose + Material3
- 目录：`G:\flutter\work\zhibo`（直接替换项目根目录，Flutter 版打 git tag 归档）
- 目标：解决 APK 体积过大问题（Flutter 版 R8 后 50.08 MiB）

## 1. 动机

Flutter 版 APK 50 MB 的主体是 Flutter 引擎（~30MB）、Dart AOT 代码与一堆插件。R8 只节省 2.93 MiB（5.5%），因为 Dart 已由 Flutter 工具 tree-shake，R8 仅能压缩 Kotlin 插件层与资源。改用原生 Android 可从根上移除 Flutter 引擎，预计 APK **4–8 MB**。

## 2. 用户决策（2026-11-29）

| 项 | 决策 |
|---|---|
| UI 框架 | Kotlin + Compose（声明式，1:1 还原 UI/动画，体积约 4–8MB） |
| 工程位置 | 直接替换项目根目录（Flutter 代码移除，用 git tag 归档） |
| 数据迁移 | 不迁移（全新开始，旧数据不可见） |
| 后续 | 开始实施 |

未变约束：人民币、宠物狗、温暖治愈黏土风、每日记录+完成动效、连续打卡、等级经验成就、统计图表、一天多次投喂、GitHub Releases 更新检测。

## 3. 技术栈（离线可用优先）

- Kotlin 2.x、AGP 8.x、Gradle 8.9（本机已缓存 Kotlin 2.4.0 / AGP 8.13.1）
- Compose BOM + Material3 + androidx.activity-compose + lifecycle（本机缓存齐全）
- 存储：`SharedPreferences` + `org.json`（系统自带，不引 Room）
- 网络：`java.net.HttpURLConnection`（系统自带，不引 OkHttp）
- 图表：Canvas 自绘折线图（不引第三方图表库）
- 小狗：Compose Canvas 手绘 + `Animatable` 摇尾（移植现有 CustomPainter）
- 动效：`Animatable` + `LaunchedEffect` stagger 飘字、升级光晕、爪印粒子、震动 `Vibrator`
- R8：`isMinifyEnabled = true` + `isShrinkResources = true`

## 4. 数据模型（沿用现有 JSON 结构，新 key 前缀 `ig_native_`）

- `Record { id, date(ISO-8601), assets(double), profit(double), note }`
- `Profile { level, exp, coins, streak, bestStreak, lastRecordDate, badges[], soundOn, darkMode }`
- 经验/金币：每次记录 +10 exp / +5 金币；升级阈值 `level*100`
- 连击：自然日连续 +1、断签归 1、同日重复不加连击但给奖励；一天可多次投喂
- 勋章：首次记录 / 连续7天 / 累计收益为正 / 累计记录30天

## 5. 页面结构（4 tab，1:1 复刻设计稿）

- 今日：顶部品牌+标题、Lv/金币/连击 chip、小狗花园卡片、资产/盈亏输入、笔记、完成按钮、庆祝覆盖层
- 统计：3 摘要卡、Canvas 资产折线图、最近记录列表
- 成就：等级经验条、勋章墙 2x2、养成小贴士
- 我的：连击统计、设置（深色模式/震动/自动检查/检查更新）、数据说明

## 6. 更新检测

GitHub Releases API：`https://api.github.com/repos/lengyueya2000/investgarden/releases/latest`
解析 `tag_name` / `body` / `assets[].browser_download_url(.apk)`；启动 24h 节流自动检查 + 手动检查；版本比较 `2.0.0 > 1.1.1`。

## 7. 验证与验收

- `./gradlew assembleRelease` 成功，R8+shrinkResources 生效
- 对比 APK 体积，预期 4–8 MB
- 雷电模拟器 `emulator-5556` 实测：4 tab 切换、一天多次记录、庆祝动画、手动检查更新、深浅色
- 发布 GitHub Release `v2.0.0`，替换更新源
