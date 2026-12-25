package com.trippool.app.transport

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

/**
 * THROW-AWAY debug launcher for the speed test. No Compose, no ViewModel: it reads its settings
 * from intent extras (see README_week1.md), asks for permissions, and prints to Logcat (tag
 * TripPoolSpeed) plus a plain TextView. Needs a debug-only manifest entry from Person 1.
 */
class SpeedTestActivity : ComponentActivity() {

    private lateinit var manager: SpeedTestManager
    private lateinit var statusView: TextView
    private val lines = ArrayDeque<String>()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.all { it }) begin()
        else show("Permissions denied: " + grants.filterValues { !it }.keys.joinToString { it.substringAfterLast('.') })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        statusView = TextView(this).apply {
            textSize = 11f
            setPadding(24, 64, 24, 24)
        }
        setContentView(statusView)
        manager = SpeedTestManager(this, ::show)

        val missing = NearbyPermissions.required(Build.VERSION.SDK_INT)
            .filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isEmpty()) begin() else permissionLauncher.launch(missing.toTypedArray())
    }

    private fun begin() {
        val role = when (intent.getStringExtra("role")) {
            "discover" -> SpeedRole.DISCOVERER
            else -> SpeedRole.ADVERTISER
        }
        val strategy = when (intent.getStringExtra("strategy")) {
            "cluster" -> SpeedStrategy.CLUSTER
            "star" -> SpeedStrategy.STAR
            else -> SpeedStrategy.POINT_TO_POINT
        }
        manager.note = intent.getStringExtra("note") ?: ""
        manager.autoSend(
            sizeMb = intent.getIntExtra("size", 50),
            runs = intent.getIntExtra("send_runs", 0), // 0 = this phone only receives
        )
        manager.start(strategy, role)
    }

    private fun show(line: String) {
        Log.i("TripPoolSpeed", line)
        runOnUiThread {
            lines.addLast(line)
            while (lines.size > 20) lines.removeFirst()
            statusView.text = lines.joinToString("\n")
        }
    }

    override fun onDestroy() {
        manager.shutdown()
        super.onDestroy()
    }
}
