package cc.jingtianhu.groupledger.data.repository

import cc.jingtianhu.groupledger.data.api.ApiService
import cc.jingtianhu.groupledger.data.api.Balance
import cc.jingtianhu.groupledger.data.api.BillGroup
import cc.jingtianhu.groupledger.data.api.BillGroupDetail
import cc.jingtianhu.groupledger.data.api.Expense
import cc.jingtianhu.groupledger.data.api.ExpenseCreateRequest
import javax.inject.Inject

class LedgerRepository @Inject constructor(private val apiService: ApiService) {
    suspend fun getGroups(): List<BillGroup> {
        return apiService.getGroups()
    }

    suspend fun getGroupDetail(groupId: Int): BillGroupDetail {
        return apiService.getGroupDetail(groupId)
    }

    suspend fun getGroupBalances(groupId: Int): List<Balance> {
        return apiService.getGroupBalances(groupId)
    }

    suspend fun createExpense(expense: ExpenseCreateRequest): Expense {
        return apiService.createExpense(expense)
    }
}
