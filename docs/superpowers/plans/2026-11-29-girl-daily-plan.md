# 少女的日常 · 实现计划

- 日期：2026-11-29
- 关联规格：`docs/superpowers/specs/2026-11-29-girl-daily-design.md`
- 执行方式：Subagent-Driven Development（每个 task 独立实现者 + 独立审查者）
- 约束：**不 push、不发版**（版本仅本地更新）；工作区直接开发；维护 SDD 台账 `.superpowers/sdd/2026-11-29-girl-daily-plan/`。

## 约定

- 全程在 `G:\flutter\work\zhibo` 工作区直接改代码，不使用 git worktree。
- Gradle：Windows 下 `.\gradlew.bat`。
- 每 task：RED → GREEN → 自审 → 提交（独立 commit）→ 独立 reviewer 审查 → 台账记录。
- 提交信息严格按 task 指定；只提交本 task 涉及文件。
- 纯逻辑放 `logic/`、`data/` 的纯 Kotlin 文件，配 JVM 单测；Android 相关（Storage/AppState/UI）用编译 + 模拟器验证。

## Task 1 — 商品目录与表情规则（纯逻辑 + 单测）

**Files:**
- 新增 `app/src/main/java/com/investgarden/investgarden/logic/TreatCatalog.kt`
- 新增 `app/src/main/java/com/investgarden/investgarden/logic/GirlRules.kt`
- 新增 `app/src/test/java/com/investgarden/investgarden/logic/TreatCatalogTest.kt`
- 新增 `app/src/test/java/com/investgarden/investgarden/logic/GirlRulesTest.kt`

**Step 1: 写测试（RED）**
- `TreatCatalogTest`：
  - `items` 恰好 12 件，饮料 6 / 美食 6；
  - id 唯一且均匹配 `[A-Za-z0-9_]+`；
  - `byId("boba")?.name == "珍珠奶茶"`，`byId("不存在") == null`；
  - `byCategory(DRINK).size == 6`，`byCategory(FOOD).size == 6`。
- `GirlRulesTest`：
  - `expressionFor(12, "drink") == "drink"`；`expressionFor(12, "food") == "eat"`；
  - `expressionFor(23, null) == "sleepy"`；`expressionFor(6, null) == "sleepy"`；
  - `expressionFor(12, null) == "calm"`；
  - `isRoutineDone(1, 0) == false`、`isRoutineDone(0, 1) == false`、`isRoutineDone(1, 1) == true`。

**Step 2: 实现（GREEN）**
- 按 spec §4.1 定义 `TreatCategory` / `Treat` / `TreatCatalog`（12 件，id/名称/价格严格照表）。
- 按 spec §4.4 实现 `GirlRules.expressionFor` 与 `isRoutineDone`。
- 命令：`.\gradlew.bat testDebugUnitTest --tests "*TreatCatalogTest" --tests "*GirlRulesTest" --no-daemon`

**提交：** `feat: 少女日常商品目录与表情规则 + 单测`

## Task 2 — 持久化编解码（纯逻辑 + 单测）

**Files:**
- 新增 `app/src/main/java/com/investgarden/investgarden/data/PantryCodec.kt`
- 新增 `app/src/main/java/com/investgarden/investgarden/data/IntakeCodec.kt`
- 新增 `app/src/test/java/com/investgarden/investgarden/data/PantryCodecTest.kt`
- 新增 `app/src/test/java/com/investgarden/investgarden/data/IntakeCodecTest.kt`

**Step 1: 写测试（RED）**
- `PantryCodecTest`：`encodePantry(mapOf("boba" to 2, "cookie" to 1))` → 排序稳定串；往返一致；畸形串（空、`bad=abc`、`x=-1`、含非法字符 id）解码过滤为空/忽略；count 非正数过滤。
- `IntakeCodecTest`：`encode(Intake("2026-11-29", 2, 1))` → `"2026-11-29,2,1"`；往返一致；**Controller ruling：畸形串一律返回 `Intake("", 0, 0)`（空 date 由 AppState 视为当天重置），负数过滤为 0** —— brief 与测试必须一致，避免歧义。

