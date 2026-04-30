package com.foodmap.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine

object LocationUtil {

    fun hasPermission(context: Context): Boolean {
        val result = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        return result == PackageManager.PERMISSION_GRANTED
    }

    suspend fun getCurrentLocation(context: Context): Location? {
        if (!hasPermission(context)) return null

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

        // Try last known first
        val lastKnown = try {
            val gps = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            val net = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            pickBest(gps, net)
        } catch (e: SecurityException) {
            null
        }

        // If recent enough (within 30s), use it
        if (lastKnown != null && System.currentTimeMillis() - lastKnown.time < 30_000) {
            return lastKnown
        }

        // Request a fresh location
        return suspendCancellableCoroutine { cont ->
            try {
                val listener = object : LocationListener {
                    override fun onLocationChanged(loc: Location) {
                        cont.resume(loc, null)
                    }
                    override fun onProviderDisabled(provider: String) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onStatusChanged(provider: String, status: Int, extras: Bundle) {}
                }

                var resumed = false
                val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                for (provider in providers) {
                    if (lm.isProviderEnabled(provider)) {
                        try {
                            lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                        } catch (e: SecurityException) {}
                    }
                }

                // Timeout after 10 seconds
                android.os.Handler(Looper.getMainLooper()).postDelayed({
                    if (!resumed) {
                        resumed = true
                        lm.removeUpdates(listener)
                        cont.resume(null, null)
                    }
                }, 10_000)

                cont.invokeOnCancellation {
                    if (!resumed) {
                        resumed = true
                        lm.removeUpdates(listener)
                    }
                }
            } catch (e: Exception) {
                cont.resume(null, null)
            }
        }
    }

    private fun pickBest(a: Location?, b: Location?): Location? {
        if (a == null) return b
        if (b == null) return a
        return if (a.accuracy < b.accuracy) a else b
    }
}
