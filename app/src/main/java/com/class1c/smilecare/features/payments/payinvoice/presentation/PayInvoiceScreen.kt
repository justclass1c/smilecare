package com.class1c.smilecare.features.payments.payinvoice.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.class1c.smilecare.features.appointments.components.LoadingRow
import com.class1c.smilecare.features.payments.components.CardNumberTransformation
import com.class1c.smilecare.features.payments.components.ExpiryTransformation
import com.class1c.smilecare.features.payments.components.SecureScreen
import com.class1c.smilecare.features.payments.components.formatMoney
import com.class1c.smilecare.features.payments.components.itemNames
import com.class1c.smilecare.ui.components.BalanceCard
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.OutlineButton
import com.class1c.smilecare.ui.components.PrimaryButton
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.SmileTextField
import com.class1c.smilecare.ui.components.StatusTone
import com.class1c.smilecare.ui.components.SuccessBanner

/**
 * Patient pays an invoice by card through the mock gateway.
 * The invoice becomes paid automatically only when the card is approved.
 */
@Composable
fun PayInvoiceScreen(
    paymentId: String,
    state: PayInvoiceUIState,
    onEvent: (PayInvoiceEvent) -> Unit,
    onBackClick: () -> Unit = {},
    onViewReceiptClick: () -> Unit = {},
    onDoneClick: () -> Unit = {}, // straight back to Payments, skipping the receipt
) {
    // block screenshots and the recent-apps preview while card details are on screen
    SecureScreen()

    LaunchedEffect(Unit) {
        onEvent(PayInvoiceEvent.Load(paymentId))
    }

    SmileScreen(
        title = "Pay by card",
        onBackClick = if (state.isProcessing) null else onBackClick,
    ) {
        val payment = state.payment

        if (state.isLoading) {
            LoadingRow(text = "Loading invoice...")
            return@SmileScreen
        }
        if (payment == null) {
            NoticeCard(
                text = state.errorMessage ?: "This invoice could not be found.",
                title = "Could not load this invoice",
                tone = StatusTone.DANGER,
            )
            return@SmileScreen
        }

        if (state.isPaid) {
            SuccessBanner("Payment successful. Thank you!")
            BalanceCard(
                label = "Paid · ${payment.paymentID}",
                amount = formatMoney(payment.totalAmount),
                hint = "Card •••• ${state.paidLast4}",
            )
            NoticeCard(
                text = "Your receipt is saved in Payments. Card details were not stored.",
                tone = StatusTone.SUCCESS,
                icon = Icons.Filled.Lock,
            )
            PrimaryButton(text = "View receipt", onClick = onViewReceiptClick)
            OutlineButton(text = "Done", onClick = onDoneClick)
            return@SmileScreen
        }

        BalanceCard(
            label = "Amount to pay · ${payment.paymentID}",
            amount = formatMoney(payment.totalAmount),
            hint = itemNames(payment),
        )

        if (state.errorMessage != null) {
            NoticeCard(
                text = state.errorMessage,
                title = "Payment not completed",
                tone = StatusTone.DANGER,
            )
        }

        SmileTextField(
            label = "Card number",
            value = state.cardNumber,
            onValueChange = { onEvent(PayInvoiceEvent.UpdateCardNumber(it)) },
            placeholder = "1234 5678 9012 3456",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            visualTransformation = CardNumberTransformation,
            isError = state.invalidCardNumber != null,
            errorText = state.invalidCardNumber,
            readOnly = state.isProcessing,
        )
        // SmileTextField always fills the width it is given, so each one gets its own half
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                SmileTextField(
                    label = "Expiry",
                    value = state.expiry,
                    onValueChange = { onEvent(PayInvoiceEvent.UpdateExpiry(it)) },
                    placeholder = "MM/YY",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = ExpiryTransformation,
                    isError = state.invalidExpiry != null,
                    errorText = state.invalidExpiry,
                    readOnly = state.isProcessing,
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                SmileTextField(
                    label = "CVV",
                    value = state.cvv,
                    onValueChange = { onEvent(PayInvoiceEvent.UpdateCvv(it)) },
                    placeholder = "123",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    isError = state.invalidCvv != null,
                    errorText = state.invalidCvv,
                    readOnly = state.isProcessing,
                )
            }
        }

        PrimaryButton(
            text = if (state.isProcessing) "Processing..." else "Pay ${formatMoney(payment.totalAmount)}",
            enabled = !state.isProcessing,
            onClick = { onEvent(PayInvoiceEvent.Pay) },
            leadingIcon = Icons.Filled.CreditCard,
        )

        NoticeCard(
            text = "Your card details are never stored. Only the last 4 digits appear on your receipt.",
            icon = Icons.Filled.Lock,
        )
        Text(
            text = "Demo payment, no real money is charged. Test cards: 4242 4242 4242 4242 (approved), " +
                "4000 0000 0000 0002 (declined). Any future expiry and any 3-digit CVV.",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
