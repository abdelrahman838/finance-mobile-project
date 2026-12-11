package com.example.mobilefinance

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Full-Activity instrumented UI tests launching [MainActivity] and combining
 * Compose UI assertions/interactions with Espresso device actions
 * ([Espresso.closeSoftKeyboard] and [Espresso.pressBack]).
 */
@RunWith(AndroidJUnit4::class)
class MainActivityEspressoTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appLaunchesOnLoginScreen_andShowsValidationErrorsOnEmptySubmit() {
        composeRule.onNodeWithText("Welcome", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Log In").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Create account").performScrollTo().assertIsDisplayed()

        val passwordErrorMatcher = hasText("Enter your password") and !hasSetTextAction()
        composeRule.onNode(passwordErrorMatcher).assertDoesNotExist()

        composeRule.onNodeWithText("Log In").performScrollTo().performClick()

        composeRule.onNodeWithText("Enter your email").performScrollTo().assertIsDisplayed()
        composeRule.onNode(passwordErrorMatcher).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun loginScreen_validatesEmailFormat_showsValidCheckmark_andTogglesPasswordVisibility() {
        composeRule.onNodeWithTag("auth_field_email")
            .performScrollTo()
            .performTextInput("invalid-email")
        Espresso.closeSoftKeyboard()

        composeRule.onNodeWithText("Log In").performScrollTo().performClick()
        composeRule.onNodeWithText("Enter a valid email address").performScrollTo().assertIsDisplayed()

        // Entering a valid email clears the error and reveals the green "Valid" icon
        composeRule.onNodeWithTag("auth_field_email").performTextClearance()
        composeRule.onNodeWithTag("auth_field_email").performTextInput("maya@example.com")
        Espresso.closeSoftKeyboard()

        composeRule.onNodeWithText("Enter a valid email address").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Valid").assertIsDisplayed()

        // Toggle password visibility icon
        composeRule.onNodeWithTag("auth_field_password")
            .performScrollTo()
            .performTextInput("Secret123")
        Espresso.closeSoftKeyboard()

        composeRule.onNodeWithContentDescription("Show password").performClick()
        composeRule.onNodeWithContentDescription("Hide password").assertIsDisplayed()
    }

    @Test
    fun navigateLoginToSignUp_validatesSignUpFields_andReturnsOnEspressoPressBack() {
        composeRule.onNodeWithText("Create account").performScrollTo().performClick()

        composeRule.onNodeWithText("Create Account").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("auth_field_full_name")
            .performScrollTo()
            .performTextInput("M")
        composeRule.onNodeWithTag("auth_field_password")
            .performScrollTo()
            .performTextInput("short")
        composeRule.onNodeWithTag("auth_field_confirm_password")
            .performScrollTo()
            .performTextInput("mismatch")
        Espresso.closeSoftKeyboard()

        composeRule.onNodeWithText("Create Account").performScrollTo().performClick()

        composeRule.onNodeWithText("Name is too short").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Enter your email").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Use at least 8 characters").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Passwords don't match").performScrollTo().assertIsDisplayed()

        // Hardware back press via Espresso should pop back to LoginScreen
        Espresso.pressBack()
        composeRule.onNodeWithText("Log In").performScrollTo().assertIsDisplayed()
    }
}
