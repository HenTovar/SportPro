package pe.edu.esan.sportpro.ui.screens.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.ui.platform.LocalDensity
import pe.edu.esan.sportpro.ui.theme.PitchTactical
import pe.edu.esan.sportpro.ui.theme.PitchDimensions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import pe.edu.esan.sportpro.features.ScreenActionPolicy
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavHostController
import kotlinx.coroutines.delay
import pe.edu.esan.sportpro.data.model.*
import pe.edu.esan.sportpro.data.repository.MatchRepository
import pe.edu.esan.sportpro.data.repository.Result
import pe.edu.esan.sportpro.di.DefaultAppContainer
import pe.edu.esan.sportpro.ui.common.*
import pe.edu.esan.sportpro.ui.navigation.*
import pe.edu.esan.sportpro.ui.theme.SportProTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(navController: NavHostController) {
    val session = LocalTeamSession.current
    val container = remember { DefaultAppContainer() }
    val repo = remember { MatchRepository(com.google.firebase.firestore.FirebaseFirestore.getInstance(), com.google.firebase.auth.FirebaseAuth.getInstance()) }
    var matches by remember { mutableStateOf<List<LiveMatch>>(emptyList()) }
    var trainings by remember { mutableStateOf<List<Training>>(emptyList()) }
    var matchError by remember { mutableStateOf<String?>(null) }
    var trainingError by remember { mutableStateOf<String?>(null) }
    var matchesLoading by remember { mutableStateOf(false) }
    var trainingsLoading by remember { mutableStateOf(false) }
    var revision by remember { mutableIntStateOf(0) }
    val teamId = session.selected?.id.orEmpty()
    LaunchedEffect(teamId, session.profile?.uid, revision) {
        matches = emptyList(); matchError = null; matchesLoading = teamId.isNotBlank()
        if (teamId.isNotBlank()) repo.matches(teamId).collect { r -> when (r) {
            is Result.Success -> { matches = r.data; matchError = null; matchesLoading = false }
            is Result.Error -> { matchError = r.message; matchesLoading = false }
            else -> Unit
        } }
    }
    LaunchedEffect(teamId, session.profile?.uid, revision) {
        trainings = emptyList(); trainingError = null; trainingsLoading = teamId.isNotBlank()
        if (teamId.isNotBlank()) container.trainingRepository.getTrainingsByTeam(teamId).collect { r -> when (r) {
            is Result.Success -> { trainings = r.data; trainingsLoading = false; trainingError = null }
            is Result.Error -> { trainingError = r.message; trainingsLoading = false }
            else -> Unit
        } }
    }
    HomeDashboard(session.profile, session.loading, session.error ?: matchError ?: trainingError,
        isCreator(com.google.firebase.auth.FirebaseAuth.getInstance().currentUser),
        onNavigate = { navController.navigate(it) { launchSingleTop = true } }, selectedTeam = session.selected, matches = matches, trainings = trainings, onRefresh = { revision++ }, agendaLoading = matchesLoading || trainingsLoading, account = session.account, matchTeamNames = session.teams.associate { it.id to it.name }, familyContent = { FamilyLinkControls(session) })
}

private data class HomeAction(val title:String, val description:String, val icon:androidx.compose.ui.graphics.vector.ImageVector, val open:()->Unit)

