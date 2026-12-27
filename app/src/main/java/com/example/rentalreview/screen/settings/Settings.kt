package com.example.rentalreview.screen.settings

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalreview.R
import com.example.rentalreview.common.Website
import com.example.rentalreview.screen.perfil.MenuCard
import com.example.rentalreview.screen.perfil.MenuItem
import com.example.rentalreview.ui.components.BackTopBar
import com.example.rentalreview.ui.components.PasswordField
import com.example.rentalreview.ui.theme.RentalReviewTheme

@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    onAccountDeleted: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val blocked by viewModel.blocked.collectAsStateWithLifecycle()
    val activity = LocalActivity.current

    if (uiState.showingBlocked) BlockedDialog(blocked, viewModel::unblock, viewModel::closeBlocked)

    SettingsContent(
        uiState = uiState,
        onBackClick = onBackClick,
        onChangePassword = viewModel::changePassword,
        onAdPrivacy = activity?.takeIf { viewModel.showAdPrivacy }?.let { { viewModel.openAdPrivacy(it) } },
        onBlocked = viewModel::openBlocked,
        onDeleteAccount = viewModel::openDeleteDialog,
        onPasswordChange = viewModel::onPasswordChange,
        onConfirmDelete = { viewModel.deleteAccount(onAccountDeleted) },
        onCancelDelete = viewModel::closeDeleteDialog
    )
}

@Composable
fun SettingsContent(
    uiState: SettingsUiState,
    onBackClick: () -> Unit = {},
    onChangePassword: () -> Unit = {},
    onAdPrivacy: (() -> Unit)? = null,
    onBlocked: () -> Unit = {},
    onDeleteAccount: () -> Unit = {},
    onPasswordChange: (String) -> Unit = {},
    onConfirmDelete: () -> Unit = {},
    onCancelDelete: () -> Unit = {}
) {
    if (uiState.confirmingDelete) {
        DeleteAccountDialog(uiState, onPasswordChange, onConfirmDelete, onCancelDelete)
    }

    Scaffold(topBar = { BackTopBar(stringResource(R.string.settings), onBackClick) }) { innerPadding ->
        Box(
            Modifier.padding(innerPadding).consumeWindowInsets(innerPadding).fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .widthIn(max = 560.dp)
                    .padding(24.dp)
            ) {
                MenuCard {
                    MenuItem(
                        stringResource(R.string.change_password),
                        Icons.Default.Lock,
                        onChangePassword,
                        supportingText = stringResource(R.string.change_password_hint)
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MenuItem(stringResource(R.string.blocked_people), Icons.Default.Person, onBlocked)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    onAdPrivacy?.let {
                        MenuItem(stringResource(R.string.ad_privacy), Icons.Default.Info, it)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    val uriHandler = LocalUriHandler.current
                    // Without a browser, opening a page fails
                    MenuItem(stringResource(R.string.terms_of_use), Icons.AutoMirrored.Filled.List, { runCatching { uriHandler.openUri(Website.terms) } })
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MenuItem(stringResource(R.string.privacy_policy), Icons.Default.Info, { runCatching { uriHandler.openUri(Website.privacy) } })
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MenuItem(
                        stringResource(R.string.delete_account),
                        Icons.Default.Delete,
                        onDeleteAccount,
                        supportingText = stringResource(R.string.delete_account_hint)
                    )
                }
            }
        }
    }
}

/** From id to name. */
@Composable
private fun BlockedDialog(blocked: Map<String, String>, onUnblock: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.blocked_people)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (blocked.isEmpty()) Text(stringResource(R.string.nobody_blocked))
                blocked.forEach { (id, name) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(name, Modifier.weight(1f))
                        TextButton(onClick = { onUnblock(id) }) { Text(stringResource(R.string.unblock)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } }
    )
}

@Composable
private fun DeleteAccountDialog(
    uiState: SettingsUiState,
    onPasswordChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_account_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(stringResource(R.string.delete_account_explanation))
                PasswordField(
                    value = uiState.password,
                    onValueChange = onPasswordChange,
                    label = stringResource(R.string.password),
                    modifier = Modifier.testTag("deleteAccountPassword")
                )
            }
        },
        confirmButton = {
            if (uiState.isDeleting) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                TextButton(
                    onClick = onConfirm,
                    enabled = uiState.password.isNotEmpty(),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirmDeleteAccount")
                ) { Text(stringResource(R.string.delete_account)) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !uiState.isDeleting) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Preview
@Composable
private fun SettingsPreview() {
    RentalReviewTheme { SettingsContent(SettingsUiState()) }
}
