package com.trippool.app.transport

import com.google.android.gms.nearby.connection.Strategy
import java.util.Locale

// THROW-AWAY speed-test harness (weeks 1-2). Delete the SpeedTest* files once the strategy is chosen.
// Everything is `internal` so no Nearby type is visible outside the :app module's transport code.

internal enum class SpeedStrategy(val label: String, val strategy: Strategy) {
    CLUSTER("P2P_CLUSTER", Strategy.P2P_CLUSTER),
    STAR("P2P_STAR", Strategy.P2P_STAR),
    POINT_TO_POINT("P2P_POINT_TO_POINT", Strategy.P2P_POINT_TO_POINT),
}

internal enum class SpeedRole { ADVERTISER, DISCOVERER }

internal enum class TransferDirection { SENT, RECEIVED }

internal data class SpeedResult(
    val timestampMs: Long,
    val strategy: String,
    val direction: TransferDirection,
    val sizeBytes: Long,
    val durationMs: Long,
    val setupMs: Long,
    val bandwidthQuality: String,
    val device: String,
    val androidApi: Int,
    val note: String,
) {
    val mbPerSec: Double
        get() = if (durationMs <= 0) 0.0 else sizeBytes / 1_000_000.0 / (durationMs / 1000.0)
    val mbitPerSec: Double get() = mbPerSec * 8

    fun toCsvRow(): String = listOf(
        timestampMs, strategy, direction, sizeBytes / 1_000_000, durationMs,
        String.format(Locale.US, "%.2f", mbPerSec),
        String.format(Locale.US, "%.1f", mbitPerSec),
        setupMs, bandwidthQuality, device, androidApi, note,
    ).joinToString(",") { csvEscape(it.toString()) }

    companion object {
        const val CSV_HEADER =
            "timestamp_ms,strategy,direction,size_mb,duration_ms,mb_per_s,mbit_per_s," +
                "setup_ms,bandwidth_quality,device,android_api,note"

        private fun csvEscape(value: String): String =
            if (value.any { it == ',' || it == '"' || it == '\n' }) {
                "\"" + value.replace("\"", "\"\"") + "\""
            } else value
    }
}
