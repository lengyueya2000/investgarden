# 投资花园 InvestGarden — 城池攻占玩法（Flutter 重构）设计规格

- 日期：2026-11-30
- 状态：待用户审阅
- 技术栈：Flutter 3.47.2 / Dart 3.13.2（本机 SDK，路径 `G:\flutter\flutter`）
- 工程位置：`G:\flutter\work\zhibo`（原生 Android 代码归档保留，当前目录重建 Flutter 工程）
- 目标：框架换回 Flutter，玩法从「少女日常」改为「城池攻占」——用中国地图做投资目标游戏化

## 1. 动机与变更背景

项目历史：Flutter v1.x（投资花园 + 小狗养成）→ 原生 Kotlin/Compose v2.0（装扮小屋）→ 原生 v2.0.6（少女的日常）。本次用户明确要求：

1. 框架换回 Flutter（用户原话「框架重新用回flutter」）；
2. 交互改为城池攻占：每周定制一个投资目标金额 = 对方造兵兵力；每天记录收益攒兵力；周末（本周任意时间）发起进攻；赢占一城、输丢一城。

> ⚠️ 注意：换回 Flutter 会使 APK 体积从当前 ~1.19 MB 回升到数十 MB（Flutter 引擎固有体积）。这是用户明确选择，接受此代价。

## 2. 用户决策汇总（2026-11-30 逐项确认）

| 项 | 决策 |
|---|---|
| 工程基座 | 当前目录重建 Flutter 项目；原生代码用 git tag 归档保留 |
| 地图粒度 | 中国 34 个省级行政区（省/自治区/直辖市 + 台湾省） |
| 目标金额生成 | 系统自动生成 = 上周累计收益 × 1.2；首周固定基数 500 元；用户可手动改 |
| 胜负判定 | 本周累计收益（每天记录的和）≥ 本周目标金额 → 胜；否则 → 负 |
| 进攻时机 | 每周任意时间可进攻，每周限一次 |
| 初始城池 | 开局仅占领「重庆市」（用户家乡） |
| 失败兜底 | 强制保留最后 1 座城池，失败不会归零 |
| 选城方式 | 进攻前用户自己选要攻的敌方省；失败时用户自己选丢哪座己方城 |
| 地图渲染 | CustomPainter 自绘 GeoJSON；完全离线打包进 assets |
| 旧功能 | 保留每日记录与统计页（服务攻城）；成就页改为攻城战绩；保留更新检查 |
| 周的边界 | 周一 00:00 ~ 周日 24:00（ISO 周，本地时区） |

## 3. 地图数据合规（硬性约束）

中国地图涉及国家主权和领土完整，必须满足《地图管理条例》要求：

- 必须包含 **34 个省级行政区**，含 **台湾省**；
- 必须包含 **南海诸岛及其海域**（九段线示意），不得遗漏；
- 数据来源使用国内合规源：**阿里云 DataV.GeoAtlas** 的 `100000_full.json`（省级行政区完整边界），并单独补齐南海诸岛图形；禁止使用境外简化世界地图来源；
- 地图仅作游戏化示意，不涉及国界精细测绘争议；如后续正式发布前需审图号，另行处理。

数据以 GeoJSON 打包进 `assets/geo/china_provinces.geojson`（含 34 个 Feature，properties 含 `name`、`adcode`）。加载时做一次坐标范围校验，缺失必含省份则回退到内置简化示意数据，保证不崩。

## 4. 技术栈与依赖（离线优先）

Flutter SDK 3.47.2 / Dart 3.13.2。依赖尽量精简，优先系统/自带能力：

- `provider` ^6.1.x —— 状态管理（沿用旧 Flutter 版习惯）
- `shared_preferences` ^2.5.x —— 本地持久化（JSON 字符串）
- `intl` ^0.20.x —— 日期/金额格式化（注意：周计算用 `DateTime` 与本地时区，不依赖 `intl` 的周算法歧义）
- `http` ^1.6.x —— GitHub Releases 更新检查（沿用旧逻辑）
- `uuid` ^4.6.x —— 记录 id
- 地图：**不使用 flutter_map / flutter_svg**，用 `dart:ui` 的 `CustomPainter` + 自写 GeoJSON 解析（`dart:convert`）与等距投影；
- 图表：统计页沿用 `fl_chart` ^1.2.0（旧版已用）或自绘；优先自绘折线以减少体积，若移植旧版则保留 fl_chart。

## 5. 核心数据模型

