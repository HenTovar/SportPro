package pe.edu.esan.sportpro.ui.screens.matches

internal enum class SummaryReviewAction(val label: String) {
    GENERATE("Generar con Claude"),
    LOCAL_TEMPLATE("Usar plantilla local"),
    SAVE_DRAFT("Guardar borrador"),
    APPROVE("Aprobar resumen"),
    CLOSE("Cerrar")
}
internal data class SummaryReviewControl(val action: SummaryReviewAction, val enabled: Boolean)
internal object SummaryReviewActions {
    const val minimumTouchDp = 48
    fun controls(text: String, busy: Boolean, current: Boolean, canPersist: Boolean): List<SummaryReviewControl> {
        val canSave = !busy && canPersist && text.isNotBlank()
        return listOf(
            SummaryReviewControl(SummaryReviewAction.GENERATE,!busy),
            SummaryReviewControl(SummaryReviewAction.LOCAL_TEMPLATE,!busy),
            SummaryReviewControl(SummaryReviewAction.SAVE_DRAFT,canSave),
            SummaryReviewControl(SummaryReviewAction.APPROVE,canSave && current),
            SummaryReviewControl(SummaryReviewAction.CLOSE,true)
        )
    }
}
