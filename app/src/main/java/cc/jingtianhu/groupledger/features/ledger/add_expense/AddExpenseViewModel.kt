package cc.jingtianhu.groupledger.features.ledger.add_expense

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cc.jingtianhu.groupledger.data.api.ExpenseCreateRequest
import cc.jingtianhu.groupledger.data.api.ExpenseSplitRequest
import cc.jingtianhu.groupledger.data.api.ReceiptItem
import cc.jingtianhu.groupledger.data.repository.LedgerRepository
import cc.jingtianhu.groupledger.data.repository.OcrRepository
import cc.jingtianhu.groupledger.data.repository.PrefsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject

sealed interface AddExpenseUiState {
    object Idle : AddExpenseUiState
    object Loading : AddExpenseUiState
    object Success : AddExpenseUiState
    data class Error(val message: String) : AddExpenseUiState
    data class OcrSuccess(val items: List<ReceiptItem>) : AddExpenseUiState
}

data class MemberInfo(val userId: Int, val username: String)

data class SplitInfo(val member: MemberInfo, val amount: String)

@HiltViewModel
class AddExpenseViewModel @Inject constructor(
    private val ledgerRepository: LedgerRepository,
    private val ocrRepository: OcrRepository,
    private val prefsRepository: PrefsRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow<AddExpenseUiState>(AddExpenseUiState.Idle)
    val uiState: StateFlow<AddExpenseUiState> = _uiState

    val groupId: Int = checkNotNull(savedStateHandle.get<String>("groupId")).toInt()

    private val _currentUserId = MutableStateFlow<Int?>(null)
    private val _currentUsername = MutableStateFlow<String?>(null)

    private val _description = MutableStateFlow("")
    val description: StateFlow<String> = _description

    private val _totalAmount = MutableStateFlow("")
    val totalAmount: StateFlow<String> = _totalAmount

    private val _selectedPayer = MutableStateFlow<MemberInfo?>(null)
    val selectedPayer: StateFlow<MemberInfo?> = _selectedPayer

    private val _splitType = MutableStateFlow("E")
    val splitType: StateFlow<String> = _splitType

    private val _members = MutableStateFlow<List<MemberInfo>>(emptyList())
    val members: StateFlow<List<MemberInfo>> = _members

    private val _manualSplits = MutableStateFlow<List<SplitInfo>>(emptyList())
    val manualSplits: StateFlow<List<SplitInfo>> = _manualSplits

    val calculatedSplits: StateFlow<List<SplitInfo>> = combine(
        _totalAmount,
        _members,
        _splitType,
        _manualSplits
    ) { amount, membersList, type, manual ->
        when (type) {
            "E" -> {
                val totalAmountValue = amount.toDoubleOrNull() ?: 0.0
                if (membersList.isEmpty() || totalAmountValue <= 0.0) {
                    emptyList()
                } else {
                    val total = BigDecimal(totalAmountValue).setScale(2, RoundingMode.HALF_UP)
                    val count = membersList.size
                    val perPerson = total.divide(BigDecimal(count), 2, RoundingMode.DOWN)
                    
                    // Calculate splits, adjusting last one to handle rounding
                    val splits = mutableListOf<SplitInfo>()
                    var runningTotal = BigDecimal.ZERO
                    
                    membersList.forEachIndexed { index, member ->
                        val splitAmount = if (index == membersList.lastIndex) {
                            // Last person gets the remainder to ensure exact total
                            total.subtract(runningTotal)
                        } else {
                            perPerson
                        }
                        splits.add(SplitInfo(member, splitAmount.toPlainString()))
                        runningTotal = runningTotal.add(splitAmount)
                    }
                    splits
                }
            }
            "M" -> manual
            else -> emptyList()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            // Load current user first, then fetch group members
            loadCurrentUser()
            fetchGroupMembers()
        }
    }

    private suspend fun loadCurrentUser() {
        _currentUserId.value = prefsRepository.getUserId().first()
        _currentUsername.value = prefsRepository.getUsername().first()
    }

    private suspend fun fetchGroupMembers() {
        try {
            val groupDetail = ledgerRepository.getGroupDetail(groupId)
            val currentUsername = _currentUsername.value

            // NEW: Use real member IDs from the API (no more hybrid/placeholder IDs!)
            val memberList = groupDetail.members.map { member ->
                MemberInfo(member.id, member.username)
            }

            _members.value = memberList

            // Set current user as default payer
            val currentUserMember = memberList.find { it.username == currentUsername }
            if (currentUserMember != null) {
                _selectedPayer.value = currentUserMember
            } else if (memberList.isNotEmpty()) {
                _selectedPayer.value = memberList.first()
            }

            _manualSplits.value = memberList.map { SplitInfo(it, "0.00") }
        } catch (e: Exception) {
            _uiState.value = AddExpenseUiState.Error("Failed to load members: ${e.message}")
        }
    }

    fun setDescription(value: String) {
        _description.value = value
        clearError()
    }

    fun setTotalAmount(value: String) {
        _totalAmount.value = value
        clearError()
    }

    fun setSplitType(type: String) {
        _splitType.value = type
        clearError()
    }

    fun setSelectedPayer(member: MemberInfo) {
        _selectedPayer.value = member
        clearError()
    }

    fun clearError() {
        if (_uiState.value is AddExpenseUiState.Error) {
            _uiState.value = AddExpenseUiState.Idle
        }
    }

    fun resetState() {
        _uiState.value = AddExpenseUiState.Idle
        _description.value = ""
        _totalAmount.value = ""
        _splitType.value = "E"
    }

    fun updateManualSplit(member: MemberInfo, amount: String) {
        _manualSplits.value = _manualSplits.value.map {
            if (it.member.userId == member.userId) {
                it.copy(amount = amount)
            } else {
                it
            }
        }
    }

    fun createExpense(onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = AddExpenseUiState.Loading

            if (_description.value.isBlank()) {
                _uiState.value = AddExpenseUiState.Error("Description is required")
                return@launch
            }

            val totalAmountValue = _totalAmount.value.toDoubleOrNull()
            if (totalAmountValue == null || totalAmountValue <= 0.0) {
                _uiState.value = AddExpenseUiState.Error("Valid amount is required")
                return@launch
            }

            val payer = _selectedPayer.value
            if (payer == null) {
                _uiState.value = AddExpenseUiState.Error("Please select a payer")
                return@launch
            }

            // REMOVED: Payer restriction - API now properly validates group membership
            // Any group member can be the payer

            val splits = when (_splitType.value) {
                "E" -> calculatedSplits.value
                "M" -> {
                    val manualTotal = _manualSplits.value.sumOf { it.amount.toDoubleOrNull() ?: 0.0 }
                    if (kotlin.math.abs(manualTotal - totalAmountValue) > 0.01) {
                        _uiState.value = AddExpenseUiState.Error("Manual splits must add up to total amount")
                        return@launch
                    }
                    _manualSplits.value.filter { (it.amount.toDoubleOrNull() ?: 0.0) > 0 }
                }
                else -> {
                    _uiState.value = AddExpenseUiState.Error("Invalid split type")
                    return@launch
                }
            }

            if (splits.isEmpty()) {
                _uiState.value = AddExpenseUiState.Error("No valid splits found")
                return@launch
            }

            try {
                // Get current date in YYYY-MM-DD format
                val currentDate = java.time.LocalDate.now().toString()
                
                val request = ExpenseCreateRequest(
                    group = groupId,
                    payer = payer.userId,  // FIXED: Changed from payer_id
                    description = _description.value,
                    total_amount = _totalAmount.value,
                    date = currentDate,    // FIXED: Added required date field
                    splits = splits.map { split ->
                        ExpenseSplitRequest(
                            user_owed = split.member.userId,  // FIXED: Changed from user_owed_id
                            amount_owed = split.amount
                        )
                    }
                )

                ledgerRepository.createExpense(request)
                _uiState.value = AddExpenseUiState.Success
                onSuccess()
            } catch (e: Exception) {
                _uiState.value = AddExpenseUiState.Error(e.message ?: "Failed to create expense")
            }
        }
    }
    
    fun scanReceipt(imageUri: Uri) {
        viewModelScope.launch {
            _uiState.value = AddExpenseUiState.Loading
            try {
                val response = ocrRepository.parseReceipt(imageUri)
                _uiState.value = AddExpenseUiState.OcrSuccess(response.items)
            } catch (e: Exception) {
                _uiState.value = AddExpenseUiState.Error(e.message ?: "Failed to scan receipt")
            }
        }
    }
    
    fun applyOcrResults(assignments: Map<ReceiptItem, List<MemberInfo>>) {
        // Calculate total from OCR items
        val totalBD = assignments.keys.sumOf { it.price_in_cad }.toBigDecimal().setScale(2, RoundingMode.HALF_UP)
        _totalAmount.value = totalBD.toPlainString()
        
        // Calculate splits based on assignments using BigDecimal for precision
        val memberTotals = mutableMapOf<MemberInfo, BigDecimal>()
        
        assignments.forEach { (item, assignedMembers) ->
            if (assignedMembers.isNotEmpty()) {
                val itemPrice = item.price_in_cad.toBigDecimal().setScale(2, RoundingMode.HALF_UP)
                val splitAmount = itemPrice.divide(assignedMembers.size.toBigDecimal(), 2, RoundingMode.DOWN)
                val remainder = itemPrice.subtract(splitAmount.multiply(assignedMembers.size.toBigDecimal()))
                
                assignedMembers.forEachIndexed { index, member ->
                    val amount = if (index == 0) {
                        // First member gets the split amount plus any remainder
                        splitAmount.add(remainder)
                    } else {
                        splitAmount
                    }
                    memberTotals[member] = (memberTotals[member] ?: BigDecimal.ZERO).add(amount)
                }
            }
        }
        
        // Update manual splits with calculated values
        // Adjust the last member's split to ensure total matches exactly
        val membersList = _members.value
        val calculatedSplits = membersList.map { member ->
            memberTotals[member] ?: BigDecimal.ZERO
        }
        val calculatedTotal = calculatedSplits.sumOf { it }
        val diff = totalBD.subtract(calculatedTotal)
        
        _manualSplits.value = membersList.mapIndexed { index, member ->
            val baseAmount = memberTotals[member] ?: BigDecimal.ZERO
            val finalAmount = if (index == membersList.lastIndex) {
                // Last member gets adjustment to match exact total
                baseAmount.add(diff)
            } else {
                baseAmount
            }
            SplitInfo(member, finalAmount.toPlainString())
        }
        
        // Switch to Manual split type to show the calculated splits
        _splitType.value = "M"
        _uiState.value = AddExpenseUiState.Idle
    }
}
