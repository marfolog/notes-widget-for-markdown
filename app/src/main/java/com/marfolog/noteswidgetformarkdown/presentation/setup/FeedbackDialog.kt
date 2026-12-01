package com.marfolog.noteswidgetformarkdown.presentation.setup

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.ui.platform.LocalConfiguration
import com.marfolog.noteswidgetformarkdown.presentation.widget.OneLineLabel
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.marfolog.noteswidgetformarkdown.R
import com.marfolog.noteswidgetformarkdown.util.FeedbackCommentHint
import com.marfolog.noteswidgetformarkdown.util.FeedbackForm
import com.marfolog.noteswidgetformarkdown.util.FeedbackReason
import com.marfolog.noteswidgetformarkdown.util.FeedbackSendResult
import com.marfolog.noteswidgetformarkdown.util.FeedbackSender
import com.marfolog.noteswidgetformarkdown.util.FeedbackThumbs
import com.marfolog.noteswidgetformarkdown.util.Telemetry
import com.marfolog.noteswidgetformarkdown.util.UsageEvent

private val FeedbackFormSaver = listSaver<FeedbackForm, Any?>(
    save = { listOf(it.thumbs?.value, it.text, ArrayList(it.reasons.map { reason -> reason.code })) },
    restore = { saved ->
        FeedbackForm(
            thumbs = FeedbackThumbs.from(saved[0] as String?),
            text = saved[1] as String,
            reasons = (saved[2] as List<*>).mapNotNull { FeedbackReason.from(it as String?) }.toSet()
        )
    }
)

