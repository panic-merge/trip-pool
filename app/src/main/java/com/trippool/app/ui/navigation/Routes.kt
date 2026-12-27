package com.trippool.app.ui.navigation

import kotlinx.serialization.Serializable

// One type for each screen. A route with data is a data class.

@Serializable
data object TripListRoute

@Serializable
data object CreateTripRoute

@Serializable
data object JoinTripRoute

@Serializable
data class TripRoute(val tripId: String)
