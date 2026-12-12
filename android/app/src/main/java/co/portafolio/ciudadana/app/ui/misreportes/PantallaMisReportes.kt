package co.portafolio.ciudadana.app.ui.misreportes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.portafolio.ciudadana.app.ui.comunes.AvisoError
import co.portafolio.ciudadana.app.ui.comunes.EtiquetaEstado
import co.portafolio.ciudadana.app.ui.comunes.fechaLegible

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaMisReportes(vm: MisReportesViewModel, onAbrir: (Long) -> Unit, onAtras: () -> Unit) {
    val e by vm.estado.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mis reportes") },
                navigationIcon = { IconButton(onClick = onAtras) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") } },
            )
        },
    ) { relleno ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(relleno),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (e.cargando) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            e.error?.let { item { AvisoError(it, onReintentar = vm::cargar) } }
            if (e.notificaciones.isNotEmpty()) {
                item { Text("Novedades", style = MaterialTheme.typography.titleMedium) }
                items(e.notificaciones.take(10), key = { "n${it.id}" }) { n ->
                    Card(
                        onClick = { onAbrir(n.reporteId) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Notifications, null)
                            Column {
                                Text(n.mensaje, style = MaterialTheme.typography.bodyMedium)
                                Text(fechaLegible(n.fecha), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
            item { Text("Reportes enviados", style = MaterialTheme.typography.titleMedium) }
            if (!e.cargando && e.reportes.isEmpty()) item { Text("Todavía no has enviado reportes.") }
            items(e.reportes, key = { "r${it.id}" }) { r ->
                Card(onClick = { onAbrir(r.id) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("#${r.id} · ${r.categoria.etiqueta}", style = MaterialTheme.typography.titleSmall)
                            EtiquetaEstado(r.estado)
                        }
                        Text(r.descripcion, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${r.votos} voto(s) · ${fechaLegible(r.creadoEn)}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
