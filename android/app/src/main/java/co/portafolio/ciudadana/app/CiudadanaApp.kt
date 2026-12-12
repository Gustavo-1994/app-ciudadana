package co.portafolio.ciudadana.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import co.portafolio.ciudadana.app.trabajo.RevisarNotificacionesWorker
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking

class CiudadanaApp : Application() {

    lateinit var contenedor: ContenedorApp
        private set

    override fun onCreate() {
        super.onCreate()
        contenedor = ContenedorApp(this)
        runBlocking { contenedor.sesion.cargar() }
        crearCanal()
        programarRevision()
    }

    private fun crearCanal() {
        val canal = NotificationChannel(CANAL_ESTADOS, getString(R.string.canal_notificaciones), NotificationManager.IMPORTANCE_DEFAULT)
        canal.description = getString(R.string.canal_notificaciones_descripcion)
        getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    private fun programarRevision() {
        val solicitud = PeriodicWorkRequestBuilder<RevisarNotificacionesWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(this)
            .enqueueUniquePeriodicWork("revisar-notificaciones", ExistingPeriodicWorkPolicy.KEEP, solicitud)
    }

    companion object {
        const val CANAL_ESTADOS = "estados_reportes"
    }
}
