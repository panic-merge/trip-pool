package com.trippool.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Starting point for Hilt. It is registered in AndroidManifest.xml. */
@HiltAndroidApp
class TripPoolApp : Application()
