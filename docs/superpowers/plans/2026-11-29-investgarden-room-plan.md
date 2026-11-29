# 装扮小屋 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 用「金币购买 + 固定摆位装扮小屋」替换养宠物交互，新增第 5 个 tab，今日页移除小狗与资产显示。

**Architecture:** 家具目录与摆位定义放在 `logic/RoomCatalog.kt`（纯数据，无 Android 依赖），购买/摆放状态放在 `Storage`（两个新 key），业务逻辑在 `AppState`（buy/place/remove），UI 在 `ui/pages/RoomPage.kt`（Canvas 自绘房间+家具）。今日页与庆祝层移除小狗相关元素。

**Tech Stack:** Kotlin + Jetpack Compose + Material3，`SharedPreferences` + `org.json`，无新依赖，R8 + shrinkResources 保持开启。

**Spec:** `docs/superpowers/specs/2026-11-29-investgarden-room-design.md`

## Global Constraints

- 每笔记录固定 +10 exp / +5 金币（`EXP_PER_RECORD`、`COINS_PER_RECORD`），不变
- 家具类别：地面 / 墙面 / 桌面；家具只能放进对应类别的摆位
- 家具购买后不退金币；已购家具可免费重新放置
- 新增 SharedPreferences key：`ig_native_decor`、`ig_native_layout`（与现有 key 共存）
- 首次进入赠送 `rug`（圆地毯）放入 `floor_1`
- 底部导航 5 个 tab 顺序：今日 / 统计 / 成就 / 小屋 / 我的
- 今日页：无小狗、无资产显示，盈亏提示为纯文字 `+ 输入盈亏`
- **不发版**：本轮只改代码 + 模拟器验证，发版由用户决定
- 现有未提交的 `TodayPage.kt` 改动（移除资产显示）要保留，不可回滚

---

### Task 1: 家具目录与摆位定义（纯逻辑）

**Files:**
- Create: `app/src/main/java/com/investgarden/investgarden/logic/RoomCatalog.kt`
- Test: `app/src/test/java/com/investgarden/investgarden/logic/RoomCatalogTest.kt`

**Interfaces:**
- Produces:
  - `enum class DecorCategory { FLOOR, WALL, DESK }`
  - `data class Furniture(val id: String, val name: String, val category: DecorCategory, val price: Int)`
  - `data class Slot(val id: String, val category: DecorCategory)`
  - `object RoomCatalog` with `val furniture: List<Furniture>`, `val slots: List<Slot>`, `fun byId(id: String): Furniture?`, `fun slotsFor(category: DecorCategory): List<Slot>`

- [ ] **Step 1: 添加 junit 测试依赖**

In `app/build.gradle.kts`, inside `dependencies { ... }`, add:
```kotlin
    testImplementation("junit:junit:4.13.2")
```

- [ ] **Step 2: Write the failing test**

Create `app/src/test/java/com/investgarden/investgarden/logic/RoomCatalogTest.kt`:
```kotlin
package com.investgarden.investgarden.logic

import org.junit.Assert.*
import org.junit.Test

class RoomCatalogTest {
    @Test
    fun `catalog has 12 furniture across 3 categories`() {
        assertEquals(12, RoomCatalog.furniture.size)
        assertEquals(5, RoomCatalog.furniture.count { it.category == DecorCategory.FLOOR })
        assertEquals(3, RoomCatalog.furniture.count { it.category == DecorCategory.WALL })
        assertEquals(4, RoomCatalog.furniture.count { it.category == DecorCategory.DESK })
    }

    @Test
    fun `catalog has 9 slots and lookup works`() {
        assertEquals(9, RoomCatalog.slots.size)
        assertEquals(4, RoomCatalog.slotsFor(DecorCategory.FLOOR).size)
        assertEquals(3, RoomCatalog.slotsFor(DecorCategory.WALL).size)
        assertEquals(2, RoomCatalog.slotsFor(DecorCategory.DESK).size)
        assertEquals("圆地毯", RoomCatalog.byId("rug")?.name)
        assertNull(RoomCatalog.byId("not_exist"))
    }

    @Test
    fun `every furniture id is unique`() {
        val ids = RoomCatalog.furniture.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }
}
```

- [ ] **Step 3: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "*RoomCatalogTest" --no-daemon`
Expected: FAIL — 类不存在

- [ ] **Step 4: Write minimal implementation**

Create `app/src/main/java/com/investgarden/investgarden/logic/RoomCatalog.kt`:
```kotlin
package com.investgarden.investgarden.logic

enum class DecorCategory { FLOOR, WALL, DESK }

data class Furniture(val id: String, val name: String, val category: DecorCategory, val price: Int)

data class Slot(val id: String, val category: DecorCategory)

