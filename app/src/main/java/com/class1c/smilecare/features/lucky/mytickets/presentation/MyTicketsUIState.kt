package com.class1c.smilecare.features.lucky.mytickets.presentation

import com.class1c.smilecare.domain.model.LoyaltyEntry
import com.class1c.smilecare.domain.model.LoyaltyWin

data class MyTicketsUIState(
    val tickets: List<LoyaltyEntry> = emptyList(), // newest first
    val wins: List<LoyaltyWin> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
) {
    // tickets that haven't won yet stay in the pool for the next draws
    val ticketsInPool: Int
        get() = tickets.count { !it.used }
}
