package co.portafolio.ciudadana.app.datos.remoto

import co.portafolio.ciudadana.app.dominio.Resultado
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException

internal val jsonApi = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

internal suspend fun <T> llamar(bloque: suspend () -> T): Resultado<T> =
    try {
        Resultado.Exito(bloque())
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        val error = e.response()?.errorBody()?.string()?.let {
            runCatching { jsonApi.decodeFromString(ErrorDto.serializer(), it) }.getOrNull()
        }
        Resultado.Fallo(error?.detail ?: mensajePorEstado(e.code()), error?.codigo ?: "HTTP_${e.code()}")
    } catch (e: IOException) {
        Resultado.Fallo("Sin conexión o la red está muy lenta. Revisa tu señal e intenta de nuevo.", sinConexion = true)
    }

internal fun mensajePorEstado(codigo: Int): String = when (codigo) {
    401 -> "Tu sesión expiró. Ingresa de nuevo."
    403 -> "No tienes permiso para esta acción."
    404 -> "No encontramos lo que buscabas."
    413 -> "La foto es demasiado grande."
    in 500..599 -> "El servidor tuvo un problema. Intenta en unos minutos."
    else -> "No se pudo completar la operación ($codigo)."
}
