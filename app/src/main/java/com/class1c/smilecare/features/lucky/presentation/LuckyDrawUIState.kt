package com.class1c.smilecare.features.lucky.presentation

import com.class1c.smilecare.domain.model.LoyaltyWin
import com.class1c.smilecare.domain.model.LuckyDraw
import com.class1c.smilecare.domain.model.LuckyDrawRules

data class LuckyDrawUIState(
    val poolSize: Int = 0, // unused tickets that can still win
    val thisMonthDraw: LuckyDraw? = null, // null = not drawn yet this month
    val wins: List<LoyaltyWin> = emptyList(), // every win, newest first
    val winnerCount: Int = 1,
    val showConfirmDialog: Boolean = false,
    val password: String = "",
    val invalidPassword: String? = null,
    val lastDrawId: String? = null, // the draw that was just run, to show its winners
    val isLoading: Boolean = false,
    val isDrawing: Boolean = false,
    val errorMessage: String? = null,
) {
    val maxWinners: Int
        get() = LuckyDrawRules.maxWinners(poolSize)

    // one draw per month, and there must be tickets
    val canDraw: Boolean
        get() = thisMonthDraw == null && poolSize > 0

    val lastDrawWins: List<LoyaltyWin>
        get() = wins.filter { it.drawID == lastDrawId }
}
