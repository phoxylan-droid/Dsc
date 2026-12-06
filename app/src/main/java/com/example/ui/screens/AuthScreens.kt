package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.model.AppSettingsRecord
import com.example.data.model.StudentRecord
import com.example.ui.components.DscLogoBadge
import com.example.ui.theme.DscCharcoal
import com.example.ui.theme.DscCrimson
import com.example.ui.theme.DscCrimsonSoft
import com.example.ui.theme.DscGold
import com.example.ui.theme.DscGoldBright
import com.example.ui.theme.DscGoldSoft
import com.example.ui.theme.DscObsidian

@Composable
fun WelcomeAuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var selectedPortalHint by remember { mutableStateOf("STUDENT") }

    // Silent auto sign-in attempt on startup
    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    fun triggerGoogleSignIn(portalHint: String) {
        selectedPortalHint = portalHint
        errorMsg = null
        isLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                errorMsg = msg
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DscObsidian, DscCharcoal, Color(0xFF14161D))
                )
            )
            .statusBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            DscLogoBadge(shortName = "DSC", size = 84.dp)

            Spacer(Modifier.height(20.dp))

            Text(
                text = "DSC — DHEERAJ SIR COACHING",
                style = MaterialTheme.typography.headlineSmall.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                ),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(6.dp))

            Surface(
                color = DscGold.copy(alpha = 0.16f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, DscGold.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "Learn Today, Lead Tomorrow.",
                    style = MaterialTheme.typography.labelLarge.copy(color = DscGoldBright),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            Spacer(Modifier.height(32.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Official Coaching Portal",
                        style = MaterialTheme.typography.titleLarge,
                        color = DscObsidian
                    )
                    Text(
                        text = "Sign in with your Google account to access your student portal or authorized DSC staff dashboard.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    if (!errorMsg.isNullOrBlank()) {
                        Surface(
                            color = DscCrimsonSoft,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMsg.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = DscCrimson,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // Primary Student Login CTA
                    Button(
                        onClick = { triggerGoogleSignIn("STUDENT") },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("student_login_button"),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DscObsidian,
                            contentColor = DscGoldBright
                        )
                    ) {
                        if (isLoading && selectedPortalHint == "STUDENT") {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = DscGoldBright,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Filled.School, contentDescription = null)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Student Login",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }

                    Text(
                        text = "Student credentials are issued by Dheeraj Sir. Public self-registration is disabled.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    // Discreet Staff / Admin Login CTA
                    TextButton(
                        onClick = { triggerGoogleSignIn("STAFF") },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("staff_admin_login_button")
                    ) {
                        if (isLoading && selectedPortalHint == "STAFF") {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = DscObsidian,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.Filled.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Staff / Admin Login",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudentCredentialLoginScreen(
    settings: AppSettingsRecord,
    signedInEmail: String,
    isBusy: Boolean,
    onLoginSubmit: (username: String, password: String) -> Unit,
    onSignOut: () -> Unit,
    onBackToAdmin: (() -> Unit)? = null
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var showContactDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            DscLogoBadge(shortName = settings.shortName, size = 72.dp)
            Spacer(Modifier.height(14.dp))
            Text(
                text = settings.coachingName,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Enter the Username & Password given by Dheeraj Sir",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Student Username") },
                        placeholder = { Text("e.g. rahul") },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("student_username_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password"
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("student_password_input")
                    )

                    Button(
                        onClick = { onLoginSubmit(username, password) },
                        enabled = !isBusy && username.isNotBlank() && password.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("student_credential_submit_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DscObsidian,
                            contentColor = DscGoldBright
                        )
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = DscGoldBright,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Login to Student Dashboard")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { showContactDialog = true }) {
                            Text("Forgot Password?", color = DscGold)
                        }
                        TextButton(onClick = onSignOut) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Switch Account")
                        }
                    }

                    if (onBackToAdmin != null) {
                        OutlinedButton(
                            onClick = onBackToAdmin,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Return to Admin Dashboard")
                        }
                    }
                }
            }

            if (signedInEmail.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Google session: $signedInEmail",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showContactDialog) {
        AlertDialog(
            onDismissRequest = { showContactDialog = false },
            title = { Text("Contact Coaching Office") },
            text = {
                Text(
                    "Only Dheeraj Sir or authorized teachers can reset student passwords.\n\n" +
                        "Institute: ${settings.coachingName}\n" +
                        (if (settings.contactPhone.isNotBlank()) "Phone: ${settings.contactPhone}\n" else "") +
                        (if (settings.contactEmail.isNotBlank()) "Email: ${settings.contactEmail}" else "")
                )
            },
            confirmButton = {
                TextButton(onClick = { showContactDialog = false }) { Text("OK") }
            }
        )
    }
}

@Composable
fun ForceChangePasswordScreen(
    student: StudentRecord,
    isForcedFirstLogin: Boolean,
    isBusy: Boolean,
    onSubmitNewPassword: (String, String) -> Unit,
    onCancel: (() -> Unit)? = null
) {
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 500.dp)
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Key, contentDescription = null, tint = DscGold, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isForcedFirstLogin) "Set Your Permanent Password" else "Change Password",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${student.fullName} (@${student.username})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isForcedFirstLogin) {
                    Surface(color = DscGoldSoft, shape = MaterialTheme.shapes.small) {
                        Text(
                            text = "For security, you must replace your temporary password before opening the dashboard.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DscObsidian,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("New Password (min 6 chars, letters + numbers)") },
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(if (showPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = "Toggle password")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_password_input")
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Confirm New Password") },
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_password_input")
                )

                Button(
                    onClick = { onSubmitNewPassword(newPassword, confirmPassword) },
                    enabled = !isBusy && newPassword.length >= 6 && confirmPassword.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_new_password_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = DscObsidian, contentColor = DscGoldBright)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = DscGoldBright, strokeWidth = 2.dp)
                    } else {
                        Text("Update Password & Continue")
                    }
                }

                if (!isForcedFirstLogin && onCancel != null) {
                    TextButton(onClick = onCancel, modifier = Modifier.align(Alignment.End)) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}

@Composable
fun SuspendedAccountScreen(
    reason: String,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 480.dp)
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, DscCrimson.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Filled.Block, contentDescription = "Suspended", tint = DscCrimson, modifier = Modifier.size(48.dp))
                Text("Account Inactive / Suspended", style = MaterialTheme.typography.titleLarge, color = DscCrimson)
                Text(reason, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = DscObsidian, contentColor = Color.White)
                ) {
                    Text("Sign Out")
                }
            }
        }
    }
}
