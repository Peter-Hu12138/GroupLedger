package cc.jingtianhu.groupledger.data.repository

import cc.jingtianhu.groupledger.data.api.ApiService
import cc.jingtianhu.groupledger.data.api.UserSearchResult
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepository @Inject constructor(
    private val apiService: ApiService
) {
    /**
     * Search for users by username query.
     * Returns list of users matching the search query.
     */
    suspend fun searchUsers(query: String): List<UserSearchResult> {
        return apiService.searchUsers(query)
    }
}
