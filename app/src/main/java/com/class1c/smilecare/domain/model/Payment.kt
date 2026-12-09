package com.class1c.smilecare.domain.model

// invoice for one completed appointment. amounts come from the db and can't change
// after it's issued (prices are copied into items so catalogue changes don't affect it)
data class Payment(
    val paymentID: String, // INV00001
    val appointmentID: String,
    val patientID: String,
    val items: List<PaymentItem>,
    val subtotal: Double, // sum of the service prices
    val insuranceDiscount: Double, // 50% of the subtotal if the patient has insurance
    val prizeDiscount: Double, // lucky draw prize, 0 if none was used
    val totalAmount: Double, // subtotal - insuranceDiscount - prizeDiscount, never below 0
    val status: PaymentStatus,
    val method: PaymentMethod?, // null until paid
    val cardLast4: String?, // only the last 4 digits are ever stored
    val issuedAt: String, // ISO date-time from Supabase
    val paidAt: String?,
    val winID: String? = null, // lucky draw prize applied to this invoice

    // not columns of the payments table. joined so screens can show names
    val patientName: String = "",
    val appointmentDate: String = "", // yyyy-MM-dd
)

/** One service on an invoice, with the price copied at the time the invoice was issued. */
data class PaymentItem(
    val serviceID: String?, // null if the service was later removed from the catalogue
    val serviceName: String,
    val price: Double,
)

enum class PaymentMethod {
    CARD,
    CASH,
}

/** Pending until paid. A paid invoice can never change again. */
enum class PaymentStatus {
    PENDING,
    PAID,
}
