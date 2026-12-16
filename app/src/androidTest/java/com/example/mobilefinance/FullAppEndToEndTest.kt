package com.example.mobilefinance

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mobilefinance.data.remote.SupabaseAuthRepository
import com.example.mobilefinance.data.remote.SupabaseDashboardRepository
import com.example.mobilefinance.data.remote.SupabaseTransactionRepository
import com.example.mobilefinance.data.remote.dto.ProfileDto
import com.example.mobilefinance.data.remote.dto.TransactionDto
import com.example.mobilefinance.ui.navigation.AppNavigation
import com.example.mobilefinance.ui.theme.MobileFinanceTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end full-app instrumented UI test covering the complete user lifecycle across
 * all 6 screens in [AppNavigation]:
 * Sign Up -> Login (auto-prefill) -> Dashboard -> Add Income & Expense ->
 * All Transactions (search & reset filters) -> Edit Transaction (update & delete) -> Dashboard.
 *
 * Uses in-memory fake repositories so the entire multi-screen flow runs fast, offline,
 * and deterministically on any emulator or physical device.
 */
@RunWith(AndroidJUnit4::class)
class FullAppEndToEndTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var fakeAuthRepository: InMemoryAuthRepository
    private lateinit var fakeTransactionRepository: InMemoryTransactionRepository
    private lateinit var dashboardRepository: SupabaseDashboardRepository

    @Before
    fun setUp() {
        fakeAuthRepository = InMemoryAuthRepository()
        fakeTransactionRepository = InMemoryTransactionRepository { fakeAuthRepository.currentUserId() }
        dashboardRepository = SupabaseDashboardRepository(fakeTransactionRepository, fakeAuthRepository)

        composeRule.setContent {
            MobileFinanceTheme {
                AppNavigation(
                    authRepository = fakeAuthRepository,
                    transactionRepository = fakeTransactionRepository,
                    dashboardRepository = dashboardRepository
                )
            }
        }
    }

    @Test
    fun fullAppUserJourney_signUp_login_add_search_edit_andDeleteTransactions() {
        // 1. Navigate from Login -> Sign Up and register a new user
        composeRule.onNodeWithText("Create account").performScrollTo().performClick()

        composeRule.onNodeWithTag("auth_field_full_name").performScrollTo().performTextInput("Maya Chen")
        composeRule.onNodeWithTag("auth_field_email").performScrollTo().performTextInput("maya@example.com")
        composeRule.onNodeWithTag("auth_field_password").performScrollTo().performTextInput("SecurePass1")
        composeRule.onNodeWithTag("auth_field_confirm_password").performScrollTo().performTextInput("SecurePass1")
        Espresso.closeSoftKeyboard()

        composeRule.onNodeWithText("Create Account").performScrollTo().performClick()

        // 2. App returns to LoginScreen with the newly registered email prefilled
        composeRule.onNodeWithText("maya@example.com").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_field_password").performScrollTo().performTextInput("SecurePass1")
        Espresso.closeSoftKeyboard()
        composeRule.onNodeWithText("Log In").performScrollTo().performClick()

        // 3. Dashboard loads with user's profile name and empty transactions state
        composeRule.onNodeWithText("Maya Chen").assertIsDisplayed()
        composeRule.onNodeWithText("TOTAL BALANCE").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasText("No transactions yet", substring = true))
        composeRule.onNodeWithText("No transactions yet", substring = true).assertIsDisplayed()

        // 4. Add an Income transaction (+$3,200.00)
        composeRule.onNodeWithContentDescription("Add transaction").performClick()
        composeRule.onNodeWithText("Add Transaction").assertIsDisplayed()

        composeRule.onNodeWithText("Income").performScrollTo().performClick()
        composeRule.onNodeWithTag("add_merchant_input").performScrollTo().performTextInput("Salary")
        composeRule.onNodeWithTag("add_amount_input").performScrollTo().performTextInput("3200")
        composeRule.onNodeWithTag("add_description_input").performScrollTo().performTextInput("Monthly salary")
        Espresso.closeSoftKeyboard()
        composeRule.onNodeWithText("Save Transaction").performScrollTo().performClick()

        // 5. Back on Dashboard -> Add an Expense transaction (-$84.20)
        composeRule.onNodeWithText("TOTAL BALANCE").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Add transaction").performClick()

        composeRule.onNodeWithTag("add_merchant_input").performScrollTo().performTextInput("Whole Foods")
        composeRule.onNodeWithTag("add_amount_input").performScrollTo().performTextInput("84.20")
        composeRule.onNodeWithTag("add_description_input").performScrollTo().performTextInput("Weekly groceries")
        Espresso.closeSoftKeyboard()
        composeRule.onNodeWithText("Save Transaction").performScrollTo().performClick()

        // 6. Verify Dashboard reflects net balance ($3,115.80) and recent transactions
        composeRule.onNodeWithText("$3,115.80").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasText("Salary"))
        composeRule.onNodeWithText("Whole Foods").assertIsDisplayed()
        composeRule.onNodeWithText("Salary").assertIsDisplayed()

        // 7. Open All Transactions screen -> Search & Reset filters
        composeRule.onNodeWithText("See all").performClick()
        composeRule.onNodeWithText("Transactions").assertIsDisplayed()
        composeRule.onNodeWithText("2 records · All time").assertIsDisplayed()

        composeRule.onNodeWithTag("transactions_search_input").performTextInput("groceries")
        Espresso.closeSoftKeyboard()

        composeRule.onNodeWithText("1 record · All time").assertIsDisplayed()
        composeRule.onNodeWithText("Whole Foods").assertIsDisplayed()
        composeRule.onNodeWithText("Salary").assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Reset filters").performClick()
        composeRule.onNodeWithText("2 records · All time").assertIsDisplayed()

        // 8. Tap "Whole Foods" -> Edit Transaction screen -> Update amount to 100.00
        composeRule.onNodeWithText("Whole Foods").performClick()
        composeRule.onNodeWithText("Edit transaction").assertIsDisplayed()

        composeRule.onNodeWithTag("edit_amount_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("edit_amount_input").performTextInput("100.00")
        Espresso.closeSoftKeyboard()
        composeRule.onNodeWithText("Update Transaction").performScrollTo().performClick()

        // Back on All Transactions -> updated amount (-$100.00) is shown
        composeRule.onNodeWithText("-$100.00").assertIsDisplayed()

        // 9. Tap "Whole Foods" again -> Delete Transaction via confirmation dialog
        composeRule.onNodeWithText("Whole Foods").performClick()
        composeRule.onNodeWithText("Delete Transaction").performScrollTo().performClick()

        composeRule.onNodeWithText(
            "Are you sure you want to delete this transaction? This action cannot be undone."
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Delete").performClick()

        // Back on All Transactions -> only "Salary" remains (1 record)
        composeRule.onNodeWithText("1 record · All time").assertIsDisplayed()
        composeRule.onNodeWithText("Whole Foods").assertDoesNotExist()
        composeRule.onNodeWithText("Salary").assertIsDisplayed()

        // 10. Navigate back to Dashboard -> Balance updated to $3,200.00
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithText("TOTAL BALANCE").assertIsDisplayed()
        composeRule.onNodeWithText("$3,200.00").assertIsDisplayed()
    }

    @Test
    fun authErrorFlows_wrongPasswordOnLogin_andDuplicateAccountOnSignUp() {
        // Seed an existing account
        fakeAuthRepository.seedUser(
            fullName = "Alex Rivera",
            email = "alex@example.com",
            password = "Password123"
        )

        // 1. Wrong password on Login shows friendly error banner
        composeRule.onNodeWithTag("auth_field_email").performScrollTo().performTextInput("alex@example.com")
        composeRule.onNodeWithTag("auth_field_password").performScrollTo().performTextInput("WrongPass1")
        Espresso.closeSoftKeyboard()
        composeRule.onNodeWithText("Log In").performScrollTo().performClick()

        composeRule.onNodeWithText("Incorrect email or password").performScrollTo().assertIsDisplayed()

        // 2. Navigating to Sign Up and registering an already-taken email shows duplicate error
        composeRule.onNodeWithText("Create account").performScrollTo().performClick()

        composeRule.onNodeWithTag("auth_field_full_name").performScrollTo().performTextInput("Alex Clone")
        composeRule.onNodeWithTag("auth_field_email").performScrollTo().performTextInput("alex@example.com")
        composeRule.onNodeWithTag("auth_field_password").performScrollTo().performTextInput("Password123")
        composeRule.onNodeWithTag("auth_field_confirm_password").performScrollTo().performTextInput("Password123")
        Espresso.closeSoftKeyboard()
        composeRule.onNodeWithText("Create Account").performScrollTo().performClick()

        composeRule.onNodeWithText("An account with this email already exists")
            .performScrollTo()
            .assertIsDisplayed()
    }
}

