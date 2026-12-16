package com.example.mobilefinance.ui.navigation

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.mobilefinance.data.remote.SupabaseAuthRepository
import com.example.mobilefinance.data.remote.SupabaseDashboardRepository
import com.example.mobilefinance.data.remote.SupabaseGoalRepository
import com.example.mobilefinance.data.remote.SupabaseTransactionRepository
import com.example.mobilefinance.ui.screens.addTransaction.AddTransactionRoute
import com.example.mobilefinance.ui.screens.addTransaction.AddTransactionViewModel
import com.example.mobilefinance.ui.screens.assistant.AssistantRoute
import com.example.mobilefinance.ui.screens.assistant.AssistantViewModel
import com.example.mobilefinance.ui.screens.dashboard.DashboardRoute
import com.example.mobilefinance.ui.screens.dashboard.DashboardTab
import com.example.mobilefinance.ui.screens.dashboard.DashboardViewModel
import com.example.mobilefinance.ui.screens.editTransaction.EditTransactionRoute
import com.example.mobilefinance.ui.screens.editTransaction.EditTransactionScreenViewModel
import com.example.mobilefinance.ui.screens.goals.GoalsActivity
import com.example.mobilefinance.ui.screens.login.LoginRoute
import com.example.mobilefinance.ui.screens.login.LoginViewModel
import com.example.mobilefinance.ui.screens.signup.SignUpRoute
import com.example.mobilefinance.ui.screens.signup.SignUpViewModel
import com.example.mobilefinance.ui.screens.transactions.AllTransactionsScreen
import com.example.mobilefinance.ui.screens.transactions.AllTransactionsViewModel
import kotlinx.coroutines.launch

object Routes {
    const val LOGIN = "login"
    const val SIGN_UP = "sign_up"
    const val HOME = "home"
    const val DASHBOARD_PATTERN = "dashboard/{userId}"

    fun dashboard(userId: String): String = "dashboard/$userId"
    const val EDIT_TRANSACTION = "edit_transaction"
    const val EDIT_TRANSACTION_PATTERN = "edit_transaction?transactionId={transactionId}"

    fun editTransaction(transactionId: Long): String = "edit_transaction?transactionId=$transactionId"
    fun editTransaction(transactionId: Int): String = "edit_transaction?transactionId=$transactionId"
    const val ADD_TRANSACTION_PATTERN = "add_transaction/{userId}"
    fun addTransaction(userId: String): String = "add_transaction/$userId"
    const val TRANSACTIONS_PATTERN = "transactions/{userId}"
    fun transactions(userId: String): String = "transactions/$userId"
    const val ASSISTANT = "assistant"
}

private const val KEY_SIGNED_UP_EMAIL = "signed_up_email"

