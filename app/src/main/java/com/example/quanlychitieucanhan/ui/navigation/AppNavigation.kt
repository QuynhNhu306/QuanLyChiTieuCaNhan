package com.example.quanlychitieucanhan.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.quanlychitieucanhan.data.database.AppDatabase
import com.example.quanlychitieucanhan.ui.admin.AdminHomeScreen
import com.example.quanlychitieucanhan.ui.admin.NotificationManagementScreen
import com.example.quanlychitieucanhan.ui.admin.UserManagementScreen
import com.example.quanlychitieucanhan.ui.auth.LoginScreen
import com.example.quanlychitieucanhan.ui.auth.RegisterScreen
import com.example.quanlychitieucanhan.ui.auth.ForgotPasswordScreen
import com.example.quanlychitieucanhan.ui.user.*
import com.example.quanlychitieucanhan.viewmodel.*
import com.example.quanlychitieucanhan.viewmodel.ProfileViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

sealed class Screen(val route: String) {
    // Auth
    object Login          : Screen("login")
    object Register       : Screen("register")
    object ForgotPassword : Screen("forgot_password")

    // User
    object Home         : Screen("home/{userId}") {
        fun createRoute(userId: Int) = "home/$userId"
    }
    object Transactions : Screen("transactions/{userId}") {
        fun createRoute(userId: Int) = "transactions/$userId"
    }
    object Categories   : Screen("categories/{userId}") {
        fun createRoute(userId: Int) = "categories/$userId"
    }
    object Budget       : Screen("budget/{userId}") {
        fun createRoute(userId: Int) = "budget/$userId"
    }
    object Statistics   : Screen("statistics/{userId}") {
        fun createRoute(userId: Int) = "statistics/$userId"
    }
    object Notifications: Screen("notifications/{userId}") {
        fun createRoute(userId: Int) = "notifications/$userId"
    }
    object Wallet       : Screen("wallet/{userId}") {
        fun createRoute(userId: Int) = "wallet/$userId"
    }
    object AIChat       : Screen("aichat/{userId}") {
        fun createRoute(userId: Int) = "aichat/$userId"
    }
    object Profile      : Screen("profile/{userId}") {
        fun createRoute(userId: Int) = "profile/$userId"
    }

    // Admin
    object AdminHome             : Screen("admin_home/{userId}") {
        fun createRoute(userId: Int) = "admin_home/$userId"
    }
    object AdminUsers            : Screen("admin_users")
    object AdminNotifications    : Screen("admin_notifications/{userId}") {
        fun createRoute(userId: Int) = "admin_notifications/$userId"
    }
}

