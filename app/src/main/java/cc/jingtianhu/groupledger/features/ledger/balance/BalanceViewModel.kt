package cc.jingtianhu.groupledger.features.ledger.balance

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cc.jingtianhu.groupledger.data.api.Settlement
import cc.jingtianhu.groupledger.data.repository.LedgerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface BalanceUiState {
    object Loading : BalanceUiState
    data class Success(val settlements: List<Settlement>) : BalanceUiState
    data class Error(val message: String) : BalanceUiState
}

@HiltViewModel
class BalanceViewModel @Inject constructor(
    private val ledgerRepository: LedgerRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val groupId: Int = checkNotNull(savedStateHandle.get<String>("groupId")).toInt()

    private val _uiState = MutableStateFlow<BalanceUiState>(BalanceUiState.Loading)
    val uiState: StateFlow<BalanceUiState> = _uiState

    init {
        fetchSettlements()
    }

    fun fetchSettlements() {
        viewModelScope.launch {
            _uiState.value = BalanceUiState.Loading
            try {
                val settlements = ledgerRepository.getGroupSettlements(groupId)
                _uiState.value = BalanceUiState.Success(settlements)
            } catch (e: Exception) {
                _uiState.value = BalanceUiState.Error(e.message ?: "An unknown error occurred")
            }
        }
    }
}