```dart
// 省级城池
class City {
  final String adcode;      // 行政区划代码
  final String name;        // 省名
  final List<List<Offset>> rings; // 投影后的经纬度轮廓（简化后）
  final Offset center;      // 标注点
}

// 每周战役
class WeekCampaign {
  final String weekKey;      // "2026-W49"（ISO 周，本地时区）
  final DateTime weekStart;  // 周一 00:00
  final double targetAmount; // 本周目标兵力
  final bool attacked;       // 本周是否已进攻
  final String? result;      // "win" / "lose" / null
  final String? targetCityAdcode; // 用户选定进攻的敌方城
  final String? lostCityAdcode;   // 失败时用户选定丢失的己方城
}

// 投资记录（沿用旧模型语义）
class InvestRecord {
  final String id;
  final DateTime date;
  final double assets;
  final double profit;
  final String note;
}

// 持久化根
class GameData {
  final List<InvestRecord> records;
  final Set<String> ownedCityCodes;  // 已占领城池 adcode，初始 {"500000"}
  final List<WeekCampaign> campaigns;
  final double? manualTargetOverride; // 用户手动改的本周目标
}
```

存储 key 前缀统一 `ig_`；旧原生版 `ig_native_*` 数据不迁移（全新开始），原生版用 git tag 归档。

## 6. 核心逻辑（纯 Dart，可单测）

### 6.1 周与战役
- `isoWeekKey(DateTime d)`：返回本地时区的 ISO 周键 `YYYY-Www`；周一定为每周起点。
- `getOrCreateCampaign(DateTime now, GameData data, double lastWeekProfitTotal)`：本周战役不存在则创建；目标金额 = `manualTargetOverride ?? (lastWeekTotal * 1.2)`，首周（无历史）为 500。
- `weekProfitTotal(records, weekKey)`：筛选该周内记录的 `profit` 求和。

### 6.2 进攻结算
- `canAttack(campaign)`：仅判断本周是否**尚未进攻**（`attacked==false`）；**兵力不足也允许进攻**——兵力只是胜负判定依据，不是进攻门槛。
- `resolveAttack(campaign, profitTotal, ownedCodes, allCities, chosenTargetCode, chosenLoseCode)`：
  - 先算胜负：`isWin = profitTotal >= targetAmount`；
  - 胜：从敌方拿下 `chosenTargetCode` → 加入 `ownedCodes`；
  - 负：若 `ownedCodes.length > 1`，从己方移除 `chosenLoseCode`（强制保留最后 1 座）；否则不丢城；
  - 标记 `attacked=true`、`result`（`"win"` / `"lose"`）。
  - 这样「兵力不够→进攻失败→丢城」会真实发生，符合用户最初描述。**注意**：若兵力明显不足，UI 在确认弹窗中提示风险（不阻止进攻）。

### 6.3 目标金额生成
- `generateTarget(lastWeekTotal)`：`lastWeekTotal <= 0 ? 500 : (lastWeekTotal * 1.2).roundToDouble()`；结果保留 2 位小数；可被手动覆盖。

### 6.4 与旧逻辑的差异
- 金币/等级/经验（旧版养成）**不再作为攻城资源**，攻城唯一资源是「本周累计收益」；旧的连续打卡、勋章可保留为统计展示，但不参与胜负。

## 7. UI/UX 设计系统（ui-ux-pro-max 生成，2026-11-30）

风格方向：**毛毡绿 + 金色 / 深色背景（Felt green + gold on dark）**——契合「战略地图 / 卡牌游戏」气质，同时传达理财的可信感。派生自 ui-ux-pro-max 的 Card & Board Game 配色 + Minimalism 风格。

完整设计系统已持久化到 `design-system/investgarden/MASTER.md`（可按页面叠加 `pages/<page>.md` 覆盖），实现时以该文件为视觉单一来源。

### 7.1 色彩令牌（语义化，浅/深双主题）
| 角色 | 深色（默认，地图主场景） | 浅色 | 用途 |
|---|---|---|---|
| primary | `#15803D` | `#15803D` | 己方城池、主按钮、进度 |
| secondary | `#166534` | `#166534` | 己方城池深色描边 |
| accent/CTA | `#D97706`（金） | `#B45309` | 进攻按钮、选中态、目标高亮 |
| background | `#0F172A` | `#FFF8EB` | 页面底色 |
| card | `#192134` | `#FFFFFF` | 卡片/面板 |
| foreground | `#FFFFFF` | `#1F2937` | 主文字 |
| muted-foreground | `#94A3B8` | `#6B7280` | 次要文字（≥4.5:1 校验） |
| destructive | `#DC2626` | `#B91C1C` | 失败/丢城 |
| border | `rgba(255,255,255,.08)` | `rgba(0,0,0,.08)` | 分隔线（两主题均可见） |

地图三态必须**不靠单一颜色区分**：己方=绿色实心+✓图标、敌方=灰色空心、选中=金色描边+脉冲；满足「color is not the only indicator」。

### 7.2 字体
IBM Plex Sans（金融可信气质）；中文回退到系统无衬线（Noto Sans SC / 苹方 / 微软雅黑）。字号层级：标题 20/18、正文 14、次要 12；触摸目标 ≥48dp。

