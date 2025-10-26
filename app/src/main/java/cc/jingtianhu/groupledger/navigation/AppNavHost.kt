package cc.jingtianhu.groupledger.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import cc.jingtianhu.groupledger.features.auth.LoginScreen
import cc.jingtianhu.groupledger.features.auth.RegisterScreen
import cc.jingtianhu.groupledger.features.itinerary.detail.ItineraryDetailScreen
import cc.jingtianhu.groupledger.features.itinerary.generate.GenerateItineraryScreen
import cc.jingtianhu.groupledger.features.itinerary.list.ItineraryListScreen
import cc.jingtianhu.groupledger.features.ledger.add_expense.AddExpenseScreen
import cc.jingtianhu.groupledger.features.ledger.add_group.AddGroupScreen
import cc.jingtianhu.groupledger.features.ledger.balance.BalanceScreen
import cc.jingtianhu.groupledger.features.ledger.detail.GroupDetailScreen
import cc.jingtianhu.groupledger.features.ledger.list.GroupListScreen

@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Login.route,
        modifier = modifier
    ) {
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
                onAddGroupClick = { navController.navigate(Screen.AddGroup.route) }
            )
        }
        composable(Screen.AddGroup.route) {
            AddGroupScreen(onGroupAdded = { navController.popBackStack() })
        }
        composable(Screen.ItineraryList.route) {
            ItineraryListScreen(
                onItineraryClick = { itineraryId ->
                    navController.navigate(Screen.ItineraryDetail.createRoute(itineraryId))
                },
                onGenerateItineraryClick = {
                    navController.navigate(Screen.GenerateItinerary.route)
                }
            )
        }
        composable(Screen.ItineraryDetail.route) {
            ItineraryDetailScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(Screen.GenerateItinerary.route) {
            GenerateItineraryScreen(
                onNavigateBack = { navController.popBackStack() },
                onItineraryGenerated = { itineraryId ->
                    navController.navigate(Screen.ItineraryDetail.createRoute(itineraryId)) {
                        popUpTo(Screen.ItineraryList.route)
                    }
                }
            )
        }
        composable(Screen.GroupDetail.route) { backStackEntry ->
            GroupDetailScreen(
                onAddExpenseClick = { groupId ->
                     navController.navigate(Screen.AddExpense.createRoute(groupId))
                },
                onViewBalancesClick = { groupId ->
                    navController.navigate(Screen.Balance.createRoute(groupId))
                },
                shouldRefresh = backStackEntry.savedStateHandle
                    .getStateFlow("refresh", false)
            )
        }
        composable(Screen.AddExpense.route) { 
            AddExpenseScreen(
                onExpenseAdded = { 
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set("refresh", true)
                    navController.popBackStack() 
                }
            )
        }
        composable(Screen.Balance.route) {
            BalanceScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
