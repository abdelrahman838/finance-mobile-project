package com.example.mobilefinance

import com.example.mobilefinance.data.remote.SupabaseAuthRepository
import com.example.mobilefinance.ui.screens.signup.MIN_PASSWORD_LENGTH
import com.example.mobilefinance.ui.screens.signup.SignUpViewModel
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
class SignUpViewModelTest {

    @get:Rule
    val mockitoRule: MockitoRule = MockitoJUnit.rule()

    @Mock
    private lateinit var authRepository: SupabaseAuthRepository

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModel: SignUpViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = SignUpViewModel(authRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun fillValidForm(
        fullName: String = "  Maya Chen  ",
        email: String = "  Maya.Chen@Example.COM ",
        password: String = "SecurePass1",
        confirmPassword: String = "SecurePass1"
    ) {
        viewModel.onFullNameChange(fullName)
        viewModel.onEmailChange(email)
        viewModel.onPasswordChange(password)
        viewModel.onConfirmPasswordChange(confirmPassword)
    }

    @Test
    fun signUp_withEmptyFields_setsAllValidationErrorsAndNeverCallsRepository() = runTest(testDispatcher) {
        viewModel.signUp()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Enter your full name", state.fullNameError)
        assertEquals("Enter your email", state.emailError)
        assertEquals("Use at least $MIN_PASSWORD_LENGTH characters", state.passwordError)
        assertEquals("Confirm your password", state.confirmPasswordError)
        assertFalse(state.isSignedUp)
        verifyNoInteractions(authRepository)
    }

    @Test
    fun signUp_withShortNameInvalidEmailWeakPasswordAndMismatch_setsSpecificFieldErrors() = runTest(testDispatcher) {
        viewModel.onFullNameChange("M")
        viewModel.onEmailChange("not-an-email")
        viewModel.onPasswordChange("PasswordOnly") // >= 8 chars, but no digit
        viewModel.onConfirmPasswordChange("DifferentPass1")

        viewModel.signUp()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Name is too short", state.fullNameError)
        assertEquals("Enter a valid email address", state.emailError)
        assertEquals("Use both letters and numbers", state.passwordError)
        assertEquals("Passwords don't match", state.confirmPasswordError)
        verify(authRepository, never()).signUp(any(), any(), any())
    }

    @Test
    fun signUp_withDigitsOnlyPassword_requiresBothLettersAndNumbers() = runTest(testDispatcher) {
        fillValidForm(password = "12345678", confirmPassword = "12345678")

        viewModel.signUp()
        advanceUntilIdle()

        assertEquals("Use both letters and numbers", viewModel.uiState.value.passwordError)
        verify(authRepository, never()).signUp(any(), any(), any())
    }

    @Test
    fun fieldChangeHandlers_clearCorrespondingErrorsAndFormError() = runTest(testDispatcher) {
        whenever(authRepository.signUp(any(), any(), any()))
            .thenThrow(RuntimeException("Network failure"))

        // Trigger validation errors
        viewModel.signUp()
        assertEquals("Enter your full name", viewModel.uiState.value.fullNameError)

        // Editing each field clears its error
        fillValidForm()
        val clearedState = viewModel.uiState.value
        assertNull(clearedState.fullNameError)
        assertNull(clearedState.emailError)
        assertNull(clearedState.passwordError)
        assertNull(clearedState.confirmPasswordError)

        // Trigger formError, then verify editing a field clears formError
        viewModel.signUp()
        advanceUntilIdle()
        assertEquals(
            "Sign up failed. Please check your connection and try again.",
            viewModel.uiState.value.formError
        )

        viewModel.onFullNameChange("Maya C.")
        assertNull(viewModel.uiState.value.formError)
    }

    @Test
    fun signUp_withValidInputs_trimsNameNormalizesEmailCallsRepositoryAndMarksSignedUp() = runTest(testDispatcher) {
        fillValidForm(
            fullName = "  Maya Chen  ",
            email = "  Maya.Chen@Example.COM ",
            password = "SecurePass1",
            confirmPassword = "SecurePass1"
        )

        viewModel.signUp()
        assertTrue(viewModel.uiState.value.isLoading)

        // Duplicate tap while loading should be ignored
        viewModel.signUp()

        advanceUntilIdle()

        verify(authRepository, times(1)).signUp(
            fullName = "Maya Chen",
            email = "maya.chen@example.com",
            password = "SecurePass1"
        )
        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.isSignedUp)
        assertNull(state.formError)
        assertNull(state.emailError)

        viewModel.onSignUpHandled()
        assertFalse(viewModel.uiState.value.isSignedUp)
    }

    @Test
    fun signUp_whenEmailAlreadyRegistered_setsEmailErrorInsteadOfFormError() = runTest(testDispatcher) {
        whenever(authRepository.signUp("Maya Chen", "maya.chen@example.com", "SecurePass1"))
            .thenThrow(RuntimeException("User already registered"))

        fillValidForm()
        viewModel.signUp()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isSignedUp)
        assertEquals("An account with this email already exists", state.emailError)
        assertNull(state.formError)
    }

    @Test
    fun signUp_whenSupabaseNotConfigured_setsLocalPropertiesFormError() = runTest(testDispatcher) {
        whenever(authRepository.signUp(any(), any(), any()))
            .thenThrow(IllegalStateException("Missing SUPABASE_URL"))

        fillValidForm()
        viewModel.signUp()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isSignedUp)
        assertEquals("Supabase is not configured yet in local.properties", state.formError)
    }

    @Test
    fun signUp_whenUnexpectedExceptionThrown_setsGenericSignUpFormError() = runTest(testDispatcher) {
        whenever(authRepository.signUp(any(), any(), any()))
            .thenThrow(RuntimeException("Socket timeout"))

        fillValidForm()
        viewModel.signUp()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isSignedUp)
        assertEquals(
            "Sign up failed. Please check your connection and try again.",
            state.formError
        )
    }
}
