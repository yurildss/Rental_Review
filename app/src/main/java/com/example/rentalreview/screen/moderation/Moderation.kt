package com.example.rentalreview.screen.moderation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalreview.R
import com.example.rentalreview.model.Comments

/** Someone's review or, when there is a [comment], that comment on it. */
data class ModerationTarget(
    val reviewId: String,
    val authorId: String,
    val authorName: String,
    val comment: String? = null
)

/** Reviews do not have the name of their author. */
@Composable
fun reviewTarget(reviewId: String, authorId: String, title: String) =
    ModerationTarget(reviewId, authorId, stringResource(R.string.review_author, title))

@Composable
fun commentTarget(reviewId: String, comment: Comments) =
    ModerationTarget(reviewId, comment.userId, comment.userName.ifBlank { stringResource(R.string.unnamed_user) }, comment.comment)

interface ModerationActions {
    fun askReport(target: ModerationTarget)
    fun askBlock(target: ModerationTarget)
}

/** What the report saves, always in English, and how it is shown. */
private val REASONS = listOf(
    "False or misleading" to R.string.reason_false,
    "Offensive, hateful or threatening" to R.string.reason_offensive,
    "Sexual or illegal content" to R.string.reason_illegal,
    "Shows personal information" to R.string.reason_personal,
    "Spam or advertising" to R.string.reason_spam,
    "Something else" to R.string.reason_other
)

/**
 * The dialogs of [viewModel], to be placed once in the screen. [onBlocked] gets everyone who is
 * blocked, when the screen opens and when that changes, to hide what was already loaded.
 */
@Composable
fun ModerationDialogs(viewModel: ModerationViewModel, onBlocked: (Set<String>) -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val blocked by viewModel.blocked.collectAsStateWithLifecycle()
    LaunchedEffect(blocked) { if (blocked.isNotEmpty()) onBlocked(blocked.keys) }

    uiState.reporting?.let {
        ReportDialog(it, uiState, viewModel::onReasonChange, viewModel::report, viewModel::dismiss)
    }
    uiState.blocking?.let { BlockDialog(it, uiState.isSending, viewModel::block, viewModel::dismiss) }
}

/** Nothing is shown for what the user wrote. */
@Composable
fun ModerationMenu(target: ModerationTarget, currentUserId: String, actions: ModerationActions) {
    if (target.authorId == currentUserId) return
    val isComment = target.comment != null
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                Icons.Default.MoreVert,
                contentDescription = if (isComment) stringResource(R.string.comment_options) else stringResource(R.string.review_options)
            )
        }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(if (isComment) stringResource(R.string.report_comment) else stringResource(R.string.report_review)) },
                onClick = { expanded = false; actions.askReport(target) }
            )
            // Old reviews may not say who wrote them
            if (target.authorId.isNotEmpty()) DropdownMenuItem(
                text = { Text(if (isComment) stringResource(R.string.block_user) else stringResource(R.string.block_author)) },
                onClick = { expanded = false; actions.askBlock(target) }
            )
        }
    }
}

@Composable
private fun ReportDialog(
    target: ModerationTarget,
    uiState: ModerationUiState,
    onReasonChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (target.comment == null) stringResource(R.string.report_review_title) else stringResource(R.string.report_comment_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.report_question))
                REASONS.forEach { (reason, label) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(uiState.reason == reason, role = Role.RadioButton) { onReasonChange(reason) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(uiState.reason == reason, onClick = null)
                        Text(stringResource(label), Modifier.padding(start = 12.dp))
                    }
                }
            }
        },
        confirmButton = { ConfirmButton(stringResource(R.string.send_report), uiState.reason.isNotEmpty(), uiState.isSending, onConfirm) },
        dismissButton = { TextButton(onDismiss, enabled = !uiState.isSending) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun BlockDialog(target: ModerationTarget, isSending: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (target.comment == null) stringResource(R.string.block_author_title) else stringResource(R.string.block_user_title, target.authorName)) },
        text = {
            Text(stringResource(R.string.block_explanation))
        },
        confirmButton = { ConfirmButton(stringResource(R.string.block), true, isSending, onConfirm) },
        dismissButton = { TextButton(onDismiss, enabled = !isSending) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun ConfirmButton(text: String, enabled: Boolean, isSending: Boolean, onClick: () -> Unit) {
    if (isSending) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
    else TextButton(onClick, enabled = enabled) { Text(text) }
}
