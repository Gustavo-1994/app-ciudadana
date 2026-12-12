package co.portafolio.ciudadana.app.ui

import co.portafolio.ciudadana.app.RepositorioFalso
import co.portafolio.ciudadana.app.ReglaDespachadorPrincipal
import co.portafolio.ciudadana.app.dominio.Categoria
import co.portafolio.ciudadana.app.dominio.Resultado
import co.portafolio.ciudadana.app.dominio.Ubicacion
import co.portafolio.ciudadana.app.dominio.ValidadorReporte.Error
import co.portafolio.ciudadana.app.ui.crear.CrearReporteViewModel
import co.portafolio.ciudadana.app.ui.crear.OrigenUbicacion
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CrearReporteViewModelTest {

    @get:Rule val regla = ReglaDespachadorPrincipal()

    private val repo = RepositorioFalso()
    private var gps: Ubicacion? = Ubicacion(1.21, -77.28)
    private fun vm(procesar: (String) -> File = { File("foto.jpg") }) = CrearReporteViewModel(repo, { gps }, { procesar(it) })

    @Test
    fun noEnviaSinLosDatosObligatorios() {
        val vm = vm()
        vm.enviar()
        assertEquals(setOf(Error.SIN_CATEGORIA, Error.DESCRIPCION_CORTA, Error.SIN_FOTO, Error.SIN_UBICACION), vm.estado.value.errores)
        assertTrue(repo.creados.isEmpty())
    }

    @Test
    fun erroresSeActualizanEnVivoDespuesDelPrimerIntento() {
        val vm = vm()
        vm.elegirCategoria(Categoria.HUECO)
        assertTrue("antes del intento no se muestran errores", vm.estado.value.errores.isEmpty())
        vm.enviar()
        vm.cambiarDescripcion("Hueco profundo frente al colegio")
        assertTrue(Error.DESCRIPCION_CORTA !in vm.estado.value.errores)
    }

    @Test
    fun sinUbicacionNoSeEnvia() {
        val vm = vm()
        vm.elegirCategoria(Categoria.HUECO)
        vm.cambiarDescripcion("Hueco profundo frente al colegio")
        vm.fotoSeleccionada("content://foto")
        vm.enviar()
        assertEquals(setOf(Error.SIN_UBICACION), vm.estado.value.errores)
        assertTrue(repo.creados.isEmpty())
    }

    @Test
    fun flujoCompletoConGps() {
        val vm = vm()
        vm.elegirCategoria(Categoria.HUECO)
        vm.cambiarDescripcion("Hueco profundo frente al colegio")
        vm.fotoSeleccionada("content://foto")
        vm.usarMiUbicacion()
        assertEquals(OrigenUbicacion.GPS, vm.estado.value.origen)
        vm.enviar()
        assertEquals(42L, vm.estado.value.creadoId)
        assertEquals(Categoria.HUECO, repo.creados.single().categoria)
    }

    @Test
    fun sinPermisoDeUbicacionSeMarcaEnElMapa() {
        gps = null
        val vm = vm()
        vm.usarMiUbicacion()
        assertNotNull(vm.estado.value.avisoUbicacion)
        vm.marcarEnMapa(Ubicacion(1.22, -77.29))
        assertEquals(OrigenUbicacion.MAPA, vm.estado.value.origen)
        assertNull(vm.estado.value.avisoUbicacion)
    }

    @Test
    fun sugiereReportesSimilaresAbiertosQueNoSonPropios() {
        repo.resultadoCercanos = Resultado.Exito(
            listOf(
                co.portafolio.ciudadana.app.unResumen(1),
                co.portafolio.ciudadana.app.unResumen(2, esMio = true),
                co.portafolio.ciudadana.app.unResumen(3, estado = co.portafolio.ciudadana.app.dominio.EstadoReporte.RESUELTO),
            ),
        )
        val vm = vm()
        vm.elegirCategoria(Categoria.HUECO)
        vm.marcarEnMapa(Ubicacion(1.22, -77.29))
        assertEquals(listOf(1L), vm.estado.value.similares.map { it.id })
        assertEquals(Categoria.HUECO, repo.busquedas.last().second)
    }

    @Test
    fun fotoQueNoSePuedeProcesarMuestraError() {
        val vm = vm { error("archivo dañado") }
        vm.fotoSeleccionada("content://x")
        assertNull(vm.estado.value.foto)
        assertNotNull(vm.estado.value.errorEnvio)
    }

    @Test
    fun falloDeRedPermiteReintentar() {
        repo.resultadoCrear = Resultado.Fallo("Sin conexión", sinConexion = true)
        val vm = vm()
        vm.elegirCategoria(Categoria.OTRO)
        vm.cambiarDescripcion("Algo pasa en el parque")
        vm.fotoSeleccionada("c")
        vm.usarMiUbicacion()
        vm.enviar()
        assertEquals("Sin conexión", vm.estado.value.errorEnvio)
        assertTrue(vm.estado.value.puedeEnviar)
        repo.resultadoCrear = Resultado.Exito(co.portafolio.ciudadana.app.unDetalle(43))
        vm.enviar()
        assertEquals(43L, vm.estado.value.creadoId)
    }
}