@Composable
private fun RefreshOnResume(onRefresh: suspend () -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch { onRefresh() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

@Composable
fun AppNavigation(
    authRepository: SupabaseAuthRepository = remember { SupabaseAuthRepository() },
    transactionRepository: SupabaseTransactionRepository = remember { SupabaseTransactionRepository() },
    dashboardRepository: SupabaseDashboardRepository = remember(transactionRepository, authRepository) {
        SupabaseDashboardRepository(transactionRepository, authRepository)
    },
    goalRepository: SupabaseGoalRepository? = null
) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.LOGIN) {

        composable(Routes.LOGIN) { entry ->
            val loginViewModel: LoginViewModel = viewModel(
                factory = LoginViewModel.provideFactory(authRepository)
            )

            val signedUpEmail = entry.savedStateHandle.get<String>(KEY_SIGNED_UP_EMAIL)
            LaunchedEffect(signedUpEmail) {
                if (signedUpEmail != null) {
                    loginViewModel.prefillEmail(signedUpEmail)
                    entry.savedStateHandle.remove<String>(KEY_SIGNED_UP_EMAIL)
                }
            }

            LoginRoute(
                viewModel = loginViewModel,
                onLoginSuccess = { userId ->
                    navController.navigate(Routes.dashboard(userId)) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onCreateAccount = { navController.navigate(Routes.SIGN_UP) }
            )
        }

        composable(Routes.SIGN_UP) {
            val signUpViewModel: SignUpViewModel = viewModel(
                factory = SignUpViewModel.provideFactory(authRepository)
            )

            SignUpRoute(
                viewModel = signUpViewModel,
                onSignUpSuccess = { email ->
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set(KEY_SIGNED_UP_EMAIL, email)
                    navController.popBackStack()
                },
                onLogIn = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.DASHBOARD_PATTERN,
            arguments = listOf(navArgument("userId") { type = NavType.StringType })
        ) { entry ->
            val userId = entry.arguments?.getString("userId").orEmpty()
            val dashboardViewModel: DashboardViewModel = viewModel(
                key = "dashboard_$userId",
                factory = DashboardViewModel.factory(dashboardRepository)
            )

            LaunchedEffect(userId) {
                dashboardRepository.refresh()
            }
            RefreshOnResume {
                dashboardRepository.refresh()
            }

            val context = LocalContext.current
            DashboardRoute(
                viewModel = dashboardViewModel,
                onAddTransaction = { navController.navigate(Routes.addTransaction(userId)) },
                onSeeAllTransactions = { navController.navigate(Routes.transactions(userId)) },
                onTransactionClick = { id -> navController.navigate(Routes.editTransaction(id)) },
                onTabSelected = { tab ->
                    when (tab) {
                        DashboardTab.SMARTTOY -> navController.navigate(Routes.ASSISTANT)
                        DashboardTab.GOALS ->
                            context.startActivity(Intent(context, GoalsActivity::class.java))
                        else -> Unit
                    }
                }
            )
        }

        composable(Routes.ASSISTANT) {
            val goals = remember(goalRepository, transactionRepository) {
                goalRepository ?: SupabaseGoalRepository(transactionRepository = transactionRepository)
            }
            val assistantViewModel: AssistantViewModel = viewModel(
                factory = AssistantViewModel.provideFactory(transactionRepository, goals)
            )
            AssistantRoute(
                viewModel = assistantViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.ADD_TRANSACTION_PATTERN,
            arguments = listOf(navArgument("userId") { type = NavType.StringType })
        ) {
            val addViewModel: AddTransactionViewModel = viewModel(
                factory = AddTransactionViewModel.provideSupabaseFactory(transactionRepository)
            )
            AddTransactionRoute(
                viewModel = addViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.TRANSACTIONS_PATTERN,
            arguments = listOf(navArgument("userId") { type = NavType.StringType })
        ) { entry ->
            val userId = entry.arguments?.getString("userId").orEmpty()
            val transactionsViewModel: AllTransactionsViewModel = viewModel(
                key = "all_transactions_$userId",
                factory = AllTransactionsViewModel.Factory(transactionRepository)
            )

            LaunchedEffect(userId) {
                runCatching { transactionRepository.refresh() }
            }
            RefreshOnResume {
                runCatching { transactionRepository.refresh() }
            }

            AllTransactionsScreen(
                viewModel = transactionsViewModel,
                onBackClick = { navController.popBackStack() },
                onTransactionClick = { id -> navController.navigate(Routes.editTransaction(id)) }
            )
        }

        composable(Routes.HOME) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Text("Home", style = MaterialTheme.typography.displaySmall)
            }
        }

        composable(
            route = Routes.EDIT_TRANSACTION_PATTERN,
            arguments = listOf(
                navArgument("transactionId") {
                    type = NavType.LongType
                    defaultValue = -1L
                }
            )
        ) {
            val editViewModel: EditTransactionScreenViewModel = viewModel(
                factory = EditTransactionScreenViewModel.provideSupabaseFactory(transactionRepository)
            )

            EditTransactionRoute(
                viewModel = editViewModel,
                onNavigateBack = {
                    val popped = navController.popBackStack()
                    if (!popped) {
                        navController.navigate(Routes.HOME)
                    }
                },
                onMoreClick = {}
            )
        }
    }
}
