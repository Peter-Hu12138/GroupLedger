package cc.jingtianhu.groupledger.features.ledger.add_group

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import cc.jingtianhu.groupledger.data.api.CreateGroupRequest
import cc.jingtianhu.groupledger.data.api.UserSearchResult
import cc.jingtianhu.groupledger.data.repository.LedgerRepository
import cc.jingtianhu.groupledger.data.repository.UserRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddGroupViewModelTest {

    @get:Rule
    val instantExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = StandardTestDispatcher()
    
    private lateinit var ledgerRepository: LedgerRepository
    private lateinit var userRepository: UserRepository
    private lateinit var viewModel: AddGroupViewModel

    private val mockSearchResults = listOf(
        UserSearchResult(id = 1, username = "alice"),
        UserSearchResult(id = 2, username = "alice123"),
        UserSearchResult(id = 3, username = "alicia")
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        ledgerRepository = mockk()
        userRepository = mockk()
        viewModel = AddGroupViewModel(ledgerRepository, userRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state should be Idle`() {
        assertEquals(AddGroupUiState.Idle, viewModel.uiState.value)
        assertEquals(emptyList<UserSearchResult>(), viewModel.searchResults.value)
        assertFalse(viewModel.isSearching.value)
    }

    @Test
    fun `searchUsers should return matching users`() = runTest(testDispatcher) {
        // Given
        coEvery { userRepository.searchUsers("alice") } returns mockSearchResults

        // When
        viewModel.searchUsers("alice")
        advanceUntilIdle()

        // Then
        assertEquals(3, viewModel.searchResults.value.size)
        assertEquals("alice", viewModel.searchResults.value[0].username)
        assertEquals(1, viewModel.searchResults.value[0].id)
        assertFalse(viewModel.isSearching.value)
    }

    @Test
    fun `searchUsers should set isSearching during search`() = runTest(testDispatcher) {
        // Given
        coEvery { userRepository.searchUsers(any()) } returns mockSearchResults

        // When
        viewModel.searchUsers("test")
        
        // Then - should be searching before completion
        assertTrue(viewModel.isSearching.value)
        
        advanceUntilIdle()
        assertFalse(viewModel.isSearching.value)
    }

    @Test
    fun `searchUsers should clear results for blank query`() = runTest(testDispatcher) {
        // Given
        coEvery { userRepository.searchUsers("alice") } returns mockSearchResults
        viewModel.searchUsers("alice")
        advanceUntilIdle()
        assertEquals(3, viewModel.searchResults.value.size)

        // When
        viewModel.searchUsers("")

        // Then
        assertEquals(emptyList<UserSearchResult>(), viewModel.searchResults.value)
        coVerify(exactly = 1) { userRepository.searchUsers(any()) }  // Only called once
    }

    @Test
    fun `searchUsers should handle errors gracefully`() = runTest(testDispatcher) {
        // Given
        coEvery { userRepository.searchUsers(any()) } throws Exception("Network error")

        // When
        viewModel.searchUsers("test")
        advanceUntilIdle()

        // Then - should clear results and reset searching state
        assertEquals(emptyList<UserSearchResult>(), viewModel.searchResults.value)
        assertFalse(viewModel.isSearching.value)
    }

    @Test
    fun `clearSearchResults should empty search results`() = runTest(testDispatcher) {
        // Given
        coEvery { userRepository.searchUsers("alice") } returns mockSearchResults
        viewModel.searchUsers("alice")
        advanceUntilIdle()
        assertEquals(3, viewModel.searchResults.value.size)

        // When
        viewModel.clearSearchResults()

        // Then
        assertEquals(emptyList<UserSearchResult>(), viewModel.searchResults.value)
    }

    @Test
    fun `createGroup should use real member IDs from search`() = runTest(testDispatcher) {
        // Given
        val requestSlot = slot<CreateGroupRequest>()
        val mockGroup = mockk<cc.jingtianhu.groupledger.data.api.BillGroup>(relaxed = true)
        coEvery { ledgerRepository.createGroup(capture(requestSlot)) } returns mockGroup

        // When
        viewModel.createGroup("Weekend Trip", listOf(1, 2, 3))
        advanceUntilIdle()

        // Then
        val capturedRequest = requestSlot.captured
        assertEquals("Weekend Trip", capturedRequest.name)
        assertEquals(listOf(1, 2, 3), capturedRequest.members)
        assertEquals(AddGroupUiState.Success, viewModel.uiState.value)
    }

    @Test
    fun `createGroup should set Loading state during execution`() = runTest(testDispatcher) {
        // Given
        val mockGroup = mockk<cc.jingtianhu.groupledger.data.api.BillGroup>(relaxed = true)
        coEvery { ledgerRepository.createGroup(any()) } returns mockGroup

        // When
        viewModel.createGroup("Test Group", listOf(1, 2))
        
        // Then - should be Loading before completion
        assertEquals(AddGroupUiState.Loading, viewModel.uiState.value)
        
        advanceUntilIdle()
        assertEquals(AddGroupUiState.Success, viewModel.uiState.value)
    }

    @Test
    fun `createGroup should handle errors`() = runTest(testDispatcher) {
        // Given
        val errorMessage = "Failed to create group"
        coEvery { ledgerRepository.createGroup(any()) } throws Exception(errorMessage)

        // When
        viewModel.createGroup("Test Group", listOf(1, 2))
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state is AddGroupUiState.Error)
        assertEquals(errorMessage, (state as AddGroupUiState.Error).message)
    }

    @Test
    fun `searchUsers should handle multiple queries sequentially`() = runTest(testDispatcher) {
        // Given
        val results1 = listOf(UserSearchResult(id = 1, username = "alice"))
        val results2 = listOf(UserSearchResult(id = 2, username = "bob"))
        
        coEvery { userRepository.searchUsers("alice") } returns results1
        coEvery { userRepository.searchUsers("bob") } returns results2

        // When
        viewModel.searchUsers("alice")
        advanceUntilIdle()
        assertEquals(1, viewModel.searchResults.value.size)
        assertEquals("alice", viewModel.searchResults.value[0].username)

        viewModel.searchUsers("bob")
        advanceUntilIdle()

        // Then
        assertEquals(1, viewModel.searchResults.value.size)
        assertEquals("bob", viewModel.searchResults.value[0].username)
    }
}
