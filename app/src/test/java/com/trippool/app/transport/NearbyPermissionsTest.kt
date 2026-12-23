package com.trippool.app.transport

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NearbyPermissionsTest {

    @Test
    fun api29NeedsOnlyLocation() {
        assertEquals(listOf(NearbyPermissions.FINE_LOCATION), NearbyPermissions.required(29))
    }

    @Test
    fun api31NeedsLocationAndBluetooth() {
        val p = NearbyPermissions.required(31)
        assertTrue(NearbyPermissions.FINE_LOCATION in p)
        assertTrue(NearbyPermissions.BLUETOOTH_SCAN in p)
        assertFalse(NearbyPermissions.NEARBY_WIFI_DEVICES in p)
    }

    @Test
    fun api33NeedsBluetoothAndNearbyWifiButNoLocation() {
        val p = NearbyPermissions.required(33)
        assertFalse(NearbyPermissions.FINE_LOCATION in p)
        assertTrue(NearbyPermissions.BLUETOOTH_ADVERTISE in p)
        assertTrue(NearbyPermissions.NEARBY_WIFI_DEVICES in p)
    }
}