object RoomCatalog {
    val furniture: List<Furniture> = listOf(
        Furniture("rug", "圆地毯", DecorCategory.FLOOR, 10),
        Furniture("sofa", "双人沙发", DecorCategory.FLOOR, 30),
        Furniture("bookshelf", "书架", DecorCategory.FLOOR, 45),
        Furniture("plant_tall", "高盆栽", DecorCategory.FLOOR, 20),
        Furniture("floor_lamp", "落地灯", DecorCategory.FLOOR, 25),
        Furniture("painting_sun", "太阳挂画", DecorCategory.WALL, 15),
        Furniture("clock", "挂钟", DecorCategory.WALL, 20),
        Furniture("window_flowers", "花窗", DecorCategory.WALL, 35),
        Furniture("desk_lamp", "台灯", DecorCategory.DESK, 18),
        Furniture("vase", "花瓶", DecorCategory.DESK, 12),
        Furniture("books", "书堆", DecorCategory.DESK, 8),
        Furniture("mug", "咖啡杯", DecorCategory.DESK, 6),
    )

    val slots: List<Slot> = listOf(
        Slot("floor_1", DecorCategory.FLOOR), Slot("floor_2", DecorCategory.FLOOR),
        Slot("floor_3", DecorCategory.FLOOR), Slot("floor_4", DecorCategory.FLOOR),
        Slot("wall_1", DecorCategory.WALL), Slot("wall_2", DecorCategory.WALL),
        Slot("wall_3", DecorCategory.WALL),
        Slot("desk_1", DecorCategory.DESK), Slot("desk_2", DecorCategory.DESK),
    )

    fun byId(id: String): Furniture? = furniture.firstOrNull { it.id == id }
    fun slotsFor(category: DecorCategory): List<Slot> = slots.filter { it.category == category }
}
```

- [ ] **Step 5: Run test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "*RoomCatalogTest" --no-daemon`
Expected: PASS (3 tests)

- [ ] **Step 6: Commit**

```bash
git add app/build.gradle.kts app/src/main/java/com/investgarden/investgarden/logic/RoomCatalog.kt app/src/test/java/com/investgarden/investgarden/logic/RoomCatalogTest.kt
git commit -m "feat: 家具目录与摆位定义 + junit 依赖"
```

---

### Task 2: 装扮数据持久化

**Files:**
- Modify: `app/src/main/java/com/investgarden/investgarden/data/Storage.kt`（新增两个属性与 key）

**Interfaces:**
- Consumes: `org.json.JSONArray`, `JSONObject`（Android 运行时自带）
- Produces:
  - `var Storage.decor: Set<String>`（已购家具 ID 集合）
  - `var Storage.layout: Map<String, String>`（摆位 ID → 家具 ID）
  - `object DecorCodec`（纯 Kotlin 字符串编解码，无 Android 依赖，供 JVM 单元测试）

- [ ] **Step 1: Write the failing test**

Create `app/src/test/java/com/investgarden/investgarden/data/DecorCodecTest.kt`（纯 Kotlin 编解码，不依赖 org.json）：
```kotlin
package com.investgarden.investgarden.data

import org.junit.Assert.*
import org.junit.Test

class DecorCodecTest {
    @Test
    fun `decor round trip`() {
        val encoded = DecorCodec.encodeDecor(setOf("rug", "sofa"))
        assertEquals(setOf("rug", "sofa"), DecorCodec.decodeDecor(encoded))
    }

    @Test
    fun `layout round trip`() {
        val encoded = DecorCodec.encodeLayout(mapOf("floor_1" to "rug", "wall_2" to "clock"))
        assertEquals(mapOf("floor_1" to "rug", "wall_2" to "clock"), DecorCodec.decodeLayout(encoded))
    }

    @Test
    fun `malformed input yields empty`() {
        assertEquals(emptySet<String>(), DecorCodec.decodeDecor("not-json"))
        assertEquals(emptyMap<String, String>(), DecorCodec.decodeLayout("not-json"))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "*DecorCodecTest" --no-daemon`
Expected: FAIL — DecorCodec 不存在

- [ ] **Step 3: Write minimal implementation**

