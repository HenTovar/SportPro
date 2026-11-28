package pe.edu.esan.sportpro.ui.pitch

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pe.edu.esan.sportpro.data.model.MatchInvitation
import pe.edu.esan.sportpro.features.UiInteractionPolicy
import pe.edu.esan.sportpro.ui.theme.PitchTactical

/** Non-interactive position view. Editing, saving and match start remain in their existing controls. */
@Composable
fun PitchLineupBoard(starters: List<String>, substitutes: List<String>, positions: Map<String, String>, roster: Map<String, MatchInvitation>) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
    PitchDetailHeading("ALINEACIÓN MANUAL", "TITULARES EN CANCHA", "Vista por posiciones asignadas. Edita los puestos en la lista inferior.")
    Column(Modifier.fillMaxWidth().background(c.surfaceContainerLowest, MaterialTheme.shapes.small)
        .drawBehind {
            val ink = c.outlineVariant
            drawRect(ink, Offset(8.dp.toPx(), 8.dp.toPx()), Size(size.width - 16.dp.toPx(), size.height - 16.dp.toPx()), style = Stroke(1.dp.toPx()))
            drawLine(ink, Offset(8.dp.toPx(), size.height / 2), Offset(size.width - 8.dp.toPx(), size.height / 2), 1.dp.toPx())
            drawCircle(ink, size.width * 0.14f, Offset(size.width / 2, size.height / 2), style = Stroke(1.dp.toPx()))
        }.padding(20.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        if (starters.isEmpty()) Text("Todavía no hay titulares seleccionados.", color = c.onSurfaceVariant)
        PitchLineupProjection.rows(starters, positions, roster).forEach { row ->
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(row.label, style = PitchTactical, color = c.onSurfaceVariant)
                row.players.chunked(3).forEach { group ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        group.forEach { player ->
                            Surface(Modifier.weight(1f), color = c.surfaceContainerHigh, contentColor = c.primary, shape = MaterialTheme.shapes.medium) {
                                Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(player.name, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                                    Text(UiInteractionPolicy.positionLabel(player.position), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    PitchDetailPanel {
        PitchDetailSection("BANCA DE SUPLENTES (${substitutes.size})")
        if (substitutes.isEmpty()) Text("No hay suplentes seleccionados.", color = c.onSurfaceVariant)
        substitutes.forEach { id ->
            Text(roster[id]?.name?.takeIf { it.isNotBlank() } ?: "Ficha no disponible", style = MaterialTheme.typography.titleLarge)
            Text(UiInteractionPolicy.positionLabel(positions[id].orEmpty()), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
        }
    }
    }
}
