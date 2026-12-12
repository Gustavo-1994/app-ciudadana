package co.portafolio.ciudadana.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import co.portafolio.ciudadana.app.ContenedorApp
import co.portafolio.ciudadana.app.ui.acceso.AccesoViewModel
import co.portafolio.ciudadana.app.ui.acceso.PantallaAcceso
import co.portafolio.ciudadana.app.ui.crear.CrearReporteViewModel
import co.portafolio.ciudadana.app.ui.crear.PantallaCrearReporte
import co.portafolio.ciudadana.app.ui.detalle.DetalleViewModel
import co.portafolio.ciudadana.app.ui.detalle.PantallaDetalle
import co.portafolio.ciudadana.app.ui.mapa.MapaViewModel
import co.portafolio.ciudadana.app.ui.mapa.PantallaMapa
import co.portafolio.ciudadana.app.ui.misreportes.MisReportesViewModel
import co.portafolio.ciudadana.app.ui.misreportes.PantallaMisReportes
import kotlinx.coroutines.launch

inline fun <reified VM : ViewModel> fabrica(crossinline crear: () -> VM): ViewModelProvider.Factory =
    viewModelFactory { initializer { crear() } }

private object Rutas {
    const val MAPA = "mapa"
    const val CREAR = "crear"
    const val MIOS = "mios"
    const val DETALLE = "detalle/{id}"
    fun detalle(id: Long) = "detalle/$id"
}

@Composable
fun NavegacionApp(c: ContenedorApp, reporteInicial: Long?, onReporteInicialAbierto: () -> Unit) {
    val sesion by c.sesion.sesion.collectAsStateWithLifecycle()
    val alcance = rememberCoroutineScope()
    val actual = sesion
    if (actual == null) {
        PantallaAcceso(viewModel(factory = fabrica { AccesoViewModel(c.sesion) }))
        return
    }

    val nav = rememberNavController()
    LaunchedEffect(reporteInicial) {
        reporteInicial?.let {
            nav.navigate(Rutas.detalle(it))
            onReporteInicialAbierto()
        }
    }

    NavHost(navController = nav, startDestination = Rutas.MAPA) {
        composable(Rutas.MAPA) {
            PantallaMapa(
                vm = viewModel(factory = fabrica { MapaViewModel(c.reportes, c.ubicacion) }),
                onCrear = { nav.navigate(Rutas.CREAR) },
                onAbrir = { nav.navigate(Rutas.detalle(it)) },
                onMisReportes = { nav.navigate(Rutas.MIOS) },
                onSalir = { alcance.launch { c.sesion.salir() } },
            )
        }
        composable(Rutas.CREAR) {
            PantallaCrearReporte(
                vm = viewModel(factory = fabrica { CrearReporteViewModel(c.reportes, c.ubicacion, c.procesadorFoto) }),
                onCreado = { id -> nav.navigate(Rutas.detalle(id)) { popUpTo(Rutas.MAPA) } },
                onAbrir = { nav.navigate(Rutas.detalle(it)) },
                onAtras = { nav.popBackStack() },
            )
        }
        composable(Rutas.MIOS) {
            PantallaMisReportes(
                vm = viewModel(factory = fabrica { MisReportesViewModel(c.reportes) }),
                onAbrir = { nav.navigate(Rutas.detalle(it)) },
                onAtras = { nav.popBackStack() },
            )
        }
        composable(Rutas.DETALLE, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entrada ->
            val id = entrada.arguments?.getLong("id") ?: return@composable
            PantallaDetalle(
                vm = viewModel(key = "detalle-$id", factory = fabrica { DetalleViewModel(id, c.reportes) }),
                esModerador = actual.esModerador,
                urlFoto = c::urlFoto,
                onAtras = { nav.popBackStack() },
            )
        }
    }
}
