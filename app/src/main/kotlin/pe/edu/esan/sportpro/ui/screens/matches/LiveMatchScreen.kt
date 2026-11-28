package pe.edu.esan.sportpro.ui.screens.matches

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import pe.edu.esan.sportpro.ui.theme.PitchDimensions
import pe.edu.esan.sportpro.ui.theme.PitchScore
import pe.edu.esan.sportpro.ui.theme.PitchTactical
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import pe.edu.esan.sportpro.features.ScreenActionPolicy
import pe.edu.esan.sportpro.features.UiInteractionPolicy
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import pe.edu.esan.sportpro.data.model.*
import pe.edu.esan.sportpro.data.repository.MatchRepository
import pe.edu.esan.sportpro.di.DefaultAppContainer
import pe.edu.esan.sportpro.ui.navigation.safeBack
import pe.edu.esan.sportpro.ui.viewmodel.LiveMatchViewModel
import pe.edu.esan.sportpro.ui.viewmodel.EventDraft
import pe.edu.esan.sportpro.ui.viewmodel.SubmissionProgress
import pe.edu.esan.sportpro.ui.viewmodel.SubmissionPhase
import pe.edu.esan.sportpro.ui.common.*
import pe.edu.esan.sportpro.ui.theme.SportProTheme

internal fun eventEditableTeams(profile: User?, match: LiveMatch?): List<String> {
    if (profile == null || match == null || !profile.isActive || profile.uid.isBlank()) return emptyList()
    return listOf(match.teamA, match.teamB).filter { it.isNotBlank() }.distinct().filter { teamId ->
        profile.role == UserRole.ADMIN || (profile.role == UserRole.ENTRENADOR && teamId in profile.coachTeamIds)
    }
}

