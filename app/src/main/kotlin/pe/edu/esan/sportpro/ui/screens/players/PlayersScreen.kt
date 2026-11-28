@file:Suppress("EXPERIMENTAL_MATERIAL3_API")

package pe.edu.esan.sportpro.ui.screens.players

import pe.edu.esan.sportpro.ui.navigation.safeBack
import pe.edu.esan.sportpro.ui.navigation.BindSelectedTeam

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Arrangement
import pe.edu.esan.sportpro.ui.theme.PitchDimensions
import pe.edu.esan.sportpro.ui.theme.PitchScore
import pe.edu.esan.sportpro.ui.theme.PitchTactical
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.*
import pe.edu.esan.sportpro.ui.navigation.StructurePolicy
import pe.edu.esan.sportpro.data.model.PlayerPosition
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
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import pe.edu.esan.sportpro.data.model.Player
import pe.edu.esan.sportpro.di.DefaultAppContainer
import pe.edu.esan.sportpro.ui.common.ContenidoLista
import pe.edu.esan.sportpro.ui.common.EstadoLista
import pe.edu.esan.sportpro.ui.common.aEstadoLista
import pe.edu.esan.sportpro.ui.common.rememberEsStaff

/**
 * Jugadores de un equipo. El staff (ADMIN/ENTRENADOR) ve la ficha completa y puede
 * emitir códigos de equipo. JUGADOR y PADRE sólo cargan fichas propias o vinculadas;
 * la autorización de Firestore sigue siendo la barrera de privacidad.
 */