private class InMemoryAuthRepository : SupabaseAuthRepository() {
    private data class Account(val id: String, val fullName: String, val email: String, val password: String)

    private val accounts = mutableMapOf<String, Account>()
    private var signedInId: String? = null

    fun seedUser(fullName: String, email: String, password: String) {
        val normalized = email.trim().lowercase()
        accounts[normalized] = Account("user-${accounts.size + 1}", fullName, normalized, password)
    }

    override suspend fun signUp(fullName: String, email: String, password: String) {
        val normalized = email.trim().lowercase()
        if (accounts.containsKey(normalized)) {
            throw IllegalStateException("User already registered")
        }
        accounts[normalized] = Account("user-${accounts.size + 1}", fullName, normalized, password)
    }

    override suspend fun signIn(email: String, password: String): String {
        val normalized = email.trim().lowercase()
        val account = accounts[normalized]
        if (account == null || account.password != password) {
            throw IllegalArgumentException("Invalid login credentials")
        }
        signedInId = account.id
        return account.id
    }

    override suspend fun signOut() {
        signedInId = null
    }

    override fun currentUserId(): String? = signedInId

    override suspend fun getCurrentProfile(): ProfileDto? {
        val uid = signedInId ?: return null
        val account = accounts.values.find { it.id == uid } ?: return null
        return ProfileDto(id = account.id, name = account.fullName, email = account.email)
    }
}

