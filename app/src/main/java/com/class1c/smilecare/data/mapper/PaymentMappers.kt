package com.class1c.smilecare.data.mapper

import com.class1c.smilecare.data.remote.row.JoinedPaymentRow
import com.class1c.smilecare.data.remote.row.PaymentItemRow
import com.class1c.smilecare.domain.model.Payment
import com.class1c.smilecare.domain.model.PaymentItem
import com.class1c.smilecare.domain.model.PaymentMethod
import com.class1c.smilecare.domain.model.PaymentStatus

/** Data -> domain mapping for invoices. */
fun JoinedPaymentRow.toDomain(): Payment = Payment(
    paymentID = paymentId,
    appointmentID = appointmentId,
    patientID = patientId,
    items = paymentItems.map { it.toDomain() },
    subtotal = subtotal,
    insuranceDiscount = insuranceDiscount,
    prizeDiscount = prizeDiscount,
    totalAmount = totalAmount,
    status = if (status.equals("paid", ignoreCase = true)) PaymentStatus.PAID else PaymentStatus.PENDING,
    method = PaymentMethod.entries.firstOrNull { it.name.equals(method, ignoreCase = true) },
    cardLast4 = cardLast4,
    issuedAt = issuedAt,
    paidAt = paidAt,
    winID = winId,
    patientName = patients?.users?.name ?: "",
    appointmentDate = appointments?.date ?: "",
)

fun PaymentItemRow.toDomain(): PaymentItem = PaymentItem(
    serviceID = serviceId,
    serviceName = serviceName,
    price = price,
)
