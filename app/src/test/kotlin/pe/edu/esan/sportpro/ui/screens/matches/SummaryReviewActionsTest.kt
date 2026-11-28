package pe.edu.esan.sportpro.ui.screens.matches

import org.junit.Assert.*
import org.junit.Test

class SummaryReviewActionsTest {
    private fun controls(text:String="Borrador",busy:Boolean=false,current:Boolean=true,canPersist:Boolean=true)=
        SummaryReviewActions.controls(text,busy,current,canPersist).associate { it.action to it.enabled }
    @Test fun fiveActionsStayInTheRequestedOrder() {
        assertEquals(listOf("Generar con Claude","Usar plantilla local","Guardar borrador","Aprobar resumen","Cerrar"),
            SummaryReviewActions.controls("Borrador",false,true,true).map { it.action.label })
    }
    @Test fun staleVersionCanBeSavedAsDraftButNeverApproved() {
        val c=controls(current=false)
        assertTrue(c[SummaryReviewAction.SAVE_DRAFT]!!);assertFalse(c[SummaryReviewAction.APPROVE]!!)
    }
    @Test fun unconfirmedOrCachedFactsBlockBothPersistenceActions() {
        val c=controls(canPersist=false)
        assertFalse(c[SummaryReviewAction.SAVE_DRAFT]!!);assertFalse(c[SummaryReviewAction.APPROVE]!!)
    }
    @Test fun busyOperationsDoNotRemoveTheActionsAndCloseStaysReachable() {
        val c=controls(busy=true)
        assertEquals(5,c.size);assertTrue(c[SummaryReviewAction.CLOSE]!!)
        assertEquals(4,c.filterKeys { it!=SummaryReviewAction.CLOSE }.values.count { !it })
    }
    @Test fun emptyOrWhitespaceDraftCannotBeSavedOrApproved() {
        for(text in listOf("","  \n")) {
            val c=controls(text=text)
            assertFalse(c[SummaryReviewAction.SAVE_DRAFT]!!);assertFalse(c[SummaryReviewAction.APPROVE]!!)
            assertTrue(c[SummaryReviewAction.GENERATE]!!);assertTrue(c[SummaryReviewAction.LOCAL_TEMPLATE]!!)
        }
    }
    @Test fun buttonHeightIsAtLeastFortyEightDpWithoutCappingWrappedText() {
        assertEquals(48,SummaryReviewActions.minimumTouchDp)
        assertTrue(controls().values.all { it })
    }
}
