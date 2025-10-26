package cc.jingtianhu.groupledger.features.ledger.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cc.jingtianhu.groupledger.data.api.BillGroup
import cc.jingtianhu.groupledger.data.repository.LedgerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface GroupListUiState {
    object Loading : GroupListUiState
    data class Success(val groups: List<BillGroup>) : GroupListUiState
    data class Error(val message: String) : GroupListUiState
}

@HiltViewModel
class GroupListViewModel @Inject constructor(
    private val ledgerRepository: LedgerRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<GroupListUiState>(GroupListUiState.Loading)
    val uiState: StateFlow<GroupListUiState> = _uiState

    init {
        getGroups()
    }

    private fun getGroups() {
        viewModelScope.launch {
            _uiState.value = GroupListUiState.Loading
            try {
                val groups = ledgerRepository.getGroups()
                _uiState.value = GroupListUiState.Success(groups)
            } catch (e: Exception) {
                _uiState.value = GroupListUiState.Error(e.message ?: "An unknown error occurred")
            }
        }
    }
}
