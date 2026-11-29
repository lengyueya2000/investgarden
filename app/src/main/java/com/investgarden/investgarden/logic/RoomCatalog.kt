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
