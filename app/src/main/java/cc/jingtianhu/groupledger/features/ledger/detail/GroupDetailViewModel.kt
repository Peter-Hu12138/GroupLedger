package cc.jingtianhu.groupledger.features.ledger.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cc.jingtianhu.groupledger.data.api.BillGroupDetail
import cc.jingtianhu.groupledger.data.repository.LedgerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface UiState<T> {
    data class Success<T>(val data: T) : UiState<T>
    data class Error<T>(val message: String) : UiState<T>
    class Loading<T> : UiState<T>
}

@HiltViewModel
class GroupDetailViewModel @Inject constructor(
    private val ledgerRepository: LedgerRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val groupId: Int = checkNotNull(savedStateHandle.get<String>("id")).toInt()

    private val _groupDetailState = MutableStateFlow<UiState<BillGroupDetail>>(UiState.Loading())
    val groupDetailState: StateFlow<UiState<BillGroupDetail>> = _groupDetailState

    init {
        fetchGroupDetails()
    }

    fun refresh() {
        fetchGroupDetails()
    }

    private fun fetchGroupDetails() {
        viewModelScope.launch {
            _groupDetailState.value = UiState.Loading()
            try {
                val groupDetail = ledgerRepository.getGroupDetail(groupId)
                _groupDetailState.value = UiState.Success(groupDetail)
            } catch (e: Exception) {
                _groupDetailState.value = UiState.Error(e.message ?: "An unknown error occurred")
            }
        }
    }
}
