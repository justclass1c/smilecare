package com.class1c.smilecare.domain.repository

import com.class1c.smilecare.domain.model.Payment

// invoices. changes go through db functions so the app never sends an amount.
// soft-deleted ones (paid 60+ days ago) are never returned
interface PaymentRepository {
    // nurse sees every invoice
    suspend fun listPayments(): List<Payment>

    suspend fun listPaymentsForPatient(patientId: String): List<Payment>

    suspend fun getPaymentById(paymentId: String): Payment?

    suspend fun getPaymentForAppointment(appointmentId: String): Payment?

    // returns the new invoice ID. winId = lucky draw prize to apply, or null
    suspend fun issueInvoice(appointmentId: String, winId: String?): String

    // the mock gateway approved the card. only the last 4 digits are sent
    suspend fun payByCard(paymentId: String, cardLast4: String)

    // the nurse took the cash at the counter
    suspend fun confirmCashPayment(paymentId: String)
}
