package cc.jingtianhu.groupledger.data.repository

import cc.jingtianhu.groupledger.data.api.ApiService
import cc.jingtianhu.groupledger.data.api.LoginRequest
import cc.jingtianhu.groupledger.data.api.LoginResponse
import cc.jingtianhu.groupledger.data.api.RegisterRequest
import cc.jingtianhu.groupledger.data.api.RegisterResponse
import javax.inject.Inject

class AuthRepository @Inject constructor(private val apiService: ApiService) {
    suspend fun login(username: String, password: String): LoginResponse {
        val request = LoginRequest(username, password)
        return apiService.login(request)
    }

    suspend fun register(username: String, password: String): RegisterResponse {
        val request = RegisterRequest(username, password)
        return apiService.register(request)
    }
}
