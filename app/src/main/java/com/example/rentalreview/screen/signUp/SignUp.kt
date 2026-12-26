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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
        title = "Create your account",
        subtitle = "It takes less than a minute",
        modifier = Modifier.testTag("signUpScreen")
    ) {
        OutlinedTextField(
            value = signUpUiState.name,
            onValueChange = onNameChange,
            label = { Text("Name") },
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
            label = { Text("Email") },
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
            label = "Password",
            imeAction = ImeAction.Next,
            modifier = Modifier.testTag("passwordTextField")
        )
        PasswordField(
            value = signUpUiState.repeatPassword,
            onValueChange = onRepeatPasswordChange,
            label = "Repeat password",
            modifier = Modifier.testTag("repeatPasswordTextField")
        )
        Text(
            "At least 6 characters, with upper and lower case letters and a number",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // The text does not toggle it: a tap there may be meant for a link
            Checkbox(
                signUpUiState.acceptedTerms,
                onAcceptTermsChange,
                Modifier.testTag("acceptTerms").semantics { contentDescription = "Accept the terms" }
            )
            Text(
                buildAnnotatedString {
                    append("I am 18 or older and agree to the ")
                    appendLink("Terms of use", Website.terms)
                    append(" and the ")
                    appendLink("Privacy policy", Website.privacy)
                },
                style = MaterialTheme.typography.bodyMedium
            )
        }
        PrimaryButton(
            "Sign up",
            onClick = onSignUpClick,
            loading = signUpUiState.isLoading,
            modifier = Modifier.testTag("signUpButton")
        )
        TextButton(onClick = onLoginClick) { Text("Already have an account? Log in") }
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
