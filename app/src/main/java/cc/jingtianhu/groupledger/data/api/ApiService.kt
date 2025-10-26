package cc.jingtianhu.groupledger.data.api

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface ApiService {

    // --- 1. Authentication ---
    @POST("api/register/")
    suspend fun register(@Body request: RegisterRequest): RegisterResponse

    @POST("api/login/")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    // --- 2. Itinerary ---
    @GET("api/itineraries/")
    suspend fun getItineraries(): List<Itinerary>

    @POST("api/itineraries/")
    suspend fun createItinerary(@Body itinerary: ItineraryCreateRequest): Itinerary

    @GET("api/itineraries/{id}/")
    suspend fun getItineraryDetail(@Path("id") id: Int): Itinerary

    @POST("api/itinerary-items/")
    suspend fun createItineraryItem(@Body item: ItineraryItemCreateRequest): ItineraryItem
    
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

    @POST("api/expenses/")
    suspend fun createExpense(@Body request: ExpenseCreateRequest): Expense
}
