package pe.edu.esan.sportpro.features

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.transformLatest

/** Each reconnection cancels the pending warning. Repeated offline callbacks do not restart it. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun Flow<Boolean>.offlineNoticeVisible(): Flow<Boolean> = distinctUntilChanged().transformLatest { connected ->
    emit(false)
    if (!connected) {
        delay(10_000)
        emit(true)
    }
}

internal object ConnectionNotice {
    fun text(online: Boolean, offlineConfirmed: Boolean, state: FeatureState): String? = when {
        !online && offlineConfirmed -> "Sin conexión · datos guardados en este dispositivo; los cambios esperan sincronización"
        !online -> null
        state.error != null -> "No se pudieron confirmar los datos del equipo; vuelve a cargar la sesión"
        state.pending -> "Cambios del equipo pendientes de sincronizar"
        // A cached snapshot alone does not mean the connection is lost.
        else -> null
    }
}