**Step 2: 实现（GREEN）**
- 纯 Kotlin，无 Android / org.json 依赖；`VALID_ID = Regex("[A-Za-z0-9_]+")`，`matches` 全串校验（沿用 DecorCodec 的裁定方式）。
- `data class Intake(val date: String, val drinks: Int, val foods: Int)` 置于 `IntakeCodec.kt` 同文件（顶层 data class）。
- 命令：`.\gradlew.bat testDebugUnitTest --tests "*PantryCodecTest" --tests "*IntakeCodecTest" --no-daemon`

**提交：** `feat: 少女日常库存与今日吃喝持久化编解码`

## Task 3 — Storage 与 AppState 业务

**Files:**
- 修改 `app/src/main/java/com/investgarden/investgarden/data/Storage.kt`
- 修改 `app/src/main/java/com/investgarden/investgarden/state/AppState.kt`

**Controller ruling on sequencing:** Task 3 is ADDITIVE only — it adds the new pantry/intake API but KEEPS all old `decor`/`layout` properties and `buyFurniture`/`placeOwnedFurniture`/`moveFurniture`/`removeFurniture` methods so the still-present old UI (`RoomPage`, `RoomCanvas`) keeps compiling. Removal of old code happens in Task 5, in the SAME commit that rewrites `MainScreen` and adds `GirlPage`, so there is never a broken intermediate commit. Each task must leave the tree buildable.

**Step 1: Storage**
- 新增 `var pantry: Map<String, Int>`（key `ig_native_pantry`，PantryCodec）、`var intake: Intake`（key `ig_native_intake`，IntakeCodec）。
- 保留 `decor` / `layout` 属性与 `KEY_DECOR` / `KEY_LAYOUT` 直到 Task 5 删除。

**Step 2: AppState**
- 新增 `FeedResult(ok, message, expression, routineDone)` 顶层 data class。
- 新增 `_pantry` / `_intake` 两个 StateFlow 及公开只读 flow。
- `init`：读取 intake，若 `date.isBlank()` 或 `date != today` 则写回 `Intake(today, 0, 0)` 并持久化；首次判定用确定条件 `storage.pantry.isEmpty() && storage.intake.date.isBlank()` → 赠送 `boba=1, cookie=1` 并持久化（判定必须在任何日期重置写入之前取值，brief 要写清顺序）。
- 新增 `buyTreat(id)`：目录存在、金币足够 → 扣币并持久化 profile、pantry +1 并持久化；返回 BuyResult。
- 新增 `feedTreat(id)`：pantry 中存在且 count>0 → 库存 -1、按类别 drinks/foods +1、写回 intake；按 `GirlRules.expressionFor` 与 `isRoutineDone` 计算并持久化；返回 FeedResult。
- 保留旧家具 API 不动（Task 5 删除）。
- 更新 `WARM_MESSAGES` 为日常/饮品主题（无小狗/小屋残留）。
- 命令：`.\gradlew.bat assembleDebug --no-daemon`。

**提交：** `feat: 少女日常库存与喂食业务逻辑`

## Task 4 — 场景 Canvas 绘制

**Files:**
- 新增 `app/src/main/java/com/investgarden/investgarden/ui/components/GirlCanvas.kt`
- 不动 `RoomCanvas.kt`（仍被 RoomPage 引用，Task 5 与 RoomPage 一并删除）

**要求：**
- `@Composable fun GirlCanvas(expression: String, todayItems: List<String>, modifier: Modifier = Modifier)`。
- 房间：墙/窗（含太阳）/置物架/地毯/桌子/盆栽，黏土风圆角色块，亮暗自适应。
- 少女：黑长直 + 蝴蝶结，Q 版大眼睛 + 高光 + 腮红 + 小嘴；5 种表情分别绘制（`calm`/`drink`/`eat`/`wow`/`sleepy`），`drink`/`eat` 手边带饮品/美食。
- 桌上最多绘制 4 件今日吃喝过的食品（按 `TreatCatalog.byId` 绘制简易图标）。
- 参考视觉稿 `_scene_preview/scenes_v2.png`，形态一致即可，不要求像素级复刻。
- 命令：`.\gradlew.bat assembleDebug --no-daemon`（旧 RoomPage/RoomCanvas 保持不动，保证本 task 结束仍可编译）。

