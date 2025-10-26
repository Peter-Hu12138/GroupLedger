package cc.jingtianhu.groupledger.data.api

import com.squareup.moshi.Json

// --- Auth DTOs ---
data class RegisterRequest(val username: String, val password: String)
data class RegisterResponse(val id: Int, val username: String)
data class LoginRequest(val username: String, val password: String)
data class LoginResponse(
    val token: String,
    val user: UserInfo  // NEW: User info returned with login
)
data class UserInfo(val id: Int, val username: String)

// NEW: User search DTOs
data class UserSearchResult(val id: Int, val username: String)

// --- Itinerary DTOs (AI-Generated) ---

// Coordinates for locations
data class Coordinates(
    val latitude: Double,
    val longitude: Double
)

// Activity in a day (regular location visit)
data class Activity(
    val duration: Double,
    val description: String,
    val name: String,
    val coordinates: Coordinates,
    val price: Int,
    val bookingLink: String?
)

// Transport activity between locations
data class TransportActivity(
    val type: String = "transport",
    val transportationType: String,  // walk, metro, train, bus, taxi, ferry, etc.
    val startPoint: String,
    val endPoint: String,
    val startCoordinates: Coordinates,
    val endCoordinates: Coordinates,
    val duration: Double,
    val price: Int,
    val description: String
)

// Daily plan containing mix of activities and transport
data class DailyPlan(
    val day: Int,
    val activities: List<Map<String, Any>>  // Mixed: Activity or TransportActivity
)

// Flight information (for long-distance trips)
data class FlightLeg(
    val airline: String,
    val flightNumber: String,
    val departureAirport: String,
    val arrivalAirport: String,
    val departureTime: String,
    val arrivalTime: String,
    val duration: String,
    val departureCoordinates: Coordinates,
    val arrivalCoordinates: Coordinates
)

data class FlightInfo(
    val departure: FlightLeg,
    @Json(name = "return")
    val returnFlight: FlightLeg,
    val price: String,
    val bookingLink: String
)

// Complete AI-generated itinerary data
data class AiItinerary(
    val tripTitle: String,
    val summary: String,
    val flightInfo: FlightInfo?,  // null for regional trips
    val dailyPlan: List<DailyPlan>
)

// Grounding sources (citations)
data class GroundingChunk(
    val type: String,  // "web", "maps", or "search"
    val uri: String,
    val title: String,
    val text: String? = null,      // Only for "search" type
    val place_id: String? = null   // Only for "maps" type
)

data class AiGeneratedData(
    val itinerary: AiItinerary,
    val groundingChunks: List<GroundingChunk>
)

// Main Itinerary object returned by API
data class Itinerary(
    val id: Int,
    val owner: Int? = null,  // Nullable: may not be in list response
    val owner_username: String? = null,  // Nullable: may not be in list response
    val title: String,
    val region: String,
    val created_at: String,
    val updated_at: String? = null,  // Nullable: may not be in list response
    val items: List<Any>? = null,  // Deprecated: always empty for AI itineraries
    val ai_generated_data: AiGeneratedData?
)

// Generate itinerary request
data class GenerateItineraryRequest(
    val destination: String,
    val currentLocation: Coordinates,
    val tripLength: String,
    val budget: String
)

// --- Ledger DTOs ---
data class Member(val id: Int, val username: String)  // NEW: Member object with ID

data class BillGroup(
    val id: Int,
    val name: String,
    val members: List<Member>,  // UPDATED: Now returns Member objects with IDs
    val created_at: String
)
data class BillGroupDetail(
    val id: Int,
    val name: String,
    val members: List<Member>,  // UPDATED: Now returns Member objects with IDs
    val created_at: String,
    val expenses: List<Expense>
)
data class CreateGroupRequest(val name: String, val members: List<Int>) // List of User IDs
data class Balance(val username: String, val balance: String)

// Settlement data - who owes whom how much
data class Settlement(
    val from: String,      // Username who owes
    val to: String,        // Username who is owed
    val amount: String     // Amount to transfer
)

// Split details in response
data class ExpenseSplitRead(
    val user_owed: Int,
    val user_owed_username: String,
    val amount_owed: String
)

data class Expense(
    val id: Int,
    val group: Int,
    val description: String,
    val total_amount: String,
    val payer: Int?,                    // NULLABLE: Not in POST response, only in GET
    val payer_username: String?,        // NULLABLE: Not in POST response, only in GET
    val date: String,
    val split_type: String,
    val receipt_image: String?,
    val item_data_json: String?,
    val splits_read: List<ExpenseSplitRead>?  // NULLABLE: Not in POST response, only in GET
)

// Backend API expects the old field names (payer_id, user_owed_id)
// Use @Json to serialize with the exact names the server requires
data class ExpenseSplitRequest(
    @Json(name = "user_owed_id")
    val user_owed: Int,      // Serialized as "user_owed_id" in JSON
    val amount_owed: String
)

data class ExpenseCreateRequest(
    val group: Int,           // Group ID
    @Json(name = "payer_id")
    val payer: Int,          // Serialized as "payer_id" in JSON
    val description: String,
    val total_amount: String,
    val date: String,        // Required by API
    val splits: List<ExpenseSplitRequest>
)

// --- OCR DTOs ---
data class ReceiptOcrResponse(
    val items: List<ReceiptItem>
)

data class ReceiptItem(
    val item_en: String,       // English item name
    val price: Double,         // Price in original currency
    val currency: String,      // Currency code (e.g., "JPY", "USD")
    val price_in_cad: Double   // Converted price in CAD
)
