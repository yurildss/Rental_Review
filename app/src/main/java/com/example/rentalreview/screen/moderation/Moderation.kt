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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalreview.model.Comments

/** Someone's review or, when there is a [comment], that comment on it. */
data class ModerationTarget(
    val reviewId: String,
    val authorId: String,
    val authorName: String,
    val comment: String? = null
)

/** Reviews do not have the name of their author. */
fun reviewTarget(reviewId: String, authorId: String, title: String) =
    ModerationTarget(reviewId, authorId, "Author of \u201c$title\u201d")

fun commentTarget(reviewId: String, comment: Comments) =
    ModerationTarget(reviewId, comment.userId, comment.userName.ifBlank { "User" }, comment.comment)

interface ModerationActions {
    fun askReport(target: ModerationTarget)
    fun askBlock(target: ModerationTarget)
}

private val REASONS = listOf(
    "False or misleading",
    "Offensive, hateful or threatening",
    "Sexual or illegal content",
    "Shows personal information",
    "Spam or advertising",
    "Something else"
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
                contentDescription = if (isComment) "Comment options" else "Review options"
            )
        }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(if (isComment) "Report comment" else "Report review") },
                onClick = { expanded = false; actions.askReport(target) }
            )
            // Old reviews may not say who wrote them
            if (target.authorId.isNotEmpty()) DropdownMenuItem(
                text = { Text(if (isComment) "Block user" else "Block author") },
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
        title = { Text(if (target.comment == null) "Report this review" else "Report this comment") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("What is wrong with it? The author will not know who reported it.")
                REASONS.forEach { reason ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(uiState.reason == reason, role = Role.RadioButton) { onReasonChange(reason) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(uiState.reason == reason, onClick = null)
                        Text(reason, Modifier.padding(start = 12.dp))
                    }
                }
            }
        },
        confirmButton = { ConfirmButton("Send report", uiState.reason.isNotEmpty(), uiState.isSending, onConfirm) },
        dismissButton = { TextButton(onDismiss, enabled = !uiState.isSending) { Text("Cancel") } }
    )
}

@Composable
private fun BlockDialog(target: ModerationTarget, isSending: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (target.comment == null) "Block the author?" else "Block ${target.authorName}?") },
        text = {
            Text(
                "You will no longer see their reviews and comments. They will not be told. " +
                        "You can unblock them in Settings."
            )
        },
        confirmButton = { ConfirmButton("Block", true, isSending, onConfirm) },
        dismissButton = { TextButton(onDismiss, enabled = !isSending) { Text("Cancel") } }
    )
}

@Composable
private fun ConfirmButton(text: String, enabled: Boolean, isSending: Boolean, onClick: () -> Unit) {
    if (isSending) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
    else TextButton(onClick, enabled = enabled) { Text(text) }
}
