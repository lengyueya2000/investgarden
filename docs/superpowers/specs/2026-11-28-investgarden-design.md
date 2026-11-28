# 投资花园 InvestGarden — 设计规格

- 日期：2026-11-28
- 状态：待用户审阅
- 技术栈：Flutter 3.47 / Dart 3.13
- 目录：`G:\flutter\work\zhibo`

## 1. 产品定位

把「每日记录一笔投资」转化为「每天喂一次宠物狗」的养成仪式。完成记录触发通关式庆祝动画 + 温暖文案，提供情绪价值；同时保留连续打卡、等级成就、数据统计，让用户在治愈感中建立记账自律。

- 单位：人民币（¥），首版纯手动录入，**不接行情**。
- 平台：Android / iOS / Web（Flutter 跨端），首版以手机竖屏为主。
- 数据：本地存储 `shared_preferences`，无登录、无云同步。

## 2. 视觉系统

来源：ui-ux-pro-max `--design-system`（warm healing cozy gamification, motion=7）。

| 维度 | 取值 |
|---|---|
| 风格 | Claymorphism 黏土风：圆角 20-24px、3-4px 柔和描边、内外双重阴影、玩具般蓬松 |
| 背景 | 奶油 `#FFFBEB`；深色模式暖炭灰 `#1F1B16`（非纯黑） |
| 主色 | 暖琥珀 `#D97706`（连击 / 主按钮 / 焦点环） |
| 辅色 | 蜜金 `#F59E0B` |
| 完成色 | 治愈绿 `#059669`（收益 / 完成 / 狗狗健康值） |
| 卡片 | 白 `#FFFFFF`，卡片字 `#0F172A` |
| 弱化 | `#FCF6F0` / 字 `#475569`，边框 `#FAEEE1` |
| 危险 | `#DC2626` |
| 标题字体 | Varela Round（Flutter 侧用圆润字体族回退，见 §5） |
| 正文字体 | Nunito Sans（同上回退） |
| 图标族 | Flutter 内置 Material Icons（统一线性+圆角风格；不用 emoji 作功能图标） |
| 动效强度 | 7/10：Spring 弹性 + stagger 编排，尊重 `prefers-reduced-motion` |

反模式（避免）：低饱和灰暗配色、纯扁平无阴影、硬直边框、emoji 当图标、无反馈的点击。

## 3. 核心体验：完成瞬间的「通关」编排

一次记录提交后约 1.3 秒连续动画，是产品情绪价值的核心：

1. **按钮按下反馈**：scale 0.96→1，200ms ease-out（稳定交互态，不位移布局）。
2. **小狗破土/跳舞**：中央黏土卡片里的小狗从蜷缩→站立→摇尾跳跃（Spring 弹性）；不同连击天数换成不同动作/表情。
3. **数字飘字**：`+经验`、`+金币`、`🔥 连续 N 天` 依次向上飘散淡出（stagger 60ms，back.out 缓动）。
4. **升级光晕**：若本次升级，扩散一圈金色光晕 + 等级数字滚动。
5. **粒子**：`CustomPainter` 画少量爪印/星星粒子向上飘（无第三方包）。
6. **温暖文案**：随机落地一句，如「今天也为小家伙加了餐 🐾」「连续第 N 天，你和小狗都更稳了」。
7. **音效**：默认关，设置页可开；用 Flutter 原生轻量反馈（震动 `HapticFeedback`），不引 lottie/音频包。

完成态：当天已记录则今日页按钮变为「今天已喂过啦」，花园里狗狗处于满足状态。

## 4. 功能范围与页面

| Tab | 内容 |
|---|---|
| 今日 | 输入资产/盈亏/笔记（¥）、完成按钮、宠物狗花园（状态随连击/记录数变化）、今日完成态 |
| 统计 | 收益曲线（`fl_chart` 折线）、资产分布、月度复盘摘要 |
| 成就 | 等级进度、经验条、勋章墙（首次记录 / 连续7天 / 累计收益达标等） |
| 我的 | 连击统计、偏好（音效开关、深色模式）、数据说明 |

底部 4 tab，安全区适配（top/bottom），滚动内容不被固定栏遮挡。

## 5. 架构与数据

- **状态管理**：`Provider`（已离线缓存 6.1.5+1）。
- **存储**：`shared_preferences`（已缓存 2.5.5）。
- **图表**：`fl_chart`（已缓存 1.2.0）。
- **日期/格式化**：`intl`（已缓存 0.20.3）。
- **ID**：`uuid`（已缓存 4.6.0）。
- **字体**：Varela Round / Nunito Sans 优先；因离线环境无法下载 Google Fonts，使用系统圆润字体回退（Android 侧 `sans` + 字重），并在 `ThemeData` 中统一定义，保证跨端一致。
- **图标**：Material Icons（`Icons.*`），统一 `size` 令牌（sm=20 / md=24 / lg=28）。

### 数据模型

```
Record { id, date(DateTime), assets(double, ¥), profit(double, ¥), note(String) }
Profile { level, exp, coins, streak, bestStreak, lastRecordDate, badges:Set<String> }
```

- 经验/金币规则：每次记录 +10 exp、+5 金币；升级阈值 `level*100`。
- 连击规则：日期连续 +1；断签归 1；bestStreak 取最大值。
- 勋章：首次记录、连续7天、累计收益 > 0、记录满 30 天。

### 目录结构（规划）

```
lib/
  main.dart
  app.dart                 # MaterialApp / 主题 / Provider
  models/  record.dart, profile.dart
  services/ storage.dart   # shared_preferences 读写
  state/   app_state.dart  # Provider + 连击/经验计算
  theme/   tokens.dart     # 颜色/圆角/阴影/间距/字体令牌
  widgets/ clay_card.dart, celebration_overlay.dart, pet_dog.dart, ...
  pages/   today_page.dart, stats_page.dart, achievements_page.dart, profile_page.dart
```

## 6. 验证与验收

- `flutter analyze` 零 issue；`flutter test` 覆盖连击计算、经验升级、数据模型序列化。
- 375px 小屏 + 深色模式各跑一遍，确认动效不遮挡、文字对比度 ≥4.5:1。
- 完成动画在 `prefers-reduced-motion` 下直接显示终态。
- 所有点击有按压反馈、触摸目标 ≥48dp、安全区不被遮挡。

## 7. 明确不做（YAGNI）

- 不接真实行情 / 不自动同步券商
- 无账号 / 无云同步
- 无多宠物 / 无社交排行
- 首版不引入 Lottie / confetti / phosphor 包（离线且非必需）
