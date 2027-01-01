package com.trippool.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.trippool.app.ui.create.CreateTripScreen
import com.trippool.app.ui.join.JoinTripScreen
import com.trippool.app.ui.trip.TripScreen
import com.trippool.app.ui.triplist.TripListScreen

/** All navigation is here. Screens only get callbacks, never the NavController. */
@Composable
fun TripPoolNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    // navigateUp does nothing harmful if Back is tapped twice quickly.
    val goBack: () -> Unit = { navController.navigateUp() }

    NavHost(
        navController = navController,
        startDestination = TripListRoute,
        modifier = modifier,
    ) {
        composable<TripListRoute> {
            TripListScreen(
                onCreateTrip = { navController.navigate(CreateTripRoute) },
                onJoinTrip = { navController.navigate(JoinTripRoute) },
                onOpenTrip = { tripId -> navController.navigate(TripRoute(tripId)) },
            )
        }
        composable<CreateTripRoute> {
            CreateTripScreen(onBack = goBack)
        }
        composable<JoinTripRoute> {
            JoinTripScreen(onBack = goBack)
        }
        composable<TripRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<TripRoute>()
            TripScreen(tripId = route.tripId, onBack = goBack)
        }
    }
}
