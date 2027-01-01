package com.trippool.app.ui.trip

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.trippool.app.ui.components.ScreenFrame

@Composable
fun TripScreen(tripId: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    ScreenFrame(title = tripId, modifier = modifier, onBack = onBack) {
        Text("No photos yet", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "Photos and videos shared on this trip will appear here.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
