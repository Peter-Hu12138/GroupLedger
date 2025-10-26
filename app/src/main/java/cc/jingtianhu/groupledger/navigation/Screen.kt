package cc.jingtianhu.groupledger.navigation

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Register : Screen("register")
    object ItineraryList : Screen("itinerary_list")
    object ItineraryDetail : Screen("itinerary_detail/{id}") {
        fun createRoute(id: Int) = "itinerary_detail/$id"
    }
    object GenerateItinerary : Screen("generate_itinerary")
    object GroupList : Screen("group_list")
    object GroupDetail : Screen("group_detail/{id}") {
        fun createRoute(id: Int) = "group_detail/$id"
    }
    object AddExpense : Screen("add_expense/{groupId}") {
         fun createRoute(groupId: Int) = "add_expense/$groupId"
    }
    object Balance : Screen("balance/{groupId}") {
        fun createRoute(groupId: Int) = "balance/$groupId"
    }
    object AddGroup : Screen("add_group")
}
