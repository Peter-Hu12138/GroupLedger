package cc.jingtianhu.groupledger.features.ledger.add_expense

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.SavedStateHandle
import cc.jingtianhu.groupledger.data.api.BillGroupDetail
import cc.jingtianhu.groupledger.data.api.ExpenseCreateRequest
import cc.jingtianhu.groupledger.data.api.Member
import cc.jingtianhu.groupledger.data.repository.LedgerRepository
import cc.jingtianhu.groupledger.data.repository.PrefsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddExpenseViewModelTest {

    @get:Rule
    val instantExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = StandardTestDispatcher()
    
    private lateinit var ledgerRepository: LedgerRepository
    private lateinit var prefsRepository: PrefsRepository
    private lateinit var savedStateHandle: SavedStateHandle
    private lateinit var viewModel: AddExpenseViewModel

    private val mockMembers = listOf(
        Member(id = 1, username = "alice"),
        Member(id = 2, username = "bob"),
        Member(id = 3, username = "charlie")
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        ledgerRepository = mockk()
        prefsRepository = mockk()
        savedStateHandle = SavedStateHandle(mapOf("groupId" to "123"))
        
        // Default mock behavior
        coEvery { prefsRepository.getUserId() } returns flowOf(1)
        coEvery { prefsRepository.getUsername() } returns flowOf("alice")
        coEvery { ledgerRepository.getGroupDetail(any()) } returns BillGroupDetail(
            id = 123,
            name = "Test Group",
            members = mockMembers,
            created_at = "2025-10-26",
            expenses = emptyList()
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state should be Idle`() {
        viewModel = AddExpenseViewModel(ledgerRepository, prefsRepository, savedStateHandle)
        assertEquals(AddExpenseUiState.Idle, viewModel.uiState.value)
    }

    @Test
    fun `should load members sequentially to avoid race condition`() = runTest(testDispatcher) {
        // Given
        viewModel = AddExpenseViewModel(ledgerRepository, prefsRepository, savedStateHandle)
        
        // When
        advanceUntilIdle()

        // Then - members should be loaded
        assertEquals(3, viewModel.members.value.size)
        assertEquals("alice", viewModel.members.value[0].username)
        assertEquals(1, viewModel.members.value[0].userId)
        
        // Verify sequential calls: getUserId/getUsername BEFORE getGroupDetail
        coVerify(ordering = io.mockk.Ordering.ORDERED) {
            prefsRepository.getUserId()
            prefsRepository.getUsername()
            ledgerRepository.getGroupDetail(123)
        }
    }

    @Test
    fun `should set current user as default payer`() = runTest(testDispatcher) {
        // Given
        viewModel = AddExpenseViewModel(ledgerRepository, prefsRepository, savedStateHandle)
        
        // When
        advanceUntilIdle()

        // Then - alice (current user) should be default payer
        val payer = viewModel.selectedPayer.value
        assertNotNull(payer)
        assertEquals(1, payer!!.userId)
        assertEquals("alice", payer.username)
    }

    @Test
    fun `createExpense should use correct API field names`() = runTest(testDispatcher) {
        // Given
        viewModel = AddExpenseViewModel(ledgerRepository, prefsRepository, savedStateHandle)
        advanceUntilIdle()
        
        val requestSlot = slot<ExpenseCreateRequest>()
        val mockExpense = mockk<cc.jingtianhu.groupledger.data.api.Expense>(relaxed = true)
        coEvery { ledgerRepository.createExpense(capture(requestSlot)) } returns mockExpense

        // When
        viewModel.setDescription("Dinner")
        viewModel.setTotalAmount("100.00")
        viewModel.setSplitType("E")
        // CRITICAL: Must set a payer or validation will fail!
        viewModel.setSelectedPayer(MemberInfo(1, "alice"))
        
        var successCalled = false
        viewModel.createExpense { successCalled = true }
        advanceUntilIdle()

        // Then - verify request uses correct field names
        val capturedRequest = requestSlot.captured
        assertEquals(1, capturedRequest.payer)  // Field is "payer", not "payer_id"
        assertEquals("Dinner", capturedRequest.description)
        assertEquals("100.00", capturedRequest.total_amount)
        assertNotNull(capturedRequest.date)  // Date should be auto-generated
        assertEquals(3, capturedRequest.splits.size)
        
        // Verify split uses "user_owed", not "user_owed_id"
        capturedRequest.splits.forEach { split ->
            assertTrue(split.user_owed in listOf(1, 2, 3))
            assertTrue(split.amount_owed.isNotBlank())
        }
        
        assertTrue(successCalled)
        assertEquals(AddExpenseUiState.Success, viewModel.uiState.value)
    }

    @Test
    fun `createExpense should allow any member as payer`() = runTest(testDispatcher) {
        // Given
        viewModel = AddExpenseViewModel(ledgerRepository, prefsRepository, savedStateHandle)
        advanceUntilIdle()
        
        val requestSlot = slot<ExpenseCreateRequest>()
        val mockExpense = mockk<cc.jingtianhu.groupledger.data.api.Expense>(relaxed = true)
        coEvery { ledgerRepository.createExpense(capture(requestSlot)) } returns mockExpense

        // When - select bob (NOT current user) as payer
        val bobMember = MemberInfo(2, "bob")  // Create member directly
        viewModel.setSelectedPayer(bobMember)
        viewModel.setDescription("Groceries")
        viewModel.setTotalAmount("50.00")
        viewModel.setSplitType("E")
        
        var successCalled = false
        viewModel.createExpense { successCalled = true }
        advanceUntilIdle()

        // Then - should succeed (no "only you can be payer" error)
        assertEquals(AddExpenseUiState.Success, viewModel.uiState.value)
        assertEquals(2, requestSlot.captured.payer)  // bob's ID
        assertTrue(successCalled)
    }

    @Test
    fun `createExpense should auto-generate date field`() = runTest(testDispatcher) {
        // Given
        viewModel = AddExpenseViewModel(ledgerRepository, prefsRepository, savedStateHandle)
        advanceUntilIdle()
        
        val requestSlot = slot<ExpenseCreateRequest>()
        val mockExpense = mockk<cc.jingtianhu.groupledger.data.api.Expense>(relaxed = true)
        coEvery { ledgerRepository.createExpense(capture(requestSlot)) } returns mockExpense

        // When
        viewModel.setSelectedPayer(MemberInfo(1, "alice"))  // Set payer
        viewModel.setDescription("Test")
        viewModel.setTotalAmount("100.00")
        viewModel.setSplitType("E")
        viewModel.createExpense {}
        advanceUntilIdle()

        // Then - date should be auto-generated in YYYY-MM-DD format
        val capturedDate = requestSlot.captured.date
        assertNotNull(capturedDate)
        assertTrue(capturedDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
    }

    @Test
    fun `equal split should divide amount evenly`() = runTest(testDispatcher) {
        // Given
        viewModel = AddExpenseViewModel(ledgerRepository, prefsRepository, savedStateHandle)
        advanceUntilIdle()

        // Verify members loaded
        assertEquals(3, viewModel.members.value.size)

        // When
        viewModel.setTotalAmount("100.00")
        viewModel.setSplitType("E")
        advanceUntilIdle()
        
        // Give the combined StateFlow time to update
        testDispatcher.scheduler.advanceTimeBy(6000) // Past the WhileSubscribed timeout
        advanceUntilIdle()

        // Then
        val splits = viewModel.calculatedSplits.value
        assertEquals(3, splits.size)
        splits.forEach { split ->
            assertEquals("33.33", split.amount)  // 100/3 rounded
        }
    }

    @Test
    fun `manual split validation should reject incorrect totals`() = runTest(testDispatcher) {
        // Given
        viewModel = AddExpenseViewModel(ledgerRepository, prefsRepository, savedStateHandle)
        advanceUntilIdle()
        
        val mockExpense = mockk<cc.jingtianhu.groupledger.data.api.Expense>(relaxed = true)
        coEvery { ledgerRepository.createExpense(any()) } returns mockExpense

        // When
        viewModel.setDescription("Test")
        viewModel.setTotalAmount("100.00")
        viewModel.setSplitType("M")
        
        // Set manual splits that don't add up
        val alice = viewModel.members.value[0]
        val bob = viewModel.members.value[1]
        viewModel.updateManualSplit(alice, "30.00")
        viewModel.updateManualSplit(bob, "20.00")  // Total only 50, not 100
        
        viewModel.createExpense {}
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state is AddExpenseUiState.Error)
        assertTrue((state as AddExpenseUiState.Error).message.contains("add up to total amount"))
    }

    @Test
    fun `should require description`() = runTest(testDispatcher) {
        // Given
        viewModel = AddExpenseViewModel(ledgerRepository, prefsRepository, savedStateHandle)
        advanceUntilIdle()

        // When
        viewModel.setDescription("")  // Empty
        viewModel.setTotalAmount("100.00")
        viewModel.createExpense {}
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state is AddExpenseUiState.Error)
        assertEquals("Description is required", (state as AddExpenseUiState.Error).message)
    }

    @Test
    fun `should require valid amount`() = runTest(testDispatcher) {
        // Given
        viewModel = AddExpenseViewModel(ledgerRepository, prefsRepository, savedStateHandle)
        advanceUntilIdle()

        // When
        viewModel.setDescription("Test")
        viewModel.setTotalAmount("invalid")  // Not a number
        viewModel.createExpense {}
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state is AddExpenseUiState.Error)
        assertEquals("Valid amount is required", (state as AddExpenseUiState.Error).message)
    }

    @Test
    fun `should handle member loading failure gracefully`() = runTest(testDispatcher) {
        // Given
        coEvery { ledgerRepository.getGroupDetail(any()) } throws Exception("Network error")
        
        // When
        viewModel = AddExpenseViewModel(ledgerRepository, prefsRepository, savedStateHandle)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state is AddExpenseUiState.Error)
        assertTrue((state as AddExpenseUiState.Error).message.contains("Failed to load members"))
    }

    @Test
    fun `should use real member IDs from API`() = runTest(testDispatcher) {
        // Given
        viewModel = AddExpenseViewModel(ledgerRepository, prefsRepository, savedStateHandle)
        advanceUntilIdle()

        // Then - members should have real IDs from API, not placeholder IDs
        val members = viewModel.members.value
        assertEquals(3, members.size)
        
        // Verify exact IDs from mock
        assertEquals(1, members[0].userId)
        assertEquals(2, members[1].userId)
        assertEquals(3, members[2].userId)
        
        // No placeholder IDs (1000+)
        assertTrue(members.all { it.userId < 1000 })
    }
}
