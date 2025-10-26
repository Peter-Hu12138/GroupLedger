package cc.jingtianhu.groupledger.features.ledger.add_expense

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cc.jingtianhu.groupledger.data.repository.LedgerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface AddExpenseUiState {
    object Idle : AddExpenseUiState
    object Loading : AddExpenseUiState
    object Success : AddExpenseUiState
    data class Error(val message: String) : AddExpenseUiState
}

@HiltViewModel
class AddExpenseViewModel @Inject constructor(
    private val ledgerRepository: LedgerRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow<AddExpenseUiState>(AddExpenseUiState.Idle)
    val uiState: StateFlow<AddExpenseUiState> = _uiState

    val groupId: Int = checkNotNull(savedStateHandle["groupId"])

    // Add expense logic will be implemented here
    fun createExpense() {
        // Will be implemented later
    }
}
