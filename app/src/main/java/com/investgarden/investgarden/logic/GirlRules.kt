package com.investgarden.investgarden.logic

object GirlRules {
    fun expressionFor(hour: Int, recent: String?): String = when (recent) {
        "drink" -> "drink"
        "food" -> "eat"
        else -> if (hour >= 22 || hour <= 6) "sleepy" else "calm"
    }

    fun isRoutineDone(drinks: Int, foods: Int): Boolean = drinks >= 1 && foods >= 1
}
