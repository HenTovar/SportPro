package pe.edu.esan.sportpro.ui.navigation

import org.junit.Assert.*
import org.junit.Test
import pe.edu.esan.sportpro.data.model.*

class PersistentNavigationTest {
    private val expected=listOf("Inicio","Partidos","Equipo","Comunidad","Perfil")
    @Test fun tabVisibilityDependsOnlyOnConfirmedRoleAndActivation() {
        for(role in UserRole.values())for(active in listOf(true,false)) {
            val user=User(uid="test",role=role,isActive=active,teamId="one")
            assertEquals(if(active)expected else listOf("Inicio","Perfil"),StructurePolicy.destinations(user))
            if(!active)assertNull(StructurePolicy.selectedTeam(user,"one",listOf(Team(id="one"))))
        }
        for(role in UserRole.values()) {
            assertEquals(expected,StructurePolicy.destinations(User(uid="test",role=role,teamId="")))
            assertEquals(expected,StructurePolicy.destinations(User(uid="other",role=role,teamId="other-team")))
        }
        assertEquals(listOf("Inicio","Perfil"),StructurePolicy.destinations(null))
    }
    @Test fun routeRefreshAndDelayedProfilePreserveOnlyTheSameAccountsAllowedTabs() {
        for(role in UserRole.values()) {
            val user=User(uid="test",role=role,teamId="one")
            var snapshot=NavigationProfileSnapshot("test").update("test",user,loading=false)
            for(route in listOf("home","matches/one","team/one?tab=players","community/one","profile")) {
                snapshot=snapshot.update("test",null,loading=true)
                val tabs=StructurePolicy.destinations(snapshot.profile)
                assertEquals(expected,tabs)
                assertEquals(1,tabs.count { it==StructurePolicy.activeDestination(route) })
                snapshot=snapshot.update("test",user,loading=false)
            }
        }
    }
    @Test fun eachPrimaryTabRemainsMarkedOnItsOwnRoute() {
        val routes=listOf("home","matches/one","team/one?tab=players","community/one","profile")
        routes.zip(expected).forEach { (route,tab)->assertEquals(tab,StructurePolicy.activeDestination(route)) }
        assertEquals(listOf("Inicio","Partidos","Equipo","Muro","Perfil"),expected.map(StructurePolicy::navigationLabel))
    }
    @Test fun selectingTeamForMatchesOrWallKeepsTheRequestedTabActive() {
        assertEquals("Partidos",StructurePolicy.activeDestination("teams?pick={pick}","matches"))
        assertEquals("Comunidad",StructurePolicy.activeDestination("teams?pick={pick}","community"))
        assertEquals("Equipo",StructurePolicy.activeDestination("teams?pick={pick}",""))
        assertEquals("Partidos",StructurePolicy.activeDestination("teams?pick=matches"))
        assertEquals("Comunidad",StructurePolicy.activeDestination("teams?pick=community"))
    }
    @Test fun detailRoutesKeepExactlyOneMatchingSection() {
        for((route,tab)in listOf("liveMatch/{id}?event={event}" to "Partidos","editPlayer/team/player" to "Equipo",
            "attendance/team/training" to "Equipo","adminRequests" to "Perfil","myData" to "Perfil")) {
            assertEquals(tab,StructurePolicy.activeDestination(route))
            assertEquals(1,expected.count { it==StructurePolicy.activeDestination(route) })
        }
    }
}
