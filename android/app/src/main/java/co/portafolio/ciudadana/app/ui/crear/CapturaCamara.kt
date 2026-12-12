package co.portafolio.ciudadana.app.ui.crear

import android.net.Uri
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.File

@Composable
fun CapturaCamara(onFoto: (Uri) -> Unit, onCerrar: () -> Unit) {
    val contexto = LocalContext.current
    val ciclo = LocalLifecycleOwner.current
    val vista = remember { PreviewView(contexto) }
    val captura = remember { ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build() }
    var capturando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    DisposableEffect(ciclo) {
        val futuro = ProcessCameraProvider.getInstance(contexto)
        futuro.addListener({
            runCatching {
                val proveedor = futuro.get()
                val previa = Preview.Builder().build().also { it.setSurfaceProvider(vista.surfaceProvider) }
                proveedor.unbindAll()
                proveedor.bindToLifecycle(ciclo, CameraSelector.DEFAULT_BACK_CAMERA, previa, captura)
            }.onFailure { error = "No se pudo abrir la cámara" }
        }, ContextCompat.getMainExecutor(contexto))
        onDispose { runCatching { futuro.get().unbindAll() } }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(factory = { vista }, modifier = Modifier.fillMaxSize())
        error?.let { Text(it, color = Color.White, modifier = Modifier.align(Alignment.Center)) }
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(24.dp),
        ) {
            OutlinedButton(onClick = onCerrar) { Text("Cancelar", color = Color.White) }
            Button(
                enabled = !capturando && error == null,
                onClick = {
                    capturando = true
                    val archivo = File(contexto.cacheDir, "captura_${System.currentTimeMillis()}.jpg")
                    captura.takePicture(
                        ImageCapture.OutputFileOptions.Builder(archivo).build(),
                        ContextCompat.getMainExecutor(contexto),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(resultado: ImageCapture.OutputFileResults) {
                                capturando = false
                                onFoto(Uri.fromFile(archivo))
                            }

                            override fun onError(excepcion: ImageCaptureException) {
                                capturando = false
                                error = "No se pudo tomar la foto"
                            }
                        },
                    )
                },
            ) { Text(if (capturando) "Guardando…" else "Tomar foto") }
        }
    }
}
