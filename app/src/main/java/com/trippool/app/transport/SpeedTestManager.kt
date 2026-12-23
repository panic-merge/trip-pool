package com.trippool.app.transport

import android.content.Context
import android.os.Build
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.BandwidthInfo
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsStatusCodes
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random

/**
 * Measures Nearby Connections throughput for each Strategy. No UI: output goes to [onLog]
 * (the activity prints it to Logcat and the screen). Result rows are logged as "CSV <row>".
 *
 * Flow: phone A advertises, phone B discovers and requests a connection, both auto-accept
 * (TEST ONLY: the real transport verifies the group with HMAC), then the phone started with
 * send_runs > 0 sends generated FILE payloads and BOTH phones time each transfer.
 * No group secret is involved anywhere in this harness.
 */
internal class SpeedTestManager(
    context: Context,
    private val onLog: (String) -> Unit,
) {
    private val appContext = context.applicationContext
    private val client = Nearby.getConnectionsClient(appContext)
    private val deviceName = "${Build.MODEL}-${(100..999).random()}"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val clock = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    /** Free-text label added to every result row (distance, place, run number). */
    @Volatile var note: String = ""

    @Volatile private var strategy = SpeedStrategy.POINT_TO_POINT
    @Volatile private var endpointId: String? = null
    @Volatile private var connectStartNs = 0L
    @Volatile private var setupMs = 0L
    @Volatile private var bandwidthQuality = "UNKNOWN"
    @Volatile private var searching = false

    private var autoSendSizeMb = 0
    private val runsLeft = AtomicInteger(0)
    private val results = CopyOnWriteArrayList<SpeedResult>()

    private class Transfer(val direction: TransferDirection, val startNs: Long, val payload: Payload?)
    private val transfers = ConcurrentHashMap<Long, Transfer>()

    companion object {
        /** Fixed service ID, separate from the real app's so the two never find each other. */
        const val SERVICE_ID = "com.trippool.app.speedtest"
    }

    // ---------------------------------------------------------------- public API

    /** Send [runs] test files of [sizeMb] each as soon as the connection is up. */
    fun autoSend(sizeMb: Int, runs: Int) {
        autoSendSizeMb = sizeMb
        runsLeft.set(runs)
    }

    fun start(strategy: SpeedStrategy, role: SpeedRole) {
        stop()
        this.strategy = strategy
        searching = true
        log("CSV ${SpeedResult.CSV_HEADER}")
        log("Starting as $role with ${strategy.label} on API ${Build.VERSION.SDK_INT}")

        if (role == SpeedRole.ADVERTISER) {
            val options = AdvertisingOptions.Builder().setStrategy(strategy.strategy).build()
            client.startAdvertising(deviceName, SERVICE_ID, lifecycleCallback, options)
                .addOnSuccessListener { log("Advertising as $deviceName") }
                .addOnFailureListener { fail("startAdvertising", it) }
        } else {
            val options = DiscoveryOptions.Builder().setStrategy(strategy.strategy).build()
            client.startDiscovery(SERVICE_ID, discoveryCallback, options)
                .addOnSuccessListener { log("Discovering (I am $deviceName)") }
                .addOnFailureListener { fail("startDiscovery", it) }
        }
    }

    fun stop() {
        client.stopAdvertising()
        client.stopDiscovery()
        client.stopAllEndpoints()
        endpointId = null
        connectStartNs = 0L
        searching = false
        bandwidthQuality = "UNKNOWN"
        transfers.clear()
    }

    fun shutdown() {
        stop()
        scope.cancel()
    }

    // ---------------------------------------------------------------- Nearby callbacks

    private val discoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(id: String, info: DiscoveredEndpointInfo) {
            if (!searching) return
            searching = false
            log("Found ${info.endpointName}, requesting connection")
            connectStartNs = System.nanoTime()
            client.requestConnection(deviceName, id, lifecycleCallback)
                .addOnFailureListener { fail("requestConnection", it) }
        }

        override fun onEndpointLost(id: String) = log("Endpoint lost")
    }

    private val lifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(id: String, info: ConnectionInfo) {
            if (connectStartNs == 0L) connectStartNs = System.nanoTime()
            log("Connection initiated with ${info.endpointName}")
            client.acceptConnection(id, payloadCallback) // TEST ONLY: no HMAC check here
        }

        override fun onConnectionResult(id: String, result: ConnectionResolution) {
            if (result.status.isSuccess) {
                endpointId = id
                setupMs = (System.nanoTime() - connectStartNs) / 1_000_000
                client.stopAdvertising()
                client.stopDiscovery()
                log("Connected in $setupMs ms")
                sendNextIfAny()
            } else {
                log("Connection failed: " +
                    ConnectionsStatusCodes.getStatusCodeString(result.status.statusCode))
            }
        }

        override fun onDisconnected(id: String) {
            log("Disconnected")
            endpointId = null
        }

        // Tells us whether Nearby upgraded the link to a faster medium (for example Wi-Fi).
        // Raw codes per the API docs: 1 = LOW, 2 = MEDIUM, 3 = HIGH. Check against your library version.
        override fun onBandwidthChanged(id: String, info: BandwidthInfo) {
            bandwidthQuality = when (info.quality) {
                1 -> "LOW"
                2 -> "MEDIUM"
                3 -> "HIGH"
                else -> "UNKNOWN(${info.quality})"
            }
            log("Bandwidth quality: $bandwidthQuality")
        }
    }

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(id: String, payload: Payload) {
            if (payload.type != Payload.Type.FILE) return
            transfers[payload.id] = Transfer(TransferDirection.RECEIVED, System.nanoTime(), payload)
            log("Receiving file...")
        }

        override fun onPayloadTransferUpdate(id: String, update: PayloadTransferUpdate) {
            val transfer = transfers[update.payloadId] ?: return
            when (update.status) {
                PayloadTransferUpdate.Status.SUCCESS -> {
                    transfers.remove(update.payloadId)
                    finish(transfer, update.totalBytes)
                }
                PayloadTransferUpdate.Status.FAILURE,
                PayloadTransferUpdate.Status.CANCELED -> {
                    transfers.remove(update.payloadId)
                    log("Transfer failed or canceled")
                }
                else -> Unit // IN_PROGRESS: nothing to do
            }
        }
    }

    // ---------------------------------------------------------------- helpers

    private fun sendNextIfAny() {
        if (runsLeft.get() <= 0) return
        runsLeft.decrementAndGet()
        val target = endpointId ?: return
        scope.launch {
            try {
                val file = createTestFile(autoSendSizeMb)
                val payload = Payload.fromFile(file)
                transfers[payload.id] = Transfer(TransferDirection.SENT, System.nanoTime(), null)
                log("Sending $autoSendSizeMb MB (${runsLeft.get()} more after this)")
                client.sendPayload(target, payload)
                    .addOnFailureListener { fail("sendPayload", it) }
            } catch (e: Exception) {
                log("Could not send: ${e.message}")
            }
        }
    }

    private fun finish(transfer: Transfer, totalBytes: Long) {
        val durationMs = (System.nanoTime() - transfer.startNs) / 1_000_000
        val result = SpeedResult(
            timestampMs = System.currentTimeMillis(),
            strategy = strategy.label,
            direction = transfer.direction,
            sizeBytes = totalBytes,
            durationMs = durationMs,
            setupMs = setupMs,
            bandwidthQuality = bandwidthQuality,
            device = "${Build.MANUFACTURER} ${Build.MODEL}",
            androidApi = Build.VERSION.SDK_INT,
            note = note,
        )
        results.add(result)
        log("CSV ${result.toCsvRow()}")
        log(String.format(Locale.US, "%s %d MB in %d ms = %.2f MB/s (%.1f Mbit/s)",
            result.direction, totalBytes / 1_000_000, durationMs, result.mbPerSec, result.mbitPerSec))
        transfer.payload?.let { deleteReceivedFile(it) }
        if (transfer.direction == TransferDirection.SENT) {
            if (runsLeft.get() > 0) sendNextIfAny() else log("All runs done")
        }
    }

    /** Received test files land in shared storage; remove them so 100 MB runs do not pile up. */
    @Suppress("DEPRECATION")
    private fun deleteReceivedFile(payload: Payload) {
        runCatching {
            val file = payload.asFile() ?: return
            file.asJavaFile()?.delete()
                ?: file.asUri()?.let { appContext.contentResolver.delete(it, null, null) }
        }
    }

    private fun createTestFile(sizeMb: Int): File {
        val file = File(appContext.cacheDir, "speedtest_${sizeMb}MB.bin")
        if (file.exists() && file.length() == sizeMb * 1_000_000L) return file
        val block = ByteArray(1_000_000).also { Random.nextBytes(it) }
        file.outputStream().buffered().use { out -> repeat(sizeMb) { out.write(block) } }
        return file
    }

    private fun fail(action: String, e: Exception) {
        val code = (e as? ApiException)?.statusCode
        val text = code?.let { ConnectionsStatusCodes.getStatusCodeString(it) } ?: e.message
        log("$action failed: $text")
    }

    private fun log(line: String) = onLog("${clock.format(Date())}  $line")
}
