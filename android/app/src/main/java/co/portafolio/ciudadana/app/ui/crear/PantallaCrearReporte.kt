package co.portafolio.ciudadana.app.ui.crear

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.portafolio.ciudadana.app.dominio.Categoria
import co.portafolio.ciudadana.app.dominio.ReporteResumen
import co.portafolio.ciudadana.app.dominio.Ubicacion
import co.portafolio.ciudadana.app.dominio.ValidadorReporte
import co.portafolio.ciudadana.app.ui.comunes.AvisoError
import co.portafolio.ciudadana.app.ui.comunes.EtiquetaEstado
import co.portafolio.ciudadana.app.ui.comunes.Seccion
import co.portafolio.ciudadana.app.ui.mapa.MapaViewModel
import coil.compose.AsyncImage
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState

data class AccionesCrear(
    val onCategoria: (Categoria) -> Unit = {},
    val onDescripcion: (String) -> Unit = {},
    val onTomarFoto: () -> Unit = {},
    val onGaleria: () -> Unit = {},
    val onQuitarFoto: () -> Unit = {},
    val onMiUbicacion: () -> Unit = {},
    val onMarcarMapa: (Ubicacion) -> Unit = {},
    val onAbrirSimilar: (Long) -> Unit = {},
    val onEnviar: () -> Unit = {},
)

@Composable
fun PantallaCrearReporte(vm: CrearReporteViewModel, onCreado: (Long) -> Unit, onAbrir: (Long) -> Unit, onAtras: () -> Unit) {
    val e by vm.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    var mostrandoCamara by remember { mutableStateOf(false) }
    var avisoCamara by remember { mutableStateOf<String?>(null) }

    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { vm.fotoSeleccionada(it.toString()) }
    }
    val permisoCamara = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (concedido) mostrandoCamara = true
        else avisoCamara = "Sin permiso de cámara. Puedes elegir una foto de la galería."
    }
    val permisoUbicacion = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r.values.any { it }) vm.usarMiUbicacion() else vm.permisoUbicacionNegado()
    }

    LaunchedEffect(e.creadoId) { e.creadoId?.let(onCreado) }

    if (mostrandoCamara) {
        BackHandler { mostrandoCamara = false }
        CapturaCamara(
            onFoto = { uri ->
                mostrandoCamara = false
                vm.fotoSeleccionada(uri.toString())
            },
            onCerrar = { mostrandoCamara = false },
        )
        return
    }

    val acciones = AccionesCrear(
        onCategoria = vm::elegirCategoria,
        onDescripcion = vm::cambiarDescripcion,
        onTomarFoto = {
            avisoCamara = null
            if (ContextCompat.checkSelfPermission(contexto, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                mostrandoCamara = true
            } else {
                permisoCamara.launch(Manifest.permission.CAMERA)
            }
        },
        onGaleria = { galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        onQuitarFoto = vm::quitarFoto,
        onMiUbicacion = {
            permisoUbicacion.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        },
        onMarcarMapa = vm::marcarEnMapa,
        onAbrirSimilar = onAbrir,
        onEnviar = vm::enviar,
    )
    ContenidoCrearReporte(e, acciones, avisoCamara, onAtras, mostrarMapa = true)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContenidoCrearReporte(
    e: CrearReporteEstado,
    acciones: AccionesCrear,
    avisoCamara: String? = null,
    onAtras: () -> Unit = {},
    mostrarMapa: Boolean = true,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nuevo reporte") },
                navigationIcon = { IconButton(onClick = onAtras) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") } },
            )
        },
    ) { relleno ->
        Column(
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxSize().padding(relleno).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        ) {
            Seccion("1. Foto") {
                when {
                    e.procesandoFoto -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("Preparando la foto…")
                    }
                    e.foto != null -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AsyncImage(
                            model = e.foto,
                            contentDescription = "Foto del problema",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(12.dp)).testTag("foto_elegida"),
                        )
                        TextButton(onClick = acciones.onQuitarFoto) { Text("Cambiar foto") }
                    }
                    else -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = acciones.onTomarFoto, modifier = Modifier.testTag("boton_camara")) {
                            Icon(Icons.Filled.CameraAlt, null)
                            Spacer(Modifier.size(6.dp))
                            Text("Tomar foto")
                        }
                        OutlinedButton(onClick = acciones.onGaleria) {
                            Icon(Icons.Filled.PhotoLibrary, null)
                            Spacer(Modifier.size(6.dp))
                            Text("Galería")
                        }
                    }
                }
                avisoCamara?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }

            Seccion("2. ¿Qué pasa?") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Categoria.entries.forEach { c ->
                        FilterChip(
                            selected = e.categoria == c,
                            onClick = { acciones.onCategoria(c) },
                            label = { Text(c.etiqueta) },
                            modifier = Modifier.testTag("categoria_${c.name}"),
                        )
                    }
                }
                OutlinedTextField(
                    value = e.descripcion,
                    onValueChange = acciones.onDescripcion,
                    label = { Text("Descripción") },
                    supportingText = { Text("${e.descripcion.length}/${ValidadorReporte.DESCRIPCION_MAXIMA}") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("campo_descripcion"),
                )
            }

            Seccion("3. ¿Dónde?") {
                OutlinedButton(onClick = acciones.onMiUbicacion, enabled = !e.buscandoUbicacion) {
                    Icon(Icons.Filled.MyLocation, null)
                    Spacer(Modifier.size(6.dp))
                    Text(if (e.buscandoUbicacion) "Buscando…" else "Usar mi ubicación")
                }
                e.avisoUbicacion?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                e.ubicacion?.let {
                    Text(
                        "${if (e.origen == OrigenUbicacion.GPS) "GPS" else "Marcado en el mapa"}: " +
                            "%.5f, %.5f".format(it.latitud, it.longitud),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.testTag("ubicacion_elegida"),
                    )
                }
                if (mostrarMapa) MapaSelector(e.ubicacion, acciones.onMarcarMapa)
            }

            if (e.similares.isNotEmpty()) Similares(e.similares, acciones.onAbrirSimilar)

            if (e.errores.isNotEmpty()) {
                Column(Modifier.testTag("errores_validacion")) {
                    e.errores.forEach { Text("• ${it.mensaje}", color = MaterialTheme.colorScheme.error) }
                }
            }
            e.errorEnvio?.let { AvisoError(it, onReintentar = acciones.onEnviar) }

            Button(
                onClick = acciones.onEnviar,
                enabled = e.puedeEnviar,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("boton_enviar"),
            ) {
                if (e.enviando) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text("Enviar reporte")
            }
        }
    }
}

