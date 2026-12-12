package co.portafolio.ciudadana.app.datos

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import co.portafolio.ciudadana.app.datos.remoto.CiudadanaApi
import co.portafolio.ciudadana.app.datos.remoto.LoginBody
import co.portafolio.ciudadana.app.datos.remoto.RegistroBody
import co.portafolio.ciudadana.app.datos.remoto.TokenDto
import co.portafolio.ciudadana.app.datos.remoto.llamar
import co.portafolio.ciudadana.app.dominio.Resultado
import co.portafolio.ciudadana.app.dominio.Rol
import co.portafolio.ciudadana.app.dominio.Sesion
import co.portafolio.ciudadana.app.dominio.mapear
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first

private val Context.dataStore by preferencesDataStore(name = "sesion")

class AlmacenSesion(private val context: Context, private val api: () -> CiudadanaApi) : RepositorioSesion {

    private val claveToken = stringPreferencesKey("token")
    private val claveId = longPreferencesKey("usuario_id")
    private val claveNombre = stringPreferencesKey("nombre")
    private val claveRol = stringPreferencesKey("rol")

    private val actual = MutableStateFlow<Sesion?>(null)
    override val sesion: StateFlow<Sesion?> = actual.asStateFlow()

    val token: String? get() = actual.value?.token

    suspend fun cargar() {
        val p = context.dataStore.data.first()
        val token = p[claveToken] ?: return
        actual.value = Sesion(token, p[claveId] ?: 0, p[claveNombre].orEmpty(), Rol.valueOf(p[claveRol] ?: Rol.CIUDADANO.name))
    }

    override suspend fun ingresar(email: String, password: String): Resultado<Sesion> =
        llamar { api().login(LoginBody(email.trim(), password)) }.mapear { guardar(it) }

    override suspend fun registrar(nombre: String, email: String, password: String): Resultado<Sesion> =
        llamar { api().registro(RegistroBody(nombre.trim(), email.trim(), password)) }.mapear { guardar(it) }

    override suspend fun salir() {
        context.dataStore.edit { it.clear() }
        actual.value = null
    }

    fun expirar() {
        actual.value = null
    }

    private suspend fun guardar(t: TokenDto): Sesion {
        context.dataStore.edit {
            it[claveToken] = t.token
            it[claveId] = t.usuarioId
            it[claveNombre] = t.nombre
            it[claveRol] = t.rol.name
        }
        return Sesion(t.token, t.usuarioId, t.nombre, t.rol).also { actual.value = it }
    }
}