@Composable
fun LiveMatchScreen(id:String,nav:NavHostController,openEvent:Boolean=false,openPreparation:Boolean=false) {
    val vm:LiveMatchViewModel=viewModel(key="live-$id",factory=object:ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST") override fun <T:ViewModel> create(c:Class<T>):T =
            LiveMatchViewModel(id,MatchRepository(FirebaseFirestore.getInstance(),FirebaseAuth.getInstance()),DefaultAppContainer().authRepository) as T
    })
    val state by vm.state.collectAsState();val match=state.feed.match
    var editor by remember {mutableStateOf(false)};var editing by remember {mutableStateOf<MatchEvent?>(null)}
    var editorSession by remember { mutableStateOf(java.util.UUID.randomUUID().toString()) }
    var recoveredDraft by remember { mutableStateOf<EventDraft?>(null) }
    val openEditor: (MatchEvent?)->Unit = { old ->
        editing=old;recoveredDraft=null;editorSession=java.util.UUID.randomUUID().toString();editor=true
    }
    val editorWrite=state.eventWrites[editorSession]
    var catalog by remember {mutableStateOf(false)};var summary by remember {mutableStateOf(false)}
    var preparationOpen by rememberSaveable(id) { mutableStateOf(false) }
    var finishConfirmation by remember { mutableStateOf(false) }
    val teamNames = pe.edu.esan.sportpro.ui.navigation.LocalTeamSession.current.teams.associate { it.id to it.name }
    val teamAName = match?.teamA?.let { teamNames[it] }?.takeIf { it.isNotBlank() } ?: "Equipo A"
    val teamBName = match?.teamB?.let { teamNames[it] }?.takeIf { it.isNotBlank() } ?: "Equipo B"
    val staff=RolePolicy.isStaff(state.profile?.role)
    val editableTeams = eventEditableTeams(state.profile, match)
    LaunchedEffect(editorSession,editorWrite?.progress?.id,editorWrite?.progress?.phase) {
        val receipt=editorWrite ?: return@LaunchedEffect
        if(receipt.acceptedForEditor) editor=false
        else if(receipt.progress.phase==SubmissionPhase.REJECTED && !editor && !summary && !catalog && !preparationOpen) {
            // A queue receipt may be followed by a server denial. Restore only this
            // editor; receipts belonging to another editor remain recoverable below.
            editing=receipt.draft.old;recoveredDraft=receipt.draft;editor=true
        }
    }
    var openedFromShortcut by rememberSaveable(id) {mutableStateOf(false)}
    var preparationShortcutOpened by rememberSaveable(id) { mutableStateOf(false) }
    LaunchedEffect(openPreparation, match?.id, state.profile?.uid) {
        if (ScreenActionPolicy.openPreparation(openPreparation, preparationShortcutOpened, match != null, state.profile != null)) {
            preparationShortcutOpened = true
            preparationOpen = true
        }
    }
    LaunchedEffect(openEvent,staff,match?.id,state.feed.types,editableTeams) {
        if(openEvent&&!openPreparation&&!openedFromShortcut&&staff&&editableTeams.isNotEmpty()&&match!=null&&state.feed.types.any {it.active}) {
            openedFromShortcut=true;openEditor(null)
        }
    }
    Scaffold(topBar={PitchTopBar("SPORTPRO · PARTIDOS","PLANILLA EN VIVO",navigation={BackButton {nav.safeBack()}})},bottomBar={
        if(staff && match!=null) Surface(color=MaterialTheme.colorScheme.surfaceContainerHigh,tonalElevation=0.dp) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                if(UiInteractionPolicy.canStart(match.status)) Button(shape=MaterialTheme.shapes.large,onClick={vm.setStatus("in_progress")},enabled=!state.busy,
                    modifier=Modifier.fillMaxWidth().heightIn(min=PitchDimensions.PrimaryButton)) {Text("INICIAR PARTIDO")}
                if(UiInteractionPolicy.canFinish(match.status)) Button(shape=MaterialTheme.shapes.large,onClick={finishConfirmation=true},enabled=!state.busy,
                    colors=ButtonDefaults.buttonColors(containerColor=MaterialTheme.colorScheme.errorContainer,contentColor=MaterialTheme.colorScheme.onErrorContainer),
                    modifier=Modifier.fillMaxWidth().heightIn(min=PitchDimensions.PrimaryButton)) {Text("FINALIZAR PARTIDO")}
                if(match.status=="finished") Text("Partido finalizado",style=MaterialTheme.typography.labelLarge)
                OutlinedButton(shape=MaterialTheme.shapes.large,onClick={summary=true},modifier=Modifier.fillMaxWidth().heightIn(min=PitchDimensions.MinimumTouch)) {Text("REVISAR RESUMEN")}
            }
        }
    }) { padding ->
        LazyColumn(Modifier.padding(padding),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
            item {
                if(match!=null)MatchBroadcastHeader(match,state.feed.events,teamAName,teamBName)
                else if(state.error==null)LinearProgressIndicator(Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                if(match!=null)StatusBadge(if(state.feed.pending)"Cambios por sincronizar" else if(state.feed.cached)"Sin confirmar · caché" else "Sincronizado en tiempo real",
                    if(state.feed.pending||state.feed.cached)BadgeTone.Warning else BadgeTone.Positive)
                state.error?.let {Spacer(Modifier.height(12.dp));MessageNotice(it,true);TextButton(onClick=vm::clearError,modifier=Modifier.heightIn(min=PitchDimensions.MinimumTouch)){Text("Cerrar aviso")}}
            }
            if(match!=null && state.profile!=null)item {
                OutlinedButton(shape=MaterialTheme.shapes.large,onClick={preparationOpen=true}, modifier=Modifier.fillMaxWidth().heightIn(min=PitchDimensions.MinimumTouch)) {
                    Text("Convocatoria y alineación")
                }
            }
            if(staff&&match!=null)item {
                Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        Text("ACCIÓN DE CANCHA",style=PitchTactical)
                        Text("CATÁLOGO REAL",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)
                    }
                    val shortcuts=state.feed.types.filter {it.active}.take(4)
                    shortcuts.chunked(2).forEach {row ->
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            row.forEach {type ->
                                val amber=type.label.contains("tarjeta",ignoreCase=true)
                                Button(shape=MaterialTheme.shapes.large,onClick={
                                    openEditor(null)
                                    recoveredDraft=EventDraft(null,type,"",editableTeams.firstOrNull().orEmpty(),"","")
                                },enabled=!state.busy&&editableTeams.isNotEmpty(),
                                    modifier=Modifier.weight(1f).heightIn(min=88.dp),
                                    colors=ButtonDefaults.buttonColors(containerColor=if(amber)MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                        contentColor=if(amber)MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimary)) {
                                    Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
                                        Icon(if(type.countsGoal)PitchIcons.Ball else if(amber)Icons.Default.Warning else Icons.Default.Add,null)
                                        Text(type.label,style=MaterialTheme.typography.headlineSmall)
                                    }
                                }
                            }
                            if(row.size==1)Spacer(Modifier.weight(1f))
                        }
                    }
                    OutlinedButton(shape=MaterialTheme.shapes.large,onClick={openEditor(null)},enabled=!state.busy&&editableTeams.isNotEmpty()&&state.feed.types.any {it.active},
                        modifier=Modifier.fillMaxWidth().heightIn(min=PitchDimensions.MinimumTouch)) {Text("REGISTRAR EVENTO · TODOS LOS TIPOS")}
                    TextButton(onClick={catalog=true},modifier=Modifier.fillMaxWidth().heightIn(min=PitchDimensions.MinimumTouch)) {Text("Gestionar tipos de evento")}
                    Text("¿Falta un dato? Puedes dejar minuto o jugador desconocidos. Evita datos privados en las observaciones.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if(state.narrative.text.isNotBlank())item {
                val stale=state.narrative.sourceVersion!=match?.eventVersion||state.narrative.sourceHash!=MatchFacts.hash(state.feed.events)
                val approved=state.narrative.state=="APPROVED"&&!stale
                if(staff||approved)ElevatedCard {Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    StatusBadge(if(stale)"Necesita nueva revisión" else if(approved)"Aprobado por el entrenador" else "Borrador · revisión pendiente",if(approved)BadgeTone.Positive else BadgeTone.Warning)
                    Text("La historia del partido",style=MaterialTheme.typography.titleMedium)
                    Text(state.narrative.text,style=MaterialTheme.typography.bodyLarge)
                }}
            }
            state.eventWrites.values.forEach { write ->
                when(write.progress.phase) {
                    SubmissionPhase.QUEUED -> item(key="queued-${write.key}") { MessageNotice("Evento guardado en este dispositivo; pendiente de sincronizar.") }
                    SubmissionPhase.REJECTED, SubmissionPhase.UNCERTAIN -> if(!editor || editorSession!=write.key) item(key="recover-${write.key}") {
                        MessageNotice(write.progress.message ?: "Conservamos el borrador del evento.",write.progress.phase==SubmissionPhase.REJECTED)
                        TextButton(onClick={editing=write.draft.old;recoveredDraft=write.draft;editorSession=write.key;editor=true}) { Text("Recuperar borrador del evento") }
                    }
                    else -> Unit
                }
            }
            item {SectionHeading("Minuto a minuto","${state.feed.events.size} registros · las anulaciones conservan su historial")}
            if(match!=null&&state.feed.events.isEmpty())item {EmptyState(Icons.Default.PlayArrow,"El partido está por escribirse",if(staff)"Registra el primer evento desde la mesa de control." else "Aquí aparecerán las jugadas que registre el entrenador.")}
            items(state.feed.events,key={it.id}) {event->MatchTimelineCard(event,match?.teamA.orEmpty(),event.teamId in editableTeams,
                !state.busy&&!state.feed.cached&&!state.feed.pending,{vm.history(event)},{if(event.teamId in editableTeams)openEditor(event)},teamAName,teamBName)}
        }
    }
    if(preparationOpen && match!=null && state.profile!=null)
        MatchPreparationScreen(match, checkNotNull(state.profile)) { preparationOpen=false }
    if(editor&&match!=null&&editableTeams.isNotEmpty()&&(editing?.let { it.teamId in editableTeams } ?: true)) key(editorSession) {
        EventEditor(match,state.feed.types,editing,editableTeams,onDismiss={editor=false},onSave={type,minute,team,player,note,voided->
            if(team in editableTeams&&(editing?.let { it.teamId in editableTeams } ?: true))
                vm.saveEvent(editing,type,minute,team,player,note,voided,editorSession)
        },teamAName=teamAName,teamBName=teamBName,initialDraft=recoveredDraft,progress=editorWrite?.progress ?: SubmissionProgress())
    }
    if (finishConfirmation) AlertDialog(onDismissRequest={if(!state.busy)finishConfirmation=false},
        title={Text("¿Finalizar el partido?")},text={Text("Se marcará como finalizado. Revisa los eventos antes de confirmar.")},
        confirmButton={TextButton(enabled=!state.busy && UiInteractionPolicy.canFinish(match?.status.orEmpty()),onClick={
            if(finishConfirmation && !state.busy && UiInteractionPolicy.canFinish(match?.status.orEmpty())) {
                finishConfirmation=false;vm.setStatus("finished")
            }
        }){Text("Sí, finalizar partido")}},
        dismissButton={TextButton(enabled=!state.busy,onClick={finishConfirmation=false}){Text("Seguir revisando")}})
    if(catalog)CatalogEditor(state.feed.types,{catalog=false},vm::saveType)
    state.history?.let {entries->AlertDialog(onDismissRequest=vm::closeHistory,title={Text("Historial del evento")},text={Column(Modifier.heightIn(max=400.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        entries.forEach {Text("${it.previous} → ${it.current}\nActor ${it.actorUid.take(12)} · ${java.util.Date(it.at)}")}
    }},confirmButton={TextButton(onClick=vm::closeHistory){Text("Cerrar")}})}
    if(state.summaryKeyRequired && state.profile?.role==UserRole.ADMIN && state.profile?.isActive==true) {
        var key by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest={if(!state.busy){key="";vm.dismissSummaryKey()}},title={Text("Configurar Claude")},
            text={Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Text("Introduce la clave para el resumen. Se guardará en la configuración compartida de este club; sólo administrador y entrenador tienen acceso.")
                OutlinedTextField(value=key,onValueChange={key=it.take(512)},label={Text("Clave de API")},
                    visualTransformation=PasswordVisualTransformation(),singleLine=true,
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password),modifier=Modifier.fillMaxWidth())
                state.error?.let{MessageNotice(it,true)}
            }},
            confirmButton={TextButton(enabled=!state.busy&&key.isNotBlank(),onClick={val supplied=key;key="";vm.saveSummaryKey(supplied)}){Text("Guardar y generar")}},
            dismissButton={TextButton(enabled=!state.busy,onClick={key="";vm.dismissSummaryKey()}){Text("Usar plantilla")}})
    }
    if(summary && !state.summaryKeyRequired) {
        var text by remember(state.narrative.text){mutableStateOf(state.narrative.text)}
        val current=state.narrative.sourceVersion==match?.eventVersion&&state.narrative.sourceHash==MatchFacts.hash(state.feed.events)
        SummaryReviewDialog(
            text=text,onTextChange={text=it},current=current,canPersist=state.canPersistNarrative,
            busy=state.busy,generationNotice=state.generationNotice,error=state.error,
            onGenerate={vm.generate()},onLocalTemplate={vm.generate(testDataConfirmed=false)},
            onSaveDraft={vm.saveNarrative(text,false)},onApprove={vm.saveNarrative(text,true)},
            onClose={summary=false}
        )
    }
}

