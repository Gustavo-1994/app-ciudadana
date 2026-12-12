package co.portafolio.ciudadana.app.trabajo

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import co.portafolio.ciudadana.app.CiudadanaApp
import co.portafolio.ciudadana.app.MainActivity
import co.portafolio.ciudadana.app.R
import co.portafolio.ciudadana.app.dominio.Resultado

class RevisarNotificacionesWorker(contexto: Context, parametros: WorkerParameters) : CoroutineWorker(contexto, parametros) {

    override suspend fun doWork(): Result {
        val contenedor = (applicationContext as CiudadanaApp).contenedor
        if (contenedor.sesion.sesion.value == null) return Result.success()
        return when (val r = contenedor.reportes.notificacionesPendientes()) {
            is Resultado.Exito -> {
                r.valor.forEach { mostrar(it.reporteId, it.mensaje, it.id.toInt()) }
                Result.success()
            }
            is Resultado.Fallo -> if (r.sinConexion) Result.retry() else Result.success()
        }
    }

    @SuppressLint("MissingPermission")
    private fun mostrar(reporteId: Long, mensaje: String, idNotificacion: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val abrir = Intent(applicationContext, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_REPORTE, reporteId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pendiente = PendingIntent.getActivity(
            applicationContext, idNotificacion, abrir, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notificacion = NotificationCompat.Builder(applicationContext, CiudadanaApp.CANAL_ESTADOS)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle("Tu reporte cambió de estado")
            .setContentText(mensaje)
            .setStyle(NotificationCompat.BigTextStyle().bigText(mensaje))
            .setContentIntent(pendiente)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(applicationContext).notify(idNotificacion, notificacion)
    }
}
