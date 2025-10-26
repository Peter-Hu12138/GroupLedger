package cc.jingtianhu.groupledger.features.auth

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import cc.jingtianhu.groupledger.data.api.LoginResponse
import cc.jingtianhu.groupledger.data.api.UserInfo
import cc.jingtianhu.groupledger.data.repository.AuthRepository
import cc.jingtianhu.groupledger.data.repository.PrefsRepository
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
class LoginViewModelTest {

    @get:Rule
    val instantExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = StandardTestDispatcher()
    
    private lateinit var authRepository: AuthRepository
    private lateinit var prefsRepository: PrefsRepository
    private lateinit var viewModel: LoginViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        authRepository = mockk()
        prefsRepository = mockk(relaxed = true)
        viewModel = LoginViewModel(authRepository, prefsRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state should be Idle`() {
        assertEquals(LoginUiState.Idle, viewModel.uiState.value)
    }

    @Test
    fun `login success should save token and user info`() = runTest(testDispatcher) {
        // Given
        val username = "testuser"
        val password = "password123"
        val mockResponse = LoginResponse(
            token = "test_token_123",
            user = UserInfo(id = 1, username = "testuser")
        )
        
        coEvery { authRepository.login(username, password) } returns mockResponse

        // When
        viewModel.login(username, password)
        advanceUntilIdle()

        // Then
        assertEquals(LoginUiState.Success, viewModel.uiState.value)
        
        // Verify all user info was saved
        coVerify { prefsRepository.saveToken("test_token_123") }
        coVerify { prefsRepository.saveUserId(1) }
        coVerify { prefsRepository.saveUsername("testuser") }
    }

    @Test
    fun `login should set Loading state during execution`() = runTest(testDispatcher) {
        // Given
        val mockResponse = LoginResponse(
            token = "test_token",
            user = UserInfo(id = 1, username = "testuser")
        )
        coEvery { authRepository.login(any(), any()) } returns mockResponse

        // When
        viewModel.login("user", "pass")
        
        // Then - state should be Loading before completion
        assertEquals(LoginUiState.Loading, viewModel.uiState.value)
        
        advanceUntilIdle()
        assertEquals(LoginUiState.Success, viewModel.uiState.value)
    }

    @Test
    fun `login failure should emit Error state with message`() = runTest(testDispatcher) {
        // Given
        val errorMessage = "Invalid credentials"
        coEvery { authRepository.login(any(), any()) } throws Exception(errorMessage)

        // When
        viewModel.login("user", "wrongpass")
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state is LoginUiState.Error)
        assertEquals(errorMessage, (state as LoginUiState.Error).message)
    }

    @Test
    fun `login failure with null message should use default error`() = runTest(testDispatcher) {
        // Given
        coEvery { authRepository.login(any(), any()) } throws Exception()

        // When
        viewModel.login("user", "pass")
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state is LoginUiState.Error)
        assertEquals("An unknown error occurred", (state as LoginUiState.Error).message)
    }

    @Test
    fun `login should not save anything on failure`() = runTest(testDispatcher) {
        // Given
        coEvery { authRepository.login(any(), any()) } throws Exception("Network error")

        // When
        viewModel.login("user", "pass")
        advanceUntilIdle()

        // Then
        coVerify(exactly = 0) { prefsRepository.saveToken(any()) }
        coVerify(exactly = 0) { prefsRepository.saveUserId(any()) }
        coVerify(exactly = 0) { prefsRepository.saveUsername(any()) }
    }
}