@Composable
private fun MapaSelector(seleccion: Ubicacion?, onMarcar: (Ubicacion) -> Unit) {
    val inicio = seleccion ?: MapaViewModel.CENTRO_POR_DEFECTO
    val camara = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(LatLng(inicio.latitud, inicio.longitud), 15f) }
    LaunchedEffect(seleccion) {
        seleccion?.let { camara.position = CameraPosition.fromLatLngZoom(LatLng(it.latitud, it.longitud), 17f) }
    }
    Text("O toca el mapa para marcar el punto exacto", style = MaterialTheme.typography.bodySmall)
    GoogleMap(
        modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(12.dp)),
        cameraPositionState = camara,
        uiSettings = MapUiSettings(zoomControlsEnabled = true, myLocationButtonEnabled = false),
        onMapClick = { onMarcar(Ubicacion(it.latitude, it.longitude)) },
    ) {
        if (seleccion != null) {
            val marcador = rememberMarkerState(position = LatLng(seleccion.latitud, seleccion.longitud))
            LaunchedEffect(seleccion) { marcador.position = LatLng(seleccion.latitud, seleccion.longitud) }
            Marker(state = marcador, title = "Aquí")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Similares(similares: List<ReporteResumen>, onAbrir: (Long) -> Unit) {
    Seccion("¿Ya lo reportaron? Vota en lugar de duplicar") {
        similares.take(3).forEach { r ->
            Card(onClick = { onAbrir(r.id) }, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(r.descripcion, maxLines = 2, style = MaterialTheme.typography.bodyMedium)
                        Text("${r.votos} voto(s)" + (r.distanciaKm?.let { " · a ${(it * 1000).toInt()} m" } ?: ""), style = MaterialTheme.typography.labelSmall)
                    }
                    EtiquetaEstado(r.estado)
                }
            }
        }
    }
}
