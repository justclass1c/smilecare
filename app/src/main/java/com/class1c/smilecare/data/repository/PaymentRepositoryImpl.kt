package com.class1c.smilecare.data.repository

import com.class1c.smilecare.data.mapper.toDomain
import com.class1c.smilecare.data.remote.row.JoinedPaymentRow
import com.class1c.smilecare.domain.model.Payment
import com.class1c.smilecare.domain.repository.PaymentRepository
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
 * Supabase implementation for `payments` and `payment_items`.
 * Reads from the tables, writes only through the db functions.
 */
@Singleton
class PaymentRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient
) : PaymentRepository {

    override suspend fun listPayments(): List<Payment> = withFriendlyErrors {
        supabase.from(TABLE).select(Columns.raw(JOINED_COLUMNS)) {
            order("issued_at", Order.DESCENDING)
        }.decodeList<JoinedPaymentRow>().map { it.toDomain() }
    }

    override suspend fun listPaymentsForPatient(patientId: String): List<Payment> = withFriendlyErrors {
        supabase.from(TABLE).select(Columns.raw(JOINED_COLUMNS)) {
            filter { eq("patient_id", patientId) }
            order("issued_at", Order.DESCENDING)
        }.decodeList<JoinedPaymentRow>().map { it.toDomain() }
    }

    override suspend fun getPaymentById(paymentId: String): Payment? = withFriendlyErrors {
        supabase.from(TABLE).select(Columns.raw(JOINED_COLUMNS)) {
            filter { eq("payment_id", paymentId) }
        }.decodeSingleOrNull<JoinedPaymentRow>()?.toDomain()
    }

    override suspend fun getPaymentForAppointment(appointmentId: String): Payment? = withFriendlyErrors {
        supabase.from(TABLE).select(Columns.raw(JOINED_COLUMNS)) {
            filter { eq("appointment_id", appointmentId) }
        }.decodeSingleOrNull<JoinedPaymentRow>()?.toDomain()
    }

    override suspend fun issueInvoice(appointmentId: String, winId: String?): String = withFriendlyErrors {
        // the database works out the services, prices, insurance and prize itself
        supabase.postgrest.rpc(
            "issue_invoice",
            buildJsonObject {
                put("p_appointment_id", appointmentId)
                put("p_win_id", winId)
            },
        ).decodeAs<String>()
    }

    override suspend fun payByCard(paymentId: String, cardLast4: String) {
        withFriendlyErrors {
            supabase.postgrest.rpc(
                "pay_invoice_card",
                buildJsonObject {
                    put("p_payment_id", paymentId)
                    put("p_card_last4", cardLast4)
                },
            )
        }
    }

    override suspend fun confirmCashPayment(paymentId: String) {
        withFriendlyErrors {
            supabase.postgrest.rpc(
                "confirm_cash_payment",
                buildJsonObject { put("p_payment_id", paymentId) },
            )
        }
    }

    private companion object {
        const val TABLE = "payments"

        // patients(users(name)) goes payments -> patients -> users to get the patient name
        const val JOINED_COLUMNS = "payment_id, appointment_id, patient_id, subtotal, insurance_discount, " +
            "prize_discount, total_amount, win_id, status, method, card_last4, issued_at, paid_at, " +
            "payment_items(service_id, service_name, price), appointments(date), patients(users(name))"
    }
}
