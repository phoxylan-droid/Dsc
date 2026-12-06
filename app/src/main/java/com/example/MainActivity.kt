package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.signOutFromGoogle
import com.example.data.repository.AuthAndStudentRepository
import com.example.data.repository.CoachingContentRepository
import com.example.ui.screens.ForceChangePasswordScreen
import com.example.ui.screens.StaffAdminPortalHost
import com.example.ui.screens.StudentCredentialLoginScreen
import com.example.ui.screens.StudentPortalHost
import com.example.ui.screens.SuspendedAccountScreen
import com.example.ui.screens.WelcomeAuthScreen
import com.example.ui.theme.DscCoachingTheme
import com.example.ui.theme.DscGold
import com.example.viewmodel.CoachingViewModel
import com.example.viewmodel.SessionUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DscCoachingTheme(darkTheme = false) {
                DscAppRoot()
            }
        }
    }
}

@Composable
fun DscAppRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        WelcomeAuthScreen(
            onAuthSuccess = { /* authStateFlow reacts automatically */ }
        )
    } else {
        key(user.uid) {
            DscAuthenticatedSession(
                uid = user.uid,
                email = user.email.orEmpty(),
                displayName = user.displayName.orEmpty()
            )
        }
    }
}

@Composable
private fun DscAuthenticatedSession(
    uid: String,
    email: String,
    displayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: CoachingViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CoachingViewModel(
                    authStudentRepo = AuthAndStudentRepository(db),
                    contentRepo = CoachingContentRepository(db),
                    currentUserId = uid,
                    currentUserEmail = email,
                    currentUserName = displayName
                )
            }
        }
    )

    val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
    val data by viewModel.data.collectAsStateWithLifecycle()
    val bulkState by viewModel.bulkState.collectAsStateWithLifecycle()
    val isBusy by viewModel.busy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val lastCreatedCred by viewModel.lastCreatedCredential.collectAsStateWithLifecycle()
    var previewStudentLogin by remember { mutableStateOf(false) }

    LaunchedEffect(feedback) {
        val msg = feedback
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val performSignOut: () -> Unit = {
        signOutFromGoogle(credentialManager, scope)
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { outerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = outerPadding.calculateBottomPadding())
        ) {
            if (previewStudentLogin && sessionState is SessionUiState.OwnerActive) {
                StudentCredentialLoginScreen(
                    settings = data.appSettings,
                    signedInEmail = email,
                    isBusy = isBusy,
                    onLoginSubmit = { u, p -> viewModel.loginAsStudent(u, p) },
                    onSignOut = performSignOut,
                    onBackToAdmin = { previewStudentLogin = false }
                )
            } else {
                when (val s = sessionState) {
                    SessionUiState.Loading -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                CircularProgressIndicator(color = DscGold)
                                Text("Loading DSC — Dheeraj Sir Coaching...", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    is SessionUiState.OwnerActive -> {
                        StaffAdminPortalHost(
                            isOwner = true,
                            actorName = s.displayName,
                            data = data,
                            bulkState = bulkState,
                            lastCreatedCredential = lastCreatedCred,
                            isBusy = isBusy,
                            viewModel = viewModel,
                            onPreviewStudentPortal = { previewStudentLogin = true },
                            onSignOut = performSignOut
                        )
                    }

                    is SessionUiState.TeacherActive -> {
                        StaffAdminPortalHost(
                            isOwner = false,
                            actorName = s.teacher.fullName,
                            data = data,
                            bulkState = bulkState,
                            lastCreatedCredential = lastCreatedCred,
                            isBusy = isBusy,
                            viewModel = viewModel,
                            onPreviewStudentPortal = {},
                            onSignOut = performSignOut
                        )
                    }

                    is SessionUiState.StudentForcePasswordChange -> {
                        ForceChangePasswordScreen(
                            student = s.student,
                            isForcedFirstLogin = true,
                            isBusy = isBusy,
                            onSubmitNewPassword = { p1, p2 ->
                                viewModel.completePasswordChange(s.student, p1, p2)
                            }
                        )
                    }

                    is SessionUiState.StudentActive -> {
                        StudentPortalHost(
                            student = s.student,
                            data = data,
                            viewModel = viewModel,
                            isBusy = isBusy,
                            onSignOut = performSignOut
                        )
                    }

                    is SessionUiState.Suspended -> {
                        SuspendedAccountScreen(reason = s.reason, onSignOut = performSignOut)
                    }

                    SessionUiState.NeedsStudentLogin -> {
                        StudentCredentialLoginScreen(
                            settings = data.appSettings,
                            signedInEmail = email,
                            isBusy = isBusy,
                            onLoginSubmit = { u, p -> viewModel.loginAsStudent(u, p) },
                            onSignOut = performSignOut
                        )
                    }

                    is SessionUiState.Error -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Text("Connection Issue", style = MaterialTheme.typography.titleLarge)
                                Text(s.message, style = MaterialTheme.typography.bodyMedium)
                                Button(onClick = { viewModel.refreshSession() }) {
                                    Text("Retry")
                                }
                                Button(onClick = performSignOut) {
                                    Text("Sign Out")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