@Composable
fun PlayersScreen(teamId: String, navController: NavHostController, embedded: Boolean = false) {
    BindSelectedTeam(teamId)
    val container = remember { DefaultAppContainer() }
    val esStaff = rememberEsStaff(container.authRepository)
    var query by rememberSaveable(teamId) { mutableStateOf("") }
    var selectedPosition by rememberSaveable(teamId) { mutableStateOf("") }
    var estado by remember { mutableStateOf<EstadoLista<Player>>(EstadoLista.Cargando) }

    LaunchedEffect(teamId) {
        val profile = container.authRepository.getCurrentUser().first { it !is Result.Loading }
        val user = (profile as? Result.Success)?.data
        if (!RolePolicy.canReadTeam(user, teamId)) estado = EstadoLista.Error("No tienes acceso a este equipo")
        else if (RolePolicy.isStaff(user?.role)) container.playerRepository.getPlayersByTeam(teamId).collect { estado = it.aEstadoLista() }
        else {
            val children = pe.edu.esan.sportpro.data.model.FamilyPolicy.children(user).filter { it.teamId == teamId }
            val rows = mutableListOf<Player>()
            for (child in children) {
                when (val result = container.playerRepository.getPlayerById(teamId, child.playerId).first { it !is Result.Loading }) {
                    is Result.Success -> rows += result.data
                    is Result.Error -> { estado = EstadoLista.Error(result.message); return@LaunchedEffect }
                    else -> Unit
                }
            }
            estado = EstadoLista.Datos(rows)
        }
    }

    Scaffold(
        topBar = {
            if (!embedded) TopAppBar(
                title = { Text("Jugadores") },
                navigationIcon = {
                    IconButton(onClick = { navController.safeBack() }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        },
        floatingActionButton = {
            if(esStaff) ExtendedFloatingActionButton(
                onClick={navController.navigate("createPlayer/$teamId")},
                icon={Icon(Icons.Filled.Add,null)},text={Text("Invitar jugadores")},
                modifier=Modifier.heightIn(min=PitchDimensions.PrimaryButton))
        }
    ) { padding ->
        ContenidoLista(
            estado = estado,
            textoVacio = "Este equipo todavía no tiene jugadores.",
            modifier = Modifier.padding(padding)
        ) { jugadores ->
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(start=16.dp,end=16.dp,top=16.dp,bottom=104.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    val c=MaterialTheme.colorScheme
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                        Text("PLANTILLA OFICIAL",style=PitchTactical,color=c.primary)
                        Text("${jugadores.size} jugadores",style=MaterialTheme.typography.labelMedium)
                    }
                    if(esStaff) OutlinedCard(Modifier.fillMaxWidth().padding(vertical=12.dp),
                        colors=CardDefaults.outlinedCardColors(containerColor=c.surfaceContainerLow),border=BorderStroke(1.dp,c.outlineVariant)) {
                        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            Text("ACCESO AL EQUIPO",style=PitchTactical,color=c.primary)
                            Text("Vincula a jugadores y familias",style=MaterialTheme.typography.headlineSmall)
                            Text("Genera y comparte un código desde el flujo de invitación.",style=MaterialTheme.typography.bodySmall)
                            Text("Usa Invitar jugadores para abrir los códigos del equipo.",style=MaterialTheme.typography.labelLarge,color=c.primary)
                        }
                    }
                    OutlinedTextField(query,{query=it},label={Text("Buscar jugador o dorsal")},modifier=Modifier.fillMaxWidth(),singleLine=true)
                    Text("FILTRAR POR POSICIÓN",style=PitchTactical,modifier=Modifier.padding(top=16.dp,bottom=8.dp))
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        FilterChip(selectedPosition.isBlank(),{selectedPosition=""},label={Text("TODOS (${jugadores.size})")},modifier=Modifier.heightIn(min=PitchDimensions.MinimumTouch))
                        PlayerPosition.entries.forEach {position ->
                            val count=jugadores.count {it.position==position}
                            FilterChip(selectedPosition==position.name,{selectedPosition=position.name},label={Text("${position.name.replace('_',' ')} ($count)")},modifier=Modifier.heightIn(min=PitchDimensions.MinimumTouch))
                        }
                    }
                }
                val filtered = StructurePolicy.players(jugadores, query, PlayerPosition.entries.find { it.name == selectedPosition })
                if (filtered.isEmpty() && jugadores.isNotEmpty()) item { Text("No hay jugadores con esos filtros") }
                items(filtered, key = { it.id }) { jugador ->
                    TarjetaJugador(
                        jugador = jugador,
                        verDatosPrivados = true,
                        onEditar = if (esStaff) ({ navController.navigate("editPlayer/$teamId/${jugador.id}") }) else null,
                        onHistorial = { navController.navigate("attendanceHistory/$teamId/${jugador.id}") }
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaJugador(jugador:Player,verDatosPrivados:Boolean,onHistorial:()->Unit,onEditar:(()->Unit)?) {
    val c=MaterialTheme.colorScheme
    var expanded by rememberSaveable(jugador.id) {mutableStateOf(false)}
    OutlinedCard(modifier=Modifier.fillMaxWidth(),colors=CardDefaults.outlinedCardColors(containerColor=c.surfaceContainerLow),border=BorderStroke(1.dp,c.outlineVariant)) {
        Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Surface(shape=MaterialTheme.shapes.small,color=c.surfaceContainerLowest,contentColor=c.onSurface) {
                    Text(jugador.number.toString().padStart(2,'0'),style=PitchScore,modifier=Modifier.padding(horizontal=10.dp,vertical=8.dp))
                }
                if(jugador.photoUrl.isNullOrBlank()) Icon(Icons.Filled.Person,null,Modifier.size(48.dp),tint=c.onSurfaceVariant)
                else AsyncImage(model=jugador.photoUrl,contentDescription="Foto de ${jugador.name}",contentScale=ContentScale.Crop,
                    modifier=Modifier.size(48.dp).clip(MaterialTheme.shapes.small))
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    Text(jugador.name,style=MaterialTheme.typography.titleMedium)
                    Text(jugador.position.name.replace('_',' '),style=PitchTactical,color=c.primary)
                }
                TextButton(onClick={expanded=!expanded},modifier=Modifier.heightIn(min=PitchDimensions.MinimumTouch)) {
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward,if(expanded) "Ocultar ficha y acciones" else "Ver ficha y acciones",Modifier.size(20.dp))
                        Text(if(expanded) "Cerrar" else "Ficha",style=MaterialTheme.typography.labelSmall)
                    }
                }
            }
            if(expanded) {
                if(onEditar!=null) OutlinedButton(shape=MaterialTheme.shapes.large,onClick=onEditar,modifier=Modifier.fillMaxWidth().heightIn(min=PitchDimensions.MinimumTouch)) {Text("Editar jugador")}
                OutlinedButton(shape=MaterialTheme.shapes.large,onClick=onHistorial,modifier=Modifier.fillMaxWidth().heightIn(min=PitchDimensions.MinimumTouch)) {Text("Historial de asistencia")}
                if(verDatosPrivados) Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    Text("DATOS DE LA FICHA",style=PitchTactical,color=c.onSurfaceVariant)
                    Text("Talla ${jugador.height.takeIf {it>0} ?: "—"} cm · Peso ${jugador.weight.takeIf {it>0} ?: "—"} kg",style=MaterialTheme.typography.bodySmall)
                    if(jugador.dateOfBirth>0) Text("Nacimiento: "+java.text.SimpleDateFormat("yyyy-MM-dd",java.util.Locale.ROOT).apply {timeZone=java.util.TimeZone.getTimeZone("UTC")}.format(java.util.Date(jugador.dateOfBirth)),style=MaterialTheme.typography.bodySmall)
                    Text(if(jugador.phone.isNotBlank()) "Tel: ${jugador.phone}" else "Datos personales no disponibles",style=MaterialTheme.typography.bodySmall)
                    if(jugador.emergencyContactName.isNotBlank() || jugador.emergencyContactPhone.isNotBlank()) Text(
                        "Emergencia: ${jugador.emergencyContactName} (${jugador.emergencyContactPhone})",style=MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
