package com.investgarden.investgarden.logic

enum class TreatCategory { DRINK, FOOD }

data class Treat(val id: String, val name: String, val category: TreatCategory, val price: Int)

object TreatCatalog {
    val items: List<Treat> = listOf(
        Treat("boba", "珍珠奶茶", TreatCategory.DRINK, 8),
        Treat("shake", "草莓奶昔", TreatCategory.DRINK, 10),
        Treat("juice", "鲜橙汁", TreatCategory.DRINK, 9),
        Treat("matcha", "抹茶拿铁", TreatCategory.DRINK, 12),
        Treat("soda", "柠檬气泡", TreatCategory.DRINK, 8),
        Treat("cocoa", "热可可", TreatCategory.DRINK, 11),
        Treat("cake", "草莓蛋糕", TreatCategory.FOOD, 15),
        Treat("donut", "甜甜圈", TreatCategory.FOOD, 12),
        Treat("icecream", "冰淇淋", TreatCategory.FOOD, 10),
        Treat("pudding", "布丁", TreatCategory.FOOD, 9),
        Treat("sandwich", "三明治", TreatCategory.FOOD, 14),
        Treat("cookie", "曲奇", TreatCategory.FOOD, 7),
    )

    fun byId(id: String): Treat? = items.firstOrNull { it.id == id }

    fun byCategory(c: TreatCategory): List<Treat> = items.filter { it.category == c }
}
