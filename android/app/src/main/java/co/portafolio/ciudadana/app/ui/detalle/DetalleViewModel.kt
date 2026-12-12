package co.portafolio.ciudadana.app.ui.detalle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.portafolio.ciudadana.app.datos.RepositorioReportes
import co.portafolio.ciudadana.app.dominio.EstadoReporte
import co.portafolio.ciudadana.app.dominio.ReporteDetalle
import co.portafolio.ciudadana.app.dominio.Resultado
import co.portafolio.ciudadana.app.dominio.ValidadorReporte
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetalleEstado(
    val detalle: ReporteDetalle? = null,
    val cargando: Boolean = true,
    val procesando: Boolean = false,
    val error: String? = null,
    val mensaje: String? = null,
)

class DetalleViewModel(private val id: Long, private val reportes: RepositorioReportes) : ViewModel() {

    private val _estado = MutableStateFlow(DetalleEstado())
    val estado: StateFlow<DetalleEstado> = _estado.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        _estado.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            val r = reportes.detalle(id)
            _estado.update {
                when (r) {
                    is Resultado.Exito -> it.copy(detalle = r.valor, cargando = false)
                    is Resultado.Fallo -> it.copy(cargando = false, error = r.mensaje)
                }
            }
        }
    }

    fun votar() = operar("¡Gracias! Tu voto suma prioridad a este reporte") { reportes.votar(id) }

    fun cambiarEstado(destino: EstadoReporte, comentario: String) {
        if (!ValidadorReporte.comentarioValido(comentario)) {
            _estado.update { it.copy(mensaje = "Cada cambio de estado necesita un comentario de al menos 5 caracteres") }
            return
        }
        operar("Estado actualizado a ${destino.etiqueta.lowercase()}") { reportes.cambiarEstado(id, destino, comentario) }
    }

    fun reabrir(comentario: String) {
        if (!ValidadorReporte.comentarioValido(comentario)) {
            _estado.update { it.copy(mensaje = "Cuéntanos por qué lo reabres (mínimo 5 caracteres)") }
            return
        }
        operar("Reporte reabierto") { reportes.reabrir(id, comentario) }
    }

    fun mensajeMostrado() = _estado.update { it.copy(mensaje = null) }

    private fun operar(exito: String, accion: suspend () -> Resultado<ReporteDetalle>) {
        if (_estado.value.procesando) return
        _estado.update { it.copy(procesando = true) }
        viewModelScope.launch {
            val r = accion()
            _estado.update {
                when (r) {
                    is Resultado.Exito -> it.copy(detalle = r.valor, procesando = false, mensaje = exito)
                    is Resultado.Fallo -> it.copy(procesando = false, mensaje = r.mensaje)
                }
            }
        }
    }
}
