package com.trippool.app.ui.triplist

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.trippool.app.ui.components.PrimaryButton
import com.trippool.app.ui.components.ScreenFrame
import com.trippool.app.ui.components.SecondaryButton

@Composable
fun TripListScreen(
    onCreateTrip: () -> Unit,
    onJoinTrip: () -> Unit,
    onOpenTrip: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    ScreenFrame(
        title = "Your trips",
        modifier = modifier,
        actions = {
            PrimaryButton("Create a trip", onClick = onCreateTrip)
            Spacer(Modifier.height(8.dp))
            SecondaryButton("Join a trip", onClick = onJoinTrip)
        },
    ) {
        HorizontalDivider()
        Spacer(Modifier.height(32.dp))
        Text("No trips yet", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "Create a trip, or join a friend's. Photos and videos go straight from phone to phone, " +
                "without internet.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        // Temporary, so the trip screen can still be shown.
        TextButton(onClick = { onOpenTrip("Sample trip") }) { Text("Preview a trip screen") }
    }
}
