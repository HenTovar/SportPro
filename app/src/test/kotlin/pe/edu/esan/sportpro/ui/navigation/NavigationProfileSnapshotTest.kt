package pe.edu.esan.sportpro.ui.navigation

import org.junit.Assert.*
import org.junit.Test
import pe.edu.esan.sportpro.data.model.*

class NavigationProfileSnapshotTest {
    private val staff=User(uid="one",role=UserRole.ADMIN)
    @Test fun confirmedAccountIsRetainedDuringEveryRouteRefresh() {
        var state=NavigationProfileSnapshot("one").update("one",staff,loading=false)
        val allowed=StructurePolicy.destinations(state.profile)
        for(route in listOf("home","matches/one","team/one","community/one","profile")) {
            state=state.update("one",null,loading=true)
            assertEquals(staff,state.profile)
            assertEquals(allowed,StructurePolicy.destinations(state.profile))
            assertTrue(allowed.contains(StructurePolicy.activeDestination(route)))
            state=state.update("one",staff,loading=false)
        }
    }
    @Test fun switchingAccountsDuringLoadingCannotInheritPreviousTabs() {
        val old=NavigationProfileSnapshot("one",staff)
        val next=old.update("two",null,loading=true)
        assertEquals("two",next.uid);assertNull(next.profile)
        assertEquals(listOf("Inicio","Perfil"),StructurePolicy.destinations(next.profile))
    }
    @Test fun logoutClearsTheRememberedDisplayRole() {
        assertNull(NavigationProfileSnapshot("one",staff).update("",null,loading=true).profile)
    }
    @Test fun transportFailureRetainsDisplayOnlyForTheSameAccountButConfirmedMissingClearsIt() {
        val state=NavigationProfileSnapshot("one",staff)
        assertEquals(staff,state.refreshFailed("one").profile)
        assertEquals(StructurePolicy.destinations(staff),StructurePolicy.destinations(state.refreshFailed("one").profile))
        assertNull(state.refreshFailed("two").profile)
        assertNull(state.refreshFailed("").profile)
        assertNull(state.update("one",null,loading=false).profile)
    }
    @Test fun anotherAccountsResponseCannotSupplyTheRole() {
        assertNull(NavigationProfileSnapshot("two").update("two",staff,loading=false).profile)
    }
    @Test fun confirmedDemotionIsAppliedRatherThanKeptAsOldAdmin() {
        val player=staff.copy(role=UserRole.JUGADOR,teamId="")
        val next=NavigationProfileSnapshot("one",staff).update("one",player,loading=false)
        assertEquals(player,next.profile)
        assertEquals(5,StructurePolicy.destinations(next.profile).size)
        assertFalse(RolePolicy.isStaff(next.profile?.role))
        assertNull(StructurePolicy.selectedTeam(next.profile,"one",listOf(Team(id="one"))))
    }
    @Test fun confirmedDeactivationIsAppliedImmediately() {
        val state=NavigationProfileSnapshot("one",staff).update("one",staff.copy(isActive=false),loading=false)
        assertEquals(false,state.profile?.isActive)
        assertEquals(listOf("Inicio","Perfil"),StructurePolicy.destinations(state.profile))
    }
    @Test fun initialLoadDoesNotInventAProfile() {
        assertNull(NavigationProfileSnapshot("one").update("one",null,loading=true).profile)
    }
}