Create `app/src/main/java/com/investgarden/investgarden/data/DecorCodec.kt`:
```kotlin
package com.investgarden.investgarden.data

/** 装扮数据的纯字符串编解码，无 Android / org.json 依赖，便于 JVM 单元测试 */
object DecorCodec {
    fun encodeDecor(ids: Set<String>): String = ids.sorted().joinToString(",") { it.replace(",", "") }
    fun decodeDecor(raw: String?): Set<String> =
        if (raw.isNullOrBlank()) emptySet() else raw.split(",").filter { it.isNotBlank() }.toSet()

    fun encodeLayout(map: Map<String, String>): String =
        map.entries.sortedBy { it.key }.joinToString(",") { "${it.key}=${it.value}" }
    fun decodeLayout(raw: String?): Map<String, String> =
        if (raw.isNullOrBlank()) emptyMap()
        else raw.split(",").mapNotNull { part ->
            val idx = part.indexOf('=')
            if (idx > 0) part.substring(0, idx) to part.substring(idx + 1) else null
        }.toMap()
}
```
（说明：这里刻意用简单的逗号分隔而非 JSON，避免 `org.json` 在 JVM 单元测试环境缺失的问题；格式稳定、可读，数据量极小。）

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests "*DecorCodecTest" --no-daemon`
Expected: PASS (3 tests)

- [ ] **Step 5: Write the Storage implementation**

In `Storage.kt`, add before `companion object`:
```kotlin
    var decor: Set<String>
        get() = DecorCodec.decodeDecor(prefs.getString(KEY_DECOR, null))
        set(value) { prefs.edit().putString(KEY_DECOR, DecorCodec.encodeDecor(value)).apply() }

    var layout: Map<String, String>
        get() = DecorCodec.decodeLayout(prefs.getString(KEY_LAYOUT, null))
        set(value) { prefs.edit().putString(KEY_LAYOUT, DecorCodec.encodeLayout(value)).apply() }
```

In `companion object`, add:
```kotlin
        private const val KEY_DECOR = "ig_native_decor"
        private const val KEY_LAYOUT = "ig_native_layout"
```

- [ ] **Step 6: Run all tests to verify they pass**

Run: `./gradlew testDebugUnitTest --no-daemon`
Expected: PASS (RoomCatalog 3 + DecorCodec 3 = 6 tests)

- [ ] **Step 7: Commit**

```bash
git add app/src/main/java/com/investgarden/investgarden/data/Storage.kt app/src/main/java/com/investgarden/investgarden/data/DecorCodec.kt app/src/test/java/com/investgarden/investgarden/data/DecorCodecTest.kt
git commit -m "feat: 装扮数据持久化"
```

---

### Task 3: 装扮业务逻辑（AppState）

**Files:**
- Modify: `app/src/main/java/com/investgarden/investgarden/state/AppState.kt`

**Interfaces:**
- Consumes: `Storage.decor`, `Storage.layout`, `RoomCatalog.byId`, `RoomCatalog.slotsFor`, `Profile.coins`
- Produces:
  - `val decor: StateFlow<Set<String>>`
  - `val layout: StateFlow<Map<String, String>>`
  - `fun buyFurniture(id: String): BuyResult`
  - `fun placeOwnedFurniture(id: String): Boolean`
  - `fun moveFurniture(fromSlot: String, toSlot: String): Boolean`
  - `fun removeFurniture(slot: String): Boolean`
  - `data class BuyResult(val ok: Boolean, val message: String)`（在 AppState.kt 顶层定义）

- [ ] **Step 1: Write the failing test**

Create `app/src/test/java/com/investgarden/investgarden/logic/RoomLogicTest.kt`（把纯决策逻辑抽到 `logic/RoomRules.kt` 以便测试，AppState 调用它）：
```kotlin
package com.investgarden.investgarden.logic

import org.junit.Assert.*
import org.junit.Test

class RoomRulesTest {
    @Test
    fun `first empty slot for category is returned`() {
        val layout = mapOf("floor_1" to "rug")
        assertEquals("floor_2", RoomRules.firstEmptySlot(DecorCategory.FLOOR, layout))
    }

    @Test
    fun `null when category full`() {
        val layout = mapOf(
            "wall_1" to "clock", "wall_2" to "painting_sun", "wall_3" to "window_flowers"
        )
        assertNull(RoomRules.firstEmptySlot(DecorCategory.WALL, layout))
    }

