package me.edu.unab.sirelambulancias.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import me.edu.unab.sirelambulancias.util.GeoPunto

class LocationClient(private val context: Context) {

    private val fused = LocationServices.getFusedLocationProviderClient(context)

    fun tienePermiso(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /** Ubicación actual (alta precisión) o la última conocida; null si no está disponible. */
    @SuppressLint("MissingPermission")
    suspend fun ubicacionActual(timeoutMs: Long = 15_000): GeoPunto? {
        if (!tienePermiso()) return null
        val cts = CancellationTokenSource()
        val location = runCatching {
            withTimeoutOrNull(timeoutMs) {
                fused.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token).await()
            }
        }.getOrNull() ?: runCatching { fused.lastLocation.await() }.getOrNull()
        cts.cancel()
        return location?.let { GeoPunto(it.latitude, it.longitude) }
    }

    /** Flujo de posiciones GPS mientras la ambulancia está en recorrido. */
    @SuppressLint("MissingPermission")
    fun actualizaciones(intervaloMs: Long = 5_000): Flow<GeoPunto> = callbackFlow {
        if (!tienePermiso()) {
            close()
            return@callbackFlow
        }
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervaloMs)
            .setMinUpdateDistanceMeters(10f)
            .build()
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { trySend(GeoPunto(it.latitude, it.longitude)) }
            }
        }
        fused.requestLocationUpdates(request, callback, Looper.getMainLooper())
        awaitClose { fused.removeLocationUpdates(callback) }
    }
}
