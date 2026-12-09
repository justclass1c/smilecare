package com.class1c.smilecare.features.payments.payinvoice.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.domain.model.CardValidator
import com.class1c.smilecare.domain.model.MockPaymentGateway
import com.class1c.smilecare.domain.model.PaymentStatus
import com.class1c.smilecare.domain.repository.PaymentRepository
import com.class1c.smilecare.features.payments.components.clinicThisMonth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PayInvoiceViewModel @Inject constructor(
    private val paymentRepository: PaymentRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PayInvoiceUIState())

    val uiState: StateFlow<PayInvoiceUIState> = _uiState.asStateFlow()

    fun onEvent(event: PayInvoiceEvent) = when (event) {
        is PayInvoiceEvent.Load -> load(event.paymentId)

        // only digits are stored. The spaces and the "/" are added on screen by
        // CardNumberTransformation / ExpiryTransformation, so the cursor does not jump
        is PayInvoiceEvent.UpdateCardNumber -> _uiState.update {
            it.copy(cardNumber = CardValidator.digits(event.value).take(16), invalidCardNumber = null, errorMessage = null)
        }

        is PayInvoiceEvent.UpdateExpiry -> _uiState.update {
            it.copy(expiry = CardValidator.digits(event.value).take(4), invalidExpiry = null, errorMessage = null)
        }

        is PayInvoiceEvent.UpdateCvv -> _uiState.update {
            it.copy(cvv = CardValidator.digits(event.value).take(3), invalidCvv = null, errorMessage = null)
        }

        PayInvoiceEvent.Pay -> pay()
    }

    private fun load(paymentId: String) {
        if (paymentId.isBlank() || _uiState.value.payment != null) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { paymentRepository.getPaymentById(paymentId) }
                .onSuccess { payment ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            payment = payment,
                            errorMessage = when {
                                payment == null -> "This invoice no longer exists."
                                payment.status == PaymentStatus.PAID -> "This invoice has already been paid."
                                else -> null
                            },
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = error.message ?: "Could not load this invoice.")
                    }
                }
        }
    }

    private fun pay() {
        val state = _uiState.value
        val payment = state.payment ?: return
        if (state.isProcessing || state.isPaid || payment.status != PaymentStatus.PENDING) return

        val numberError = if (CardValidator.isValidNumber(state.cardNumber)) null else "Enter a valid 16-digit card number."
        val expiryOk = CardValidator.isValidExpiry(CardValidator.formatExpiry(state.expiry), clinicThisMonth())
        val expiryError = if (expiryOk) null else "Enter a valid expiry date (MM/YY)."
        val cvvError = if (CardValidator.isValidCvv(state.cvv)) null else "Enter the 3-digit CVV."
        if (numberError != null || expiryError != null || cvvError != null) {
            _uiState.update {
                it.copy(invalidCardNumber = numberError, invalidExpiry = expiryError, invalidCvv = cvvError)
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, errorMessage = null) }

            // pretend to talk to the bank. No real money moves
            delay(1500)
            if (!MockPaymentGateway.charge(state.cardNumber)) {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        cvv = "",
                        errorMessage = "Your card was declined. No money was taken. Please try another card.",
                    )
                }
                return@launch
            }

            // approved: only the last 4 digits go to the database
            val last4 = CardValidator.last4(state.cardNumber)
            runCatching { paymentRepository.payByCard(payment.paymentID, last4) }
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isProcessing = false,
                            isPaid = true,
                            paidLast4 = last4,
                            cardNumber = "", // forget the card details straight away
                            expiry = "",
                            cvv = "",
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isProcessing = false, cvv = "", errorMessage = error.message ?: "Payment failed. Please try again.")
                    }
                }
        }
    }
}
