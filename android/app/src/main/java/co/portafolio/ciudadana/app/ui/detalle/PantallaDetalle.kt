package co.portafolio.ciudadana.app.ui.detalle

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.portafolio.ciudadana.app.dominio.EstadoReporte
import co.portafolio.ciudadana.app.dominio.ReporteDetalle
import co.portafolio.ciudadana.app.ui.comunes.AvisoError
import co.portafolio.ciudadana.app.ui.comunes.EtiquetaEstado
import co.portafolio.ciudadana.app.ui.comunes.Seccion
import co.portafolio.ciudadana.app.ui.comunes.fechaLegible
import coil.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaDetalle(vm: DetalleViewModel, esModerador: Boolean, urlFoto: (String) -> String, onAtras: () -> Unit) {
    val e by vm.estado.collectAsStateWithLifecycle()
    val avisos = remember { SnackbarHostState() }
    LaunchedEffect(e.mensaje) {
        e.mensaje?.let {
            avisos.showSnackbar(it)
            vm.mensajeMostrado()
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(e.detalle?.let { "Reporte #${it.id}" } ?: "Reporte") },
                navigationIcon = { IconButton(onClick = onAtras) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") } },
            )
        },
        snackbarHost = { SnackbarHost(avisos) },
    ) { relleno ->
        Box(Modifier.fillMaxSize().padding(relleno)) {
            val d = e.detalle
            when {
                e.cargando && d == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                d == null -> AvisoError(e.error ?: "No se pudo cargar", onReintentar = vm::cargar, modifier = Modifier.padding(16.dp))
                else -> Contenido(d, e.procesando, esModerador, urlFoto, vm)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun Contenido(d: ReporteDetalle, procesando: Boolean, esModerador: Boolean, urlFoto: (String) -> String, vm: DetalleViewModel) {
    val contexto = LocalContext.current
    LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            d.fotos.firstOrNull()?.let {
                AsyncImage(
                    model = urlFoto(it),
                    contentDescription = "Foto del reporte",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(12.dp)),
                )
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(d.categoria.etiqueta, style = MaterialTheme.typography.titleLarge)
                    EtiquetaEstado(d.estado)
                }
                Text(d.descripcion)
                Text("Por ${d.autor} · ${fechaLegible(d.creadoEn)}", style = MaterialTheme.typography.bodySmall)
                d.duplicadoDeId?.let { Text("Marcado como duplicado del reporte #$it", color = MaterialTheme.colorScheme.error) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.ThumbUp, null)
                    Text("${d.votos} vecino(s) afectado(s)")
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = {
                        val uri = Uri.parse("geo:${d.latitud},${d.longitud}?q=${d.latitud},${d.longitud}")
                        runCatching { contexto.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                    }) {
                        Icon(Icons.Filled.Map, null)
                        Spacer(Modifier.size(4.dp))
                        Text("Ver en mapa")
                    }
                }
                when {
                    d.puedeVotar -> Button(onClick = vm::votar, enabled = !procesando, modifier = Modifier.fillMaxWidth()) {
                        Text("A mí también me afecta")
                    }
                    d.votadoPorMi -> Text("Ya votaste este reporte", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        if (esModerador && d.estadosSiguientes.isNotEmpty()) {
            item { AccionModerador(d.estadosSiguientes, procesando, vm::cambiarEstado) }
        }
        if (d.esMio && (d.estado == EstadoReporte.RESUELTO || d.estado == EstadoReporte.RECHAZADO)) {
            item { Reabrir(procesando, vm::reabrir) }
        }
        item { HorizontalDivider(); Spacer(Modifier.height(8.dp)); Text("Historial", style = MaterialTheme.typography.titleMedium) }
        items(d.historial.reversed()) { h ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        EtiquetaEstado(h.estadoNuevo)
                        Text(fechaLegible(h.fecha), style = MaterialTheme.typography.labelSmall)
                    }
                    Text(h.comentario)
                    Text(h.autor, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AccionModerador(opciones: List<EstadoReporte>, procesando: Boolean, onAplicar: (EstadoReporte, String) -> Unit) {
    var destino by rememberSaveable { mutableStateOf<EstadoReporte?>(null) }
    var comentario by rememberSaveable { mutableStateOf("") }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Seccion("Moderación: cambiar estado") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    opciones.forEach { o -> FilterChip(selected = destino == o, onClick = { destino = o }, label = { Text(o.etiqueta) }) }
                }
                OutlinedTextField(comentario, { comentario = it }, label = { Text("Comentario para el ciudadano") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = { destino?.let { onAplicar(it, comentario); comentario = "" } },
                    enabled = destino != null && !procesando,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Aplicar cambio") }
            }
        }
    }
}

@Composable
private fun Reabrir(procesando: Boolean, onReabrir: (String) -> Unit) {
    var comentario by rememberSaveable { mutableStateOf("") }
    Seccion("¿El problema sigue?") {
        OutlinedTextField(comentario, { comentario = it }, label = { Text("Cuéntanos qué pasa ahora") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { onReabrir(comentario) }, enabled = !procesando, modifier = Modifier.fillMaxWidth()) { Text("Reabrir reporte") }
    }
}
