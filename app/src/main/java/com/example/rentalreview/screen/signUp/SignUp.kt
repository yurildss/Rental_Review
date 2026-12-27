package com.example.rentalreview.screen.signUp

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rentalreview.R
import com.example.rentalreview.common.Website
import com.example.rentalreview.ui.components.AuthLayout
import com.example.rentalreview.ui.components.PasswordField
import com.example.rentalreview.ui.components.PrimaryButton
import com.example.rentalreview.ui.components.appendLink
import com.example.rentalreview.ui.theme.RentalReviewTheme

@Composable
fun SignUpScreen(
    onLoginClick:() -> Unit = {},
    onSignUpSuccess: () -> Unit = {},
    viewModel: SignUpScreenViewModel = hiltViewModel()
){
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SignUpForm(
        signUpUiState = uiState,
        onNameChange = viewModel::onNameChange,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onRepeatPasswordChange = viewModel::onRepeatPasswordChange,
        onAcceptTermsChange = viewModel::onAcceptTermsChange,
        onLoginClick = onLoginClick,
        onSignUpClick = { viewModel.onSignUpClick(onSignUpSuccess) }
    )
}

@Composable
fun SignUpForm(
    signUpUiState: SignUpUiState,
    onNameChange: (String) -> Unit = {},
    onEmailChange: (String) -> Unit = {},
    onPasswordChange: (String) -> Unit = {},
    onRepeatPasswordChange: (String) -> Unit = {},
    onAcceptTermsChange: (Boolean) -> Unit = {},
    onLoginClick: () -> Unit = {},
    onSignUpClick: () -> Unit = {},
) {
    AuthLayout(
        title = stringResource(R.string.create_account_title),
        subtitle = stringResource(R.string.create_account_hint),
        modifier = Modifier.testTag("signUpScreen")
    ) {
        OutlinedTextField(
            value = signUpUiState.name,
            onValueChange = onNameChange,
            label = { Text(stringResource(R.string.name)) },
            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth().testTag("nameTextField")
        )
        OutlinedTextField(
            value = signUpUiState.email,
            onValueChange = onEmailChange,
            label = { Text(stringResource(R.string.email)) },
            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth().testTag("emailTextField")
        )
        PasswordField(
            value = signUpUiState.password,
            onValueChange = onPasswordChange,
            label = stringResource(R.string.password),
            imeAction = ImeAction.Next,
            modifier = Modifier.testTag("passwordTextField")
        )
        PasswordField(
            value = signUpUiState.repeatPassword,
            onValueChange = onRepeatPasswordChange,
            label = stringResource(R.string.repeat_password),
            modifier = Modifier.testTag("repeatPasswordTextField")
        )
        Text(
            stringResource(R.string.password_rules),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val acceptTerms = stringResource(R.string.accept_terms)
            // The text does not toggle it: a tap there may be meant for a link
            Checkbox(
                signUpUiState.acceptedTerms,
                onAcceptTermsChange,
                Modifier.testTag("acceptTerms").semantics { contentDescription = acceptTerms }
            )
            Text(
                buildAnnotatedString {
                    append("${stringResource(R.string.agree_start)} ")
                    appendLink(stringResource(R.string.terms_of_use), Website.terms)
                    append(" ${stringResource(R.string.agree_and)} ")
                    appendLink(stringResource(R.string.privacy_policy), Website.privacy)
                },
                style = MaterialTheme.typography.bodyMedium
            )
        }
        PrimaryButton(
            stringResource(R.string.sign_up),
            onClick = onSignUpClick,
            loading = signUpUiState.isLoading,
            modifier = Modifier.testTag("signUpButton")
        )
        TextButton(onClick = onLoginClick) { Text(stringResource(R.string.have_account)) }
    }
}

@Composable
@Preview
fun SignUpScreenPreview(){
    RentalReviewTheme(darkTheme = false) {
        Surface { SignUpForm(SignUpUiState()) }
    }
}

@Composable
@Preview
fun SignUpDarkScreenPreview(){
    RentalReviewTheme(darkTheme = true) {
        Surface { SignUpForm(SignUpUiState()) }
    }
}
