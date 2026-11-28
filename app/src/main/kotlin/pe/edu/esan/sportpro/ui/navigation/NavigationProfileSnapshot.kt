package pe.edu.esan.sportpro.ui.navigation

import pe.edu.esan.sportpro.data.model.User

/** RAM-only display snapshot, keyed by authenticated account; never used to authorize content. */
internal data class NavigationProfileSnapshot(val uid: String, val profile: User? = null) {
    // A transport/read failure is not a confirmed role change. Retain display only for this UID.
    fun refreshFailed(accountUid: String): NavigationProfileSnapshot =
        if (accountUid.isNotBlank() && accountUid == uid) this else NavigationProfileSnapshot(accountUid)

    fun update(accountUid: String, loaded: User?, loading: Boolean): NavigationProfileSnapshot {
        if (accountUid.isBlank()) return NavigationProfileSnapshot(accountUid)
        if (loading) return if (accountUid == uid) this else NavigationProfileSnapshot(accountUid)
        return NavigationProfileSnapshot(accountUid,loaded?.takeIf { it.uid == accountUid })
    }
}