@Composable
fun MatchBroadcastHeader(match:LiveMatch,events:List<MatchEvent>,teamAName:String="Equipo A",teamBName:String="Equipo B") {
    val c=MaterialTheme.colorScheme
    val score=MatchFacts.score(match,events)
    OutlinedCard(Modifier.fillMaxWidth(),colors=CardDefaults.outlinedCardColors(containerColor=c.surfaceContainerHigh),border=BorderStroke(1.dp,c.outlineVariant)) {
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
            Text(when(match.status){"in_progress"->"● EN VIVO";"finished"->"PARTIDO FINALIZADO";else->"PRÓXIMO ENCUENTRO"},style=PitchTactical,color=c.primary)
            Text(match.name,style=MaterialTheme.typography.headlineMedium)
            if(match.date>0) Text(java.text.SimpleDateFormat("dd MMM · HH:mm",java.util.Locale("es","PE")).format(java.util.Date(match.date)),style=MaterialTheme.typography.bodySmall,color=c.onSurfaceVariant)
            Row(Modifier.fillMaxWidth().background(c.surfaceContainerLowest,MaterialTheme.shapes.small).padding(12.dp).semantics(mergeDescendants=true) {
                contentDescription="Marcador: $teamAName ${score.first}, $teamBName ${score.second}";liveRegion=LiveRegionMode.Polite
            },verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Icon(PitchIcons.Shield,null,tint=c.primary,modifier=Modifier.size(28.dp))
                    Text(teamAName,style=MaterialTheme.typography.titleLarge)
                    AnimatedContent(targetState=score.first,label="marcador local") {Text(it.toString(),style=MaterialTheme.typography.displayMedium,color=c.primary)}
                }
                Text("—",style=PitchScore,color=c.onSurfaceVariant)
                Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Icon(PitchIcons.Ball,null,tint=c.tertiary,modifier=Modifier.size(28.dp))
                    Text(teamBName,style=MaterialTheme.typography.titleLarge)
                    AnimatedContent(targetState=score.second,label="marcador visitante") {Text(it.toString(),style=MaterialTheme.typography.displayMedium,color=c.onSurface)}
                }
            }
            events.filter {!it.voided && it.countsGoal && it.teamId in listOf(match.teamA,match.teamB)}.forEach {goal ->
                Text("⚽ ${goal.player.ifBlank {"Jugador desconocido"}} · ${goal.minute?.let {"$it′"} ?: "Minuto desconocido"} · ${if(goal.teamId==match.teamA)teamAName else teamBName}",style=MaterialTheme.typography.bodySmall,color=c.onSurfaceVariant)
            }
            Text("Marcador de eventos vigentes · los anulados no suman",style=MaterialTheme.typography.bodySmall,color=c.onSurfaceVariant)
        }
    }
}