@Composable
fun HomeDashboard(profile: User?, loading: Boolean, error: String?, creator: Boolean = false,
    onNavigate: (String) -> Unit = {}, selectedTeam: Team? = null,
    matches: List<LiveMatch> = emptyList(), trainings: List<Training> = emptyList(), onRefresh: () -> Unit = {}, agendaLoading: Boolean = false, account: User? = profile,
    matchTeamNames: Map<String,String> = emptyMap(), familyContent: @Composable () -> Unit = {}) {
    val staff = RolePolicy.isStaff(profile?.role)
    val c = MaterialTheme.colorScheme
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(60_000); now = System.currentTimeMillis() } }
    val team = selectedTeam?.id.orEmpty()
    val live = StructurePolicy.live(matches)
    val nextMatch = StructurePolicy.nextMatch(matches, now)
    val training = StructurePolicy.nextTraining(trainings, now)
    val pending = nextMatch ?: matches.firstOrNull { it.status == "not_started" }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(PitchDimensions.Gutter), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Surface(shape=MaterialTheme.shapes.small,color=c.surfaceContainerHigh,contentColor=c.primary) {
                Icon(PitchIcons.Ball,null,Modifier.padding(12.dp).size(28.dp))
            }
            Column(Modifier.weight(1f)) {
                Text("SPORTPRO",style=MaterialTheme.typography.headlineMedium,color=c.primary)
                Text(selectedTeam?.name?.takeIf { it.isNotBlank() } ?: "TU CLUB · INICIO",style=PitchTactical)
            }
            Surface(shape=MaterialTheme.shapes.small,color=c.surfaceContainerHigh) {
                Icon(Icons.Default.Person,null,Modifier.padding(14.dp).size(24.dp),tint=c.onSurface)
            }
        }
        Surface(shape=MaterialTheme.shapes.large,color=c.surfaceContainerLow,modifier=Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text(if (profile?.name.isNullOrBlank()) "Tu próxima jugada" else "Hola, ${profile?.name?.substringBefore(' ')}",style=MaterialTheme.typography.titleMedium,modifier=Modifier.weight(1f))
                    StatusBadge(if (creator) "Creador" else RolePolicy.label(profile?.role),BadgeTone.Positive)
                }
                TextButton(onClick={onNavigate(ScreenActionPolicy.appearanceRoute)},modifier=Modifier.heightIn(min=PitchDimensions.MinimumTouch)) {
                    Icon(Icons.Default.Settings,null);Spacer(Modifier.width(8.dp));Text("Pantalla y letra")
                }
            }
        }
        if (loading || agendaLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
        error?.let { MessageNotice(it,true) }
        if (profile != null && profile.isActive) {
            if (profile.role == UserRole.PADRE) familyContent()
            TeamSelector(onManage={onNavigate("teams")})
            if (team.isBlank() && !loading) EmptyState(Icons.Default.Person,"Elige tu equipo",
                if(staff) "Crea o selecciona un equipo para ver su agenda." else if(profile.role==UserRole.PADRE) "Pide al entrenador un código e introdúcelo en Mis hijos." else "Pide al entrenador que vincule tu ficha desde el equipo.")
            if (team.isNotBlank()) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Text("AGENDA DE CANCHA",style=PitchTactical,color=c.primary,modifier=Modifier.weight(1f))
                    TextButton(onClick=onRefresh) { Icon(Icons.Default.Refresh,null);Text("Actualizar") }
                }
                live?.let { ActionTile("EN VIVO · ${it.name}","Abrir marcador y cronología",Icons.Default.PlayArrow,{onNavigate(StructurePolicy.match(it.id))}) }
                PitchUpcomingMatch(nextMatch,matchTeamNames,agendaLoading,error!=null) {
                    onNavigate(nextMatch?.let { ScreenActionPolicy.matchRoute(it.id,it.status) } ?: "matches/${StructurePolicy.component(team)}")
                }
                AgendaCard(if(training?.status==TrainingStatus.EN_CURSO) "ENTRENAMIENTO EN CURSO" else "PRÓXIMO ENTRENAMIENTO",
                    training?.name ?: if(agendaLoading) "Cargando agenda…" else if(error!=null) "Agenda sin confirmar" else null,
                    training?.date,"No hay entrenamientos próximos",{onNavigate(StructurePolicy.team(team,"trainings"))})
                SectionHeading("ACCIONES DE CANCHA","${selectedTeam?.name.orEmpty()} · accesos del equipo")
                val actions = buildList {
                    if(staff) {
                        add(HomeAction("Registrar asistencia",training?.name ?: "Elegir entrenamiento",Icons.Default.Check) {
                            onNavigate(training?.let {StructurePolicy.attendance(team,it.id)} ?: StructurePolicy.team(team,"trainings"))
                        })
                        add(HomeAction(if(live!=null) "Registrar evento" else "Preparar partido",live?.name ?: pending?.name ?: "Ver partidos del equipo",Icons.Default.Add) {
                            onNavigate(live?.let {StructurePolicy.match(it.id,event=true)} ?: pending?.let {ScreenActionPolicy.preparationRoute(it.id)} ?: "matches/${StructurePolicy.component(team)}")
                        })
                    } else {
                        StructurePolicy.ownAttendance(profile)?.let {destination ->
                            add(HomeAction(if(profile.role==UserRole.PADRE) "Asistencia de mi hijo" else "Mi asistencia","Historial personal",Icons.Default.Check) {onNavigate(destination)})
                        }
                        add(HomeAction("Mis partidos","Agenda y marcadores",Icons.Default.PlayArrow) {onNavigate("matches/${StructurePolicy.component(team)}")})
                    }
                    if(account!=null && account.isActive && SimulatedFeesPolicy.validId(team) &&
                        (SimulatedFeesPolicy.canManage(account) || FamilyPolicy.children(account).any {it.teamId==team})) {
                        add(HomeAction("Mensualidades simuladas","Sin cobros ni dinero",Icons.Default.DateRange) {onNavigate("simulatedFees/${StructurePolicy.component(team)}")})
                    }
                    add(HomeAction("Calendario y estadísticas","Goles y asistencia",Icons.Default.DateRange) {onNavigate("teamFeatures/${StructurePolicy.component(team)}")})
                    add(HomeAction("Ficha del equipo","Plantel y entrenamientos",Icons.Default.Person) {onNavigate(StructurePolicy.team(team))})
                }
                PitchHomeActions(actions)
                ActionTile("Muro del equipo","Publicaciones y conversaciones",Icons.Default.Favorite,{onNavigate("community/${StructurePolicy.component(team)}")})
            }
        }
        if(account!=null && account.isActive) ActionTile("Pruebas abiertas","Avisos publicados y filtros",Icons.Default.Search,{onNavigate("open_trials")})
        HorizontalDivider(color=c.outlineVariant)
        TextButton(onClick={onNavigate("profile")},modifier=Modifier.fillMaxWidth().heightIn(min=PitchDimensions.MinimumTouch)) {Text("Perfil y cuenta")}
    }
}

