package com.class1c.smilecare.data.repository

import com.class1c.smilecare.data.mapper.toDomain
import com.class1c.smilecare.data.remote.row.LoyaltyEntryRow
import com.class1c.smilecare.data.remote.row.LoyaltyWinRow
import com.class1c.smilecare.data.remote.row.LuckyDrawRow
import com.class1c.smilecare.domain.model.LoyaltyEntry
import com.class1c.smilecare.domain.model.LoyaltyWin
import com.class1c.smilecare.domain.model.LuckyDraw
import com.class1c.smilecare.domain.repository.LuckyDrawRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Supabase implementation for the lucky draw tables.
 * Reads from the tables, the draw only runs through the run_lucky_draw db function.
 */
@Singleton
class LuckyDrawRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient
) : LuckyDrawRepository {

    override suspend fun countTicketsInPool(): Int = withFriendlyErrors {
        supabase.postgrest.rpc("lucky_pool_size").decodeAs<Int>()
    }

    override suspend fun getDrawForMonth(month: String): LuckyDraw? = withFriendlyErrors {
        supabase.from(DRAWS_TABLE).select {
            filter { eq("draw_month", month) }
        }.decodeSingleOrNull<LuckyDrawRow>()?.toDomain()
    }

    override suspend fun runDraw(winnerCount: Int, runBy: String): String = withFriendlyErrors {
        supabase.postgrest.rpc(
            "run_lucky_draw",
            buildJsonObject {
                put("p_winner_count", winnerCount)
                put("p_run_by", runBy)
            },
        ).decodeAs<String>()
    }

    override suspend fun listWins(): List<LoyaltyWin> = withFriendlyErrors {
        supabase.from(WINS_TABLE).select(Columns.raw(WIN_COLUMNS)) {
            order("win_id", Order.DESCENDING)
        }.decodeList<LoyaltyWinRow>().map { it.toDomain() }
    }

    override suspend fun listWinsForPatient(patientId: String): List<LoyaltyWin> = withFriendlyErrors {
        supabase.from(WINS_TABLE).select(Columns.raw(WIN_COLUMNS)) {
            filter { eq("patient_id", patientId) }
            order("win_id", Order.DESCENDING)
        }.decodeList<LoyaltyWinRow>().map { it.toDomain() }
    }

    override suspend fun listTicketsForPatient(patientId: String): List<LoyaltyEntry> = withFriendlyErrors {
        supabase.from(ENTRIES_TABLE).select {
            filter { eq("patient_id", patientId) }
            order("entry_id", Order.DESCENDING)
        }.decodeList<LoyaltyEntryRow>().map { it.toDomain() }
    }

    private companion object {
        const val WINS_TABLE = "loyalty_wins"
        const val ENTRIES_TABLE = "loyalty_entries"
        const val DRAWS_TABLE = "lucky_draws"

        // patients(users(name)) goes loyalty_wins -> patients -> users to get the patient name
        const val WIN_COLUMNS = "win_id, draw_id, entry_id, patient_id, tier, prize_type, description, " +
            "prize_value, draw_date, expiry_date, redeemed_payment_id, patients(users(name))"
    }
}
