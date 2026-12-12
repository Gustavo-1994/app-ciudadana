package co.portafolio.ciudadana.app.util

import kotlin.math.max
import kotlin.math.roundToInt

object Dimensiones {

    const val LADO_MAXIMO = 1600

    fun factorMuestreo(ancho: Int, alto: Int, ladoMaximo: Int = LADO_MAXIMO): Int {
        require(ancho > 0 && alto > 0) { "Dimensiones inválidas" }
        var factor = 1
        while (max(ancho, alto) / (factor * 2) >= ladoMaximo) factor *= 2
        return factor
    }

    fun escalar(ancho: Int, alto: Int, ladoMaximo: Int = LADO_MAXIMO): Pair<Int, Int> {
        require(ancho > 0 && alto > 0) { "Dimensiones inválidas" }
        val mayor = max(ancho, alto)
        if (mayor <= ladoMaximo) return ancho to alto
        val escala = ladoMaximo.toDouble() / mayor
        return (ancho * escala).roundToInt().coerceAtLeast(1) to (alto * escala).roundToInt().coerceAtLeast(1)
    }
}