private class InMemoryTransactionRepository(
    private val currentUserIdProvider: () -> String?
) : SupabaseTransactionRepository() {

    private val items = mutableListOf<TransactionDto>()
    private var nextId = 1L

    override suspend fun refresh(): List<TransactionDto> {
        val uid = currentUserIdProvider()
        val userItems = if (uid == null) emptyList() else items.filter { it.userId == uid }
        transactionsState.value = userItems
        return userItems
    }

    override suspend fun getTransactionById(transactionId: Long): TransactionDto? =
        items.find { it.transactionId == transactionId }

    override suspend fun insertTransaction(
        type: String,
        amount: Double,
        category: String,
        title: String,
        description: String,
        date: String,
        time: String,
        goalId: Long?
    ): TransactionDto {
        val uid = currentUserIdProvider() ?: error("User must be logged in to add a transaction.")
        val created = TransactionDto(
            transactionId = nextId++,
            userId = uid,
            goalId = goalId,
            type = type,
            amount = amount,
            category = category,
            title = title,
            description = description,
            date = date,
            time = time
        )
        items.add(0, created)
        refresh()
        return created
    }

    override suspend fun updateTransaction(
        transactionId: Long,
        type: String,
        amount: Double,
        category: String,
        title: String,
        description: String,
        date: String,
        time: String
    ): TransactionDto {
        val index = items.indexOfFirst { it.transactionId == transactionId }
        require(index >= 0) { "Transaction not found" }
        val updated = items[index].copy(
            type = type,
            amount = amount,
            category = category,
            title = title,
            description = description,
            date = date,
            time = time
        )
        items[index] = updated
        refresh()
        return updated
    }

    override suspend fun deleteTransaction(transactionId: Long) {
        items.removeAll { it.transactionId == transactionId }
        refresh()
    }
}
