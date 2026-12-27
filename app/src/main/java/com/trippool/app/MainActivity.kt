package com.trippool.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.trippool.app.ui.navigation.TripPoolNavHost
import com.trippool.app.ui.theme.TrippoolTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TrippoolTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    TripPoolNavHost(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}
