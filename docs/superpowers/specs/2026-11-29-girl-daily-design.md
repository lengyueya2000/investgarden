# 少女的日常 · 设计规格

- 日期：2026-11-29
- 状态：待用户确认
- 视觉稿：`_scene_preview/scenes_v2.png`（已确认：黑长直 + 蝴蝶结的温柔款少女）

## 1. 背景与目标

现有 App 的第 5 个 tab 是「装扮小屋」——用投资记录赚的金币买家具、摆进固定摆位。用户要求改为**少女日常场景**：每天要喝饮料、吃美食，少女会随着吃喝变换表情，形成一个更生活化、更治愈的互动循环。

目标：
1. 保留既有的「记录 → 经验/金币 → 养成反馈」核心经济，不改动记录/统计/成就/我的四个页面。
2. 用「少女日常」完整替换「装扮小屋」：家具 → 饮料与美食，摆放 → 吃喝，房间 → 少女的房间与表情。
3. 视觉风格沿用已确认的黏土风（Claymorphism），与现有 App 一脉相承；支持亮/暗两套配色。

## 2. 已确认的关键决策（来自头脑风暴）

| 决策点 | 结论 |
|---|---|
| 核心循环 | **记录换餐饮**：每笔记录 +5 金币 → 用金币买饮料/美食 → 喂给少女 → 表情变化 + 当日吃喝计数 |
| 少女呈现 | **少女 + 日常场景**：Canvas 手绘少女（黑长直 + 蝴蝶结，5 种表情）+ 房间场景；吃喝时播放表情与反馈 |
| 页面范围 | **替换小屋 tab**：tab 数量不变（5 个），第 5 个改为「日常」；家具系统完全移除 |
| 少女形象 | 用户已选第 2 款（黑长直 + 蝴蝶结），视觉稿见 `_scene_preview/scenes_v2.png` |

## 3. 核心循环（用户故事）

1. 用户在「今日」记一笔投资 → +10 经验、+5 金币（不变）。
2. 进入第 5 个 tab「日常」→ 看到少女与房间；顶部显示金币。
3. 在商店用金币买一杯饮料或一份美食 → 金币扣除，该食品进入**食品库存（pantry）**。
4. 在库存中点一份食品喂给少女 → 少女播放对应表情（喝 / 吃）、显示"满足"反馈，**今日已喝 / 已吃计数 +1**，食品库存 -1。
5. 当日「喝 ≥1 且吃 ≥1」→ 达成**今日日常**，显示完成提示；连续达成记入连续天数叙事（沿用 Profile.streak 的文案，不新增独立 streak）。
6. 首次进入赠送珍珠奶茶 + 曲奇各一份，让用户立刻能体验一次完整循环（类比旧版的初始地毯）。

## 4. 数据模型

### 4.1 商品目录（纯 Kotlin，可 JVM 测试）

`logic/TreatCatalog.kt`：
```
enum class TreatCategory { DRINK, FOOD }
data class Treat(val id: String, val name: String, val category: TreatCategory, val price: Int)
object TreatCatalog { val items: List<Treat>; fun byId(id): Treat?; fun byCategory(c): List<Treat> }
```

12 件商品（id 仅含 `[A-Za-z0-9_]`，与编解码器约定一致）：

| 饮料 id | 名称 | 价格 | 美食 id | 名称 | 价格 |
|---|---|---|---|---|---|
| boba | 珍珠奶茶 | 8 | cake | 草莓蛋糕 | 15 |
| shake | 草莓奶昔 | 10 | donut | 甜甜圈 | 12 |
| juice | 鲜橙汁 | 9 | icecream | 冰淇淋 | 10 |
| matcha | 抹茶拿铁 | 12 | pudding | 布丁 | 9 |
| soda | 柠檬气泡 | 8 | sandwich | 三明治 | 14 |
| cocoa | 热可可 | 11 | cookie | 曲奇 | 7 |

### 4.2 持久化（SharedPreferences，新增 key，旧 key 清除）

| 属性 | 类型 | key | 编码 |
|---|---|---|---|
| pantry（库存） | `Map<String, Int>` | `ig_native_pantry` | `PantryCodec.encodePantry`：`id=count,id=count` |
| intake（今日吃喝） | `Intake(date, drinks, foods)` | `ig_native_intake` | `IntakeCodec.encode`：`yyyy-MM-dd,drinks,foods` |

- `PantryCodec` / `IntakeCodec` 为纯 Kotlin 对象（无 Android / org.json 依赖），过滤非法 id 与非正数，便于 JVM 单测。
- `Intake.date` 为本地日期字符串（`yyyy-MM-dd`）；读取时若与今天不同则重置为 `(today, 0, 0)`。日期比较由 AppState 用 `java.time`/`SimpleDateFormat` 完成，Codec 只做字符串编解码。
- 移除旧 key `ig_native_decor`、`ig_native_layout` 及 `Storage.decor/layout`（用户数据无迁移价值，家具数据直接弃用）。
- 金币仍存于 `Profile.coins`，收入不变（`applyRecord` +5），支出改为 `buyTreat`。

### 4.3 AppState 新增 API

```
data class FeedResult(val ok: Boolean, val message: String, val expression: String, val routineDone: Boolean)
val pantry: StateFlow<Map<String, Int>>
val intake: StateFlow<Intake>
fun buyTreat(id: String): BuyResult       // 校验存在/金币充足 → 扣币、库存 +1、持久化
fun feedTreat(id: String): FeedResult     // 校验库存>0 → 库存 -1、对应计数 +1、返回表情与是否达成日常
```

