package co.portafolio.ciudadana.app.dominio

sealed interface Resultado<out T> {
    data class Exito<T>(val valor: T) : Resultado<T>
    data class Fallo(val mensaje: String, val codigo: String? = null, val sinConexion: Boolean = false) : Resultado<Nothing>
}

inline fun <T, R> Resultado<T>.mapear(f: (T) -> R): Resultado<R> = when (this) {
    is Resultado.Exito -> Resultado.Exito(f(valor))
    is Resultado.Fallo -> this
}
