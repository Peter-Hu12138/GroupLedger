package cc.jingtianhu.groupledger.data.api

// --- Auth DTOs ---
data class RegisterRequest(val username: String, val password: String)
data class RegisterResponse(val id: Int, val username: String)
data class LoginRequest(val username: String, val password: String)
data class LoginResponse(val token: String)

// --- Itinerary DTOs ---
data class Itinerary(
    val id: Int,
    val owner_username: String,
    val title: String,
    val region: String,
    val created_at: String,
    val items: List<ItineraryItem>? = null, // Nullable for list view
    val item_count: Int? = null
)
data class ItineraryItem(
    val id: Int,
    val description: String,
    val location_name: String,
    val order: Int,
    val start_time: String?,
    val end_time: String?
)
data class ItineraryCreateRequest(val title: String, val region: String)
data class ItineraryItemCreateRequest(
    val itinerary: Int, // Itinerary ID
    val description: String,
    val location_name: String,
    val order: Int
)
data class GenerateItineraryRequest(val region: String, val needs: String)

// --- Ledger DTOs ---
data class BillGroup(
    val id: Int,
    val name: String,
    val member_names: List<String>,
    val created_at: String
)
data class BillGroupDetail(
    val id: Int,
    val name: String,
    val member_names: List<String>,
    val created_at: String,
    val expenses: List<Expense>
)
data class CreateGroupRequest(val name: String, val members: List<Int>) // List of User IDs
data class Balance(val username: String, val balance: String)
data class Expense(
    val id: Int,
    val group: Int,
    val description: String,
    val total_amount: String,
    val payer: String, // Username
    val date: String,
    val split_type: String,
    val receipt_image: String?,
    val splits_read: List<String> // Read-only list of split descriptions
)
data class ExpenseCreateRequest(
    val group: Int, // Group ID
    val payer_id: Int, // User ID
    val description: String,
    val total_amount: String,
    val split_type: String, // "E", "M", or "I"
    val splits: List<ExpenseSplitRequest>
)
data class ExpenseSplitRequest(
    val user_owed_id: Int, // User ID
    val amount_owed: String
)
