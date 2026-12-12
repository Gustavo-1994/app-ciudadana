package co.portafolio.ciudadana.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import co.portafolio.ciudadana.app.ui.NavegacionApp
import co.portafolio.ciudadana.app.ui.tema.TemaCiudadano

class MainActivity : ComponentActivity() {

    private var reporteInicial by mutableStateOf<Long?>(null)

    private val permisoNotificaciones = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        leerIntent(intent)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && savedInstanceState == null) {
            permisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val contenedor = (application as CiudadanaApp).contenedor
        setContent {
            TemaCiudadano {
                NavegacionApp(contenedor, reporteInicial) { reporteInicial = null }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        leerIntent(intent)
    }

    private fun leerIntent(intent: Intent?) {
        val id = intent?.getLongExtra(EXTRA_REPORTE, -1L) ?: -1L
        if (id > 0) reporteInicial = id
    }

    companion object {
        const val EXTRA_REPORTE = "reporte_id"
    }
}
