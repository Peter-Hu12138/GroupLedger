package cc.jingtianhu.groupledger.data.repository

import cc.jingtianhu.groupledger.data.api.ApiService
import cc.jingtianhu.groupledger.data.api.Coordinates
import cc.jingtianhu.groupledger.data.api.GenerateItineraryRequest
import cc.jingtianhu.groupledger.data.api.Itinerary
import javax.inject.Inject

class ItineraryRepository @Inject constructor(private val apiService: ApiService) {
    suspend fun getItineraries(): List<Itinerary> {
        return apiService.getItineraries()
    }

    suspend fun getItineraryDetail(id: Int): Itinerary {
        return apiService.getItineraryDetail(id)
    }

    suspend fun generateItinerary(
        destination: String,
        currentLocation: Coordinates,
        tripLength: String,
        budget: String
    ): Itinerary {
        return apiService.generateItinerary(
            GenerateItineraryRequest(
                destination = destination,
                currentLocation = currentLocation,
                tripLength = tripLength,
                budget = budget
            )
        )
    }
}
