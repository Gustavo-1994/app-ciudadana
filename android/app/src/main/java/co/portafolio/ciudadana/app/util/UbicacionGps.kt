package co.portafolio.ciudadana.app.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import co.portafolio.ciudadana.app.datos.ProveedorUbicacion
import co.portafolio.ciudadana.app.dominio.Ubicacion
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class UbicacionGps(private val context: Context) : ProveedorUbicacion {

    private val cliente = LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    override suspend fun actual(): Ubicacion? {
        if (!tienePermiso()) return null
        return runCatching {
            withTimeoutOrNull(TIEMPO_MAXIMO_MS) {
                val token = CancellationTokenSource()
                (cliente.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, token.token).await()
                    ?: cliente.lastLocation.await())
                    ?.let { Ubicacion(it.latitude, it.longitude) }
            }
        }.getOrNull()
    }

    fun tienePermiso(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private companion object {
        const val TIEMPO_MAXIMO_MS = 10_000L
    }
}
