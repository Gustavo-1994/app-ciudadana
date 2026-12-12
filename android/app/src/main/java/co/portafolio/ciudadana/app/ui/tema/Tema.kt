package co.portafolio.ciudadana.app.ui.tema

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import co.portafolio.ciudadana.app.dominio.EstadoReporte

private val esquema = lightColorScheme(
    primary = Color(0xFF0B5D4B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB8F0DC),
    onPrimaryContainer = Color(0xFF002118),
    secondary = Color(0xFF4B635A),
    tertiary = Color(0xFF3D6373),
    error = Color(0xFFBA1A1A),
    background = Color(0xFFFBFDF9),
    surface = Color(0xFFFBFDF9),
)

@Composable
fun TemaCiudadano(contenido: @Composable () -> Unit) {
    MaterialTheme(colorScheme = esquema, content = contenido)
}

fun colorEstado(estado: EstadoReporte): Color = when (estado) {
    EstadoReporte.RECIBIDO -> Color(0xFF1565C0)
    EstadoReporte.EN_REVISION -> Color(0xFFB28704)
    EstadoReporte.EN_PROCESO -> Color(0xFFE65100)
    EstadoReporte.RESUELTO -> Color(0xFF2E7D32)
    EstadoReporte.RECHAZADO -> Color(0xFFC62828)
}