@Composable
fun MatchTimelineCard(event:MatchEvent,teamA:String,staff:Boolean=false,canEdit:Boolean=false,onHistory:()->Unit={},onEdit:()->Unit={},teamAName:String="Equipo A",teamBName:String="Equipo B") {
    val c=MaterialTheme.colorScheme
    val name=event.typeLabel.lowercase()
    val warning=name.contains("tarjeta")
    val tone=when {event.voided->c.error;event.countsGoal->c.primary;warning->c.secondary;else->c.tertiary}
    val icon=when {event.voided->Icons.Default.Close;event.countsGoal->PitchIcons.Ball;warning->Icons.Default.Warning;name.contains("cambio")->Icons.Default.Refresh;else->Icons.Default.Info}
    OutlinedCard(Modifier.fillMaxWidth().animateContentSize(),colors=CardDefaults.outlinedCardColors(containerColor=c.surfaceContainerLow),border=BorderStroke(1.dp,c.outlineVariant)) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Box(Modifier.width(4.dp).heightIn(min=100.dp).background(tone))
            Column(Modifier.width(52.dp).padding(top=12.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Icon(icon,null,tint=tone,modifier=Modifier.size(24.dp))
                Text(event.minute?.let {"$it′"} ?: "s/m",style=MaterialTheme.typography.headlineSmall,color=tone,
                    modifier=Modifier.semantics {contentDescription=event.minute?.let {"Minuto $it"} ?: "Minuto desconocido"})
            }
            Column(Modifier.weight(1f).padding(top=12.dp,end=12.dp,bottom=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(event.typeLabel,style=PitchTactical,color=tone)
                Text(event.player.ifBlank {"Jugador desconocido"},style=MaterialTheme.typography.titleMedium)
                if(event.voided)StatusBadge("Anulado · conservado",BadgeTone.Danger)
                Text(if(event.teamId==teamA)teamAName else teamBName,style=MaterialTheme.typography.bodySmall,color=c.onSurfaceVariant)
                if(event.note.isNotBlank())Text(event.note,style=MaterialTheme.typography.bodyMedium)
                Text("Revisión ${event.revision} · ${event.updatedBy.take(8)}",style=MaterialTheme.typography.bodySmall,color=c.onSurfaceVariant)
                TextButton(onClick=onHistory,modifier=Modifier.heightIn(min=PitchDimensions.MinimumTouch)){Text("Ver historial")}
                if(staff)OutlinedButton(shape=MaterialTheme.shapes.large,onClick=onEdit,enabled=canEdit,modifier=Modifier.fillMaxWidth().heightIn(min=PitchDimensions.MinimumTouch)){Icon(Icons.Default.Edit,null);Spacer(Modifier.width(6.dp));Text("Corregir / anular")}
            }
        }
    }
}