**提交：** `feat: 少女日常场景 Canvas 绘制`

## Task 5 — 少女日常页面 UI + 接入 tab + 删除旧小屋

**Files:**
- 新增 `app/src/main/java/com/investgarden/investgarden/ui/pages/GirlPage.kt`
- 修改 `app/src/main/java/com/investgarden/investgarden/ui/MainScreen.kt`
- 修改 `app/src/main/java/com/investgarden/investgarden/state/AppState.kt`（删除旧家具 API 与 import）、`data/Storage.kt`（删除 `decor`/`layout` 与旧 key 常量）
- 删除 `app/src/main/java/com/investgarden/investgarden/ui/pages/RoomPage.kt`、`ui/components/RoomCanvas.kt`、`logic/RoomCatalog.kt`、`logic/RoomRules.kt`、`data/DecorCodec.kt` 及其 3 个测试文件（`RoomCatalogTest` / `RoomRulesTest` / `DecorCodecTest`）

**Controller ruling:** Task 3 保留了旧 API 以保证中间提交可编译；本 task 必须在同一提交中删净旧代码与旧测试，保证删除后仍可编译、测试全绿。

**要求：**
- `GirlPage(state: AppState, snackbar: SnackbarHostState)`：按 spec §5.2 布局，复用 `ClayCard` / `ClayChip` / `PageTitle` / `FilterChip` / `LazyRow`。
- 场景卡内调用 `GirlCanvas`；点击少女给提示，不消费。
- 今日日常进度行 + 库存 LazyRow（点一份喂食，调用 `state.feedTreat`） + 商店 LazyRow（分类 chip，点击 `state.buyTreat`，金币不足置红不可点）。
- 喂食反馈：本地 `expression` state + `LaunchedEffect`/`delay` 恢复；`wow` 庆祝；Snackbar 提示。
- `MainScreen`：第 5 个 tab 由「小屋 / Icons.Filled.Weekend」改为「日常 / 合适图标（如 Icons.Filled.Favorite 或 Icons.Filled.Cake，需确认可用）」，`when(tab)` 第 3 分支改为 `GirlPage(state, snackbar)`。
- 删除旧文件后全项目 grep：`RoomCatalog|RoomCanvas|RoomPage|DecorCodec|ig_native_decor|ig_native_layout` → 0 匹配。
- 命令：`.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon`。

**提交：** `feat: 少女日常页面并移除装扮小屋`

## Task 6 — 版本更新与端到端验证

**Files:**
- 修改 `app/build.gradle.kts`（`versionCode = 10`、`versionName = "2.0.6"`）
- 修改 `app/src/main/java/com/investgarden/investgarden/data/UpdateService.kt`（`APP_VERSION = "2.0.6"`）

**要求：**
- 全量构建：`.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease --no-daemon`。
- 模拟器验证（controller 执行）：安装 debug APK → 今日记一笔得金币 → 切到「日常」tab → 买饮料/美食 → 喂食 → 表情与计数变化 → 达成提示 → 杀进程重启保留 → 跨日重置（可改系统日期或清 intake 模拟）→ 暗色模式查看。
- 检查 release APK 体积；确认无小狗/小屋残留文案（grep `小狗|小屋|投喂|🐾`）。
- **不发布、不 push。**

**提交：** `feat: 本地版本 2.0.6 与端到端验证`

## 收尾

- 最终整枝审查（controller + 独立 reviewer）：核对 spec 全覆盖、跨 task 接口一致、无残留引用、测试全绿。
- 台账 `.superpowers/sdd/2026-11-29-girl-daily-plan/progress.md` 记录裁定与完成状态。
- 交付前不 push、不 release（用户决定）。
