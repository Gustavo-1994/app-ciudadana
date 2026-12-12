package co.portafolio.ciudadana.app.ui.misreportes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.portafolio.ciudadana.app.datos.RepositorioReportes
import co.portafolio.ciudadana.app.dominio.Notificacion
import co.portafolio.ciudadana.app.dominio.ReporteResumen
import co.portafolio.ciudadana.app.dominio.Resultado
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MisReportesEstado(
    val reportes: List<ReporteResumen> = emptyList(),
    val notificaciones: List<Notificacion> = emptyList(),
    val cargando: Boolean = true,
    val error: String? = null,
)

class MisReportesViewModel(private val repositorio: RepositorioReportes) : ViewModel() {

    private val _estado = MutableStateFlow(MisReportesEstado())
    val estado: StateFlow<MisReportesEstado> = _estado.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        _estado.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            val propios = async { repositorio.mios() }
            val avisos = async { repositorio.notificaciones() }
            val r = propios.await()
            val n = avisos.await()
            _estado.update {
                it.copy(
                    cargando = false,
                    reportes = (r as? Resultado.Exito)?.valor ?: it.reportes,
                    notificaciones = (n as? Resultado.Exito)?.valor ?: it.notificaciones,
                    error = (r as? Resultado.Fallo)?.mensaje ?: (n as? Resultado.Fallo)?.mensaje,
                )
            }
        }
    }
}
