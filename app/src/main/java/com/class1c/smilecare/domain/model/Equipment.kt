package com.class1c.smilecare.domain.model

import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * A physical asset owned by the clinic (e.g. an X-ray machine or dental chair).
 *
 * `maintenanceDate` is stored as an ISO-8601 date (`yyyy-MM-dd`). `status` is
 * derived from that date by [resolveEquipmentStatus]; the saved value is only
 * trusted for the "Under repair" state, which is set while maintenance is in
 * progress.
 */
data class Equipment(
    val equipmentID: String,
    val equipmentName: String,
    val maintenanceDate: String = "",
    val status: String = STATUS_OPERATIONAL,
)

/** The states an asset can be in. */
const val STATUS_OPERATIONAL: String = "Operational"
const val STATUS_DUE_SOON: String = "Due soon"
const val STATUS_OVERDUE: String = "Overdue"
const val STATUS_UNDER_REPAIR: String = "Under repair"

val EQUIPMENT_STATUSES: List<String> = listOf(
    STATUS_OPERATIONAL,
    STATUS_DUE_SOON,
    STATUS_OVERDUE,
    STATUS_UNDER_REPAIR,
)

/** Equipment ids look like `E00001`. */
fun formatEquipmentId(sequence: Int): String = "E%05d".format(sequence)

/**
 * Maintenance is due one month after the equipment is registered (or after the
 * previous maintenance is completed).
 */
fun defaultMaintenanceDate(today: LocalDate = LocalDate.now()): LocalDate =
    today.plusMonths(1)

private val ISO_DATE: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
private val DISPLAY_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy")
private val LEGACY_DISPLAY_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/** Accepts the ISO form used by the database and the legacy `dd/MM/yyyy` form. */
fun parseMaintenanceDate(raw: String): LocalDate? {
    val value = raw.trim()
    if (value.isEmpty()) return null
    return runCatching { LocalDate.parse(value, ISO_DATE) }
        .recoverCatching { LocalDate.parse(value, LEGACY_DISPLAY_DATE) }
        .getOrNull()
}

/** Formats an ISO date for display, leaving unknown values untouched. */
fun formatMaintenanceDate(raw: String): String =
    parseMaintenanceDate(raw)?.format(DISPLAY_DATE) ?: raw

/**
 * Works out the status the system should show.
 *
 * - Under repair while maintenance is being performed.
 * - Overdue once the maintenance date has passed.
 * - Due soon during the week before the maintenance date.
 * - Operational otherwise (including a fresh registration or a completed
 *   maintenance, because the next date is a month away).
 */
fun resolveEquipmentStatus(
    storedStatus: String,
    maintenanceDate: String,
    today: LocalDate = LocalDate.now(),
): String {
    if (storedStatus.equals(STATUS_UNDER_REPAIR, ignoreCase = true)) {
        return STATUS_UNDER_REPAIR
    }

    val dueDate = parseMaintenanceDate(maintenanceDate) ?: return STATUS_OPERATIONAL
    return when {
        dueDate.isBefore(today) -> STATUS_OVERDUE
        !dueDate.isAfter(today.plusDays(7)) -> STATUS_DUE_SOON
        else -> STATUS_OPERATIONAL
    }
}
