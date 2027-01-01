package com.trippool.app.ui.join

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.trippool.app.ui.components.PrimaryButton
import com.trippool.app.ui.components.ScreenFrame

@Composable
fun JoinTripScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    // remember, not rememberSaveable: the join code is secret and must not be written to saved state.
    var code by remember { mutableStateOf("") }
    var showNote by remember { mutableStateOf(false) }

    ScreenFrame(
        title = "Join a trip",
        modifier = modifier,
        onBack = onBack,
        actions = {
            PrimaryButton("Join", onClick = { showNote = true }, enabled = code.isNotBlank())
        },
    ) {
        Text(
            "Type the code shown on your friend's phone.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = code,
            onValueChange = {
                code = it
                showNote = false
            },
            label = { Text("Join code") },
            singleLine = true,
            // A password keyboard stops the keyboard from learning the code.
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
            modifier = Modifier.fillMaxWidth(),
        )
        if (showNote) {
            Spacer(Modifier.height(16.dp))
            Text("Preview only: joining isn't connected yet.", color = MaterialTheme.colorScheme.primary)
        }
    }
}
