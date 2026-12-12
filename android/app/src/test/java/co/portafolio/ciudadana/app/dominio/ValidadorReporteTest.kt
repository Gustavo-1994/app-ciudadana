package co.portafolio.ciudadana.app.dominio

import co.portafolio.ciudadana.app.dominio.ValidadorReporte.Error
import co.portafolio.ciudadana.app.util.Dimensiones
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidadorReporteTest {

    private val punto = Ubicacion(1.2136, -77.2811)

    @Test
    fun reporteVacioTieneTodosLosErrores() {
        assertEquals(
            setOf(Error.SIN_CATEGORIA, Error.DESCRIPCION_CORTA, Error.SIN_FOTO, Error.SIN_UBICACION),
            ValidadorReporte.validar(null, "corto", false, null),
        )
    }

    @Test
    fun reporteCompletoEsValido() {
        assertTrue(ValidadorReporte.validar(Categoria.BASURA, "Basura acumulada en la esquina", true, punto).isEmpty())
    }

    @Test
    fun descripcionEnLosLimites() {
        assertTrue(ValidadorReporte.validar(Categoria.BASURA, "1234567890", true, punto).isEmpty())
        assertTrue(Error.DESCRIPCION_CORTA in ValidadorReporte.validar(Categoria.BASURA, "  123456789  ", true, punto))
        assertTrue(ValidadorReporte.validar(Categoria.BASURA, "a".repeat(500), true, punto).isEmpty())
        assertTrue(Error.DESCRIPCION_LARGA in ValidadorReporte.validar(Categoria.BASURA, "a".repeat(501), true, punto))
    }

    @Test
    fun sinFotoOSinUbicacionNoSeEnvia() {
        assertEquals(setOf(Error.SIN_FOTO), ValidadorReporte.validar(Categoria.HUECO, "Hueco profundo", false, punto))
        assertEquals(setOf(Error.SIN_UBICACION), ValidadorReporte.validar(Categoria.HUECO, "Hueco profundo", true, Ubicacion(0.0, 0.0)))
    }

    @Test
    fun comentario() {
        assertTrue(ValidadorReporte.comentarioValido("Listo"))
        assertTrue(!ValidadorReporte.comentarioValido(" abc "))
    }

    @Test
    fun compresionReduceSinDeformar() {
        assertEquals(2, Dimensiones.factorMuestreo(4000, 3000))
        assertEquals(4, Dimensiones.factorMuestreo(8000, 6000))
        assertEquals(1, Dimensiones.factorMuestreo(1200, 900))
        assertEquals(1600 to 1200, Dimensiones.escalar(2000, 1500))
        assertEquals(1200 to 1600, Dimensiones.escalar(1500, 2000))
        assertEquals(800 to 600, Dimensiones.escalar(800, 600))
    }
}
