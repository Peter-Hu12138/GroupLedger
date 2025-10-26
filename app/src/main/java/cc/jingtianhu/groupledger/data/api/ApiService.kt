package cc.jingtianhu.groupledger.data.api

import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    // --- 1. Authentication ---
    @POST("api/register/")
    suspend fun register(@Body request: RegisterRequest): RegisterResponse

    @POST("api/login/")
    suspend fun login(@Body request: LoginRequest): LoginResponse
    
    // NEW: User search
    @GET("api/users/search/")
    suspend fun searchUsers(@Query("q") query: String): List<UserSearchResult>

    // --- 2. Itinerary ---
    @GET("api/itineraries/")
    suspend fun getItineraries(): List<Itinerary>

    @GET("api/itineraries/{id}/")
    suspend fun getItineraryDetail(@Path("id") id: Int): Itinerary
    
    @POST("api/itineraries/generate/")
    suspend fun generateItinerary(@Body request: GenerateItineraryRequest): Itinerary

    // --- 3. Ledger ---
    @GET("api/groups/")
    suspend fun getGroups(): List<BillGroup>

    @POST("api/groups/")
    suspend fun createGroup(@Body request: CreateGroupRequest): BillGroup

    @GET("api/groups/{id}/")
    suspend fun getGroupDetail(@Path("id") id: Int): BillGroupDetail

    @GET("api/groups/{id}/balances/")
    suspend fun getGroupBalances(@Path("id") id: Int): List<Balance>

    @GET("api/groups/{id}/settlements/")
    suspend fun getGroupSettlements(@Path("id") id: Int): List<Settlement>

    @POST("api/expenses/")
    suspend fun createExpense(@Body request: ExpenseCreateRequest): Expense
    
    // --- 4. OCR ---
    @Multipart
    @POST("api/ocr/parse-receipt/")
    suspend fun parseReceipt(@Part image: MultipartBody.Part): ReceiptOcrResponse
}
