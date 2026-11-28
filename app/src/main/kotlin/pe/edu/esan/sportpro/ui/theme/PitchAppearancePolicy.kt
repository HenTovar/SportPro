package pe.edu.esan.sportpro.ui.theme

/** Keeps the stored appearance choices independent from the visual skin. */
object PitchAppearancePolicy {
    /**
     * Pitch Nocturne es el aspecto de la app: se muestra salvo que la persona
     * elija "Claro" a mano. El modo del dispositivo no lo reemplaza.
     */
    @Suppress("UNUSED_PARAMETER")
    fun useDark(mode: String?, systemDark: Boolean): Boolean = mode != "light"
    fun fontScale(saved: Float, systemScale: Float): Float {
        val chosen = saved.takeIf { it == 1f || it == 1.3f || it == 1.5f } ?: 1f
        return if (chosen == 1f) systemScale else maxOf(systemScale, chosen)
    }
}
