package co.portafolio.ciudadana.app.ui.crear

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.portafolio.ciudadana.app.datos.NuevoReporte
import co.portafolio.ciudadana.app.datos.ProcesadorFoto
import co.portafolio.ciudadana.app.datos.ProveedorUbicacion
import co.portafolio.ciudadana.app.datos.RepositorioReportes
import co.portafolio.ciudadana.app.dominio.Categoria
import co.portafolio.ciudadana.app.dominio.EstadoReporte
import co.portafolio.ciudadana.app.dominio.ReporteResumen
import co.portafolio.ciudadana.app.dominio.Resultado
import co.portafolio.ciudadana.app.dominio.Ubicacion
import co.portafolio.ciudadana.app.dominio.ValidadorReporte
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OrigenUbicacion { NINGUNO, GPS, MAPA }

data class CrearReporteEstado(
    val categoria: Categoria? = null,
    val descripcion: String = "",
    val foto: File? = null,
    val procesandoFoto: Boolean = false,
    val ubicacion: Ubicacion? = null,
    val origen: OrigenUbicacion = OrigenUbicacion.NINGUNO,
    val buscandoUbicacion: Boolean = false,
    val avisoUbicacion: String? = null,
    val errores: Set<ValidadorReporte.Error> = emptySet(),
    val intentoEnviar: Boolean = false,
    val enviando: Boolean = false,
    val errorEnvio: String? = null,
    val creadoId: Long? = null,
    val similares: List<ReporteResumen> = emptyList(),
) {
    val puedeEnviar: Boolean get() = !enviando && !procesandoFoto
}

class CrearReporteViewModel(
    private val reportes: RepositorioReportes,
    private val ubicacion: ProveedorUbicacion,
    private val procesador: ProcesadorFoto,
) : ViewModel() {

    private val _estado = MutableStateFlow(CrearReporteEstado())
    val estado: StateFlow<CrearReporteEstado> = _estado.asStateFlow()

    private var busquedaSimilares: Job? = null

    fun elegirCategoria(c: Categoria) {
        actualizar { it.copy(categoria = c) }
        buscarSimilares()
    }

    fun cambiarDescripcion(texto: String) = actualizar { it.copy(descripcion = texto.take(ValidadorReporte.DESCRIPCION_MAXIMA)) }

    fun fotoSeleccionada(origen: String) {
        _estado.update { it.copy(procesandoFoto = true, errorEnvio = null) }
        viewModelScope.launch {
            val archivo = runCatching { procesador.preparar(origen) }.getOrNull()
            actualizar {
                if (archivo != null) it.copy(foto = archivo, procesandoFoto = false)
                else it.copy(procesandoFoto = false, errorEnvio = "No se pudo procesar la foto. Intenta con otra.")
            }
        }
    }

    fun quitarFoto() = actualizar { it.copy(foto = null) }

    fun usarMiUbicacion() {
        _estado.update { it.copy(buscandoUbicacion = true, avisoUbicacion = null) }
        viewModelScope.launch {
            val actual = ubicacion.actual()
            actualizar {
                if (actual != null) {
                    it.copy(ubicacion = actual, origen = OrigenUbicacion.GPS, buscandoUbicacion = false)
                } else {
                    it.copy(buscandoUbicacion = false, avisoUbicacion = "No pudimos obtener tu ubicación. Marca el punto en el mapa.")
                }
            }
            buscarSimilares()
        }
    }

    fun marcarEnMapa(punto: Ubicacion) {
        actualizar { it.copy(ubicacion = punto, origen = OrigenUbicacion.MAPA, avisoUbicacion = null) }
        buscarSimilares()
    }

    private fun buscarSimilares() {
        val e = _estado.value
        val punto = e.ubicacion ?: return
        val categoria = e.categoria ?: return
        busquedaSimilares?.cancel()
        busquedaSimilares = viewModelScope.launch {
            val r = reportes.cercanos(punto, RADIO_SIMILARES_KM, categoria, null)
            val abiertos = (r as? Resultado.Exito)?.valor.orEmpty()
                .filter { !it.esMio && it.estado != EstadoReporte.RESUELTO && it.estado != EstadoReporte.RECHAZADO }
            _estado.update { it.copy(similares = abiertos) }
        }
    }

    fun permisoUbicacionNegado() =
        _estado.update { it.copy(avisoUbicacion = "Sin permiso de ubicación. Toca el mapa para marcar dónde está el problema.") }

    fun enviar() {
        val e = _estado.value
        if (!e.puedeEnviar) return
        val errores = ValidadorReporte.validar(e.categoria, e.descripcion, e.foto != null, e.ubicacion)
        _estado.update { it.copy(intentoEnviar = true, errores = errores, errorEnvio = null) }
        if (errores.isNotEmpty()) return

        _estado.update { it.copy(enviando = true) }
        viewModelScope.launch {
            val r = reportes.crear(NuevoReporte(e.categoria!!, e.descripcion, e.ubicacion!!), e.foto!!)
            _estado.update {
                when (r) {
                    is Resultado.Exito -> it.copy(enviando = false, creadoId = r.valor.id)
                    is Resultado.Fallo -> it.copy(enviando = false, errorEnvio = r.mensaje)
                }
            }
        }
    }

    private fun actualizar(cambio: (CrearReporteEstado) -> CrearReporteEstado) = _estado.update { anterior ->
        val nuevo = cambio(anterior)
        if (nuevo.intentoEnviar) {
            nuevo.copy(errores = ValidadorReporte.validar(nuevo.categoria, nuevo.descripcion, nuevo.foto != null, nuevo.ubicacion))
        } else {
            nuevo
        }
    }

    private companion object {
        const val RADIO_SIMILARES_KM = 0.15
    }
}
