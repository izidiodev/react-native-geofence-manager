package com.geofencemanager

import com.facebook.react.bridge.ReactApplicationContext

class GeofenceManagerModule(reactContext: ReactApplicationContext) :
    NativeGeofenceManagerSpec(reactContext) {

    companion object {
        const val NAME = "GeofenceManager"
    }

    override fun getName(): String = NAME

    override fun multiply(a: Double, b: Double): Double = a * b
}
