package com.class1c.smilecare.data.remote.row

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// payments row together with its items, the appointment date and the patient name (one select)
@Serializable
data class JoinedPaymentRow(
    @SerialName("payment_id") val paymentId: String,
    @SerialName("appointment_id") val appointmentId: String,
    @SerialName("patient_id") val patientId: String,
    val subtotal: Double,
    @SerialName("insurance_discount") val insuranceDiscount: Double = 0.0,
    @SerialName("prize_discount") val prizeDiscount: Double = 0.0,
    @SerialName("total_amount") val totalAmount: Double,
    @SerialName("win_id") val winId: String? = null,
    val status: String = "pending", // pending / paid
    val method: String? = null, // card / cash
    @SerialName("card_last4") val cardLast4: String? = null,
    @SerialName("issued_at") val issuedAt: String = "",
    @SerialName("paid_at") val paidAt: String? = null,

    @SerialName("payment_items") val paymentItems: List<PaymentItemRow> = emptyList(),
    val appointments: EmbedAppointmentDate? = null,
    val patients: EmbedAppointmentPerson? = null,
)

// row of payment_items: the service name and price copied when the invoice was issued
@Serializable
data class PaymentItemRow(
    @SerialName("service_id") val serviceId: String? = null,
    @SerialName("service_name") val serviceName: String,
    val price: Double,
)

// appointments(date)
@Serializable
data class EmbedAppointmentDate(
    val date: String,
)
