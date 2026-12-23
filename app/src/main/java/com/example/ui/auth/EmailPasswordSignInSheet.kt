package com.example.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.sendPasswordResetEmailSafe
import com.example.auth.signInWithEmailPasswordCredential
import com.example.ui.theme.HangoutCoral
import com.example.ui.theme.HangoutInk
import com.example.ui.theme.HangoutViolet
import com.example.ui.theme.HangoutVioletSoft
import com.example.ui.theme.HangoutWhite
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmailPasswordSignInSheet(
    onDismiss: () -> Unit,
    onSignInSuccess: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val submitSignIn: () -> Unit = submitSignIn@{
        if (isSubmitting) return@submitSignIn
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty()) {
            isError = true
            feedbackMessage = "Enter your email address."
            return@submitSignIn
        }
        if (password.isEmpty()) {
            isError = true
            feedbackMessage = "Enter your password."
            return@submitSignIn
        }
        focusManager.clearFocus()
        isSubmitting = true
        feedbackMessage = null
        scope.launch {
            val result = signInWithEmailPasswordCredential(cleanEmail, password)
            isSubmitting = false
            result.onSuccess {
                onSignInSuccess()
            }.onFailure { err ->
                isError = true
                feedbackMessage = err.localizedMessage ?: "Could not sign in with email & password."
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = HangoutWhite,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .testTag("email_sign_in_sheet"),
        ) {
            Text(
                text = stringResource(R.string.email_sign_in_title),
                style = MaterialTheme.typography.headlineMedium,
                color = HangoutInk,
            )
            Text(
                text = stringResource(R.string.email_sign_in_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = email,
                onValueChange = { email = it; feedbackMessage = null },
                label = { Text("Email address") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Email,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                singleLine = true,
                enabled = !isSubmitting,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) },
                ),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HangoutViolet),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("email_sign_in_input"),
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it; feedbackMessage = null },
                label = { Text("Password") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                singleLine = true,
                enabled = !isSubmitting,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { submitSignIn() },
                ),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showPassword) "Hide password" else "Show password",
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HangoutViolet),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("password_sign_in_input"),
            )

            if (feedbackMessage != null) {
                Surface(
                    color = if (isError) HangoutCoral.copy(alpha = 0.1f) else HangoutVioletSoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = feedbackMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) HangoutCoral else HangoutViolet,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Button(
                onClick = submitSignIn,
                enabled = !isSubmitting,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = HangoutViolet),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_email_sign_in_button"),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        color = HangoutWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Text(
                        text = stringResource(R.string.email_sign_in_action),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            TextButton(
                onClick = {
                    val cleanEmail = email.trim()
                    if (cleanEmail.isEmpty()) {
                        isError = true
                        feedbackMessage = "Enter your email address first to send a reset link."
                        return@TextButton
                    }
                    isSubmitting = true
                    feedbackMessage = null
                    scope.launch {
                        val res = sendPasswordResetEmailSafe(cleanEmail)
                        isSubmitting = false
                        res.onSuccess {
                            isError = false
                            feedbackMessage = "Password reset link sent to $cleanEmail."
                        }.onFailure { err ->
                            isError = true
                            feedbackMessage = err.localizedMessage ?: "Could not send reset email."
                        }
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("forgot_password_button"),
            ) {
                Text(
                    text = stringResource(R.string.forgot_password),
                    color = HangoutViolet,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}
