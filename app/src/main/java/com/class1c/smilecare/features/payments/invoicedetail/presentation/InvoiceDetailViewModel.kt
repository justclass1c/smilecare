package com.class1c.smilecare.features.payments.invoicedetail.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.domain.model.PaymentStatus
import com.class1c.smilecare.domain.repository.PaymentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class InvoiceDetailViewModel @Inject constructor(
    private val paymentRepository: PaymentRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(InvoiceDetailUIState())

    val uiState: StateFlow<InvoiceDetailUIState> = _uiState.asStateFlow()

    fun onEvent(event: InvoiceDetailEvent) = when (event) {
        is InvoiceDetailEvent.Load -> load(event.paymentId)
        InvoiceDetailEvent.ShowCashDialog -> _uiState.update { it.copy(showCashDialog = true) }
        InvoiceDetailEvent.DismissCashDialog -> _uiState.update { it.copy(showCashDialog = false) }
        InvoiceDetailEvent.ConfirmCash -> confirmCash()
    }

    // runs every time the screen is shown, so it is fresh after paying by card
    private fun load(paymentId: String) {
        if (paymentId.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { paymentRepository.getPaymentById(paymentId) }
                .onSuccess { payment ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            payment = payment,
                            errorMessage = if (payment == null) {
                                "This invoice no longer exists. Paid invoices are removed 60 days after payment."
                            } else {
                                null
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

    // the nurse received the cash at the counter, so the database marks it paid
    private fun confirmCash() {
        val payment = _uiState.value.payment ?: return
        if (_uiState.value.isSaving || payment.status != PaymentStatus.PENDING) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, showCashDialog = false, errorMessage = null) }
            runCatching {
                paymentRepository.confirmCashPayment(payment.paymentID)
                paymentRepository.getPaymentById(payment.paymentID)
            }.onSuccess { updated ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        payment = updated ?: payment,
                        successMessage = "Cash payment recorded. The receipt is ready.",
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(isSaving = false, errorMessage = error.message ?: "Could not record the payment.")
                }
            }
        }
    }
}
