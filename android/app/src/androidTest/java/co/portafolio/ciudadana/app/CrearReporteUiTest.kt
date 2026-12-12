package co.portafolio.ciudadana.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import co.portafolio.ciudadana.app.dominio.Categoria
import co.portafolio.ciudadana.app.dominio.Ubicacion
import co.portafolio.ciudadana.app.dominio.ValidadorReporte
import co.portafolio.ciudadana.app.ui.crear.AccionesCrear
import co.portafolio.ciudadana.app.ui.crear.ContenidoCrearReporte
import co.portafolio.ciudadana.app.ui.crear.CrearReporteEstado
import co.portafolio.ciudadana.app.ui.crear.OrigenUbicacion
import co.portafolio.ciudadana.app.ui.tema.TemaCiudadano
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CrearReporteUiTest {

    @get:Rule val compose = createComposeRule()

    private fun mostrar(estado: CrearReporteEstado, acciones: AccionesCrear = AccionesCrear()) {
        compose.setContent { TemaCiudadano { ContenidoCrearReporte(estado, acciones, mostrarMapa = false) } }
    }

    @Test
    fun muestraLosErroresDeValidacionDespuesDeIntentarEnviar() {
        val errores = ValidadorReporte.validar(null, "", false, null)
        mostrar(CrearReporteEstado(intentoEnviar = true, errores = errores))
        compose.onNodeWithTag("errores_validacion").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("• ${ValidadorReporte.Error.SIN_FOTO.mensaje}").assertIsDisplayed()
        compose.onNodeWithText("• ${ValidadorReporte.Error.SIN_UBICACION.mensaje}").assertIsDisplayed()
    }

    @Test
    fun elegirCategoriaYEscribirLlamanALasAcciones() {
        var categoria: Categoria? = null
        var texto = ""
        mostrar(CrearReporteEstado(), AccionesCrear(onCategoria = { categoria = it }, onDescripcion = { texto = it }))
        compose.onNodeWithTag("categoria_LUMINARIA").performClick()
        compose.onNodeWithTag("campo_descripcion").performTextInput("Poste apagado hace días")
        assertEquals(Categoria.LUMINARIA, categoria)
        assertEquals("Poste apagado hace días", texto)
    }

    @Test
    fun botonDeCamaraYEnvio() {
        var camara = 0
        var envios = 0
        mostrar(CrearReporteEstado(), AccionesCrear(onTomarFoto = { camara++ }, onEnviar = { envios++ }))
        compose.onNodeWithTag("boton_camara").performClick()
        compose.onNodeWithTag("boton_enviar").performScrollTo().performClick()
        assertEquals(1, camara)
        assertEquals(1, envios)
    }

    @Test
    fun mientrasEnviaElBotonSeDeshabilita() {
        mostrar(CrearReporteEstado(enviando = true))
        compose.onNodeWithTag("boton_enviar").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun indicaElOrigenDeLaUbicacion() {
        mostrar(CrearReporteEstado(ubicacion = Ubicacion(1.21360, -77.28110), origen = OrigenUbicacion.MAPA))
        compose.onNodeWithTag("ubicacion_elegida").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Marcado en el mapa", substring = true).assertExists()
    }

    @Test
    fun errorDeEnvioOfreceReintentar() {
        var envios = 0
        mostrar(CrearReporteEstado(errorEnvio = "Sin conexión"), AccionesCrear(onEnviar = { envios++ }))
        compose.onNodeWithText("Reintentar").performScrollTo().performClick()
        assertEquals(1, envios)
    }
}
