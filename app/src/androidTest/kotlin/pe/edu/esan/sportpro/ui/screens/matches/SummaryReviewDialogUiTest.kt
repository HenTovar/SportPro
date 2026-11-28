package pe.edu.esan.sportpro.ui.screens.matches

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import pe.edu.esan.sportpro.ui.theme.SportProTheme

/** Run on Android. A compiled fixture is not a measured screen or a device acceptance. */
class SummaryReviewDialogUiTest {
    @get:Rule val rule=createComposeRule()
    private val calls=mutableListOf<String>()
    private fun render(fontScale:Float=1f,busy:Boolean=false) {
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(3f,fontScale)) {
                SportProTheme {
                    // 360x780 dp at density3 models a 1080x2340px canvas.
                    Box(Modifier.requiredSize(360.dp,780.dp)) {
                        SummaryReviewPanel("Borrador largo. ".repeat(100),{},true,true,busy,null,null,
                            {calls+="GENERATE"},{calls+="LOCAL_TEMPLATE"},{calls+="SAVE_DRAFT"},
                            {calls+="APPROVE"},{calls+="CLOSE"},Modifier.fillMaxWidth().heightIn(max=700.dp))
                    }
                }
            }
        }
    }
    private fun verifyAllButtonsFit() {
        SummaryReviewAction.values().filter { it!=SummaryReviewAction.CLOSE }.forEach { action ->
            val button=rule.onNodeWithTag("summary_review_"+action.name)
            button.performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
            val b=button.fetchSemanticsNode().boundsInRoot
            val group=rule.onNodeWithTag("summary_review_actions").fetchSemanticsNode().boundsInRoot
            val viewport=rule.onNodeWithTag("summary_review_panel").fetchSemanticsNode().boundsInRoot
            assertEquals(group.left,b.left,1.1f);assertEquals(group.right,b.right,1.1f)
            assertTrue(b.top>=viewport.top && b.bottom<=viewport.bottom)
        }
        rule.onNodeWithTag("summary_review_CLOSE").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    }
    @Test fun longDraftAndAllFiveButtonsReachableAt1080x2340() {render();verifyAllButtonsFit()}
    @Test fun largeTypeKeepsButtonsFullWidthAndReachable() {render(fontScale=2f);verifyAllButtonsFit()}
    @Test fun callbacksRemainSeparateAndRunOnlyWhenPressed() {
        render()
        rule.runOnIdle {assertTrue(calls.isEmpty())}
        SummaryReviewAction.values().forEach { rule.onNodeWithTag("summary_review_"+it.name).also { node -> if(it!=SummaryReviewAction.CLOSE)node.performScrollTo() }.performClick() }
        rule.runOnIdle {assertEquals(SummaryReviewAction.values().map { it.name },calls)}
    }
    @Test fun busyStateKeepsCloseReachableAndOtherActionsDisabled() {
        render(busy=true)
        SummaryReviewAction.values().filter { it!=SummaryReviewAction.CLOSE }.forEach {
            rule.onNodeWithTag("summary_review_"+it.name).performScrollTo().assertIsNotEnabled()
        }
        rule.onNodeWithTag("summary_review_CLOSE").assertIsDisplayed().performClick()
        rule.runOnIdle {assertEquals(listOf("CLOSE"),calls)}
    }
}
