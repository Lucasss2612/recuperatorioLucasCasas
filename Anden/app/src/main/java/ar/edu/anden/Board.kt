package ar.edu.anden

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun Board(
    state: PanelState,
    refresh: () -> Unit,
    inspect: (Robot) -> Unit,
    setLowOnly: (Boolean) -> Unit,
    markReviewed: () -> Unit,
    closeDetail: () -> Unit
) {
    MaterialTheme {
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Column {
                    Button(onClick = refresh, enabled = !state.busy) { Text("Actualizar flota") }
                    Text(if (state.busy) "Leyendo…" else state.status)
                }
            }
            state.detail?.let { robot ->
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Ficha · ${robot.id}", style = MaterialTheme.typography.titleLarge)
                            Text("${robot.sector} · Batería ${robot.battery}%")
                            Text(if (state.detailReviewed) "✓ Revisada" else "Sin revisar")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = markReviewed) { Text("Marcar como revisada") }
                                TextButton(onClick = closeDetail) { Text("Cerrar") }
                            }
                        }
                    }
                }
            }
            item {
                Column {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Solo batería baja (< $LOW_BATTERY %)", Modifier.weight(1f))
                        Switch(checked = state.lowOnly, onCheckedChange = setLowOnly)
                    }
                    Text(
                        if (state.lowOnly) "Unidades (${state.rows.size} de ${state.all.size})"
                        else "Unidades (${state.rows.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
            items(state.rows, key = { it.id }) { robot ->
                val mark = if (robot.id in state.reviewed) " · ✓" else ""
                OutlinedButton(onClick = { inspect(robot) }, modifier = Modifier.fillMaxWidth()) {
                    Text("${robot.id} · ${robot.sector} · ${robot.battery}%$mark")
                }
            }
        }
    }
}