@Composable
private fun PitchUpcomingMatch(match:LiveMatch?, names:Map<String,String>, loading:Boolean, hasError:Boolean, onOpen:()->Unit) {
    val c=MaterialTheme.colorScheme
    OutlinedCard(Modifier.fillMaxWidth(),colors=CardDefaults.outlinedCardColors(containerColor=c.surfaceContainerLow),border=BorderStroke(1.dp,c.outlineVariant)) {
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
            Text("PRÓXIMO PARTIDO",style=PitchTactical,color=c.primary)
            if(match!=null) {
                Text(match.name,style=MaterialTheme.typography.headlineMedium)
                Row(Modifier.fillMaxWidth().background(c.surfaceContainerLowest,MaterialTheme.shapes.small).padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                        Icon(PitchIcons.Shield,null,Modifier.size(32.dp),tint=c.primary)
                        Text(names[match.teamA]?.takeIf {it.isNotBlank()} ?: "Equipo A",style=MaterialTheme.typography.titleLarge)
                    }
                    Text("VS",style=MaterialTheme.typography.headlineMedium,color=c.secondary)
                    Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                        Icon(PitchIcons.Ball,null,Modifier.size(32.dp),tint=c.onSurfaceVariant)
                        Text(names[match.teamB]?.takeIf {it.isNotBlank()} ?: "Equipo B",style=MaterialTheme.typography.titleLarge)
                    }
                }
                if(match.date>0) Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Default.DateRange,null,tint=c.secondary)
                    Text(SimpleDateFormat("EEEE dd MMM · HH:mm",Locale("es","PE")).format(Date(match.date)),style=MaterialTheme.typography.titleLarge)
                }
            } else Text(if(loading) "Cargando agenda…" else if(hasError) "Agenda sin confirmar" else "No hay un partido futuro programado",style=MaterialTheme.typography.titleLarge)
            Button(shape=MaterialTheme.shapes.large,onClick=onOpen,modifier=Modifier.fillMaxWidth().heightIn(min=PitchDimensions.PrimaryButton)) {
                Icon(Icons.Default.CheckCircle,null);Spacer(Modifier.width(8.dp));Text(if(match!=null) "ABRIR CONVOCATORIA" else "VER PARTIDOS")
            }
        }
    }
}

@Composable
private fun PitchHomeActions(actions:List<HomeAction>) {
    val largeText=LocalDensity.current.fontScale>1.2f
    BoxWithConstraints {
        val columns=if(largeText || maxWidth<360.dp) 1 else 2
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            actions.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    row.forEach { action ->
                        Card(onClick=action.open,modifier=Modifier.weight(1f).heightIn(min=124.dp),
                            colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainerLow),
                            border=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)) {
                            Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                Icon(action.icon,null,tint=MaterialTheme.colorScheme.primary)
                                Text(action.title,style=MaterialTheme.typography.titleLarge)
                                Text(action.description,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if(row.size<columns) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AgendaCard(title:String,name:String?,date:Long?,empty:String,onOpen:()->Unit) {
    val c=MaterialTheme.colorScheme
    OutlinedCard(Modifier.fillMaxWidth(),colors=CardDefaults.outlinedCardColors(containerColor=c.surfaceContainerLow)) {
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text(title,style=PitchTactical,color=c.secondary)
            Text(name?.ifBlank {title} ?: empty,style=MaterialTheme.typography.headlineSmall)
            if(date!=null && date>0) Text(SimpleDateFormat("EEEE dd MMM · HH:mm",Locale("es","PE")).format(Date(date)),style=MaterialTheme.typography.bodyLarge,color=c.primary)
            OutlinedButton(shape=MaterialTheme.shapes.large,onClick=onOpen,modifier=Modifier.fillMaxWidth().heightIn(min=PitchDimensions.MinimumTouch)) {Text("VER ENTRENAMIENTOS")}
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 900)
@Composable private fun HomeCoachPreview() { SportProTheme { Surface { HomeDashboard(User(uid = "demo", name = "Alex", role = UserRole.ENTRENADOR), false, null) } } }
