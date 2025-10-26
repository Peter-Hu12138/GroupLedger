package cc.jingtianhu.groupledger.features.itinerary.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cc.jingtianhu.groupledger.data.api.Itinerary
import cc.jingtianhu.groupledger.data.repository.ItineraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ItineraryListUiState {
    object Loading : ItineraryListUiState
    data class Success(val itineraries: List<Itinerary>) : ItineraryListUiState
    data class Error(val message: String) : ItineraryListUiState
}

@HiltViewModel
class ItineraryListViewModel @Inject constructor(
    private val itineraryRepository: ItineraryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ItineraryListUiState>(ItineraryListUiState.Loading)
    val uiState: StateFlow<ItineraryListUiState> = _uiState

    init {
        fetchItineraries()
    }

    fun fetchItineraries() {
        viewModelScope.launch {
            _uiState.value = ItineraryListUiState.Loading
            try {
                val itineraries = itineraryRepository.getItineraries()
                _uiState.value = ItineraryListUiState.Success(itineraries)
            } catch (e: Exception) {
                _uiState.value = ItineraryListUiState.Error(e.message ?: "An unknown error occurred")
            }
        }
    }
}
