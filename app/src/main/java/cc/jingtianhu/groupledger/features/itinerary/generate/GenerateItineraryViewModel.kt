package cc.jingtianhu.groupledger.features.itinerary.generate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cc.jingtianhu.groupledger.data.api.Coordinates
import cc.jingtianhu.groupledger.data.repository.ItineraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface GenerateItineraryUiState {
    object Idle : GenerateItineraryUiState
    object Loading : GenerateItineraryUiState
    data class Success(val itineraryId: Int) : GenerateItineraryUiState
    data class Error(val message: String) : GenerateItineraryUiState
}

@HiltViewModel
class GenerateItineraryViewModel @Inject constructor(
    private val itineraryRepository: ItineraryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<GenerateItineraryUiState>(GenerateItineraryUiState.Idle)
    val uiState: StateFlow<GenerateItineraryUiState> = _uiState

    private val _destination = MutableStateFlow("")
    val destination: StateFlow<String> = _destination

    private val _latitude = MutableStateFlow("")
    val latitude: StateFlow<String> = _latitude

    private val _longitude = MutableStateFlow("")
    val longitude: StateFlow<String> = _longitude

    private val _tripLength = MutableStateFlow("")
    val tripLength: StateFlow<String> = _tripLength

    private val _budget = MutableStateFlow("")
    val budget: StateFlow<String> = _budget

    fun setDestination(value: String) {
        _destination.value = value
    }

    fun setLatitude(value: String) {
        _latitude.value = value
    }

    fun setLongitude(value: String) {
        _longitude.value = value
    }

    fun setTripLength(value: String) {
        _tripLength.value = value
    }

    fun setBudget(value: String) {
        _budget.value = value
    }

    fun generateItinerary(onSuccess: (Int) -> Unit) {
        viewModelScope.launch {
            _uiState.value = GenerateItineraryUiState.Loading

            if (_destination.value.isBlank()) {
                _uiState.value = GenerateItineraryUiState.Error("Destination is required")
                return@launch
            }

            val lat = _latitude.value.toDoubleOrNull()
            val lng = _longitude.value.toDoubleOrNull()
            if (lat == null || lng == null) {
                _uiState.value = GenerateItineraryUiState.Error("Valid current location (latitude/longitude) is required")
                return@launch
            }

            if (_tripLength.value.isBlank()) {
                _uiState.value = GenerateItineraryUiState.Error("Trip length is required")
                return@launch
            }

            if (_budget.value.isBlank()) {
                _uiState.value = GenerateItineraryUiState.Error("Budget is required")
                return@launch
            }

            try {
                val itinerary = itineraryRepository.generateItinerary(
                    destination = _destination.value,
                    currentLocation = Coordinates(latitude = lat, longitude = lng),
                    tripLength = _tripLength.value,
                    budget = _budget.value
                )
                _uiState.value = GenerateItineraryUiState.Success(itinerary.id)
                onSuccess(itinerary.id)
            } catch (e: Exception) {
                _uiState.value = GenerateItineraryUiState.Error(
                    e.message ?: "Failed to generate itinerary"
                )
            }
        }
    }
}
