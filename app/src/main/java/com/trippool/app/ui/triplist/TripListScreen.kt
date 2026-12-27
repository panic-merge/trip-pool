package com.trippool.app.ui.triplist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun TripListScreen(
    onCreateTrip: () -> Unit,
    onJoinTrip: () -> Unit,
    onOpenTrip: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Trip list (placeholder)")
        // Temporary buttons to test navigation.
        Button(onClick = onCreateTrip) { Text("Create trip") }
        Button(onClick = onJoinTrip) { Text("Join trip") }
        Button(onClick = { onOpenTrip("demo-trip") }) { Text("Open demo trip") }
    }
}
