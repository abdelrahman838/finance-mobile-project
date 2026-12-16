package com.example.mobilefinance

import com.example.mobilefinance.data.remote.SupabaseAuthRepository
import com.example.mobilefinance.ui.screens.login.LoginViewModel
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnit
import org.mockito.junit.MockitoRule
import org.mockito.kotlin.any
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LoginViewModelTest {

    @get:Rule
    val mockitoRule: MockitoRule = MockitoJUnit.rule()

    @Mock
    private lateinit var authRepository: SupabaseAuthRepository

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModel: LoginViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = LoginViewModel(authRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun login_withBlankEmailAndPassword_setsFieldErrorsAndNeverCallsRepository() = runTest(testDispatcher) {
        viewModel.onEmailChange("   ")
        viewModel.onPasswordChange("")

        viewModel.login()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Enter your email", state.emailError)
        assertEquals("Enter your password", state.passwordError)
        assertFalse(state.isLoading)
        assertNull(state.loggedInUserId)
        verifyNoInteractions(authRepository)
    }

    @Test
    fun login_withInvalidEmailFormat_setsEmailErrorAndNeverCallsSignIn() = runTest(testDispatcher) {
        viewModel.onEmailChange("not-a-valid-email")
        viewModel.onPasswordChange("Password123")

        viewModel.login()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Enter a valid email address", state.emailError)
        assertNull(state.passwordError)
        verify(authRepository, never()).signIn(any(), any())
    }

    @Test
    fun onEmailAndPasswordChange_clearPreviousFieldAndFormErrors() = runTest(testDispatcher) {
        whenever(authRepository.signIn(any(), any()))
            .thenThrow(RuntimeException("Invalid login credentials"))

        // Trigger validation errors first
        viewModel.login()
        assertEquals("Enter your email", viewModel.uiState.value.emailError)
        assertEquals("Enter your password", viewModel.uiState.value.passwordError)

        // Editing fields clears field errors
        viewModel.onEmailChange("maya@example.com")
        assertNull(viewModel.uiState.value.emailError)

        viewModel.onPasswordChange("wrongpass")
        assertNull(viewModel.uiState.value.passwordError)

        // Trigger formError from repository failure, then verify editing clears formError
        viewModel.login()
        advanceUntilIdle()
        assertEquals("Incorrect email or password", viewModel.uiState.value.formError)

        viewModel.onPasswordChange("newpass")
        assertNull(viewModel.uiState.value.formError)
    }

    @Test
    fun prefillEmail_setsEmailOnlyWhenCurrentEmailIsEmpty() {
        viewModel.prefillEmail("maya@example.com")
        assertEquals("maya@example.com", viewModel.uiState.value.email)

        viewModel.prefillEmail("other@example.com")
        assertEquals("maya@example.com", viewModel.uiState.value.email)
    }

    @Test
    fun login_withValidCredentials_normalizesEmailCallsRepositoryAndUpdatesUserId() = runTest(testDispatcher) {
        whenever(authRepository.signIn("maya@example.com", "Secret123"))
            .thenReturn("user-uuid-123")

        viewModel.onEmailChange("  Maya@Example.COM  ")
        viewModel.onPasswordChange("Secret123")

        viewModel.login()
        assertTrue(viewModel.uiState.value.isLoading)

        // Duplicate tap while loading should be ignored
        viewModel.login()

        advanceUntilIdle()

        verify(authRepository, times(1)).signIn("maya@example.com", "Secret123")
        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("user-uuid-123", state.loggedInUserId)
        assertNull(state.formError)

        // Handling navigation clears loggedInUserId and password
        viewModel.onLoginHandled()
        assertNull(viewModel.uiState.value.loggedInUserId)
        assertEquals("", viewModel.uiState.value.password)
    }

    @Test
    fun login_whenInvalidCredentialsThrown_mapsToIncorrectEmailOrPasswordError() = runTest(testDispatcher) {
        whenever(authRepository.signIn("maya@example.com", "wrongpass"))
            .thenThrow(RuntimeException("Invalid login credentials"))

        viewModel.onEmailChange("maya@example.com")
        viewModel.onPasswordChange("wrongpass")
        viewModel.login()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNull(state.loggedInUserId)
        assertEquals("Incorrect email or password", state.formError)
    }

    @Test
    fun login_whenEmailNotConfirmedThrown_mapsToConfirmationPrompt() = runTest(testDispatcher) {
        whenever(authRepository.signIn("maya@example.com", "Secret123"))
            .thenThrow(RuntimeException("Email not confirmed"))

        viewModel.onEmailChange("maya@example.com")
        viewModel.onPasswordChange("Secret123")
        viewModel.login()
        advanceUntilIdle()

        assertEquals("Please confirm your email address first", viewModel.uiState.value.formError)
    }

    @Test
    fun login_whenSupabaseNotConfiguredThrown_mapsToLocalPropertiesMessage() = runTest(testDispatcher) {
        whenever(authRepository.signIn(any(), any()))
            .thenThrow(IllegalStateException("Missing SUPABASE_URL"))

        viewModel.onEmailChange("maya@example.com")
        viewModel.onPasswordChange("Secret123")
        viewModel.login()
        advanceUntilIdle()

        assertEquals(
            "Supabase is not configured yet in local.properties",
            viewModel.uiState.value.formError
        )
    }

    @Test
    fun login_whenUnexpectedExceptionThrown_mapsToGenericConnectionMessage() = runTest(testDispatcher) {
        whenever(authRepository.signIn(any(), any()))
            .thenThrow(RuntimeException("Connection timed out"))

        viewModel.onEmailChange("maya@example.com")
        viewModel.onPasswordChange("Secret123")
        viewModel.login()
        advanceUntilIdle()

        assertEquals(
            "Login failed. Please check your connection and try again.",
            viewModel.uiState.value.formError
        )
    }
}
