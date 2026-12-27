package com.example.rentalreview.screen.login

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalreview.R
import com.example.rentalreview.ui.components.AuthLayout
import com.example.rentalreview.ui.components.PasswordField
import com.example.rentalreview.ui.components.PrimaryButton
import com.example.rentalreview.ui.theme.RentalReviewTheme

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit = {},
    onSignUpClick: () -> Unit = {},
    viewModel: LoginScreenViewModel = hiltViewModel()
){
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    if(uiState.showEmailPasswordReset){
        BackHandler(onBack = viewModel::onShowEmailPasswordResetChange)
        ForgotPasswordForm(
            uiState,
            viewModel::onEmailPasswordResetChange,
            viewModel::onForgotPasswordClick,
            viewModel::onShowEmailPasswordResetChange
        )
    }else{
        LoginForm(
            uiState,
            viewModel::onEmailChange,
            viewModel::onPasswordChange,
            { viewModel.onLoginClick(onLoginSuccess) },
            onSignUpClick,
            viewModel::onShowEmailPasswordResetChange
        )
    }
}

@Composable
fun LoginForm(
    uiState: LoginUiState,
    onEmailChange: (String) -> Unit = {},
    onPasswordChange: (String) -> Unit = {},
    onLoginClick: () -> Unit = {},
    onSignUpClick: () -> Unit = {},
    onForgotPasswordClick: () -> Unit
){
    AuthLayout(
        title = stringResource(R.string.welcome_back),
        subtitle = stringResource(R.string.log_in_hint),
        modifier = Modifier.testTag("loginScreen")
    ) {
        EmailField(uiState.email, onEmailChange, Modifier.testTag("emailTextField"), ImeAction.Next)
        PasswordField(
            value = uiState.password,
            onValueChange = onPasswordChange,
            label = stringResource(R.string.password),
            modifier = Modifier.testTag("passwordTextField")
        )
        TextButton(onClick = onForgotPasswordClick, modifier = Modifier.testTag("forgotPasswordText")) {
            Text(stringResource(R.string.forgot_password))
        }
        PrimaryButton(
            stringResource(R.string.log_in),
            onClick = onLoginClick,
            loading = uiState.isLoading,
            modifier = Modifier.testTag("loginButton")
        )
        OutlinedButton(
            onClick = onSignUpClick,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("signUpButton")
        ) {
            Text(stringResource(R.string.create_account), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun ForgotPasswordForm(
    uiState: LoginUiState,
    onEmailChange: (String) -> Unit,
    onForgotPasswordClick: () -> Unit,
    onBackToLogin: () -> Unit = {}
){
    AuthLayout(
        title = stringResource(R.string.reset_password),
        subtitle = stringResource(R.string.reset_password_hint),
        modifier = Modifier.testTag("forgotPasswordScreen")
    ) {
        EmailField(uiState.emailPasswordReset, onEmailChange, Modifier.testTag("emailResetTextField"))
        PrimaryButton(
            stringResource(R.string.send_reset_link),
            onClick = onForgotPasswordClick,
            modifier = Modifier.testTag("forgotPasswordButton")
        )
        TextButton(onClick = onBackToLogin) { Text(stringResource(R.string.back_to_login)) }
    }
}

@Composable
private fun EmailField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Done
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(R.string.email)) },
        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = imeAction),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
@Preview
fun LoginScreenPreview(){
    RentalReviewTheme(darkTheme = false) {
        Surface { LoginForm(LoginUiState(), onForgotPasswordClick = {}) }
    }
}

@Composable
@Preview
fun LoginDarkScreenPreview(){
    RentalReviewTheme(darkTheme = true) {
        Surface { LoginForm(LoginUiState(), onForgotPasswordClick = {}) }
    }
}
