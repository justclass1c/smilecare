package com.class1c.smilecare.features.payments.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.di.UserSession
import com.class1c.smilecare.domain.model.PaymentStatus
import com.class1c.smilecare.domain.model.WinStatus
import com.class1c.smilecare.domain.model.user.Dentist
import com.class1c.smilecare.domain.model.user.Nurse
import com.class1c.smilecare.domain.model.user.Patient
import com.class1c.smilecare.domain.repository.LuckyDrawRepository
import com.class1c.smilecare.domain.repository.PaymentRepository
import com.class1c.smilecare.features.payments.components.clinicThisMonth
import com.class1c.smilecare.features.payments.components.clinicToday
import com.class1c.smilecare.features.payments.components.paidMonth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PaymentsViewModel @Inject constructor(
    private val paymentRepository: PaymentRepository,
    private val luckyDrawRepository: LuckyDrawRepository,
    private val userSession: UserSession,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PaymentsUIState())

    val uiState: StateFlow<PaymentsUIState> = _uiState.asStateFlow()

    fun onEvent(event: PaymentsEvent) = when (event) {
        is PaymentsEvent.SwitchTab -> _uiState.update { it.copy(selectedTab = event.index) }
        PaymentsEvent.Refresh -> refresh()
    }

    /** Reloads the invoices. Called every time the screen is shown. */
    fun refresh() {
        val user = userSession.currentUser.value
        if (user == null) {
            _uiState.update { it.copy(errorMessage = "Please log in again to see your payments.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                // a patient only gets their own invoices, the nurse gets all of them
                when (user) {
                    is Patient -> paymentRepository.listPaymentsForPatient(user.id)
                    is Nurse -> paymentRepository.listPayments()
                    is Dentist -> emptyList()
                }
            }.onSuccess { list ->
                val thisMonth = clinicThisMonth()
                val paidThisMonth = list.filter {
                    it.status == PaymentStatus.PAID && paidMonth(it) == thisMonth
                }
                _uiState.update {
                    it.copy(
                        payments = list,
                        collectedThisMonth = paidThisMonth.sumOf { payment -> payment.totalAmount },
                        paidThisMonthCount = paidThisMonth.size,
                        isLoading = false,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = error.message ?: "Could not load payments.")
                }
            }

            // patient's unused prizes. loaded on their own so payments still show if this fails
            if (user is Patient) {
                val today = clinicToday()
                val prizes = runCatching { luckyDrawRepository.listWinsForPatient(user.id) }
                    .getOrDefault(emptyList())
                    .filter { it.status(today) == WinStatus.UNUSED }
                _uiState.update { it.copy(prizes = prizes) }
            }
        }
    }
}
