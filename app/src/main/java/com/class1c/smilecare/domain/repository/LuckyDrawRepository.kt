package com.class1c.smilecare.domain.repository

import com.class1c.smilecare.domain.model.LoyaltyEntry
import com.class1c.smilecare.domain.model.LoyaltyWin
import com.class1c.smilecare.domain.model.LuckyDraw

// lucky draw. the draw itself runs in the db so the app can't pick the winner
interface LuckyDrawRepository {
    // unused tickets of patients that still exist (the pool the draw uses)
    suspend fun countTicketsInPool(): Int

    // month = yyyy-MM-01, null if that month hasn't been drawn yet
    suspend fun getDrawForMonth(month: String): LuckyDraw?

    // returns the new draw ID. runBy = the nurse's user id
    suspend fun runDraw(winnerCount: Int, runBy: String): String

    // nurse sees every win, newest first
    suspend fun listWins(): List<LoyaltyWin>

    suspend fun listWinsForPatient(patientId: String): List<LoyaltyWin>

    suspend fun listTicketsForPatient(patientId: String): List<LoyaltyEntry>
}