@Composable
fun AppNavigation() {
    val navController        = rememberNavController()
    val authViewModel        : AuthViewModel         = viewModel()
    val transactionViewModel : TransactionViewModel  = viewModel()
    val budgetViewModel      : BudgetViewModel       = viewModel()
    val notificationViewModel: NotificationViewModel = viewModel()
    val statisticsViewModel  : StatisticsViewModel   = viewModel()
    val profileViewModel     : ProfileViewModel      = viewModel()
    val walletViewModel      : WalletViewModel       = viewModel()
    val aiViewModel          : AIViewModel           = viewModel()

    val context = LocalContext.current
    val startRoute = remember {
        val prefs = context.getSharedPreferences("auth_prefs", android.content.Context.MODE_PRIVATE)
        val isRemembered = prefs.getBoolean("is_remembered", false)
        val loginTime = prefs.getLong("login_timestamp", 0L)
        val savedUserId = prefs.getInt("saved_user_id", -1)
        val thirtyDaysMillis = 30L * 24 * 60 * 60 * 1000

        if (isRemembered && savedUserId != -1 && (System.currentTimeMillis() - loginTime < thirtyDaysMillis)) {
            val db = AppDatabase.getInstance(context)
            val user = runBlocking(Dispatchers.IO) { db.userDao().findById(savedUserId) }
            if (user != null) {
                transactionViewModel.setUser(user.userId)
                budgetViewModel.setUser(user.userId)
                notificationViewModel.setUser(user.userId)
                statisticsViewModel.setUser(user.userId)
                walletViewModel.setUser(user.userId)
                if (user.role == "ADMIN") Screen.AdminHome.createRoute(user.userId)
                else Screen.Home.createRoute(user.userId)
            } else {
                Screen.Login.route
            }
        } else {
            Screen.Login.route
        }
    }

    NavHost(navController = navController, startDestination = startRoute) {

        // ── Auth ──────────────────────────────────────────────
        composable(Screen.Login.route) {
            LoginScreen(
                viewModel = authViewModel,
                onNavigateToHome = { isAdmin ->
                    val user = authViewModel.currentUser.value
                    if (user != null) {
                        transactionViewModel.setUser(user.userId)
                        budgetViewModel.setUser(user.userId)
                        notificationViewModel.setUser(user.userId)
                        statisticsViewModel.setUser(user.userId)
                        walletViewModel.setUser(user.userId)
                        if (isAdmin)
                            navController.navigate(Screen.AdminHome.createRoute(user.userId)) {
                                popUpTo(Screen.Login.route) { inclusive = true }
                            }
                        else
                            navController.navigate(Screen.Home.createRoute(user.userId)) {
                                popUpTo(Screen.Login.route) { inclusive = true }
                            }
                    }
                },
                onNavigateToRegister = { navController.navigate(Screen.Register.route) },
                onNavigateToForgotPassword = { navController.navigate(Screen.ForgotPassword.route) }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                viewModel = authViewModel,
                onNavigateToLogin = { navController.popBackStack() }
            )
        }

        composable(Screen.ForgotPassword.route) {
            ForgotPasswordScreen(
                viewModel = authViewModel,
                onBackToLogin = { navController.popBackStack() }
            )
        }

        // ── User ──────────────────────────────────────────────
        composable(
            route = Screen.Home.route,
            arguments = listOf(navArgument("userId") { type = NavType.IntType })
        ) { backStack ->
            val routeUserId = backStack.arguments?.getInt("userId") ?: 0
            val currentUid  = authViewModel.currentUser.value?.userId ?: 0
            val userId      = if (routeUserId > 0) routeUserId else currentUid
            HomeScreen(
                userId                   = userId,
                transactionViewModel     = transactionViewModel,
                notificationViewModel    = notificationViewModel,
                onNavigateToTransactions = { navController.navigate(Screen.Transactions.createRoute(userId)) },
                onNavigateToCategories   = { navController.navigate(Screen.Categories.createRoute(userId)) },
                onNavigateToBudget       = { navController.navigate(Screen.Budget.createRoute(userId)) },
                onNavigateToStatistics   = { navController.navigate(Screen.Statistics.createRoute(userId)) },
                onNavigateToWallet       = { navController.navigate(Screen.Wallet.createRoute(userId)) },
                onNavigateToAI           = { navController.navigate(Screen.AIChat.createRoute(userId)) },
                onNavigateToNotifications= { navController.navigate(Screen.Notifications.createRoute(userId)) },
                onNavigateToProfile      = { navController.navigate(Screen.Profile.createRoute(userId)) },
                onLogout = {
                    authViewModel.logout()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.Transactions.route,
            arguments = listOf(navArgument("userId") { type = NavType.IntType })
        ) { backStack ->
            val routeUserId = backStack.arguments?.getInt("userId") ?: 0
            val currentUid  = authViewModel.currentUser.value?.userId ?: 0
            val userId      = if (routeUserId > 0) routeUserId else currentUid
            TransactionScreen(
                userId = userId,
                viewModel = transactionViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.Categories.route,
            arguments = listOf(navArgument("userId") { type = NavType.IntType })
        ) { backStack ->
            val routeUserId = backStack.arguments?.getInt("userId") ?: 0
            val currentUid  = authViewModel.currentUser.value?.userId ?: 0
            val userId      = if (routeUserId > 0) routeUserId else currentUid
            CategoryScreen(
                userId = userId,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.Budget.route,
            arguments = listOf(navArgument("userId") { type = NavType.IntType })
        ) { backStack ->
            val routeUserId = backStack.arguments?.getInt("userId") ?: 0
            val currentUid  = authViewModel.currentUser.value?.userId ?: 0
            val userId      = if (routeUserId > 0) routeUserId else currentUid
            BudgetScreen(
                userId = userId,
                viewModel = budgetViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.Statistics.route,
            arguments = listOf(navArgument("userId") { type = NavType.IntType })
        ) { backStack ->
            val routeUserId = backStack.arguments?.getInt("userId") ?: 0
            val currentUid  = authViewModel.currentUser.value?.userId ?: 0
            val userId      = if (routeUserId > 0) routeUserId else currentUid
            StatisticsScreen(
                userId = userId,
                viewModel = statisticsViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.Wallet.route,
            arguments = listOf(navArgument("userId") { type = NavType.IntType })
        ) { backStack ->
            val routeUserId = backStack.arguments?.getInt("userId") ?: 0
            val currentUid = authViewModel.currentUser.value?.userId ?: 0
            val userId = if (routeUserId > 0) routeUserId else currentUid
            WalletScreen(
                userId = userId,
                viewModel = walletViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.AIChat.route,
            arguments = listOf(navArgument("userId") { type = NavType.IntType })
        ) { backStack ->
            val userId = backStack.arguments?.getInt("userId") ?: 0
            val income by transactionViewModel.totalIncome.collectAsState()
            val expense by transactionViewModel.totalExpense.collectAsState()
            val month by transactionViewModel.selectedMonth.collectAsState()
            val year by transactionViewModel.selectedYear.collectAsState()
            androidx.compose.runtime.LaunchedEffect(userId, income, expense, month, year) {
                aiViewModel.updateFinancialContext(
                    userId  = userId,
                    income  = income,
                    expense = expense,
                    balance = income - expense,
                    month   = month,
                    year    = year
                )
            }
            AIChatScreen(
                userId = userId,
                viewModel = aiViewModel,
                income = income,
                expense = expense,
                walletsSummary = "",
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.Notifications.route,
            arguments = listOf(navArgument("userId") { type = NavType.IntType })
        ) { backStack ->
            val userId = backStack.arguments?.getInt("userId") ?: 0
            UserNotificationScreen(
                userId = userId,
                viewModel = notificationViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        // ── Admin ─────────────────────────────────────────────
        composable(
            route = Screen.AdminHome.route,
            arguments = listOf(navArgument("userId") { type = NavType.IntType })
        ) { backStack ->
            val userId = backStack.arguments?.getInt("userId") ?: 0
            AdminHomeScreen(
                userId = userId,
                onNavigateToUsers         = { navController.navigate(Screen.AdminUsers.route) },
                onNavigateToNotifications = { navController.navigate(Screen.AdminNotifications.createRoute(userId)) },
                onNavigateToAI            = { navController.navigate(Screen.AIChat.createRoute(userId)) },
                onLogout = {
                    authViewModel.logout()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.AdminUsers.route) {
            UserManagementScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = Screen.Profile.route,
            arguments = listOf(navArgument("userId") { type = NavType.IntType })
        ) { backStack ->
            val userId = backStack.arguments?.getInt("userId") ?: 0
            ProfileScreen(
                userId           = userId,
                viewModel        = profileViewModel,
                onBack           = { navController.popBackStack() },
                onAccountDeleted = {
                    authViewModel.logout()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.AdminNotifications.route,
            arguments = listOf(navArgument("userId") { type = NavType.IntType })
        ) { backStack ->
            val userId = backStack.arguments?.getInt("userId") ?: 0
            NotificationManagementScreen(
                userId = userId,
                viewModel = notificationViewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
