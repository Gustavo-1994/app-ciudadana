package co.portafolio.ciudadana.app.datos

import co.portafolio.ciudadana.app.dominio.Categoria
import co.portafolio.ciudadana.app.dominio.EstadoReporte
import co.portafolio.ciudadana.app.dominio.Notificacion
import co.portafolio.ciudadana.app.dominio.ReporteDetalle
import co.portafolio.ciudadana.app.dominio.ReporteResumen
import co.portafolio.ciudadana.app.dominio.Resultado
import co.portafolio.ciudadana.app.dominio.Sesion
import co.portafolio.ciudadana.app.dominio.Ubicacion
import java.io.File
import kotlinx.coroutines.flow.StateFlow

data class NuevoReporte(
    val categoria: Categoria,
    val descripcion: String,
    val ubicacion: Ubicacion,
    val direccion: String? = null,
)

interface RepositorioSesion {
    val sesion: StateFlow<Sesion?>
    suspend fun ingresar(email: String, password: String): Resultado<Sesion>
    suspend fun registrar(nombre: String, email: String, password: String): Resultado<Sesion>
    suspend fun salir()
}

interface RepositorioReportes {
    suspend fun cercanos(centro: Ubicacion, radioKm: Double, categoria: Categoria?, estado: EstadoReporte?): Resultado<List<ReporteResumen>>
    suspend fun mios(): Resultado<List<ReporteResumen>>
    suspend fun detalle(id: Long): Resultado<ReporteDetalle>
    suspend fun crear(nuevo: NuevoReporte, foto: File): Resultado<ReporteDetalle>
    suspend fun votar(id: Long): Resultado<ReporteDetalle>
    suspend fun cambiarEstado(id: Long, estado: EstadoReporte, comentario: String): Resultado<ReporteDetalle>
    suspend fun reabrir(id: Long, comentario: String): Resultado<ReporteDetalle>
    suspend fun notificaciones(): Resultado<List<Notificacion>>
    suspend fun notificacionesPendientes(): Resultado<List<Notificacion>>
}

fun interface ProveedorUbicacion {
    suspend fun actual(): Ubicacion?
}

fun interface ProcesadorFoto {
    suspend fun preparar(origen: String): File
}
