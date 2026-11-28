package pe.edu.esan.sportpro.ui.pitch

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import pe.edu.esan.sportpro.ui.theme.PitchTactical

/** Presentation-only building blocks for detail screens. No navigation or persistence. */
@Composable
fun PitchDetailHeading(eyebrow: String, title: String, description: String = "") {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.width(4.dp).height(18.dp).background(c.primary, MaterialTheme.shapes.small))
            Text(eyebrow, style = PitchTactical, color = c.primary)
        }
        Text(title, style = MaterialTheme.typography.headlineLarge, color = c.onSurface)
        if (description.isNotBlank()) Text(description, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
    }
}

@Composable
fun PitchDetailPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
        color = c.surfaceContainerLow, contentColor = c.onSurface, tonalElevation = 0.dp) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
fun PitchDetailSection(title: String, icon: ImageVector? = null) {
    val c = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (icon != null) Icon(icon, null, Modifier.size(24.dp), tint = c.primary)
        Text(title, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
fun PitchSimulationNotice() {
    val c = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.medium, color = c.secondaryContainer, contentColor = c.onSecondaryContainer) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.width(32.dp).height(4.dp).background(c.secondary))
            Column( verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SIMULACIÓN · SIN DINERO REAL", style = PitchTactical)
                Text("Estados de prueba. No se realizan cobros ni pagos desde esta pantalla.", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun PitchPreferenceOption(title: String, description: String, selected: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    OutlinedCard(modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp)
        .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        colors = CardDefaults.outlinedCardColors(containerColor = if (selected) c.surfaceContainerHigh else c.surfaceContainerLow),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) c.primary else c.outlineVariant)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RadioButton(selected = selected, onClick = null)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = if (selected) c.primary else c.onSurface)
                Text(description, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            }
        }
    }
}
