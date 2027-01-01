package com.trippool.app.ui.create

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.trippool.app.ui.components.PrimaryButton
import com.trippool.app.ui.components.ScreenFrame

@Composable
fun CreateTripScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    var name by rememberSaveable { mutableStateOf("") }
    var showNote by rememberSaveable { mutableStateOf(false) }

    ScreenFrame(
        title = "New trip",
        modifier = modifier,
        onBack = onBack,
        actions = {
            PrimaryButton("Create trip", onClick = { showNote = true }, enabled = name.isNotBlank())
        },
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
                showNote = false
            },
            label = { Text("Trip name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Next, friends will be able to join with a QR code or a text code.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (showNote) {
            Spacer(Modifier.height(16.dp))
            Text("Preview only: trips aren't saved yet.", color = MaterialTheme.colorScheme.primary)
        }
    }
}
