package cc.jingtianhu.groupledger.data.repository

import cc.jingtianhu.groupledger.data.api.ApiService
import cc.jingtianhu.groupledger.data.api.Balance
import cc.jingtianhu.groupledger.data.api.BillGroup
import cc.jingtianhu.groupledger.data.api.BillGroupDetail
import cc.jingtianhu.groupledger.data.api.CreateGroupRequest
import cc.jingtianhu.groupledger.data.api.Expense
import cc.jingtianhu.groupledger.data.api.ExpenseCreateRequest
import cc.jingtianhu.groupledger.data.api.Settlement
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

    suspend fun getGroupSettlements(groupId: Int): List<Settlement> {
        return apiService.getGroupSettlements(groupId)
    }

    suspend fun createExpense(expense: ExpenseCreateRequest): Expense {
        return apiService.createExpense(expense)
    }

    suspend fun createGroup(createGroupRequest: CreateGroupRequest): BillGroup {
        return apiService.createGroup(createGroupRequest)
    }
}
