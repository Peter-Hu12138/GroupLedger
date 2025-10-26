package cc.jingtianhu.groupledger.navigation

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import cc.jingtianhu.groupledger.features.auth.LoginScreen
import cc.jingtianhu.groupledger.features.auth.RegisterScreen
import cc.jingtianhu.groupledger.features.ledger.add_expense.AddExpenseScreen
import cc.jingtianhu.groupledger.features.ledger.detail.GroupDetailScreen
import cc.jingtianhu.groupledger.features.ledger.list.GroupListScreen

@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {
    NavHost(navController = navController, startDestination = Screen.Login.route) {
        composable(Screen.Login.route) { 
            LoginScreen(
                onNavigateToGroupList = {
                    navController.navigate(Screen.GroupList.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToRegister = { navController.navigate(Screen.Register.route) }
            )
        }
        composable(Screen.Register.route) { 
            RegisterScreen(
                onNavigateToLogin = { navController.popBackStack() }
            )
        }
        composable(Screen.GroupList.route) {
             GroupListScreen(
                onGroupClick = { groupId ->
                    navController.navigate(Screen.GroupDetail.createRoute(groupId))
                },
                onAddGroupClick = { /* navController.navigate(Screen.AddGroup.route) */ }
            )
        }
        composable(Screen.ItineraryList.route) { Text("Itinerary List Screen") }
        composable(Screen.ItineraryDetail.route) { Text("Itinerary Detail Screen") }
        composable(Screen.GenerateItinerary.route) { Text("Generate Itinerary Screen") }
        composable(Screen.GroupDetail.route) { 
            GroupDetailScreen(
                onAddExpenseClick = { groupId ->
                     navController.navigate(Screen.AddExpense.createRoute(groupId))
                }
            )
        }
        composable(Screen.AddExpense.route) { 
            AddExpenseScreen(
                onExpenseAdded = { navController.popBackStack() }
            )
        }
        composable(Screen.Balance.route) { Text("Balance Screen") }
    }
}
