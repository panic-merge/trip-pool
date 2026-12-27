package com.trippool.app.ui.trip

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun TripScreen(tripId: String, modifier: Modifier = Modifier) {
    Text("Trip screen (placeholder): $tripId", modifier = modifier.fillMaxSize().padding(16.dp))
}
