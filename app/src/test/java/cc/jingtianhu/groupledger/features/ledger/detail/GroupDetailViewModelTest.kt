package cc.jingtianhu.groupledger.features.ledger.detail

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.SavedStateHandle
import cc.jingtianhu.groupledger.data.api.BillGroupDetail
import cc.jingtianhu.groupledger.data.api.Expense
import cc.jingtianhu.groupledger.data.api.ExpenseSplitRead
import cc.jingtianhu.groupledger.data.api.Member
import cc.jingtianhu.groupledger.data.repository.LedgerRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GroupDetailViewModelTest {

    @get:Rule
    val instantExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = StandardTestDispatcher()
    
    private lateinit var ledgerRepository: LedgerRepository
    private lateinit var savedStateHandle: SavedStateHandle
    private lateinit var viewModel: GroupDetailViewModel

    private val mockMembers = listOf(
        Member(id = 1, username = "alice"),
        Member(id = 2, username = "bob")
    )

    private val mockExpense = Expense(
        id = 1,
        group = 123,
        description = "Dinner",
        total_amount = "100.00",
        split_type = "E",
        payer = 1,  // Int (user ID)
        payer_username = "alice",  // String for display
        date = "2025-10-26",
        splits_read = listOf(
            ExpenseSplitRead(
                user_owed = 1,
                user_owed_username = "alice",
                amount_owed = "50.00"
            ),
            ExpenseSplitRead(
                user_owed = 2,
                user_owed_username = "bob",
                amount_owed = "50.00"
            )
        ),
        item_data_json = null,
        receipt_image = null
    )

    private val mockGroupDetail = BillGroupDetail(
        id = 123,
        name = "Test Group",
        members = mockMembers,
        created_at = "2025-10-26",
        expenses = listOf(mockExpense)
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        ledgerRepository = mockk()
        savedStateHandle = SavedStateHandle(mapOf("id" to "123"))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state should be Loading`() {
        viewModel = GroupDetailViewModel(ledgerRepository, savedStateHandle)
        assertTrue(viewModel.groupDetailState.value is UiState.Loading)
    }

    @Test
    fun `should load group details on init`() = runTest(testDispatcher) {
        // Given
        coEvery { ledgerRepository.getGroupDetail(123) } returns mockGroupDetail

        // When
        viewModel = GroupDetailViewModel(ledgerRepository, savedStateHandle)
        advanceUntilIdle()

        // Then
        val state = viewModel.groupDetailState.value
        assertTrue(state is UiState.Success)
        assertEquals("Test Group", (state as UiState.Success).data.name)
        assertEquals(2, state.data.members.size)
        assertEquals(1, state.data.expenses.size)
    }

    @Test
    fun `should display expense with payer_username not payer ID`() = runTest(testDispatcher) {
        // Given
        coEvery { ledgerRepository.getGroupDetail(123) } returns mockGroupDetail

        // When
        viewModel = GroupDetailViewModel(ledgerRepository, savedStateHandle)
        advanceUntilIdle()

        // Then
        val state = viewModel.groupDetailState.value
        assertTrue(state is UiState.Success)
        
        val expense = (state as UiState.Success).data.expenses[0]
        assertEquals(1, expense.payer)  // Int (user ID)
        assertEquals("alice", expense.payer_username)  // String for display
    }

    @Test
    fun `should parse splits_read as structured objects`() = runTest(testDispatcher) {
        // Given
        coEvery { ledgerRepository.getGroupDetail(123) } returns mockGroupDetail

        // When
        viewModel = GroupDetailViewModel(ledgerRepository, savedStateHandle)
        advanceUntilIdle()

        // Then
        val state = viewModel.groupDetailState.value
        assertTrue(state is UiState.Success)
        
        val expense = (state as UiState.Success).data.expenses[0]
        assertEquals(2, expense.splits_read.size)
        
        // Verify structured split objects
        val split1 = expense.splits_read[0]
        assertEquals(1, split1.user_owed)
        assertEquals("alice", split1.user_owed_username)
        assertEquals("50.00", split1.amount_owed)
    }

    @Test
    fun `refresh should reload group details`() = runTest(testDispatcher) {
        // Given
        coEvery { ledgerRepository.getGroupDetail(123) } returns mockGroupDetail
        viewModel = GroupDetailViewModel(ledgerRepository, savedStateHandle)
        advanceUntilIdle()

        // When
        viewModel.refresh()
        advanceUntilIdle()

        // Then
        coVerify(exactly = 2) { ledgerRepository.getGroupDetail(123) }
        assertTrue(viewModel.groupDetailState.value is UiState.Success)
    }

    @Test
    fun `refresh should trigger auto-refresh after expense added`() = runTest(testDispatcher) {
        // Given - initial state with 1 expense
        coEvery { ledgerRepository.getGroupDetail(123) } returns mockGroupDetail
        viewModel = GroupDetailViewModel(ledgerRepository, savedStateHandle)
        advanceUntilIdle()
        
        val initialState = viewModel.groupDetailState.value
        assertTrue(initialState is UiState.Success)
        assertEquals(1, (initialState as UiState.Success<BillGroupDetail>).data.expenses.size)

        // When - simulate new expense added, then refresh
        val updatedGroupDetail = mockGroupDetail.copy(
            expenses = listOf(
                mockExpense,
                mockExpense.copy(id = 2, group = 123, description = "Groceries")
            )
        )
        coEvery { ledgerRepository.getGroupDetail(123) } returns updatedGroupDetail
        
        viewModel.refresh()
        advanceUntilIdle()

        // Then - should show updated data with 2 expenses
        val newState = viewModel.groupDetailState.value
        assertTrue(newState is UiState.Success)
        assertEquals(2, (newState as UiState.Success<BillGroupDetail>).data.expenses.size)
    }

    @Test
    fun `should handle loading error gracefully`() = runTest(testDispatcher) {
        // Given
        coEvery { ledgerRepository.getGroupDetail(123) } throws Exception("Network error")

        // When
        viewModel = GroupDetailViewModel(ledgerRepository, savedStateHandle)
        advanceUntilIdle()

        // Then
        val state = viewModel.groupDetailState.value
        assertTrue(state is UiState.Error)
        assertEquals("Network error", (state as UiState.Error).message)
    }

    @Test
    fun `should set Loading state during refresh`() = runTest(testDispatcher) {
        // Given
        coEvery { ledgerRepository.getGroupDetail(123) } returns mockGroupDetail
        viewModel = GroupDetailViewModel(ledgerRepository, savedStateHandle)
        advanceUntilIdle()

        // When
        viewModel.refresh()

        // Then - immediately after refresh call, state should be Loading
        assertTrue(viewModel.groupDetailState.value is UiState.Loading)
        
        advanceUntilIdle()
        assertTrue(viewModel.groupDetailState.value is UiState.Success)
    }

    @Test
    fun `should handle expenses with required date field`() = runTest(testDispatcher) {
        // Given
        coEvery { ledgerRepository.getGroupDetail(123) } returns mockGroupDetail

        // When
        viewModel = GroupDetailViewModel(ledgerRepository, savedStateHandle)
        advanceUntilIdle()

        // Then
        val state = viewModel.groupDetailState.value
        assertTrue(state is UiState.Success)
        
        val expense = (state as UiState.Success).data.expenses[0]
        assertEquals("2025-10-26", expense.date)
    }
}
