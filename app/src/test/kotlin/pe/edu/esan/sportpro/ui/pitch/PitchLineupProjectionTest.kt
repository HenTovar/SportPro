package pe.edu.esan.sportpro.ui.pitch

import org.junit.Assert.*
import org.junit.Test
import pe.edu.esan.sportpro.data.model.MatchInvitation

class PitchLineupProjectionTest {
    private fun roster(vararg ids: String) = ids.associateWith { MatchInvitation(it, "Jugador $it") }
    @Test fun emptyDoesNotInventPlayers() {
        assertTrue(PitchLineupProjection.rows(emptyList(), emptyMap(), emptyMap()).isEmpty())
    }
    @Test fun assignedPositionsDefineRowsNotAnAutomaticFormation() {
        val rows = PitchLineupProjection.rows(listOf("g", "d", "m", "f"), mapOf("g" to "PORTERO", "d" to "DEFENSA_CENTRAL", "m" to "CENTROCAMPISTA", "f" to "DELANTERO"), roster("g", "d", "m", "f"))
        assertEquals(listOf("ATAQUE", "MEDIOCAMPO", "DEFENSA", "PORTERÍA"), rows.map { it.label })
        assertEquals(listOf("f", "m", "d", "g"), rows.flatMap { it.players }.map { it.id })
    }
    @Test fun allElevenAssignedPlayersRemainVisible() {
        val ids = (1..11).map { "p$it" }
        val result = PitchLineupProjection.rows(ids, ids.associateWith { "DELANTERO" }, roster(*ids.toTypedArray())).flatMap { it.players }
        assertEquals(ids, result.map { it.id })
        assertEquals(11, result.size)
    }
    @Test fun withinEachRowTheSelectedOrderIsPreserved() {
        val ids = listOf("c", "a", "b")
        assertEquals(ids, PitchLineupProjection.rows(ids, ids.associateWith { "PORTERO" }, roster(*ids.toTypedArray())).single().players.map { it.id })
    }
    @Test fun unknownOrMissingPositionsAreNeverDropped() {
        val result = PitchLineupProjection.rows(listOf("a", "b"), mapOf("a" to "CUSTOM"), roster("a", "b"))
        assertEquals("SIN POSICIÓN RECONOCIDA", result.single().label)
        assertEquals(listOf("a", "b"), result.single().players.map { it.id })
    }
    @Test fun unavailableRosterUsesNoPrivateIdentifierAsDisplayName() {
        val player = PitchLineupProjection.rows(listOf("private-id"), emptyMap(), emptyMap()).single().players.single()
        assertEquals("Ficha no disponible", player.name)
        assertFalse(player.name.contains("private-id"))
    }
    @Test fun longAccentedNamesAreNotTruncatedByProjection() {
        val name = "María José de los Ángeles Fernández Rodríguez"
        val result = PitchLineupProjection.rows(listOf("p"), mapOf("p" to "EXTREMO"), mapOf("p" to MatchInvitation("p", name)))
        assertEquals(name, result.single().players.single().name)
    }
    @Test fun benchEntriesCannotAppearAsStartersByRosterMembershipAlone() {
        val result = PitchLineupProjection.rows(listOf("starter"), mapOf("starter" to "DELANTERO", "bench" to "PORTERO"), roster("starter", "bench"))
        assertEquals(listOf("starter"), result.flatMap { it.players }.map { it.id })
    }
}
