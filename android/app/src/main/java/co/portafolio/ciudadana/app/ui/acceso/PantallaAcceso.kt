package co.portafolio.ciudadana.app.ui.acceso

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun PantallaAcceso(vm: AccesoViewModel) {
    val e by vm.estado.collectAsStateWithLifecycle()
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(24.dp),
    ) {
        Text("Mi Barrio", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
        Text("Reporta huecos, luminarias, basuras y fugas, y sigue su estado hasta que se resuelvan.")
        if (e.registrando) {
            OutlinedTextField(e.nombre, vm::nombre, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        OutlinedTextField(
            e.email, vm::email, label = { Text("Correo") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth().testTag("campo_email"),
        )
        OutlinedTextField(
            e.password, vm::password, label = { Text("Contraseña") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth().testTag("campo_password"),
        )
        e.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = vm::enviar, enabled = !e.cargando, modifier = Modifier.fillMaxWidth()) {
            if (e.cargando) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else Text(if (e.registrando) "Crear cuenta" else "Ingresar")
        }
        TextButton(onClick = vm::alternarModo, modifier = Modifier.fillMaxWidth()) {
            Text(if (e.registrando) "Ya tengo cuenta" else "Crear una cuenta nueva")
        }
    }
}
