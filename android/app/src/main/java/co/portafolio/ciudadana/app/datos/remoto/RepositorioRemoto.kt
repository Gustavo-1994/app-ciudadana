package co.portafolio.ciudadana.app.datos.remoto

import co.portafolio.ciudadana.app.datos.NuevoReporte
import co.portafolio.ciudadana.app.datos.RepositorioReportes
import co.portafolio.ciudadana.app.dominio.Categoria
import co.portafolio.ciudadana.app.dominio.EstadoReporte
import co.portafolio.ciudadana.app.dominio.Notificacion
import co.portafolio.ciudadana.app.dominio.ReporteDetalle
import co.portafolio.ciudadana.app.dominio.ReporteResumen
import co.portafolio.ciudadana.app.dominio.Resultado
import co.portafolio.ciudadana.app.dominio.Ubicacion
import java.io.File
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody

class RepositorioReportesRemoto(private val api: CiudadanaApi) : RepositorioReportes {

    override suspend fun cercanos(centro: Ubicacion, radioKm: Double, categoria: Categoria?, estado: EstadoReporte?) =
        llamar { api.cercanos(centro.latitud, centro.longitud, radioKm, categoria, estado) }

    override suspend fun mios(): Resultado<List<ReporteResumen>> = llamar { api.mios() }

    override suspend fun detalle(id: Long): Resultado<ReporteDetalle> = llamar { api.detalle(id) }

    override suspend fun crear(nuevo: NuevoReporte, foto: File): Resultado<ReporteDetalle> = llamar {
        val datos = jsonApi.encodeToString(
            CrearReporteBody.serializer(),
            CrearReporteBody(nuevo.categoria, nuevo.descripcion.trim(), nuevo.ubicacion.latitud, nuevo.ubicacion.longitud, nuevo.direccion),
        ).toRequestBody("application/json".toMediaType())
        val parte = MultipartBody.Part.createFormData("foto", foto.name, foto.asRequestBody("image/jpeg".toMediaType()))
        api.crear(datos, parte)
    }

    override suspend fun votar(id: Long) = llamar { api.votar(id) }

    override suspend fun cambiarEstado(id: Long, estado: EstadoReporte, comentario: String) =
        llamar { api.cambiarEstado(id, CambioEstadoBody(estado, comentario.trim())) }

    override suspend fun reabrir(id: Long, comentario: String) = llamar { api.reabrir(id, ComentarioBody(comentario.trim())) }

    override suspend fun notificaciones(): Resultado<List<Notificacion>> = llamar { api.notificaciones() }

    override suspend fun notificacionesPendientes(): Resultado<List<Notificacion>> = llamar { api.pendientes() }
}
