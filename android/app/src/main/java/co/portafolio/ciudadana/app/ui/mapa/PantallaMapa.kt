package co.portafolio.ciudadana.app.ui.mapa

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.portafolio.ciudadana.app.dominio.Categoria
import co.portafolio.ciudadana.app.dominio.EstadoReporte
import co.portafolio.ciudadana.app.dominio.ReporteResumen
import co.portafolio.ciudadana.app.dominio.Ubicacion
import co.portafolio.ciudadana.app.ui.comunes.AvisoError
import co.portafolio.ciudadana.app.ui.comunes.EtiquetaEstado
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberMarkerState
import com.google.maps.android.compose.rememberCameraPositionState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaMapa(
    vm: MapaViewModel,
    onCrear: () -> Unit,
    onAbrir: (Long) -> Unit,
    onMisReportes: () -> Unit,
    onSalir: () -> Unit,
) {
    val e by vm.estado.collectAsStateWithLifecycle()
    val permisos = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { vm.ubicar() }
    LaunchedEffect(Unit) {
        permisos.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    val camara = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(e.centro.latitud, e.centro.longitud), 14f)
    }
    LaunchedEffect(e.ubicacionPropia) {
        if (e.ubicacionPropia) camara.animate(CameraUpdateFactory.newLatLngZoom(LatLng(e.centro.latitud, e.centro.longitud), 15f))
    }
    LaunchedEffect(camara.isMoving) {
        if (!camara.isMoving) {
            val objetivo = camara.position.target
            val c = e.centro
            if (kotlin.math.abs(objetivo.latitude - c.latitud) > 0.004 || kotlin.math.abs(objetivo.longitude - c.longitud) > 0.004) {
                vm.moverCentro(Ubicacion(objetivo.latitude, objetivo.longitude))
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mi Barrio") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                actions = {
                    IconButton(onClick = onMisReportes) { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Mis reportes") }
                    IconButton(onClick = onSalir) { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Salir") }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onCrear, icon = { Icon(Icons.Filled.Add, null) }, text = { Text("Reportar") })
        },
    ) { relleno ->
        Column(Modifier.fillMaxSize().padding(relleno)) {
            Filtros(e.categoria, e.estadoFiltro, vm::filtrarCategoria, vm::filtrarEstado)
            if (e.cargando) LinearProgressIndicator(Modifier.fillMaxWidth())
            e.error?.let { AvisoError(it, onReintentar = vm::buscar, modifier = Modifier.padding(8.dp)) }
            Box(Modifier.weight(1f)) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = camara,
                    uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false),
                ) {
                    e.reportes.forEach { r ->
                        key(r.id) {
                        Marker(
                            state = rememberMarkerState(position = LatLng(r.latitud, r.longitud)),
                            title = r.categoria.etiqueta,
                            snippet = "${r.estado.etiqueta} · ${r.votos} voto(s)",
                            icon = BitmapDescriptorFactory.defaultMarker(r.estado.tonoMapa),
                            onInfoWindowClick = { onAbrir(r.id) },
                        )
                        }
                    }
                }
                SmallFloatingActionButton(
                    onClick = vm::ubicar,
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                ) { Icon(Icons.Filled.MyLocation, contentDescription = "Mi ubicación") }
            }
            ListaCercanos(e.reportes, onAbrir)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Filtros(
    categoria: Categoria?,
    estado: EstadoReporte?,
    onCategoria: (Categoria?) -> Unit,
    onEstado: (EstadoReporte?) -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
    ) {
        items(Categoria.entries) { c ->
            FilterChip(selected = categoria == c, onClick = { onCategoria(if (categoria == c) null else c) }, label = { Text(c.etiqueta) })
        }
        items(listOf(EstadoReporte.RECIBIDO, EstadoReporte.EN_PROCESO, EstadoReporte.RESUELTO)) { s ->
            FilterChip(selected = estado == s, onClick = { onEstado(if (estado == s) null else s) }, label = { Text(s.etiqueta) })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListaCercanos(reportes: List<ReporteResumen>, onAbrir: (Long) -> Unit) {
    if (reportes.isEmpty()) {
        Text("No hay reportes en esta zona.", modifier = Modifier.padding(16.dp))
        return
    }
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
        modifier = Modifier.height(124.dp),
    ) {
        items(reportes, key = { it.id }) { r ->
            Card(onClick = { onAbrir(r.id) }, modifier = Modifier.width(240.dp)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(r.categoria.etiqueta, style = MaterialTheme.typography.titleSmall)
                        EtiquetaEstado(r.estado)
                    }
                    Text(r.descripcion, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.ThumbUp, null, modifier = Modifier.height(14.dp))
                        Text("${r.votos}", style = MaterialTheme.typography.labelSmall)
                        r.distanciaKm?.let { Text("· a ${"%.1f".format(it)} km", style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }
    }
}
