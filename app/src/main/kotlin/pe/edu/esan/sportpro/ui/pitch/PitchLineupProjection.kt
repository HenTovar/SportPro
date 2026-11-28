package pe.edu.esan.sportpro.ui.pitch

import pe.edu.esan.sportpro.data.model.MatchInvitation

/** A read-only grouping of existing manually assigned positions, not a formation engine. */
data class PitchLineupPlayer(val id: String, val name: String, val position: String)
data class PitchLineupRow(val label: String, val players: List<PitchLineupPlayer>)

object PitchLineupProjection {
    fun rows(starters: List<String>, positions: Map<String, String>, roster: Map<String, MatchInvitation>): List<PitchLineupRow> {
        val groups = listOf(
            "ATAQUE" to setOf("DELANTERO", "EXTREMO"),
            "MEDIOCAMPO" to setOf("CENTROCAMPISTA"),
            "DEFENSA" to setOf("DEFENSA_CENTRAL", "LATERAL_IZQUIERDO", "LATERAL_DERECHO"),
            "PORTERÍA" to setOf("PORTERO")
        )
        val players = starters.map { id -> PitchLineupPlayer(id, roster[id]?.name?.takeIf { it.isNotBlank() } ?: "Ficha no disponible", positions[id].orEmpty()) }
        val rows = groups.map { (label, accepted) -> PitchLineupRow(label, players.filter { it.position in accepted }) }.filter { it.players.isNotEmpty() }
        val known = groups.flatMap { it.second }.toSet()
        val unknown = players.filter { it.position !in known }
        return if (unknown.isEmpty()) rows else rows + PitchLineupRow("SIN POSICIÓN RECONOCIDA", unknown)
    }
}
