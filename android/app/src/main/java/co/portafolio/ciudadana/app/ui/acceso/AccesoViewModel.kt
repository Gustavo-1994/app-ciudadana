package co.portafolio.ciudadana.app.ui.acceso

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.portafolio.ciudadana.app.datos.RepositorioSesion
import co.portafolio.ciudadana.app.dominio.Resultado
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AccesoEstado(
    val registrando: Boolean = false,
    val nombre: String = "",
    val email: String = "",
    val password: String = "",
    val cargando: Boolean = false,
    val error: String? = null,
)

class AccesoViewModel(private val sesion: RepositorioSesion) : ViewModel() {

    private val _estado = MutableStateFlow(AccesoEstado())
    val estado: StateFlow<AccesoEstado> = _estado.asStateFlow()

    fun alternarModo() = _estado.update { it.copy(registrando = !it.registrando, error = null) }
    fun nombre(v: String) = _estado.update { it.copy(nombre = v, error = null) }
    fun email(v: String) = _estado.update { it.copy(email = v, error = null) }
    fun password(v: String) = _estado.update { it.copy(password = v, error = null) }

    fun enviar() {
        val e = _estado.value
        val problema = when {
            e.registrando && e.nombre.isBlank() -> "Escribe tu nombre"
            !CORREO.matches(e.email.trim()) -> "Escribe un correo válido"
            e.password.length < 8 -> "La contraseña debe tener al menos 8 caracteres"
            else -> null
        }
        if (problema != null) {
            _estado.update { it.copy(error = problema) }
            return
        }
        _estado.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            val r = if (e.registrando) sesion.registrar(e.nombre, e.email, e.password) else sesion.ingresar(e.email, e.password)
            _estado.update {
                when (r) {
                    is Resultado.Exito -> it.copy(cargando = false, password = "")
                    is Resultado.Fallo -> it.copy(cargando = false, error = r.mensaje)
                }
            }
        }
    }

    private companion object {
        val CORREO = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    }
}
