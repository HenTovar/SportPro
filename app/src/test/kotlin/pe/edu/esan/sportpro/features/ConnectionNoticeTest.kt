package pe.edu.esan.sportpro.features

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectionNoticeTest {
    @Test fun lossShorterThanTenSecondsNeverShowsWarning() = runTest {
        val online=MutableStateFlow(true); val emitted=mutableListOf<Boolean>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { online.offlineNoticeVisible().collect { emitted+=it } }
        online.value=false;runCurrent();advanceTimeBy(9_999);runCurrent()
        online.value=true;runCurrent();advanceTimeBy(20_000);runCurrent()
        assertFalse(emitted.any { it })
    }
    @Test fun warningAppearsAtTenSecondsAndReconnectHidesImmediately() = runTest {
        val online=MutableStateFlow(true);var visible=false
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { online.offlineNoticeVisible().collect { visible=it } }
        online.value=false;runCurrent();advanceTimeBy(9_999);runCurrent();assertFalse(visible)
        advanceTimeBy(1);runCurrent();assertTrue(visible)
        online.value=true;runCurrent();assertFalse(visible)
    }
    @Test fun startingWithoutConnectionAlsoWaitsFullTenSeconds() = runTest {
        val online=MutableStateFlow(false);var visible=false
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { online.offlineNoticeVisible().collect { visible=it } }
        advanceTimeBy(9_999);runCurrent();assertFalse(visible)
        advanceTimeBy(1);runCurrent();assertTrue(visible)
    }
    @Test fun separateLossesAreNotAddedTogether() = runTest {
        val online=MutableStateFlow(true);var visible=false
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { online.offlineNoticeVisible().collect { visible=it } }
        repeat(3) {
            online.value=false;runCurrent();advanceTimeBy(6_000);runCurrent();assertFalse(visible)
            online.value=true;runCurrent();advanceTimeBy(1);runCurrent()
        }
        online.value=false;runCurrent();advanceTimeBy(9_999);runCurrent();assertFalse(visible)
        advanceTimeBy(1);runCurrent();assertTrue(visible)
    }
    @Test fun repeatedOfflineCallbacksDoNotRestartTheCountdown() = runTest {
        val online=MutableSharedFlow<Boolean>();var visible=false
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { online.offlineNoticeVisible().collect { visible=it } }
        runCurrent();online.emit(false);runCurrent();advanceTimeBy(8_000);runCurrent()
        online.emit(false);runCurrent();advanceTimeBy(2_000);runCurrent();assertTrue(visible)
    }
    @Test fun disposingTheCollectorCancelsItsPendingWarning() = runTest {
        val online=MutableStateFlow(false);val emitted=mutableListOf<Boolean>()
        val job=backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { online.offlineNoticeVisible().collect { emitted+=it } }
        advanceTimeBy(5_000);job.cancel();runCurrent();advanceTimeBy(10_000);runCurrent()
        assertFalse(emitted.any { it })
    }
    @Test fun cachedDataAloneDoesNotClaimAnOfflineConnection() {
        assertNull(ConnectionNotice.text(true,false,FeatureState(team="one",cached=true)))
    }
    @Test fun errorsAndPendingMetadataDoNotBypassOfflineGracePeriod() {
        val state=FeatureState(team="one",cached=true,pending=true,error="test")
        assertNull(ConnectionNotice.text(false,false,state))
        assertTrue(ConnectionNotice.text(false,true,state)!!.startsWith("Sin conexión"))
    }
    @Test fun reconnectHidesAnExpiredNoticeEvenBeforeCollectorUpdates() {
        assertNull(ConnectionNotice.text(true,true,FeatureState(team="one",cached=true)))
    }
    @Test fun onlineDataErrorsAndPendingEditsStillHaveTheirOwnStatus() {
        assertTrue(ConnectionNotice.text(true,false,FeatureState(error="test"))!!.contains("confirmar"))
        assertTrue(ConnectionNotice.text(true,false,FeatureState(pending=true))!!.contains("pendientes"))
    }
}