/** Holds the form across rotation and carries out the three ways out of the dialog; [onSent] only for the one that sent it. */
@Composable
internal fun FeedbackDialogHost(
    initialThumbs: FeedbackThumbs? = null,
    onSent: (FeedbackThumbs?) -> Unit = {},
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val sender: FeedbackSendViewModel = viewModel()
    var form by rememberSaveable(stateSaver = FeedbackFormSaver) { mutableStateOf(FeedbackForm(thumbs = initialThumbs)) }
    var errorRes by rememberSaveable { mutableStateOf<Int?>(null) }

    fun close(choice: String) {
        Telemetry.event(UsageEvent.FEEDBACK_DIALOG_CHOICE, UsageEvent.PARAM_CHOICE to choice)
        onClose()
    }

    LaunchedEffect(sender.outcome) {
        val outcome = sender.outcome ?: return@LaunchedEffect
        sender.outcomeHandled()
        when (outcome.result) {
            FeedbackSendResult.Sent -> {
                UsageEvent.feedbackSent(outcome.form).forEach { (name, param) -> Telemetry.event(name, param) }
                Toast.makeText(context, R.string.feedback_thanks, Toast.LENGTH_SHORT).show()
                onSent(outcome.form.thumbs)
                onClose()
            }
            FeedbackSendResult.Failed -> errorRes = FeedbackSender.FAILED_RES
            FeedbackSendResult.TooSoon -> errorRes = R.string.feedback_too_soon
            FeedbackSendResult.Pending -> errorRes = R.string.feedback_pending
        }
    }

    FeedbackDialog(
        form = form,
        onFormChanged = {
            form = it
            errorRes = null
        },
        sending = sender.sending,
        errorRes = errorRes,
        footerRes = FeedbackSender.FOOTER_RES,
        onSend = {
            errorRes = null
            sender.send(form)
        },
        onLater = { close(UsageEvent.CHOICE_LATER) },
        onNever = { close(UsageEvent.CHOICE_NEVER) }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeedbackDialog(
    form: FeedbackForm,
    onFormChanged: (FeedbackForm) -> Unit,
    sending: Boolean,
    @StringRes errorRes: Int?,
    @StringRes footerRes: Int,
    onSend: () -> Unit,
    onLater: () -> Unit,
    onNever: () -> Unit
) {
    // On a short screen (landscape, large font) a pinned title and button row leave the form no room
    // at all, so there they scroll with it instead.
    val short = LocalConfiguration.current.screenHeightDp < SHORT_DIALOG_SCREEN_DP
    val title: @Composable () -> Unit = { Text(stringResource(R.string.feedback_title)) }
    val send: @Composable () -> Unit = {
        Button(onClick = onSend, enabled = form.canSend && !sending) {
            OneLineLabel(stringResource(R.string.feedback_send))
        }
    }
    val dismiss: @Composable () -> Unit = {
        Row {
            TextButton(onClick = onNever, enabled = !sending) { OneLineLabel(stringResource(R.string.feedback_never)) }
            TextButton(onClick = onLater, enabled = !sending) { OneLineLabel(stringResource(R.string.feedback_later)) }
        }
    }
    AlertDialog(
        // Only back closes it: a stray tap beside the dialog would throw away what was typed.
        onDismissRequest = { if (!sending) onLater() },
        properties = DialogProperties(dismissOnClickOutside = false),
        title = if (short) null else title,
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (short) {
                    ProvideTextStyle(MaterialTheme.typography.headlineSmall) { title() }
                    Spacer(modifier = Modifier.height(12.dp))
                }
                Text(stringResource(R.string.feedback_body))
                Spacer(modifier = Modifier.height(16.dp))

                Text(stringResource(R.string.feedback_how), style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThumbChip(FeedbackThumbs.Up, "👍", R.string.feedback_thumbs_up, form, onFormChanged)
                    ThumbChip(FeedbackThumbs.Down, "👎", R.string.feedback_thumbs_down, form, onFormChanged)
                }
                Spacer(modifier = Modifier.height(12.dp))

                val offered = form.thumbs?.let { FeedbackReason.forThumbs(it) }.orEmpty()
                if (offered.isNotEmpty()) {
                    Text(
                        stringResource(
                            if (form.thumbs == FeedbackThumbs.Down) R.string.feedback_reasons_title_down else R.string.feedback_reasons_title
                        ),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        offered.forEach { reason ->
                            FilterChip(
                                selected = reason in form.reasons,
                                onClick = { onFormChanged(form.withReason(reason)) },
                                label = { Text(stringResource(reason.labelRes)) }
                            )
                        }
                    }
                    if (!form.canSend) {
                        Text(
                            text = stringResource(R.string.feedback_need_reason),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                OutlinedTextField(
                    value = form.text,
                    onValueChange = { onFormChanged(form.withText(it)) },
                    label = { Text(stringResource(form.commentHint.labelRes)) },
                    supportingText = {
                        Text(
                            stringResource(R.string.feedback_text_counter, form.text.length, FeedbackForm.MAX_TEXT_LENGTH)
                        )
                    },
                    minLines = 2,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorRes != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(errorRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(footerRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (short) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) { dismiss() }
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) { send() }
                }
            }
        },
        confirmButton = { if (!short) send() },
        dismissButton = if (short) null else dismiss
    )
}

private const val SHORT_DIALOG_SCREEN_DP = 480

@Composable
private fun ThumbChip(
    thumbs: FeedbackThumbs,
    emoji: String,
    @StringRes descriptionRes: Int,
    form: FeedbackForm,
    onFormChanged: (FeedbackForm) -> Unit
) {
    val description = stringResource(descriptionRes)
    FilterChip(
        selected = form.thumbs == thumbs,
        onClick = { onFormChanged(form.withThumbs(thumbs)) },
        label = { Text(emoji, style = MaterialTheme.typography.titleMedium) },
        modifier = Modifier.semantics { contentDescription = description }
    )
}

private val FeedbackReason.labelRes: Int
    @StringRes get() = when (this) {
        FeedbackReason.EasySetup -> R.string.feedback_reason_easy_setup
        FeedbackReason.LooksGood -> R.string.feedback_reason_looks_good
        FeedbackReason.OpensRight -> R.string.feedback_reason_opens_right
        FeedbackReason.QuickNotes -> R.string.feedback_reason_quick_notes
        FeedbackReason.WorksWithApp -> R.string.feedback_reason_works_with_app
        FeedbackReason.HardSetup -> R.string.feedback_reason_hard_setup
        FeedbackReason.NotesMissing -> R.string.feedback_reason_notes_missing
        FeedbackReason.OpensWrong -> R.string.feedback_reason_opens_wrong
        FeedbackReason.Layout -> R.string.feedback_reason_layout
        FeedbackReason.MissingFeature -> R.string.feedback_reason_missing_feature
    }

private val FeedbackCommentHint.labelRes: Int
    @StringRes get() = when (this) {
        FeedbackCommentHint.Default -> R.string.feedback_text
        FeedbackCommentHint.Up -> R.string.feedback_text_up
        FeedbackCommentHint.Down -> R.string.feedback_text_down
        FeedbackCommentHint.MissingFeature -> R.string.feedback_text_feature
    }
