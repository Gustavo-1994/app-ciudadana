package co.portafolio.ciudadana.app.dominio

import kotlinx.serialization.Serializable

@Serializable
enum class Categoria(val etiqueta: String) {
    HUECO("Hueco en la vía"),
    LUMINARIA("Luminaria dañada"),
    BASURA("Basura acumulada"),
    FUGA_AGUA("Fuga de agua"),
    OTRO("Otro"),
}

@Serializable
enum class EstadoReporte(val etiqueta: String, val tonoMapa: Float) {
    RECIBIDO("Recibido", 210f),
    EN_REVISION("En revisión", 45f),
    EN_PROCESO("En proceso", 30f),
    RESUELTO("Resuelto", 120f),
    RECHAZADO("Rechazado", 0f),
}

@Serializable
enum class Rol { CIUDADANO, MODERADOR }

data class Ubicacion(val latitud: Double, val longitud: Double)

data class Sesion(val token: String, val usuarioId: Long, val nombre: String, val rol: Rol) {
    val esModerador: Boolean get() = rol == Rol.MODERADOR
}

@Serializable
data class ReporteResumen(
    val id: Long,
    val categoria: Categoria,
    val descripcion: String,
    val latitud: Double,
    val longitud: Double,
    val estado: EstadoReporte,
    val votos: Int,
    val votadoPorMi: Boolean,
    val esMio: Boolean,
    val fotoUrl: String? = null,
    val creadoEn: String,
    val distanciaKm: Double? = null,
)

@Serializable
data class HistorialItem(
    val estadoAnterior: EstadoReporte? = null,
    val estadoNuevo: EstadoReporte,
    val comentario: String,
    val autor: String,
    val fecha: String,
)

@Serializable
data class ReporteDetalle(
    val id: Long,
    val categoria: Categoria,
    val descripcion: String,
    val latitud: Double,
    val longitud: Double,
    val direccion: String? = null,
    val estado: EstadoReporte,
    val votos: Int,
    val votadoPorMi: Boolean,
    val esMio: Boolean,
    val editable: Boolean,
    val puedeVotar: Boolean,
    val autor: String,
    val fotos: List<String> = emptyList(),
    val duplicadoDeId: Long? = null,
    val creadoEn: String,
    val actualizadoEn: String,
    val historial: List<HistorialItem> = emptyList(),
    val estadosSiguientes: List<EstadoReporte> = emptyList(),
)

@Serializable
data class Notificacion(
    val id: Long,
    val reporteId: Long,
    val mensaje: String,
    val leida: Boolean,
    val fecha: String,
)
