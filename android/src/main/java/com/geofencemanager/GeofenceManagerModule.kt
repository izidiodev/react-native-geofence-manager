package com.geofencemanager

import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ReadableMap

class GeofenceManagerModule(reactContext: ReactApplicationContext) :
    NativeGeofenceManagerSpec(reactContext) {

    companion object {
        const val NAME = "GeofenceManager"
    }

    override fun getName(): String = NAME

    override fun start(regions: ReadableArray, options: ReadableMap?, promise: Promise) {
        promise.resolve(null)
    }

    override fun stop(promise: Promise) {
        promise.resolve(null)
    }
}
