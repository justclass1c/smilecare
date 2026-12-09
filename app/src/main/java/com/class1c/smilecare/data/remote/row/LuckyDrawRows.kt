package com.class1c.smilecare.data.remote.row

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// row of loyalty_wins, with the patient name joined in (patients(users(name)))
@Serializable
data class LoyaltyWinRow(
    @SerialName("win_id") val winId: String,
    @SerialName("draw_id") val drawId: String,
    @SerialName("entry_id") val entryId: String,
    @SerialName("patient_id") val patientId: String,
    val tier: String,
    @SerialName("prize_type") val prizeType: String,
    val description: String,
    @SerialName("prize_value") val prizeValue: Double,
    @SerialName("draw_date") val drawDate: String,
    @SerialName("expiry_date") val expiryDate: String,
    @SerialName("redeemed_payment_id") val redeemedPaymentId: String? = null,
    val patients: EmbedAppointmentPerson? = null,
)

// row of loyalty_entries (a ticket)
@Serializable
data class LoyaltyEntryRow(
    @SerialName("entry_id") val entryId: String,
    @SerialName("patient_id") val patientId: String,
    @SerialName("source_id") val sourceId: String,
    @SerialName("earned_at") val earnedAt: String = "",
    val used: Boolean = false,
)

// row of lucky_draws (one per month)
@Serializable
data class LuckyDrawRow(
    @SerialName("draw_id") val drawId: String,
    @SerialName("draw_month") val drawMonth: String,
    @SerialName("winner_count") val winnerCount: Int,
    @SerialName("drawn_at") val drawnAt: String = "",
)
