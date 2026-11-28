package pe.edu.esan.sportpro.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import pe.edu.esan.sportpro.data.model.*
import pe.edu.esan.sportpro.data.repository.*
import pe.edu.esan.sportpro.data.network.NarrativeGenerator

data class LiveMatchUiState(val profile: User? = null,val feed: MatchFeed = MatchFeed(),
    val narrative: Narrative = Narrative(),val busy: Boolean = false,val error: String? = null,
    val history: List<EventRevision>? = null,val generationNotice:String?=null,val unconfirmedFacts:Boolean=false,
    val summaryKeyRequired:Boolean=false,
    val eventWrites: Map<String,EventSubmission> = emptyMap()) {
    val canPersistNarrative:Boolean get()=!unconfirmedFacts&&!feed.cached&&!feed.pending
}
class LiveMatchViewModel(private val id: String,private val repo: MatchRepository,
    private val auth: AuthRepository,private val generator: NarrativeGenerator= NarrativeGenerator(),
    private val eventWriter: EventWriter? = null,
    private val summaryKeys:SummaryKeyStore=FirestoreSummaryKeyStore()):ViewModel() {
    private val _state=MutableStateFlow(LiveMatchUiState());val state=_state.asStateFlow()
    private var nextEventSubmissionId=0L
    init {
        viewModelScope.launch { auth.getCurrentUser().collect { r -> when(r) {
            is Result.Success -> _state.update { it.copy(profile=r.data) }
            is Result.Error -> error(r.message)
            else -> Unit
        } } }
        viewModelScope.launch { repo.feed(id).collect { r -> when(r) {
            is Result.Success -> _state.update { it.copy(feed=r.data) }
            is Result.Error -> error(r.message)
            else -> Unit
        } } }
        viewModelScope.launch {
            val profile=auth.getCurrentUser().first { it !is Result.Loading }
            val user=(profile as? Result.Success)?.data
            if(user!=null)repo.narrative(id,RolePolicy.isStaff(user.role)).collect { r -> when(r) {
                is Result.Success -> _state.update { it.copy(narrative=r.data) }
                is Result.Error -> error(r.message)
                else -> Unit
            } }
        }
    }
    private fun error(message: String) { _state.update { it.copy(error=message) } }
    fun clearError() { _state.update { it.copy(error=null) } }
    private fun staff() { require(RolePolicy.isStaff(_state.value.profile?.role)) { "Sólo el entrenador o administrador puede registrar" } }
    private fun action(busy: Boolean=true,work: suspend ()->Unit) { viewModelScope.launch {
        if(busy)_state.update { it.copy(busy=true) }
        try { staff();work() } catch(e:Exception) { if(e is CancellationException)throw e;error(e.message ?: "No se pudo completar") }
        finally { if(busy)_state.update { it.copy(busy=false) } }
    } }
    fun setStatus(status: String)=action { repo.status(id,status) }
    fun saveType(type: EventType)=action { repo.type(id,type) }
    fun saveEvent(old: MatchEvent?,type: EventType,minute: String,team: String,player: String,note: String,
        voided: Boolean=false, submissionKey: String=java.util.UUID.randomUUID().toString()): String {
        val existing=_state.value.eventWrites[submissionKey]
        if(existing!=null && existing.progress.phase!=SubmissionPhase.REJECTED) return submissionKey
        val id=++nextEventSubmissionId
        val draft=EventDraft(old,type,minute,team,player,note,voided)
        fun change(transform: (EventSubmission)->EventSubmission) { _state.update { state ->
            val item=state.eventWrites[submissionKey]
            if(item==null || item.progress.id!=id) state else state.copy(eventWrites=state.eventWrites+(submissionKey to transform(item)))
        } }
        _state.update { it.copy(eventWrites=it.eventWrites+(submissionKey to EventSubmission(submissionKey,draft,SubmissionProgress(id,SubmissionPhase.SAVING)))) }
        viewModelScope.launch {
            val watchdog=launch { delay(10_000);change { if(it.progress.phase==SubmissionPhase.SAVING) it.copy(progress=SubmissionProgress(id,SubmissionPhase.UNCERTAIN,uncertainWriteMessage())) else it } }
            try {
                staff()
                val state=_state.value
                val profile=requireNotNull(state.profile) { "Inicia sesión" }
                require(profile.isActive && profile.uid.isNotBlank()) { "Inicia sesión con una cuenta activa" }
                val match=requireNotNull(state.feed.match)
                val allowed=listOf(match.teamA,match.teamB).filter {it.isNotBlank()}.distinct().filter { teamId ->
                    profile.role==UserRole.ADMIN || (profile.role==UserRole.ENTRENADOR && teamId in profile.coachTeamIds)
                }
                require(team in allowed && (old==null || old.teamId in allowed)) { "El equipo no está en tu alcance" }
                val time=MatchFacts.validate(minute,team,match,note,player)
                require(type.id.isNotBlank()) { "Selecciona un tipo del catálogo" }
                if(old==null) require(type.active) { "Tipo desactivado" }
                else require(!state.feed.cached&&!state.feed.pending) { "Sincroniza antes de corregir; no se borrará el evento" }
                val queued: (String)->Unit = { eventId -> change {
                    if(it.progress.phase in listOf(SubmissionPhase.SAVING,SubmissionPhase.UNCERTAIN))
                        it.copy(eventId=eventId,progress=SubmissionProgress(id,SubmissionPhase.QUEUED,"Guardado en este dispositivo; pendiente de sincronizar.")) else it
                } }
                if(eventWriter!=null) eventWriter.write(draft,queued)
                else if(old==null) repo.add(this@LiveMatchViewModel.id,type,time,team,player,note,queued)
                else repo.correct(this@LiveMatchViewModel.id,old,type,time,team,player,note,voided)
                change { it.copy(progress=SubmissionProgress(id,SubmissionPhase.CONFIRMED,"Evento confirmado.")) }
            } catch(e:Exception) {
                if(e is CancellationException) {
                    change { it.copy(progress=SubmissionProgress(id,SubmissionPhase.UNCERTAIN,uncertainWriteMessage())) }
                    throw e
                }
                val phase=writeFailure(e)
                change { it.copy(progress=SubmissionProgress(id,phase,if(phase==SubmissionPhase.REJECTED)e.message ?: "Evento rechazado; conservamos lo escrito." else uncertainWriteMessage())) }
            } finally { watchdog.cancel() }
        }
        return submissionKey
    }
    fun history(event: MatchEvent)=viewModelScope.launch {
        try { val history=repo.history(id,event.id);_state.update { it.copy(history=history) } }
        catch(e:Exception) { if(e is CancellationException)throw e;error("No se pudo abrir el historial") }
    }
    fun closeHistory() { _state.update { it.copy(history=null) } }
    fun generate(testDataConfirmed:Boolean=true)=action { generateDraft(testDataConfirmed,true) }
    fun dismissSummaryKey() {
        _state.update { it.copy(summaryKeyRequired=false) }
        generate(testDataConfirmed=false)
    }
    fun saveSummaryKey(value:String)=action {
        val profile=_state.value.profile
        require(SummaryKeyPolicy.mayPrompt(profile?.role,profile?.isActive==true)) { "Sólo el administrador configura la clave" }
        val saved=try { summaryKeys.saveKey(value) }
            catch(e:CancellationException){throw e}
            catch(_:Exception){false}
        if(!saved) {
            error("No se confirmó la clave. Revisa conexión y permisos de configuración.")
            return@action
        }
        _state.update { it.copy(summaryKeyRequired=false,error=null) }
        generateDraft(true,false)
    }
    private suspend fun generateDraft(testDataConfirmed:Boolean,promptForKey:Boolean) {
        val snapshot=_state.value.feed
        var match=requireNotNull(snapshot.match) { "Carga un partido" };var events=snapshot.events
        var confirmed=false
        if(!snapshot.cached&&!snapshot.pending) {
            try { val facts=withTimeoutOrNull(5_000){repo.confirmedFacts(id)}
                if(facts!=null){match=facts.first;events=facts.second;confirmed=true} }
            catch(e:CancellationException){throw e}
            catch(_:Exception){ /* Use local facts without exporting them or pretending they are synchronized. */ }
        }
        val profile=_state.value.profile
        val allowRemote=pe.edu.esan.sportpro.data.network.AcademicSummaryPolicy.allowRemote(confirmed,testDataConfirmed)
            && SummaryKeyPolicy.mayReadOrWrite(profile?.role,profile?.isActive==true)
        if(allowRemote && promptForKey && SummaryKeyPolicy.mayPrompt(profile?.role,profile?.isActive==true)
            && (try { summaryKeys.readKey() } catch(e:CancellationException){throw e} catch(_:Exception){null}).isNullOrBlank()) {
            _state.update { it.copy(summaryKeyRequired=true,error=null) }
            return
        }
        val result=generator.generate(match,events,allowRemote=allowRemote)
        _state.update{it.copy(narrative=Narrative(text=result.text,sourceHash=MatchFacts.hash(events),sourceVersion=match.eventVersion),
            unconfirmedFacts=!confirmed, generationNotice=result.notice+if(!confirmed) " Borrador local: sincroniza y vuelve a generar antes de guardar o aprobar." else " Guarda la revisión para conservarla.")}
    }
    fun saveNarrative(text: String,approve: Boolean)=action {
        val current=_state.value;val draft=current.narrative
        require(draft.sourceHash.isNotBlank()) { "Primero genera un borrador" }
        require(current.canPersistNarrative) { "Sincroniza y vuelve a generar antes de guardar o aprobar" }
        if(approve)require(!current.feed.cached&&!current.feed.pending&&draft.sourceHash==MatchFacts.hash(current.feed.events)
            && draft.sourceVersion==current.feed.match?.eventVersion) { "Los eventos cambiaron; genera y revisa otro borrador" }
        val saved=withTimeoutOrNull(10_000){repo.saveNarrative(id,text,draft.sourceHash,draft.sourceVersion,approve);true}
        check(saved==true) { "Guardado aún sin confirmar; puede sincronizarse después. Revisa al reconectar." }
    }
}
