package co.portafolio.ciudadana.app

import co.portafolio.ciudadana.app.datos.NuevoReporte
import co.portafolio.ciudadana.app.datos.RepositorioReportes
import co.portafolio.ciudadana.app.datos.RepositorioSesion
import co.portafolio.ciudadana.app.dominio.Categoria
import co.portafolio.ciudadana.app.dominio.EstadoReporte
import co.portafolio.ciudadana.app.dominio.Notificacion
import co.portafolio.ciudadana.app.dominio.ReporteDetalle
import co.portafolio.ciudadana.app.dominio.ReporteResumen
import co.portafolio.ciudadana.app.dominio.Resultado
import co.portafolio.ciudadana.app.dominio.Rol
import co.portafolio.ciudadana.app.dominio.Sesion
import co.portafolio.ciudadana.app.dominio.Ubicacion
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow

fun unDetalle(id: Long = 7, estado: EstadoReporte = EstadoReporte.RECIBIDO, votos: Int = 0) = ReporteDetalle(
    id = id, categoria = Categoria.HUECO, descripcion = "Hueco grande en la vía", latitud = 1.21, longitud = -77.28,
    estado = estado, votos = votos, votadoPorMi = false, esMio = false, editable = false, puedeVotar = true,
    autor = "Ana", creadoEn = "2026-11-19T10:00:00", actualizadoEn = "2026-11-19T10:00:00",
)

fun unResumen(id: Long = 1, esMio: Boolean = false, estado: EstadoReporte = EstadoReporte.RECIBIDO) = ReporteResumen(
    id = id, categoria = Categoria.HUECO, descripcion = "Hueco", latitud = 1.21, longitud = -77.28, estado = estado,
    votos = 2, votadoPorMi = false, esMio = esMio, creadoEn = "2026-11-19T10:00:00", distanciaKm = 0.05,
)

class RepositorioFalso : RepositorioReportes {
    var resultadoCrear: Resultado<ReporteDetalle> = Resultado.Exito(unDetalle(42))
    var resultadoCercanos: Resultado<List<ReporteResumen>> = Resultado.Exito(listOf(unResumen()))
    val creados = mutableListOf<NuevoReporte>()
    val busquedas = mutableListOf<Triple<Ubicacion, Categoria?, EstadoReporte?>>()
    var cambiosEstado = 0

    override suspend fun cercanos(centro: Ubicacion, radioKm: Double, categoria: Categoria?, estado: EstadoReporte?) =
        resultadoCercanos.also { busquedas += Triple(centro, categoria, estado) }
    override suspend fun mios() = Resultado.Exito(listOf(unResumen(esMio = true)))
    override suspend fun detalle(id: Long): Resultado<ReporteDetalle> = Resultado.Exito(unDetalle(id))
    override suspend fun crear(nuevo: NuevoReporte, foto: File) = resultadoCrear.also { creados += nuevo }
    override suspend fun votar(id: Long): Resultado<ReporteDetalle> = Resultado.Exito(unDetalle(id, votos = 1))
    override suspend fun cambiarEstado(id: Long, estado: EstadoReporte, comentario: String): Resultado<ReporteDetalle> {
        cambiosEstado++
        return Resultado.Exito(unDetalle(id, estado))
    }
    override suspend fun reabrir(id: Long, comentario: String): Resultado<ReporteDetalle> = Resultado.Exito(unDetalle(id, EstadoReporte.EN_REVISION))
    override suspend fun notificaciones() = Resultado.Exito(listOf(Notificacion(1, 7, "Tu reporte #7 pasó a en revisión", false, "2026-11-19T10:00:00")))
    override suspend fun notificacionesPendientes() = Resultado.Exito(emptyList<Notificacion>())
}

class SesionFalsa : RepositorioSesion {
    override val sesion = MutableStateFlow<Sesion?>(null)
    var llamadas = 0
    override suspend fun ingresar(email: String, password: String): Resultado<Sesion> {
        llamadas++
        return if (password == "Clave12345") Resultado.Exito(Sesion("t", 1, "Ana", Rol.CIUDADANO))
        else Resultado.Fallo("Correo o contraseña incorrectos", "CREDENCIALES")
    }
    override suspend fun registrar(nombre: String, email: String, password: String): Resultado<Sesion> {
        llamadas++
        return Resultado.Exito(Sesion("t", 1, nombre, Rol.CIUDADANO))
    }
    override suspend fun salir() {}
}
