package com.trippool.app.transport

/**
 * Runtime permissions Nearby Connections needs, per Android version (minSdk 29).
 * Source: https://developers.google.com/nearby/connections/android/get-started
 *
 * Plain Kotlin on purpose: no Android imports, the SDK level is passed in. That keeps it
 * unit-testable on the JVM and lets NearbyTransport expose it to the UI without leaking Android.
 */
object NearbyPermissions {
    const val FINE_LOCATION = "android.permission.ACCESS_FINE_LOCATION"
    const val BLUETOOTH_ADVERTISE = "android.permission.BLUETOOTH_ADVERTISE"
    const val BLUETOOTH_CONNECT = "android.permission.BLUETOOTH_CONNECT"
    const val BLUETOOTH_SCAN = "android.permission.BLUETOOTH_SCAN"
    const val NEARBY_WIFI_DEVICES = "android.permission.NEARBY_WIFI_DEVICES"

    /** API 29-31: location. API 31+: Bluetooth trio. API 33+: Nearby Wi-Fi devices. */
    fun required(sdkInt: Int): List<String> = buildList {
        if (sdkInt <= 31) add(FINE_LOCATION)
        if (sdkInt >= 31) {
            add(BLUETOOTH_ADVERTISE)
            add(BLUETOOTH_CONNECT)
            add(BLUETOOTH_SCAN)
        }
        if (sdkInt >= 33) add(NEARBY_WIFI_DEVICES)
    }
}
