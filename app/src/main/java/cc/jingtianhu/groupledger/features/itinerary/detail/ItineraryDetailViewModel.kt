package cc.jingtianhu.groupledger.features.itinerary.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cc.jingtianhu.groupledger.data.api.Itinerary
import cc.jingtianhu.groupledger.data.repository.ItineraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ItineraryDetailUiState {
    object Loading : ItineraryDetailUiState
    data class Success(val itinerary: Itinerary) : ItineraryDetailUiState
    data class Error(val message: String) : ItineraryDetailUiState
}

@HiltViewModel
class ItineraryDetailViewModel @Inject constructor(
    private val itineraryRepository: ItineraryRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val itineraryId: Int = checkNotNull(savedStateHandle.get<String>("id")).toInt()

    private val _uiState = MutableStateFlow<ItineraryDetailUiState>(ItineraryDetailUiState.Loading)
    val uiState: StateFlow<ItineraryDetailUiState> = _uiState

    init {
        fetchItineraryDetail()
    }

    private fun fetchItineraryDetail() {
        viewModelScope.launch {
            _uiState.value = ItineraryDetailUiState.Loading
            try {
                val itinerary = itineraryRepository.getItineraryDetail(itineraryId)
                _uiState.value = ItineraryDetailUiState.Success(itinerary)
            } catch (e: Exception) {
                _uiState.value = ItineraryDetailUiState.Error(e.message ?: "An unknown error occurred")
            }
        }
    }
}