- `BuyResult` 复用现有定义（`ok`, `message`）。
- 金币不足提示沿用「金币不够，继续记录攒金币吧」。
- 所有写路径都同时更新 StateFlow 与 Storage（与现有约定一致）。

### 4.4 表情规则（纯函数 `GirlRules`，可 JVM 测试）

```
fun expressionFor(hour: Int, recent: String?): String
  // recent="drink"→"drink"；"food"→"eat"；否则 hour in 22..6 → "sleepy"；否则 "calm"
fun isRoutineDone(drinks: Int, foods: Int): Boolean  // drinks>=1 && foods>=1
```

表情共 5 种，与视觉稿一致：`calm` 平静 / `drink` 喝饮料 / `eat` 吃美食 / `wow` 惊喜 / `sleepy` 困倦。
`wow` 用于达成「今日日常」的庆祝瞬间（短暂），随后回到 `calm`/`sleepy`。

## 5. 视觉与 UI 规格

### 5.1 风格与配色

- Claymorphism：圆角 16–28px、3–4px 描边、内阴影 + 外投影的双层黏土质感，与现有 `ClayCard` / `ClayChip` 一致。
- 少女场景配色（可在暗色下对应加深）：奶油底 `#FFF6F3`、粉 `#F49AC2`/`#EC4899`、桃 `#FDBCB4`、窗蓝 `#BFE1F2`、薄荷 `#B9ECC4`、紫 `#E3D7F5`、蜜 `#F7C873`、发色 `#4A372F`、肤色 `#FFE2D0`。
- App 外壳仍用 `LocalPalette` 令牌，保证亮/暗主题一致；Canvas 内部颜色按 `p.bg == Color(0xFFFFFBEB)` 判定明暗（沿用 `RoomCanvas` 现有做法）。

### 5.2 页面结构（自上而下）

1. `PageTitle("少女的日常", ...)` + 金币 chip。
2. **场景卡**（ClayCard）：Canvas 绘制房间（墙/窗/置物架/地毯/桌子/盆栽）+ 少女（黑长直 + 蝴蝶结，按表情绘制）+ 桌上摆放的今日已吃喝的饮品/美食（最多 4 件，视觉反馈）。
3. **今日日常进度**："今日已喝 N 杯 · 已吃 M 份" + 两个圆形进度点；达成时整行变为高亮并显示"今日日常达成 ✦"。
4. **库存行**（LazyRow）：显示 pantry 中的食品（图标 + 数量）；点击一份 → 喂食。
5. **商店区**：分类 FilterChip「饮料 / 美食」+ LazyRow 商品卡（名称、价格、金币不足时价格置红且不可点）。点击购买 → 库存 +1。

### 5.3 交互细节

- 喂食点击后：少女表情切换为 `drink`/`eat`，播放约 1.8–2.4s 的浮动反馈（"+1 杯" / "+1 份"），随后恢复 `calm`/`sleepy`；用 Compose `LaunchedEffect` + `delay` 管理，属于 UI 状态（`remember`），不写入 ViewModel。
- 达成今日日常：短暂 `wow` 表情 + Snackbar「今日日常达成，明天也要好好记录哦」。
- 点击场景少女本身：不执行消费，仅提示「从库存点一份喂给她吧」（避免误触）。
- 所有可点区域 ≥ 48dp，按压有视觉反馈；禁用态清晰（金币不足不可点）。
- 暗色模式下场景与文字对比度 ≥ 4.5:1。

## 6. 非目标（明确不做）

- 不改记录/统计/成就/我的四个页面的逻辑与布局（仅 My 页版本号随全局更新）。
- 不新增宠物、好感度数值、独立连续天数、付费点、联网功能。
- 不改更新检测逻辑（仍为浏览器跳转下载）。
- 不在本次实现中发版（版本号本地更新，发布由用户决定）。

## 7. 验收标准

1. `./gradlew.bat testDebugUnitTest assembleDebug assembleRelease --no-daemon` 成功；新增纯逻辑单测全绿。
2. 模拟器中：记一笔得金币 → 商店买饮料/美食 → 库存出现 → 喂食 → 表情切换 + 计数 + 库存减少 → 当日达成提示；杀进程重启后库存/今日计数保留，跨日重置正确。
3. 第 5 个 tab 显示为「日常」，旧「小屋」相关文件与 key 全部清除，无残留引用（grep `RoomCatalog|RoomCanvas|RoomPage|DecorCodec|ig_native_decor|ig_native_layout` 为 0）。
4. 视觉与 `_scene_preview/scenes_v2.png` 一致：黑长直 + 蝴蝶结少女、5 表情、6 饮料 + 6 美食、黏土风。
5. 暗色模式下场景与文字清晰可读。

## 8. 风险与取舍

- Canvas 手绘少女的细节（眼睛高光、蝴蝶结、刘海）需忠实转译视觉稿；若 Compose `DrawScope` 表达能力受限，可用矢量 drawable 资源作为等效替代，但必须保持暗色适配。
- 日期跨天重置依赖本地时区；用 `LocalDate.now()`（minSdk 23 需确认 `java.time` desugaring，Gradle 已启用 Java 17，若不可用则回退 `SimpleDateFormat`）。
- 旧用户已有的 `ig_native_decor`/`layout` 数据将不再读取，属于有意弃用。
