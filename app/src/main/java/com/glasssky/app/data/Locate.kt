package com.glasssky.app.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.location.LocationRequest
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** Where the phone is, as exactly as it's allowed to say. For the weather the rough area would do. The exact spot is for the map. */
object Locate {
    fun allowed(context: Context) = has(context, Manifest.permission.ACCESS_COARSE_LOCATION) || exact(context)
    fun exact(context: Context) = has(context, Manifest.permission.ACCESS_FINE_LOCATION)
    private fun has(context: Context, what: String) = context.checkSelfPermission(what) == PackageManager.PERMISSION_GRANTED

    private fun age(l: Location) = System.currentTimeMillis() - l.time

    /** With [sharp] it takes a moment longer to find out exactly. */
    @SuppressLint("MissingPermission")
    suspend fun here(context: Context, sharp: Boolean = false): Location? {
        if (!allowed(context)) return null
        val m = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val last = m.allProviders.mapNotNull { runCatching { m.getLastKnownLocation(it) }.getOrNull() }.sortedBy { age(it) }
        val near = if (exact(context)) (if (sharp) 60f else 200f) else Float.MAX_VALUE
        // One that's just been there is as good as a new one.
        last.firstOrNull { age(it) < 90_000 && it.accuracy <= near }?.let { return it }
        var best: Location? = null
        for (way in listOf("fused", LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)) {
            if (runCatching { m.isProviderEnabled(way) }.getOrDefault(false).not()) continue
            val l = withTimeoutOrNull(9000) { ask(m, way, sharp) } ?: continue
            if (best == null || l.accuracy < best.accuracy) best = l
            if (l.accuracy <= near) break
        }
        return best ?: last.firstOrNull()
    }

    @SuppressLint("MissingPermission")
    private suspend fun ask(m: LocationManager, way: String, sharp: Boolean): Location? = suspendCancellableCoroutine { c ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val stop = CancellationSignal()
            c.invokeOnCancellation { stop.cancel() }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) m.getCurrentLocation(way, LocationRequest.Builder(0).setQuality(if (sharp) LocationRequest.QUALITY_HIGH_ACCURACY else LocationRequest.QUALITY_BALANCED_POWER_ACCURACY).setDurationMillis(9000).build(), stop, Runnable::run) { if (c.isActive) c.resume(it) }
                else m.getCurrentLocation(way, stop, Runnable::run) { if (c.isActive) c.resume(it) }
            }.onFailure { if (c.isActive) c.resume(null) }
        } else {
            val heard = object : LocationListener {
                override fun onLocationChanged(l: Location) { m.removeUpdates(this); if (c.isActive) c.resume(l) }
                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                override fun onProviderEnabled(provider: String) = Unit
                override fun onProviderDisabled(provider: String) = Unit
            }
            c.invokeOnCancellation { m.removeUpdates(heard) }
            @Suppress("DEPRECATION")
            runCatching { m.requestSingleUpdate(way, heard, Looper.getMainLooper()) }.onFailure { if (c.isActive) c.resume(null) }
        }
    }
}
