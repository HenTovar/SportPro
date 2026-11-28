package pe.edu.esan.sportpro.ui.screens.matches

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import pe.edu.esan.sportpro.ui.common.MessageNotice

/** The draft and every action share one bounded scroll area; no trailing dialog action row. */
@Composable
internal fun SummaryReviewDialog(
    text: String, onTextChange: (String)->Unit, current: Boolean, canPersist: Boolean, busy: Boolean,
    generationNotice: String?, error: String?, onGenerate: ()->Unit, onLocalTemplate: ()->Unit,
    onSaveDraft: ()->Unit, onApprove: ()->Unit, onClose: ()->Unit
) {
    val height = LocalConfiguration.current.screenHeightDp.dp * .9f
    Dialog(onDismissRequest=onClose,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        SummaryReviewPanel(text,onTextChange,current,canPersist,busy,generationNotice,error,
            onGenerate,onLocalTemplate,onSaveDraft,onApprove,onClose,
            Modifier.padding(horizontal=16.dp,vertical=24.dp).widthIn(max=560.dp).fillMaxWidth().heightIn(max=height))
    }
}

/** Separate only to exercise the actual layout without Firebase or a ViewModel. */
@Composable
internal fun SummaryReviewPanel(
    text: String, onTextChange: (String)->Unit, current: Boolean, canPersist: Boolean, busy: Boolean,
    generationNotice: String?, error: String?, onGenerate: ()->Unit, onLocalTemplate: ()->Unit,
    onSaveDraft: ()->Unit, onApprove: ()->Unit, onClose: ()->Unit, modifier: Modifier = Modifier
) {
    Surface(modifier=modifier.testTag("summary_review_panel"),shape=MaterialTheme.shapes.extraLarge,
        color=MaterialTheme.colorScheme.surface,tonalElevation=6.dp) {
        Column(Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f,fill=false).fillMaxWidth().verticalScroll(rememberScrollState()).testTag("summary_review_scroll").padding(20.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("Revisión del entrenador",style=MaterialTheme.typography.headlineSmall)
            Text("La IA recibe tipos, minutos, equipos anónimos y alias; los nombres se reponen aquí. Revisa el borrador antes de aprobar.")
            OutlinedTextField(value=text,onValueChange=onTextChange,label={Text("Borrador editable")},
                modifier=Modifier.fillMaxWidth().testTag("summary_review_draft"),minLines=4,maxLines=8)
            generationNotice?.let { MessageNotice(it) }
            if(!current && text.isNotBlank())MessageNotice("El partido cambió. Genera otra versión antes de aprobar.")
            error?.let { MessageNotice(it,true) }
            if(busy)CircularProgressIndicator(Modifier.size(24.dp))
            Column(Modifier.fillMaxWidth().testTag("summary_review_actions"),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                SummaryReviewActions.controls(text,busy,current,canPersist).filter { it.action!=SummaryReviewAction.CLOSE }.forEach { control ->
                    val action=control.action
                    val click=when(action) {
                        SummaryReviewAction.GENERATE -> onGenerate
                        SummaryReviewAction.LOCAL_TEMPLATE -> onLocalTemplate
                        SummaryReviewAction.SAVE_DRAFT -> onSaveDraft
                        SummaryReviewAction.APPROVE -> onApprove
                        SummaryReviewAction.CLOSE -> onClose
                    }
                    val button=Modifier.fillMaxWidth().heightIn(min=SummaryReviewActions.minimumTouchDp.dp)
                        .testTag("summary_review_"+action.name)
                    val label: @Composable ()->Unit = {
                        Text(action.label,modifier=Modifier.fillMaxWidth(),textAlign=TextAlign.Center)
                    }
                    when(action) {
                        SummaryReviewAction.GENERATE,SummaryReviewAction.APPROVE ->
                            Button(onClick=click,enabled=control.enabled,modifier=button,shape=MaterialTheme.shapes.large) {label()}
                        SummaryReviewAction.LOCAL_TEMPLATE,SummaryReviewAction.SAVE_DRAFT ->
                            OutlinedButton(onClick=click,enabled=control.enabled,modifier=button,shape=MaterialTheme.shapes.large) {label()}
                        SummaryReviewAction.CLOSE -> TextButton(onClick=click,modifier=button) {label()}
                    }
                }
            }
        }
        HorizontalDivider()
        TextButton(onClick=onClose,modifier=Modifier.padding(horizontal=20.dp,vertical=8.dp).fillMaxWidth()
            .heightIn(min=SummaryReviewActions.minimumTouchDp.dp).testTag("summary_review_CLOSE")) {
            Text("Cerrar",modifier=Modifier.fillMaxWidth(),textAlign=TextAlign.Center)
        }
        }
    }
}
