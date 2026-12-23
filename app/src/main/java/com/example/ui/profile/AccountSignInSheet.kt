package com.example.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.linkEmailPasswordCredential
import com.example.auth.sendPasswordResetEmailSafe
import com.example.auth.updateLinkedPassword
import com.example.ui.theme.HangoutAmberSoft
import com.example.ui.theme.HangoutCoral
import com.example.ui.theme.HangoutInk
import com.example.ui.theme.HangoutOutline
import com.example.ui.theme.HangoutSurfaceSoft
import com.example.ui.theme.HangoutViolet
import com.example.ui.theme.HangoutVioletSoft
import com.example.ui.theme.HangoutWhite
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountSignInCard(
    userEmail: String,
    passwordLinked: Boolean,
    isGuest: Boolean,
    onOpenPasswordSheet: () -> Unit,
    onSendResetEmail: () -> Unit,
) {
    Surface(
        color = HangoutSurfaceSoft,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, HangoutOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("account_sign_in_card"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = HangoutViolet, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.account_sign_in_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = HangoutInk,
                )
            }

            if (isGuest) {
                Text(
                    text = "Sign in with Google to manage your email and backup password settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                if (userEmail.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Email, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = userEmail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = HangoutInk,
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(color = HangoutVioletSoft, shape = RoundedCornerShape(50)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = HangoutViolet, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Google connected", style = MaterialTheme.typography.labelSmall, color = HangoutViolet, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Surface(
                        color = if (passwordLinked) HangoutVioletSoft else HangoutAmberSoft,
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = if (passwordLinked) "Password enabled" else "No password set",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (passwordLinked) HangoutViolet else HangoutInk,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onOpenPasswordSheet,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("manage_password_button"),
                    ) {
                        Text(
                            text = stringResource(if (passwordLinked) R.string.update_password else R.string.set_email_password),
                            color = HangoutViolet,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (userEmail.isNotBlank() && passwordLinked) {
                        OutlinedButton(
                            onClick = onSendResetEmail,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("send_password_reset_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.send_password_reset),
                                color = HangoutInk,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmailPasswordSetupSheet(
    defaultEmail: String,
    passwordLinked: Boolean,
    onDismiss: () -> Unit,
    onSuccess: (message: String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var email by remember(defaultEmail) { mutableStateOf(defaultEmail) }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                .testTag("email_password_setup_sheet"),
        ) {
            Text(
                text = if (passwordLinked) "Update account password" else "Set email & password",
                style = MaterialTheme.typography.headlineMedium,
                color = HangoutInk,
            )
            Text(
                text = if (passwordLinked) {
                    "Choose a new password (6+ characters) for signing back in with your email."
                } else {
                    "Link an email & password to your Google account so you can also sign in with email and password after signing out."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (!passwordLinked) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; feedbackMessage = null },
                    label = { Text("Email address") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HangoutViolet),
                    modifier = Modifier.fillMaxWidth().testTag("link_email_input"),
                )
            }

            OutlinedTextField(
                value = password,
                onValueChange = { password = it; feedbackMessage = null },
                label = { Text(if (passwordLinked) "New password" else "Password") },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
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
                modifier = Modifier.fillMaxWidth().testTag("link_password_input"),
            )

            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it; feedbackMessage = null },
                label = { Text("Confirm password") },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HangoutViolet),
                modifier = Modifier.fillMaxWidth().testTag("link_confirm_password_input"),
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
                onClick = {
                    when {
                        password.length < 6 -> {
                            isError = true
                            feedbackMessage = "Password must be at least 6 characters."
                        }
                        password != confirmPassword -> {
                            isError = true
                            feedbackMessage = "Passwords do not match."
                        }
                        else -> {
                            isSubmitting = true
                            feedbackMessage = null
                            scope.launch {
                                val res = if (passwordLinked) {
                                    updateLinkedPassword(password)
                                } else {
                                    linkEmailPasswordCredential(email, password)
                                }
                                isSubmitting = false
                                res.onSuccess {
                                    val msg = if (passwordLinked) "Password updated!" else "Email & password linked to your account!"
                                    onSuccess(msg)
                                }.onFailure { err ->
                                    isError = true
                                    feedbackMessage = err.localizedMessage ?: "Could not save password."
                                }
                            }
                        }
                    }
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = HangoutViolet),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_link_password_button"),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = HangoutWhite, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Text(
                        text = if (passwordLinked) "Save new password" else "Link email & password",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            if (!passwordLinked && email.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        isSubmitting = true
                        feedbackMessage = null
                        scope.launch {
                            val res = sendPasswordResetEmailSafe(email)
                            isSubmitting = false
                            res.onSuccess {
                                isError = false
                                feedbackMessage = "Password reset link sent to $email."
                            }.onFailure { err ->
                                isError = true
                                feedbackMessage = err.localizedMessage ?: "Could not send reset email."
                            }
                        }
                    },
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.send_password_reset), color = HangoutInk, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