### 7.3 交互与动效
- **进度反馈**：主页常驻「本周兵力 / 目标兵力」进度条（多步流程可视化），未达标时显示「还差 ¥X，强行进攻可能失败」但**不禁用**进攻按钮（随时可进攻，兵力不足会输）；
- **确认与成功**：进攻前确认弹窗；胜利庆祝动画（复用旧版 stagger 飘字/光晕，300–450ms，back.out 缓动，尊重 prefers-reduced-motion）；成功操作有简短 Snackbar，不静默；
- **触觉**：仅在「进攻确认 / 胜利 / 失败」等关键节点震动（HapticFeedback.mediumImpact），不在每次点击震动；
- **动效令牌**：快捷 150ms / 标准 300ms / 庆祝 450ms，交互态用颜色/透明度/高度过渡，不产生布局抖动。

### 7.4 无障碍与平台规范（Flutter）
- 所有可点击控件包 `Semantics(label: ...)`，地图省份提供语义标签（省名+归属态），不能只有 `GestureDetector` 无语义；
- 底部导航用 `NavigationBar`（Material 3）或 `go_router` 声明式路由，≤5 个 tab；
- 触摸目标 ≥48×48dp，图标尺寸令牌化（sm=20 / md=24 / lg=28）；
- 装饰性图标对无障碍树隐藏（ExcludeSemantics），有实际含义的图标必须有文本替代；
- 深色/浅色独立校验对比度（正文 ≥4.5:1，非文本 UI ≥3:1）；
- reduced-motion 开启时跳过非必要动画，直接渲染终态。

### 7.5 反模式（避免）
- 不用 Emoji 当结构性图标（用 Material Icons / Phosphor 向量图标）；
- 不用复杂阴影与 3D 效果（遵循 Minimalism「No shadows」倾向，用颜色/高度分层）；
- 不硬编码逐屏色值，统一走语义令牌；
- 不让滚动内容被底部导航/固定 CTA 遮挡（预留 bottom inset + safe area）。

## 8. UI 结构

底部导航 4 个 tab：

1. **地图（首页）**：中国地图 CustomPainter，己方城池填充主题绿、敌方灰、选中态高亮；顶部显示本周目标兵力/当前累计兵力进度条；点击敌方城池选为进攻目标；底部「发起进攻」按钮（本周已进攻过才禁用；兵力不足时在确认弹窗提示风险，不禁用按钮）。
2. **记录**：每日盈亏 + 小结输入，提交后累加本周兵力；保留实时预览联动；本周进度卡片。
3. **统计**：沿用旧版折线图/月度收益；新增「攻城战绩」卡片（占领数、总进攻次数、胜率）。
4. **我的**：设置（深色模式、震动反馈、自动检查更新）、版本号、更新检查；原成就页内容并入统计页的攻城战绩。

### 交互细节
- 进攻前：点选敌方省 → 确认弹窗（显示本周兵力 vs 目标兵力）→ 进攻。
- 进攻结果：庆祝/失败动画（复用旧版 CelebrationOverlay 思路）；胜则地图上新省份变绿；败则弹出「选择丢失城池」列表（排除最后一座）。
- 失败兜底：仅剩 1 座时，结果页提示「已无城可失，守住最后的重庆！」。

## 9. 错误处理与边界

- GeoJSON 加载失败/缺省：回退内置简化示意数据，保证地图不空白；
- 跨周：进入 App 或每次记录时调用 `getOrCreateCampaign`，自动开启新一周并生成目标；
- 同一周重复进攻：`attacked=true` 时按钮禁用；
- 非法金额输入：校验后提示，不静默记 0（沿用上次 review 修复经验）；
- 数据损坏：SharedPreferences 解析异常时隔离原始串并记录日志，返回默认数据，不静默覆盖；
- 选城校验：进攻目标必须是敌方城；丢失城必须是己方且非最后一座。

## 10. 测试策略

- **纯逻辑单测**（`test/`）：周键计算、目标金额生成、累计收益、进攻胜负、选城校验、失败兜底、城池初始状态；
- **Widget 测试**（`test/`）：地图点击命中检测、进度条、进攻按钮禁用态（仅本周已进攻后禁用）；
- 地图解析单测：34 省完整性、台湾与南海诸岛存在、坐标范围合法；
- 手动验证：真机/模拟器走通「记录→达标→选城→进攻→胜/败→跨周」全流程，深色模式。

## 11. 实施计划概要

1. 归档原生代码（git tag `native-v2.0.6`），当前目录初始化 Flutter 工程；
2. 搭建数据模型 + 存储 + 纯逻辑（TDD，先单测）；
3. 地图数据接入 + CustomPainter + 命中检测；
4. 四个页面 UI + 交互；
5. 更新检查移植；
6. 单测 + 真机验证；
7. 版本号重置为 `1.0.0+1`（Flutter 版新起点），发版由用户决定。

> 后续将用 writing-plans 技能把本规格拆成详细实现计划。**本次仅完成设计，不写实现代码。**
