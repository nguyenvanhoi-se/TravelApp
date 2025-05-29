package com.example.traveltour.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.traveltour.ui.screen.auth.LoginScreen
import com.example.traveltour.ui.screen.auth.RegisterScreen
import com.example.traveltour.ui.screen.admin.*
import com.example.traveltour.ui.screen.auth.ChangePasswordScreen
import com.example.traveltour.ui.screen.auth.ForgotPasswordScreen
import com.example.traveltour.ui.screen.user.*

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Register : Screen("register")
    object TourDetail : Screen("tourDetail/{tourId}") {
        fun createRoute(tourId: String) = "tourDetail/$tourId"
    }
    object AccountDetail : Screen("accountdetail")
    object Favorite : Screen("favorite")
    object Booking : Screen("booking")
    object ChangePasswordScreen : Screen("changePassword")
    object ForgotPasswordScreen : Screen("forgotPasswordScreen")
    object PaymenScreen : Screen("payment_screen")
    object TourManager : Screen("admin/tour_manager")
    object TopicManager : Screen("admin/topic_manager")
    object BookingManager : Screen("admin/booking_manager")
    object UserManager : Screen("admin/user_manager")
    object BannerManager : Screen("admin/banner_manager")
    object Admin : Screen("admin/TrangChu")
    object Dashboard : Screen("dashboard")
    object ChatScreen : Screen("chat_screen/{chatId}") {
        fun createRoute(chatId: String) = "chat_screen/$chatId"
    }
}

@Composable
fun AppNav(navController: NavHostController) {
    NavHost(navController = navController, startDestination = Screen.Login.route) {

        composable(Screen.Login.route) {
            LoginScreen(navController)
        }
        composable(Screen.Register.route) {
            RegisterScreen(navController)
        }
        composable(Screen.ChangePasswordScreen.route){
            ChangePasswordScreen(navController)
        }
        composable(Screen.ForgotPasswordScreen.route){
            ForgotPasswordScreen(navController)
        }
        composable(Screen.TourDetail.route) { backStackEntry ->
            val tourId = backStackEntry.arguments?.getString("tourId") ?: ""
            TourDetailScreen(navController, tourId)
        }
        composable(Screen.Favorite.route) {
            FavoriteScreen(navController)
        }
        composable(Screen.Booking.route) {
            BookingScreen(navController)
        }
        composable("payment_screen/{tourId}/{userName}/{userEmail}/{userPhone}") { backStackEntry ->
            val tourId = backStackEntry.arguments?.getString("tourId") ?: ""
            val userName = backStackEntry.arguments?.getString("userName") ?: ""
            val userEmail = backStackEntry.arguments?.getString("userEmail") ?: ""
            val userPhone = backStackEntry.arguments?.getString("userPhone") ?: ""
            PaymentScreen(navController, tourId, userName, userEmail, userPhone)
        }
        composable(Screen.AccountDetail.route) {
            AccountDetailScreen(navController)
        }
        composable(Screen.UserManager.route) {
            UserManagerScreen(navController)
        }
        composable(Screen.TourManager.route) {
            TourManagerScreen(navController)
        }
        composable(Screen.TopicManager.route) {
            TopicManagerScreen(navController)
        }
        composable(Screen.BookingManager.route) {
            BookingManagerScreen(navController)
        }
        composable(Screen.BannerManager.route) {
            BannerManagerScreen(navController)
        }
        composable(Screen.Admin.route) {
            HomeAdminScreen(navController)
        }
        composable(Screen.ChatScreen.route) { backStackEntry ->
            val chatId = backStackEntry.arguments?.getString("chatId") ?: ""
            ChatScreen(navController, chatId)
        }
        composable(Screen.Dashboard.route) {
            DashboardScreen(navController)
        }
    }
}
