package co.portafolio.ciudadana.app.ui.mapa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.portafolio.ciudadana.app.datos.ProveedorUbicacion
import co.portafolio.ciudadana.app.datos.RepositorioReportes
import co.portafolio.ciudadana.app.dominio.Categoria
import co.portafolio.ciudadana.app.dominio.EstadoReporte
import co.portafolio.ciudadana.app.dominio.ReporteResumen
import co.portafolio.ciudadana.app.dominio.Resultado
import co.portafolio.ciudadana.app.dominio.Ubicacion
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MapaEstado(
    val centro: Ubicacion = MapaViewModel.CENTRO_POR_DEFECTO,
    val ubicacionPropia: Boolean = false,
    val reportes: List<ReporteResumen> = emptyList(),
    val categoria: Categoria? = null,
    val estadoFiltro: EstadoReporte? = null,
    val radioKm: Double = 2.0,
    val cargando: Boolean = false,
    val error: String? = null,
)

class MapaViewModel(
    private val reportes: RepositorioReportes,
    private val ubicacion: ProveedorUbicacion,
) : ViewModel() {

    private val _estado = MutableStateFlow(MapaEstado())
    val estado: StateFlow<MapaEstado> = _estado.asStateFlow()
    private var busqueda: Job? = null

    fun ubicar() {
        viewModelScope.launch {
            val propia = ubicacion.actual()
            _estado.update { if (propia != null) it.copy(centro = propia, ubicacionPropia = true) else it }
            buscar()
        }
    }

    fun moverCentro(nuevo: Ubicacion) {
        _estado.update { it.copy(centro = nuevo) }
        buscar()
    }

    fun filtrarCategoria(c: Categoria?) {
        _estado.update { it.copy(categoria = c) }
        buscar()
    }

    fun filtrarEstado(e: EstadoReporte?) {
        _estado.update { it.copy(estadoFiltro = e) }
        buscar()
    }

    fun buscar() {
        busqueda?.cancel()
        val e = _estado.value
        _estado.update { it.copy(cargando = true, error = null) }
        busqueda = viewModelScope.launch {
            val r = reportes.cercanos(e.centro, e.radioKm, e.categoria, e.estadoFiltro)
            _estado.update {
                when (r) {
                    is Resultado.Exito -> it.copy(reportes = r.valor, cargando = false)
                    is Resultado.Fallo -> it.copy(cargando = false, error = r.mensaje)
                }
            }
        }
    }

    companion object {
        val CENTRO_POR_DEFECTO = Ubicacion(1.2136, -77.2811)
    }
}
