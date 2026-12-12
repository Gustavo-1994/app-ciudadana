package co.portafolio.ciudadana.app.ui

import co.portafolio.ciudadana.app.RepositorioFalso
import co.portafolio.ciudadana.app.ReglaDespachadorPrincipal
import co.portafolio.ciudadana.app.SesionFalsa
import co.portafolio.ciudadana.app.dominio.Categoria
import co.portafolio.ciudadana.app.dominio.EstadoReporte
import co.portafolio.ciudadana.app.dominio.Resultado
import co.portafolio.ciudadana.app.dominio.Ubicacion
import co.portafolio.ciudadana.app.ui.acceso.AccesoViewModel
import co.portafolio.ciudadana.app.ui.detalle.DetalleViewModel
import co.portafolio.ciudadana.app.ui.mapa.MapaViewModel
import co.portafolio.ciudadana.app.ui.misreportes.MisReportesViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PantallasViewModelTest {

    @get:Rule val regla = ReglaDespachadorPrincipal()

    @Test
    fun mapaSinPermisoUsaElCentroPorDefecto() {
        val repo = RepositorioFalso()
        val vm = MapaViewModel(repo) { null }
        vm.ubicar()
        assertEquals(MapaViewModel.CENTRO_POR_DEFECTO, vm.estado.value.centro)
        assertFalse(vm.estado.value.ubicacionPropia)
        assertEquals(1, vm.estado.value.reportes.size)
    }

    @Test
    fun mapaConGpsBuscaAlrededorDelUsuarioYFiltra() {
        val repo = RepositorioFalso()
        val vm = MapaViewModel(repo) { Ubicacion(4.6, -74.08) }
        vm.ubicar()
        assertEquals(Ubicacion(4.6, -74.08), repo.busquedas.last().first)
        vm.filtrarCategoria(Categoria.LUMINARIA)
        vm.filtrarEstado(EstadoReporte.RESUELTO)
        assertEquals(Categoria.LUMINARIA, repo.busquedas.last().second)
        assertEquals(EstadoReporte.RESUELTO, repo.busquedas.last().third)
    }

    @Test
    fun mapaMuestraErrorDeRed() {
        val repo = RepositorioFalso().apply { resultadoCercanos = Resultado.Fallo("Sin conexión", sinConexion = true) }
        val vm = MapaViewModel(repo) { null }
        vm.buscar()
        assertEquals("Sin conexión", vm.estado.value.error)
        assertFalse(vm.estado.value.cargando)
    }

    @Test
    fun detalleVotaYCambiaEstadoSoloConComentario() {
        val repo = RepositorioFalso()
        val vm = DetalleViewModel(7, repo)
        assertEquals(7L, vm.estado.value.detalle?.id)
        vm.votar()
        assertEquals(1, vm.estado.value.detalle?.votos)
        vm.cambiarEstado(EstadoReporte.EN_REVISION, "abc")
        assertEquals(0, repo.cambiosEstado)
        vm.cambiarEstado(EstadoReporte.EN_REVISION, "Inspector asignado")
        assertEquals(1, repo.cambiosEstado)
        assertEquals(EstadoReporte.EN_REVISION, vm.estado.value.detalle?.estado)
        vm.mensajeMostrado()
        assertNull(vm.estado.value.mensaje)
    }

    @Test
    fun accesoValidaAntesDeLlamarAlServidor() {
        val sesion = SesionFalsa()
        val vm = AccesoViewModel(sesion)
        vm.email("mal")
        vm.password("Clave12345")
        vm.enviar()
        assertEquals("Escribe un correo válido", vm.estado.value.error)
        vm.email("ana@test.co")
        vm.password("corta")
        vm.enviar()
        assertEquals(0, sesion.llamadas)
        vm.password("Equivocada1")
        vm.enviar()
        assertEquals("Correo o contraseña incorrectos", vm.estado.value.error)
        vm.password("Clave12345")
        vm.enviar()
        assertNull(vm.estado.value.error)
        assertEquals("", vm.estado.value.password)
    }

    @Test
    fun registroExigeNombre() {
        val vm = AccesoViewModel(SesionFalsa())
        vm.alternarModo()
        vm.email("ana@test.co")
        vm.password("Clave12345")
        vm.enviar()
        assertEquals("Escribe tu nombre", vm.estado.value.error)
    }

    @Test
    fun misReportesCargaReportesYNovedades() {
        val vm = MisReportesViewModel(RepositorioFalso())
        assertFalse(vm.estado.value.cargando)
        assertTrue(vm.estado.value.reportes.single().esMio)
        assertEquals(1, vm.estado.value.notificaciones.size)
    }
}
