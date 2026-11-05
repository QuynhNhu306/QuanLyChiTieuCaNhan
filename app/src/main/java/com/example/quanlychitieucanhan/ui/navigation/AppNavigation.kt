package com.example.quanlychitieucanhan.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.quanlychitieucanhan.ui.admin.AdminHomeScreen
import com.example.quanlychitieucanhan.ui.admin.NotificationManagementScreen
import com.example.quanlychitieucanhan.ui.admin.UserManagementScreen
import com.example.quanlychitieucanhan.ui.auth.LoginScreen
import com.example.quanlychitieucanhan.ui.auth.RegisterScreen
import com.example.quanlychitieucanhan.ui.user.*
import com.example.quanlychitieucanhan.viewmodel.*
import com.example.quanlychitieucanhan.viewmodel.ProfileViewModel

sealed class Screen(val route: String) {
    // Auth
    object Login    : Screen("login")
    object Register : Screen("register")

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

    NavHost(navController = navController, startDestination = Screen.Login.route) {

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
                onNavigateToForgotPassword = { }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                viewModel = authViewModel,
                onNavigateToLogin = { navController.popBackStack() }
            )
        }

        // ── User ──────────────────────────────────────────────
        composable(
            route = Screen.Home.route,
            arguments = listOf(navArgument("userId") { type = NavType.IntType })
        ) { backStack ->
            val userId = backStack.arguments?.getInt("userId") ?: 0
            HomeScreen(
                userId = userId,
                transactionViewModel = transactionViewModel,
                onNavigateToTransactions = { navController.navigate(Screen.Transactions.createRoute(userId)) },
                onNavigateToCategories   = { navController.navigate(Screen.Categories.createRoute(userId)) },
                onNavigateToBudget       = { navController.navigate(Screen.Budget.createRoute(userId)) },
                onNavigateToStatistics   = { navController.navigate(Screen.Statistics.createRoute(userId)) },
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
            val userId = backStack.arguments?.getInt("userId") ?: 0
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
            val userId = backStack.arguments?.getInt("userId") ?: 0
            CategoryScreen(
                userId = userId,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.Budget.route,
            arguments = listOf(navArgument("userId") { type = NavType.IntType })
        ) { backStack ->
            val userId = backStack.arguments?.getInt("userId") ?: 0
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
            val userId = backStack.arguments?.getInt("userId") ?: 0
            StatisticsScreen(
                userId = userId,
                viewModel = statisticsViewModel,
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