    @Test
    fun `move only within same category`() {
        assertFalse(RoomRules.canMove("floor_1", "wall_1"))
        assertTrue(RoomRules.canMove("floor_1", "floor_3"))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "*RoomRulesTest" --no-daemon`
Expected: FAIL — RoomRules 不存在

- [ ] **Step 3: Write minimal implementation**

Create `app/src/main/java/com/investgarden/investgarden/logic/RoomRules.kt`:
```kotlin
package com.investgarden.investgarden.logic

object RoomRules {
    fun firstEmptySlot(category: DecorCategory, layout: Map<String, String>): String? =
        RoomCatalog.slotsFor(category).firstOrNull { it.id !in layout }?.id

    fun canMove(fromSlot: String, toSlot: String): Boolean {
        val a = RoomCatalog.slots.firstOrNull { it.id == fromSlot } ?: return false
        val b = RoomCatalog.slots.firstOrNull { it.id == toSlot } ?: return false
        return a.category == b.category
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "*RoomRulesTest" --no-daemon`
Expected: PASS (3 tests)

- [ ] **Step 5: 实现 AppState 装扮逻辑**

In `AppState.kt`, add顶层:
```kotlin
data class BuyResult(val ok: Boolean, val message: String)
```

Add fields near other StateFlows:
```kotlin
    private val _decor = MutableStateFlow(storage.decor)
    val decor: StateFlow<Set<String>> = _decor.asStateFlow()
    private val _layout = MutableStateFlow(storage.layout)
    val layout: StateFlow<Map<String, String>> = _layout.asStateFlow()

    init {
        if (_decor.value.isEmpty()) {
            _decor.value = setOf("rug")
            _layout.value = mapOf("floor_1" to "rug")
            storage.decor = _decor.value
            storage.layout = _layout.value
        }
    }
```

Add methods:
```kotlin
    fun buyFurniture(id: String): BuyResult {
        val item = RoomCatalog.byId(id) ?: return BuyResult(false, "家具不存在")
        if (id in _decor.value) return BuyResult(false, "已经拥有这件家具")
        if (_profile.value.coins < item.price) return BuyResult(false, "金币不够，继续记录攒金币吧")
        val slot = RoomRules.firstEmptySlot(item.category, _layout.value)
            ?: return BuyResult(false, "该类摆位已满，先移除一件吧")
        val p = _profile.value.copy(coins = _profile.value.coins - item.price)
        _profile.value = p
        storage.profile = p
        _decor.value = _decor.value + id
        _layout.value = _layout.value + (slot to id)
        storage.decor = _decor.value
        storage.layout = _layout.value
        return BuyResult(true, "买到了${item.name}，已摆进小屋")
    }

    fun placeOwnedFurniture(id: String): Boolean {
        val item = RoomCatalog.byId(id) ?: return false
        if (id !in _decor.value) return false
        if (_layout.value.values.contains(id)) return false
        val slot = RoomRules.firstEmptySlot(item.category, _layout.value) ?: return false
        _layout.value = _layout.value + (slot to id)
        storage.layout = _layout.value
        return true
    }

    fun moveFurniture(fromSlot: String, toSlot: String): Boolean {
        if (!RoomRules.canMove(fromSlot, toSlot)) return false
        val id = _layout.value[fromSlot] ?: return false
        if (toSlot in _layout.value) return false
        val next = _layout.value.toMutableMap().apply {
            remove(fromSlot)
            put(toSlot, id)
        }
        _layout.value = next
        storage.layout = next
        return true
    }

    fun removeFurniture(slot: String): Boolean {
        if (slot !in _layout.value) return false
        val next = _layout.value.toMutableMap().apply { remove(slot) }
        _layout.value = next
        storage.layout = next
        return true
    }
```

Add imports:
```kotlin
import com.investgarden.investgarden.logic.RoomCatalog
import com.investgarden.investgarden.logic.RoomRules
```

- [ ] **Step 6: Build to verify compilation**

Run: `./gradlew assembleDebug --no-daemon`
Expected: BUILD SUCCESSFUL

- [ ] **Step 7: Commit**

```bash
git add app/src/main/java/com/investgarden/investgarden/logic/RoomRules.kt app/src/main/java/com/investgarden/investgarden/state/AppState.kt app/src/test/java/com/investgarden/investgarden/logic/RoomRulesTest.kt
git commit -m "feat: 装扮业务逻辑与首次赠送"
```

---

### Task 4: 今日页与庆祝层移除小狗

**Files:**
- Modify: `app/src/main/java/com/investgarden/investgarden/ui/pages/TodayPage.kt`
- Modify: `app/src/main/java/com/investgarden/investgarden/ui/components/CelebrationOverlay.kt`
- Delete: `app/src/main/java/com/investgarden/investgarden/ui/components/PetDog.kt`（确认无其他引用后删除；Task 4 完成后全项目不应再有小狗绘制代码）

**Interfaces:**
- Consumes: `RecordResult`, `AppState`
- Produces: 无新接口；UI 变化

- [ ] **Step 1: 移除今日页小狗花园卡片与相关 imports**

In `TodayPage.kt`:
- 删除 `val mood = ...` 行
- 删除 `// 小狗花园` 整块（从 `ClayCard(raised = true) {` 到对应 `}` 结束，约原 line 94–143）
- 删除 imports：`Brush`, `PetDog`, `DogMood`, `Icons.Filled.WbSunny`, `Icons.Filled.Cloud`, `Icons.Rounded.Eco`（标题图标改为 `Icons.Filled.Eco` 或保留一个已有的 `Eco`；若用 `Icons.Filled.Eco` 则 import 改为它）
- 标题 `PageTitle("今日花园", ...)` 改为 `PageTitle("今日记录", Icons.Filled.Eco)`（如 Material Icons 无 `Filled.Eco`，用 `Icons.Filled.EditNote`，该文件已有 import）
- 完成按钮 icon 从 `Icons.Filled.Pets` 改为 `Icons.Filled.Add`（import `androidx.compose.material.icons.filled.Add`）
- 已投喂提示文案「今日已投喂 N 次 · 还可以继续记」保留（与宠物无关）

- [ ] **Step 2: 移除庆祝层的小狗与爪印粒子**

In `CelebrationOverlay.kt`:
- 删除 PetDog 显示（`PetDog(modifier = Modifier.size(96.dp), mood = DogMood.Happy)` 及前后 Spacer）
- 删除爪印粒子整块（`val particles = ...` 及 `particles.forEach { ... }`）
- 删除 imports：`PetDog`, `DogMood`, `Particle` data class、`cos`, `sin`, `Random`, `graphicsLayer`, `RoundedCornerShape`（仍被光晕用则保留）、`Spacer`（仍被布局用则保留）
- 文案从「投喂完成」改为「记录完成」：
```kotlin
if (result.todayCount > 1) "第 ${result.todayCount} 次记录完成！" else "今天也记过啦！"
```
- 保留：+经验/+金币/连续天数飘字、升级光晕、温暖文案

- [ ] **Step 3: 确认无 PetDog 引用后删除绘制文件**

Run: `grep -r "PetDog\|DogMood" app/src/main/java`
Expected: 只在 `PetDog.kt` 自身出现（Task 4 Step 1–2 已从其他文件移除引用）
然后删除 `app/src/main/java/com/investgarden/investgarden/ui/components/PetDog.kt`

- [ ] **Step 4: Build to verify compilation and no unresolved references**

Run: `./gradlew assembleDebug --no-daemon`
Expected: BUILD SUCCESSFUL，无 unresolved reference

- [ ] **Step 5: Commit**

```bash
git add -A app/src/main/java/com/investgarden/investgarden/ui/pages/TodayPage.kt app/src/main/java/com/investgarden/investgarden/ui/components/CelebrationOverlay.kt app/src/main/java/com/investgarden/investgarden/ui/components/PetDog.kt
git commit -m "feat: 今日页与庆祝层移除小狗"
```

---

### Task 5: 小屋页 UI（Canvas 场景 + 商店）

**Files:**
- Create: `app/src/main/java/com/investgarden/investgarden/ui/pages/RoomPage.kt`
- Create: `app/src/main/java/com/investgarden/investgarden/ui/components/RoomCanvas.kt`

**Interfaces:**
- Consumes: `AppState.decor`, `AppState.layout`, `AppState.buyFurniture`, `AppState.placeOwnedFurniture`, `AppState.moveFurniture`, `AppState.removeFurniture`, `RoomCatalog.furniture`, `RoomCatalog.slotsFor`, `DecorCategory`, `Furniture`, `ClayCard`, `ClayChip`, `PageTitle`, `LocalPalette`
- Produces: `fun RoomPage(state: AppState, snackbar: SnackbarHostState)`（由 MainScreen 调用）

- [ ] **Step 1: 绘制房间与家具 Canvas**

Create `ui/components/RoomCanvas.kt`：
```kotlin
package com.investgarden.investgarden.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.investgarden.investgarden.logic.RoomCatalog
import com.investgarden.investgarden.ui.theme.LocalPalette

/** 房间场景：墙面/地板/窗户/桌子底图 + 已摆放家具（Canvas 自绘） */
@Composable
fun RoomCanvas(
    layout: Map<String, String>,
    selectedSlot: String?,
    onSlotClick: (String) -> Unit,
    onSlotLongClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(260.dp)
    ) {
        val w = size.width
        val h = size.height
        // 背景：上半墙面 + 下半地板
        drawRect(color = if (p.bg == Color(0xFFFFFBEB)) Color(0xFFFFF3CF) else Color(0xFF3A3021), topLeft = Offset.Zero, size = androidx.compose.ui.geometry.Size(w, h * 0.72f))
        drawRect(color = if (p.bg == Color(0xFFFFFBEB)) Color(0xFFE8C9A0) else Color(0xFF2B2620), topLeft = Offset(0f, h * 0.72f), size = androidx.compose.ui.geometry.Size(w, h * 0.28f))
        // 窗户（左上）
        drawRect(color = Color(0xFFBFD8E8), topLeft = Offset(w * 0.08f, h * 0.12f), size = androidx.compose.ui.geometry.Size(w * 0.22f, h * 0.26f))
        // 桌子（右下）
        drawRect(color = Color(0xFFB4794E), topLeft = Offset(w * 0.62f, h * 0.52f), size = androidx.compose.ui.geometry.Size(w * 0.3f, h * 0.06f))
        drawRect(color = Color(0xFF9C6842), topLeft = Offset(w * 0.64f, h * 0.58f), size = androidx.compose.ui.geometry.Size(w * 0.026f, h * 0.16f))
        drawRect(color = Color(0xFF9C6842), topLeft = Offset(w * 0.85f, h * 0.58f), size = androidx.compose.ui.geometry.Size(w * 0.026f, h * 0.16f))

        // 摆位
        val positions = slotPositions(w, h)
        RoomCatalog.slots.forEach { slot ->
            val pos = positions.getValue(slot.id)
            val furnitureId = layout[slot.id]
            val isSelected = slot.id == selectedSlot
            // 摆位底板（虚化提示）
            drawCircle(
                color = if (isSelected) p.primary.copy(alpha = 0.45f) else Color(0x22000000),
                radius = if (furnitureId == null) 26f else 30f,
                center = pos,
            )
            if (furnitureId != null) drawFurniture(this, furnitureId, pos, p.primary)
        }
    }
}

/** 摆位坐标，RoomCanvas 绘制与 RoomPage 点击检测共用，确保一致 */
fun slotPositions(w: Float, h: Float): Map<String, Offset> = mapOf(
    "floor_1" to Offset(w * 0.16f, h * 0.80f),
    "floor_2" to Offset(w * 0.38f, h * 0.80f),
    "floor_3" to Offset(w * 0.60f, h * 0.80f),
    "floor_4" to Offset(w * 0.84f, h * 0.80f),
    "wall_1" to Offset(w * 0.20f, h * 0.30f),
    "wall_2" to Offset(w * 0.50f, h * 0.30f),
    "wall_3" to Offset(w * 0.80f, h * 0.30f),
    "desk_1" to Offset(w * 0.68f, h * 0.49f),
    "desk_2" to Offset(w * 0.84f, h * 0.49f),
)

private fun drawFurniture(scope: DrawScope, id: String, center: Offset, accent: Color) {
    with(scope) {
        when (id) {
            "rug" -> drawOval(Color(0xFFF2A65A), topLeft = Offset(center.x - 44f, center.y - 14f), size = androidx.compose.ui.geometry.Size(88f, 28f))
            "sofa" -> {
                drawRoundRect(Color(0xFF8FB996), topLeft = Offset(center.x - 48f, center.y - 26f), size = androidx.compose.ui.geometry.Size(96f, 46f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f))
                drawRoundRect(Color(0xFF79A882), topLeft = Offset(center.x - 48f, center.y - 8f), size = androidx.compose.ui.geometry.Size(96f, 28f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f))
            }
            "bookshelf" -> {
                drawRect(Color(0xFFB4794E), topLeft = Offset(center.x - 30f, center.y - 52f), size = androidx.compose.ui.geometry.Size(60f, 84f))
                drawLine(Color(0xFF8C5A38), start = Offset(center.x - 30f, center.y - 26f), end = Offset(center.x + 30f, center.y - 26f), strokeWidth = 3f)
                drawLine(Color(0xFF8C5A38), start = Offset(center.x - 30f, center.y), end = Offset(center.x + 30f, center.y), strokeWidth = 3f)
            }
            "plant_tall" -> {
                drawRect(Color(0xFFC97B5A), topLeft = Offset(center.x - 14f, center.y - 6f), size = androidx.compose.ui.geometry.Size(28f, 30f))
                drawCircle(Color(0xFF5FA36B), radius = 22f, center = Offset(center.x, center.y - 26f))
                drawCircle(Color(0xFF74B87D), radius = 14f, center = Offset(center.x - 10f, center.y - 38f))
            }
            "floor_lamp" -> {
                drawLine(Color(0xFF8C5A38), start = Offset(center.x, center.y), end = Offset(center.x, center.y - 52f), strokeWidth = 4f)
                drawCircle(Color(0xFFFFD97A), radius = 16f, center = Offset(center.x, center.y - 56f))
            }
            "painting_sun" -> {
                drawRect(Color(0xFFFFFFFF), topLeft = Offset(center.x - 28f, center.y - 22f), size = androidx.compose.ui.geometry.Size(56f, 44f))
                drawCircle(Color(0xFFFBBF24), radius = 10f, center = center)
            }
            "clock" -> {
                drawCircle(Color(0xFFFFFFFF), radius = 20f, center = center)
                drawCircle(accent, radius = 16f, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f))
                drawLine(accent, start = center, end = Offset(center.x, center.y - 12f), strokeWidth = 2f)
            }
            "window_flowers" -> {
                drawRect(Color(0xFF8AB4D4), topLeft = Offset(center.x - 26f, center.y - 20f), size = androidx.compose.ui.geometry.Size(52f, 40f))
                drawCircle(Color(0xFFF472B6), radius = 6f, center = Offset(center.x - 12f, center.y - 8f))
                drawCircle(Color(0xFFFBBF24), radius = 6f, center = Offset(center.x + 12f, center.y + 6f))
            }
            "desk_lamp" -> {
                drawLine(Color(0xFF8C5A38), start = Offset(center.x, center.y), end = Offset(center.x, center.y - 24f), strokeWidth = 3f)
                drawCircle(Color(0xFFFFD97A), radius = 10f, center = Offset(center.x, center.y - 28f))
            }
            "vase" -> {
                drawRoundRect(Color(0xFF7DB6C7), topLeft = Offset(center.x - 10f, center.y - 12f), size = androidx.compose.ui.geometry.Size(20f, 26f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f))
                drawCircle(Color(0xFFF472B6), radius = 7f, center = Offset(center.x, center.y - 20f))
            }
            "books" -> {
                drawRect(Color(0xFFE07A5F), topLeft = Offset(center.x - 20f, center.y - 4f), size = androidx.compose.ui.geometry.Size(40f, 8f))
                drawRect(Color(0xFF81B29A), topLeft = Offset(center.x - 16f, center.y - 12f), size = androidx.compose.ui.geometry.Size(36f, 8f))
            }
            "mug" -> {
                drawRoundRect(Color(0xFFFFFFFF), topLeft = Offset(center.x - 12f, center.y - 10f), size = androidx.compose.ui.geometry.Size(24f, 20f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(5f, 5f))
                drawArc(Color(0xFFFFFFFF), 270f, 180f, false, topLeft = Offset(center.x + 8f, center.y - 8f), size = androidx.compose.ui.geometry.Size(14f, 14f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f))
            }
        }
    }
}
```

Add click/long-click handling in RoomPage (Canvas 本身不带手势，用一个覆盖层 `Box` + `pointerInput` 根据点击坐标找最近摆位):
```kotlin
// in RoomPage, wrap RoomCanvas in Box with pointerInput:
Box(
    modifier = Modifier
        .fillMaxWidth()
        .height(260.dp)
        .pointerInput(Unit) {
            detectTapGestures(
                onTap = { offset ->
                    val slot = nearestSlot(offset, size.width.toFloat(), size.height.toFloat())
                    if (slot != null) onSlotClick(slot)
                },
                onLongPress = { offset ->
                    val slot = nearestSlot(offset, size.width.toFloat(), size.height.toFloat())
                    if (slot != null) onSlotLongClick(slot)
                },
            )
        }
) { RoomCanvas(...) }
```
where `nearestSlot` uses the shared `slotPositions(w, h)` from RoomCanvas.kt:
```kotlin
private fun nearestSlot(offset: androidx.compose.ui.geometry.Offset, w: Float, h: Float): String? =
    slotPositions(w, h).minByOrNull { (_, pos) ->
        (pos.x - offset.x) * (pos.x - offset.x) + (pos.y - offset.y) * (pos.y - offset.y)
    }?.key
```
（返回最近摆位；点击空白处也可能命中最近摆位，这在固定摆位设计中可接受。）

- [ ] **Step 2: 实现小屋页**

Create `ui/pages/RoomPage.kt`:
```kotlin
package com.investgarden.investgarden.ui.pages

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.investgarden.investgarden.logic.DecorCategory
import com.investgarden.investgarden.logic.RoomCatalog
import com.investgarden.investgarden.state.AppState
import com.investgarden.investgarden.state.BuyResult
import com.investgarden.investgarden.ui.components.ClayCard
import com.investgarden.investgarden.ui.components.ClayChip
import com.investgarden.investgarden.ui.components.PageTitle
import com.investgarden.investgarden.ui.components.RoomCanvas
import com.investgarden.investgarden.ui.theme.LocalPalette
import kotlinx.coroutines.launch

@Composable
fun RoomPage(state: AppState, snackbar: SnackbarHostState) {
    val p = LocalPalette.current
    val profile by state.profile.collectAsState()
    val decor by state.decor.collectAsState()
    val layout by state.layout.collectAsState()
    var category by remember { mutableStateOf(DecorCategory.FLOOR) }
    var selectedSlot by remember { mutableStateOf<String?>(null) }
    var movingFrom by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun notify(msg: String) { scope.launch { snackbar.showSnackbar(msg) } }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PageTitle("我的小屋", Icons.Filled.Weekend)
        Spacer(Modifier.height(8.dp))
        ClayChip("${profile.coins} 金币", icon = Icons.Filled.MonetizationOn, tint = p.green)
        Spacer(Modifier.height(12.dp))

        ClayCard(raised = true) {
            Column(Modifier.padding(8.dp)) {
                RoomCanvas(
                    layout = layout,
                    selectedSlot = selectedSlot ?: movingFrom,
                    onSlotClick = { slot ->
                        if (movingFrom != null) {
                            if (state.moveFurniture(movingFrom!!, slot)) {
                                notify("已换位")
                                movingFrom = null
                            } else notify("只能换到同类摆位，且目标不能已有家具")
                        } else {
                            selectedSlot = if (selectedSlot == slot) null else slot
                        }
                    },
                    onSlotLongClick = { slot ->
                        if (layout.containsKey(slot)) {
                            movingFrom = slot
                            selectedSlot = null
                            notify("点同类空位完成换位")
                        }
                    },
                    modifier = Modifier.padding(4.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        if (selectedSlot != null && layout.containsKey(selectedSlot!!)) {
            val id = layout[selectedSlot!!]!!
            Button(
                onClick = { state.removeFurniture(selectedSlot!!); selectedSlot = null; notify("已收起（不退金币）") },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = p.primary),
            ) { Text("收起 ${RoomCatalog.byId(id)?.name ?: id}") }
            Spacer(Modifier.height(8.dp))
        }

        Text("家具商店", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = p.ink,
            modifier = Modifier.align(Alignment.Start))
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DecorCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat; selectedSlot = null; movingFrom = null },
                    label = { Text(when (cat) { DecorCategory.FLOOR -> "地面"; DecorCategory.WALL -> "墙面"; DecorCategory.DESK -> "桌面" }) },
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(horizontal = 2.dp)) {
            items(RoomCatalog.furniture.filter { it.category == category }) { item ->
                val owned = item.id in decor
                val placed = layout.values.contains(item.id)
                Card(
                    modifier = Modifier.width(132.dp).clickable {
                        when {
                            !owned -> notify(state.buyFurniture(item.id).message)
                            !placed -> if (state.placeOwnedFurniture(item.id)) notify("已摆放${item.name}") else notify("该类摆位已满")
                            else -> notify("已摆在小屋里")
                        }
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = p.muted),
                ) {
                    Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(item.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.ink)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (!owned) "${item.price} 金币" else if (placed) "已摆放" else "放置",
                            fontSize = 12.sp,
                            color = if (!owned && profile.coins < item.price) Color(0xFFDC2626) else p.primary,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
```

- [ ] **Step 3: Build to verify compilation**

Run: `./gradlew assembleDebug --no-daemon`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/investgarden/investgarden/ui/components/RoomCanvas.kt app/src/main/java/com/investgarden/investgarden/ui/pages/RoomPage.kt
git commit -m "feat: 小屋页面 Canvas 场景与家具商店"
```

---

### Task 6: 接入第 5 个 tab 与收尾验证

**Files:**
- Modify: `app/src/main/java/com/investgarden/investgarden/ui/MainScreen.kt`
- Modify: `app/build.gradle.kts`（版本号）

**Interfaces:**
- Consumes: `RoomPage(state, snackbar)`, `RecordResult`
- Produces: 5-tab 导航

- [ ] **Step 1: MainScreen 加入小屋 tab**

In `MainScreen.kt`:
- add import `androidx.compose.material.icons.filled.Weekend` and `com.investgarden.investgarden.ui.pages.RoomPage`
- `tabs` list 改为:
```kotlin
    val tabs = listOf(
        Tab("今日", Icons.Filled.Home),
        Tab("统计", Icons.Filled.BarChart),
        Tab("成就", Icons.Filled.EmojiEvents),
        Tab("小屋", Icons.Filled.Weekend),
        Tab("我的", Icons.Filled.Settings),
    )
```
- `when (tab)` 改为:
```kotlin
                when (tab) {
                    0 -> TodayPage(state, onCelebrate = { celebration = it })
                    1 -> StatsPage(state)
                    2 -> AchievementsPage(state)
                    3 -> RoomPage(state, snackbar)
                    4 -> ProfilePage(state, snackbar)
                }
```

- [ ] **Step 2: 版本号升到 2.0.5（仅改本地，不发布）**

In `app/build.gradle.kts`:
```
        versionCode = 9
        versionName = "2.0.5"
```
In `UpdateService.kt`:
```
        const val APP_VERSION = "2.0.5"
```

- [ ] **Step 3: 全量验证**

Run: `./gradlew testDebugUnitTest assembleDebug assembleRelease --no-daemon`
Expected: 全部通过，R8 release APK 生成

- [ ] **Step 4: 模拟器验证（雷电 emulator-5556）**

使用 `E:\leidian\LDPlayer14\adb.exe`：
```
adb -s emulator-5556 install -r app\build\outputs\apk\debug\app-debug.apk
adb -s emulator-5556 shell am force-stop com.investgarden.investgarden
adb -s emulator-5556 shell am start -n com.investgarden.investgarden/.MainActivity
```
逐项截图确认：
1. 5 个 tab 都显示，小屋 tab 进入后房间渲染正常（含赠送的圆地毯）
2. 今日页：无小狗、无资产显示、盈亏提示为 `+ 输入盈亏`
3. 今日页记一笔 → 庆祝层无小狗/爪印，文案为「记录完成」，金币 +5
4. 小屋页买一件便宜家具（咖啡杯 6 金币）→ 房间出现该家具；金币扣除
5. 长按家具 → 点同类空位换位成功；点收起后消失（金币不退）
6. 杀进程重启 → 已购家具与摆位保留
7. 深色模式下房间与商店可读

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/investgarden/investgarden/ui/MainScreen.kt app/build.gradle.kts app/src/main/java/com/investgarden/investgarden/data/UpdateService.kt
git commit -m "feat: 接入小屋 tab，版本 2.0.5"
```

- [ ] **Step 6: 不发布，告知用户验证结果，等待发版决定**
