package pe.edu.esan.sportpro.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
import org.mockito.kotlin.*
import pe.edu.esan.sportpro.data.model.*
import pe.edu.esan.sportpro.data.repository.*
import pe.edu.esan.sportpro.data.repository.Result
import pe.edu.esan.sportpro.data.network.*

@OptIn(ExperimentalCoroutinesApi::class)
class SummaryKeyFlowTest {
    private val instances=mutableListOf<ViewModel>()
    private class Keys(var key:String?=null,var accepts:Boolean=true):SummaryKeyStore {
        var writes=0
        override suspend fun readKey()=key
        override suspend fun saveKey(value:String):Boolean {writes++;if(accepts)key=value;return accepts}
    }
    @Before fun setup(){Dispatchers.setMain(StandardTestDispatcher())}
    @After fun cleanup(){instances.forEach{it.viewModelScope.cancel()};Dispatchers.resetMain()}
    private suspend fun model(keys:Keys,role:UserRole=UserRole.ADMIN):LiveMatchViewModel {
        val repo:MatchRepository=mock();val auth:AuthRepository=mock()
        val user=User(uid="staff",role=role,isActive=true)
        val match=LiveMatch(id="match",teamA="a",teamB="b",status="in_progress")
        val events=listOf(MatchEvent(id="e",typeLabel="Gol",countsGoal=true,teamId="a",player="Local name",minute=7))
        whenever(auth.getCurrentUser()).thenReturn(flowOf(Result.Success(user)))
        whenever(repo.feed("match")).thenReturn(flowOf(Result.Success(MatchFeed(match=match,events=events,cached=false,pending=false))))
        whenever(repo.narrative(eq("match"),any())).thenReturn(flowOf(Result.Success(Narrative())))
        whenever(repo.confirmedFacts("match")).thenReturn(match to events)
        val generator=NarrativeGenerator(ClaudeNarrativeProvider({keys.readKey()},MessageTransport {_,_->throw java.io.IOException("unavailable")}))
        return LiveMatchViewModel("match",repo,auth,generator,null,keys).also{instances.add(it)}
    }
    @Test fun firstDefaultGenerationPromptsAdminAndCancelUsesTemplate()=runTest {
        val vm=model(Keys());runCurrent();vm.generate();runCurrent()
        assertTrue(vm.state.value.summaryKeyRequired);assertFalse(vm.state.value.busy)
        vm.dismissSummaryKey();runCurrent();assertFalse(vm.state.value.summaryKeyRequired)
        assertTrue(vm.state.value.narrative.text.contains("Resumen por plantilla"))
    }
    @Test fun coachWithoutKeyUsesTemplateWithoutProvisioningPrompt()=runTest {
        val vm=model(Keys(),UserRole.ENTRENADOR);runCurrent();vm.generate();runCurrent()
        assertFalse(vm.state.value.summaryKeyRequired);assertTrue(vm.state.value.narrative.text.contains("Resumen por plantilla"))
    }
    @Test fun adminSaveIsConfirmedBeforeGenerationAndFailureRemainsSanitized()=runTest {
        val keys=Keys(accepts=false);val vm=model(keys);runCurrent();vm.generate();runCurrent()
        val fake="synthetic-not-a-real-key";vm.saveSummaryKey(fake);runCurrent()
        assertEquals(1,keys.writes);assertTrue(vm.state.value.summaryKeyRequired)
        assertFalse(vm.state.value.error.orEmpty().contains(fake));assertFalse(vm.state.value.busy)
        keys.accepts=true;vm.saveSummaryKey(fake);runCurrent()
        assertEquals(2,keys.writes);assertFalse(vm.state.value.summaryKeyRequired)
        assertTrue(vm.state.value.narrative.text.contains("Resumen por plantilla"))
    }
}
