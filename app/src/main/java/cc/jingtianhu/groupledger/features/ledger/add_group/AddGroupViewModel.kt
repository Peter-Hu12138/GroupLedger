package cc.jingtianhu.groupledger.features.ledger.add_group

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cc.jingtianhu.groupledger.data.api.CreateGroupRequest
import cc.jingtianhu.groupledger.data.api.UserSearchResult
import cc.jingtianhu.groupledger.data.repository.LedgerRepository
import cc.jingtianhu.groupledger.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface AddGroupUiState {
    object Idle : AddGroupUiState
    object Loading : AddGroupUiState
    object Success : AddGroupUiState
    data class Error(val message: String) : AddGroupUiState
}

@HiltViewModel
class AddGroupViewModel @Inject constructor(
    private val ledgerRepository: LedgerRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AddGroupUiState>(AddGroupUiState.Idle)
    val uiState: StateFlow<AddGroupUiState> = _uiState

    private val _searchResults = MutableStateFlow<List<UserSearchResult>>(emptyList())
    val searchResults: StateFlow<List<UserSearchResult>> = _searchResults

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching

    /**
     * Search for users by username.
     * Updates searchResults with matching users.
     */
    fun searchUsers(query: String) {
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            return
        }

        viewModelScope.launch {
            _isSearching.value = true
            try {
                val results = userRepository.searchUsers(query)
                _searchResults.value = results
            } catch (e: Exception) {
                _searchResults.value = emptyList()
                // Optionally show error in UI
            } finally {
                _isSearching.value = false
            }
        }
    }

    fun clearSearchResults() {
        _searchResults.value = emptyList()
    }

    fun createGroup(name: String, memberIds: List<Int>) {
        viewModelScope.launch {
            _uiState.value = AddGroupUiState.Loading
            try {
                val request = CreateGroupRequest(name = name, members = memberIds)
                ledgerRepository.createGroup(request)
                _uiState.value = AddGroupUiState.Success
            } catch (e: Exception) {
                _uiState.value = AddGroupUiState.Error(e.message ?: "An unknown error occurred")
            }
        }
    }
}
