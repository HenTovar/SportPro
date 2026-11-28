@file:Suppress("EXPERIMENTAL_MATERIAL3_API")

package pe.edu.esan.sportpro.ui.screens.trainings

import pe.edu.esan.sportpro.ui.pitch.*
import pe.edu.esan.sportpro.ui.navigation.safeBack
import pe.edu.esan.sportpro.ui.navigation.BindSelectedTeam
import pe.edu.esan.sportpro.features.rememberExerciseCatalog
import pe.edu.esan.sportpro.features.UiInteractionPolicy

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import pe.edu.esan.sportpro.ui.common.PitchTopBar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import kotlinx.coroutines.flow.first
import pe.edu.esan.sportpro.data.model.RolePolicy
import pe.edu.esan.sportpro.data.repository.Result
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import pe.edu.esan.sportpro.data.model.Training
import pe.edu.esan.sportpro.di.DefaultAppContainer
import pe.edu.esan.sportpro.ui.common.ContenidoLista
import pe.edu.esan.sportpro.ui.common.EstadoLista
import pe.edu.esan.sportpro.ui.common.aEstadoLista
import pe.edu.esan.sportpro.ui.common.rememberEsStaff
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Sesiones de entrenamiento de un equipo, de la más reciente a la más antigua.
 * Desde cada sesión se registra la asistencia. Sólo el staff crea sesiones.
 */
@Composable
fun TrainingsScreen(teamId: String, navController: NavHostController, embedded: Boolean = false) {
    BindSelectedTeam(teamId)
    val familySession = pe.edu.esan.sportpro.ui.navigation.LocalTeamSession.current
    val catalog = rememberExerciseCatalog(familySession.account)
    val container = remember { DefaultAppContainer() }
    val esStaff = rememberEsStaff(container.authRepository)
    var ownPlayerId by remember { mutableStateOf("") }
    var estado by remember { mutableStateOf<EstadoLista<Training>>(EstadoLista.Cargando) }
    val formatoFecha = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "PE")) }

    LaunchedEffect(teamId, familySession.child?.key) {
        val profile = container.authRepository.getCurrentUser().first { it !is Result.Loading }
        val user = (profile as? Result.Success)?.data
        ownPlayerId = familySession.child?.takeIf { it.teamId == teamId }?.playerId
            ?: pe.edu.esan.sportpro.data.model.FamilyPolicy.children(user).firstOrNull { it.teamId == teamId }?.playerId.orEmpty()
        if (!RolePolicy.canReadTeam(user, teamId)) estado = EstadoLista.Error("No tienes acceso a este equipo")
        else container.trainingRepository.getTrainingsByTeam(teamId).collect { estado = it.aEstadoLista() }
    }

    Scaffold(
        topBar = {
            Column {
                if (!embedded) PitchTopBar("SPORTPRO · CRONOGRAMA", "ENTRENAMIENTOS", navigation = {
                    pe.edu.esan.sportpro.ui.common.BackButton(onClick = { navController.safeBack() })
                })
                if (esStaff) {
                    Button(onClick = { navController.navigate("createTraining/$teamId") },
                        modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 52.dp)) {
                        Icon(Icons.Filled.Add, null); Text("Planificar entrenamiento")
                    }
                }
            }
        }
    ) { padding ->
        ContenidoLista(
            estado = estado,
            textoVacio = "No hay entrenamientos planificados.",
            modifier = Modifier.padding(padding)
        ) { sesiones ->
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (catalog.loading) item { Text("Cargando nombres de ejercicios…", style = MaterialTheme.typography.bodySmall) }
                if (catalog.unavailable) item { Text("No se pudieron confirmar todos los nombres de la biblioteca.", style = MaterialTheme.typography.bodySmall) }
                items(sesiones.sortedByDescending { it.date }) { sesion ->
                    PitchDetailPanel {
                            Text(sesion.name.ifBlank { "Entrenamiento" }, style = MaterialTheme.typography.headlineMedium)
                            Text("${formatoFecha.format(Date(sesion.date))} · ${sesion.duration} min", color = MaterialTheme.colorScheme.secondary)
                            Text(sesion.status.name.replace('_', ' '), style = pe.edu.esan.sportpro.ui.theme.PitchTactical, color = MaterialTheme.colorScheme.primary)
                            if (sesion.objective.isNotBlank()) Text("Objetivo: ${sesion.objective}")
                            if (sesion.exercises.isNotEmpty()) {
                                Text(
                                    "Ejercicios: ${sesion.exercises.joinToString("; ") { UiInteractionPolicy.exerciseLabel(it, catalog.rows) }}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (esStaff) OutlinedButton(onClick = { navController.navigate("editTraining/$teamId/${sesion.id}") }, modifier = Modifier.heightIn(min = 52.dp)) { Text("Editar entrenamiento") }
                            OutlinedButton(
                                enabled = esStaff || ownPlayerId.isNotBlank(),
                                onClick = { navController.navigate(if (esStaff) "attendance/$teamId/${sesion.id}" else "attendanceHistory/$teamId/$ownPlayerId") },
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 52.dp)
                            ) {
                                Text(if (esStaff) "Registrar asistencia" else "Ver asistencia")
                            }
                    }
                }
            }
        }
    }
}
