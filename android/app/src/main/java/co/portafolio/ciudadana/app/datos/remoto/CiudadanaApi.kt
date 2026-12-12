package co.portafolio.ciudadana.app.datos.remoto

import co.portafolio.ciudadana.app.dominio.Categoria
import co.portafolio.ciudadana.app.dominio.EstadoReporte
import co.portafolio.ciudadana.app.dominio.Notificacion
import co.portafolio.ciudadana.app.dominio.ReporteDetalle
import co.portafolio.ciudadana.app.dominio.ReporteResumen
import co.portafolio.ciudadana.app.dominio.Rol
import kotlinx.serialization.Serializable
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class LoginBody(val email: String, val password: String)

@Serializable
data class RegistroBody(val nombre: String, val email: String, val password: String)

@Serializable
data class TokenDto(val token: String, val usuarioId: Long, val nombre: String, val rol: Rol)

@Serializable
data class CrearReporteBody(
    val categoria: Categoria,
    val descripcion: String,
    val latitud: Double,
    val longitud: Double,
    val direccion: String? = null,
)

@Serializable
data class CambioEstadoBody(val estado: EstadoReporte, val comentario: String)

@Serializable
data class ComentarioBody(val comentario: String)

@Serializable
data class ErrorDto(val detail: String? = null, val codigo: String? = null)

interface CiudadanaApi {

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginBody): TokenDto

    @POST("api/auth/registro")
    suspend fun registro(@Body body: RegistroBody): TokenDto

    @GET("api/reportes")
    suspend fun cercanos(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double,
        @Query("radioKm") radioKm: Double,
        @Query("categoria") categoria: Categoria?,
        @Query("estado") estado: EstadoReporte?,
    ): List<ReporteResumen>

    @GET("api/reportes/mios")
    suspend fun mios(): List<ReporteResumen>

    @GET("api/reportes/{id}")
    suspend fun detalle(@Path("id") id: Long): ReporteDetalle

    @Multipart
    @POST("api/reportes")
    suspend fun crear(@Part("datos") datos: RequestBody, @Part foto: MultipartBody.Part): ReporteDetalle

    @POST("api/reportes/{id}/votos")
    suspend fun votar(@Path("id") id: Long): ReporteDetalle

    @POST("api/reportes/{id}/estado")
    suspend fun cambiarEstado(@Path("id") id: Long, @Body body: CambioEstadoBody): ReporteDetalle

    @POST("api/reportes/{id}/reabrir")
    suspend fun reabrir(@Path("id") id: Long, @Body body: ComentarioBody): ReporteDetalle

    @GET("api/notificaciones")
    suspend fun notificaciones(): List<Notificacion>

    @POST("api/notificaciones/pendientes")
    suspend fun pendientes(): List<Notificacion>
}
