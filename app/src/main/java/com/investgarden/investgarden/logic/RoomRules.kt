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
