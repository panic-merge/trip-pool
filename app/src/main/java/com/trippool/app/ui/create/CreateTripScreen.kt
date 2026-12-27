package com.trippool.app.ui.create

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun CreateTripScreen(modifier: Modifier = Modifier) {
    Text("Create trip (placeholder)", modifier = modifier.fillMaxSize().padding(16.dp))
}
