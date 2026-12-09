package com.class1c.smilecare.features.lucky.presentation

sealed interface LuckyDrawEvent {
    data object Refresh : LuckyDrawEvent
    data object AddWinner : LuckyDrawEvent
    data object RemoveWinner : LuckyDrawEvent
    data object ShowConfirm : LuckyDrawEvent
    data object DismissConfirm : LuckyDrawEvent
    data class UpdatePassword(val value: String) : LuckyDrawEvent
    data object ConfirmDraw : LuckyDrawEvent
}
