package com.class1c.smilecare.data.mapper

import com.class1c.smilecare.data.remote.row.LoyaltyEntryRow
import com.class1c.smilecare.data.remote.row.LoyaltyWinRow
import com.class1c.smilecare.data.remote.row.LuckyDrawRow
import com.class1c.smilecare.domain.model.LoyaltyEntry
import com.class1c.smilecare.domain.model.LoyaltyWin
import com.class1c.smilecare.domain.model.LuckyDraw
import com.class1c.smilecare.domain.model.PrizeTier
import com.class1c.smilecare.domain.model.PrizeType

/** Data -> domain mapping for the lucky draw. */
fun LoyaltyWinRow.toDomain(): LoyaltyWin = LoyaltyWin(
    winID = winId,
    drawID = drawId,
    entryID = entryId,
    patientID = patientId,
    tier = PrizeTier.entries.firstOrNull { it.name.equals(tier, ignoreCase = true) } ?: PrizeTier.COMMON,
    type = PrizeType.entries.firstOrNull { it.name.equals(prizeType, ignoreCase = true) }
        ?: PrizeType.DISCOUNT_VOUCHER,
    description = description,
    prizeValue = prizeValue,
    drawDate = drawDate,
    expiryDate = expiryDate,
    redeemedPaymentID = redeemedPaymentId,
    patientName = patients?.users?.name ?: "",
)

fun LoyaltyEntryRow.toDomain(): LoyaltyEntry = LoyaltyEntry(
    entryID = entryId,
    patientID = patientId,
    sourceID = sourceId,
    earnedAt = earnedAt,
    used = used,
)

fun LuckyDrawRow.toDomain(): LuckyDraw = LuckyDraw(
    drawID = drawId,
    drawMonth = drawMonth,
    winnerCount = winnerCount,
    drawnAt = drawnAt,
)
