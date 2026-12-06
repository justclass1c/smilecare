package com.class1c.smilecare.features.inventory.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.domain.model.RestockAdvice
import com.class1c.smilecare.domain.model.RestockAdviceRules
import com.class1c.smilecare.domain.repository.InventoryAdvisorRepository
import com.class1c.smilecare.domain.repository.ItemRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject

@HiltViewModel
class InventoryViewModel @Inject constructor(
    private val itemRepository: ItemRepository,
    private val inventoryAdvisorRepository: InventoryAdvisorRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(InventoryUIState())

    val uiState: StateFlow<InventoryUIState> = _uiState.asStateFlow()

    /** Reloads the list from Supabase. Safe to call whenever the screen is shown. */
    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { itemRepository.listItems() }
                .onSuccess { items ->
                    _uiState.update { it.copy(items = items, isLoading = false) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Could not load inventory.",
                        )
                    }
                }
        }
    }

    /** Opens the Assistance dialog and asks DeepSeek for fresh advice. */
    fun openAssistance() {
        _uiState.update {
            it.copy(
                showAssistance = true,
                advice = null,
                adviceErrorMessage = null,
            )
        }
        loadAdvice()
    }

    fun dismissAssistance() {
        _uiState.update { it.copy(showAssistance = false) }
    }

    fun retryAdvice() {
        loadAdvice()
    }

    private fun loadAdvice() {
        if (_uiState.value.isAdviceLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isAdviceLoading = true, adviceErrorMessage = null) }
            runCatching {
                val usage = itemRepository.listUsageSince(sevenDaysAgoIso())
                if (usage.isEmpty()) {
                    RestockAdvice(
                        rows = emptyList(),
                        summary = RestockAdviceRules.buildSentence(emptyList()),
                    )
                } else {
                    val stock = _uiState.value.items.ifEmpty { itemRepository.listItems() }
                    inventoryAdvisorRepository.suggestRestock(
                        usage = usage,
                        stock = stock,
                    )
                }
            }.onSuccess { advice ->
                _uiState.update {
                    it.copy(isAdviceLoading = false, advice = advice)
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isAdviceLoading = false,
                        adviceErrorMessage = error.message
                            ?: "Could not get DeepSeek advice. Please try again.",
                    )
                }
            }
        }
    }

    private fun sevenDaysAgoIso(): String =
        Instant.now().minus(7, ChronoUnit.DAYS).toString()
}