@Preview(showBackground=true,widthDp=390)
@Composable private fun ScorePreview() {SportProTheme {MatchBroadcastHeader(LiveMatch(name="Jornada de práctica",teamA="a",teamB="b",status="in_progress"),listOf(MatchEvent(id="g",teamId="a",countsGoal=true)))}}

@Composable
private fun EventEditor(match:LiveMatch,types:List<EventType>,old:MatchEvent?,allowedTeamIds:List<String>,onDismiss:()->Unit,
    onSave:(EventType,String,String,String,String,Boolean)->Unit,teamAName:String="Equipo A",teamBName:String="Equipo B",
    initialDraft:EventDraft?=null,progress:SubmissionProgress=SubmissionProgress()) {
    var type by remember {mutableStateOf(initialDraft?.type ?: types.find{it.id==old?.typeId} ?: types.firstOrNull {it.active})}
    var minute by remember {mutableStateOf(initialDraft?.minute ?: old?.minute?.toString().orEmpty())}
    var team by remember {mutableStateOf(initialDraft?.team?.takeIf {it in allowedTeamIds} ?: old?.teamId?.takeIf {it in allowedTeamIds} ?: allowedTeamIds.firstOrNull().orEmpty())}
    var player by remember {mutableStateOf(initialDraft?.player ?: old?.player.orEmpty())};var note by remember {mutableStateOf(initialDraft?.note ?: old?.note.orEmpty())}
    var voided by remember {mutableStateOf(initialDraft?.voided ?: old?.voided ?: false)};var error by remember {mutableStateOf<String?>(null)}
    AlertDialog(onDismissRequest={if(progress.phase!=SubmissionPhase.SAVING)onDismiss()},title={Text(if(old==null)"Nuevo evento" else "Corregir sin borrar")},text={Column(Modifier.heightIn(max=480.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        types.filter {it.active||it.id==old?.typeId}.forEach { candidate ->Row {RadioButton(selected=type?.id==candidate.id,enabled=!progress.blocksSend,onClick={type=candidate});Text(candidate.label)} }
        OutlinedTextField(minute,{minute=it},label={Text("Minuto (vacío si desconocido)")},singleLine=true,enabled=!progress.blocksSend,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
        Row {if(match.teamA in allowedTeamIds)FilterChip(team==match.teamA,{team=match.teamA},label={Text(teamAName)},enabled=!progress.blocksSend);Spacer(Modifier.width(8.dp));if(match.teamB in allowedTeamIds)FilterChip(team==match.teamB,{team=match.teamB},label={Text(teamBName)},enabled=!progress.blocksSend)}
        OutlinedTextField(player,{player=it},label={Text("Dorsal / jugador (opcional)")},enabled=!progress.blocksSend)
        OutlinedTextField(note,{note=it},label={Text("Observación (opcional)")},enabled=!progress.blocksSend)
        if(old!=null)Row {Checkbox(voided,{voided=it},enabled=!progress.blocksSend);Text("Anular: conserva el registro")}
        error?.let {Text(it,color=MaterialTheme.colorScheme.error)}
        progress.message?.let {MessageNotice(it,progress.phase==SubmissionPhase.REJECTED)}
    }},confirmButton={TextButton(enabled=!progress.blocksSend,onClick={try {
        require(team in allowedTeamIds && (old==null || old.teamId in allowedTeamIds)) {"El equipo ya no está en tu alcance"}
        MatchFacts.validate(minute,team,match,note,player);val selected=requireNotNull(type){"Selecciona tipo"};error=null;onSave(selected,minute,team,player,note,voided)
    }catch(e:IllegalArgumentException){error=e.message}}){Text(if(progress.phase==SubmissionPhase.SAVING)"Guardando…" else if(progress.phase==SubmissionPhase.UNCERTAIN)"Sin confirmar" else "Guardar evento")}},dismissButton={TextButton(onClick=onDismiss,enabled=progress.phase!=SubmissionPhase.SAVING){Text(if(progress.phase==SubmissionPhase.UNCERTAIN)"Cerrar sin reenviar" else "Cancelar")}})
}

@Composable
private fun CatalogEditor(types:List<EventType>,onDismiss:()->Unit,onSave:(EventType)->Unit) {
    var selected by remember {mutableStateOf<EventType?>(null)};var label by remember {mutableStateOf("")};var goal by remember {mutableStateOf(false)}
    AlertDialog(onDismissRequest=onDismiss,title={Text("Tipos de evento del partido")},text={Column(Modifier.heightIn(max=430.dp).verticalScroll(rememberScrollState())) {
        Text("Los cambios no alteran retroactivamente los eventos ya registrados.")
        types.forEach {type->Row {TextButton(onClick={selected=type;label=type.label;goal=type.countsGoal}){Text(type.label)}
            Switch(type.active,{onSave(type.copy(active=it))})}}
        OutlinedTextField(label,{label=it},label={Text("Nombre del tipo")})
        Row {Checkbox(goal,{goal=it});Text("Suma un gol al equipo elegido")}
        TextButton(onClick={selected=null;label="";goal=false}){Text("Nuevo tipo")}
    }},confirmButton={TextButton(onClick={onSave(EventType(selected?.id.orEmpty(),label,goal,selected?.active ?: true));label="";selected=null},enabled=label.isNotBlank()&&label.length<=40){Text("Guardar tipo de evento")}},dismissButton={TextButton(onClick=onDismiss){Text("Cerrar")}})
}
