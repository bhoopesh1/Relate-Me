package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.data.repository.FamilyRepository
import com.example.data.repository.LocalAppPreferences
import com.example.data.repository.UserPreferencesRepository
import com.example.domain.i18n.LanguageRegistry
import com.example.domain.model.ThemeMode
import com.example.ui.auth.GoogleSignInHelper
import com.example.ui.navigation.RelateYouAppShell
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.RelateYouTheme
import com.example.ui.viewmodel.RelateYouViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // Initialize Firebase & App Check before rendering UI
        configureAppCheck(this, intent)

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val prefsRepo = remember { UserPreferencesRepository(applicationContext) }
            val prefs by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = LocalAppPreferences())

            val darkTheme = when (prefs.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            val forceRtl = prefs.rtlPreviewEnabled || LanguageRegistry.isRtlLanguage(prefs.primaryLanguage)

            RelateYouTheme(
                palette = prefs.themePalette,
                darkTheme = darkTheme,
                forceRtl = forceRtl,
                dateFormat = prefs.dateFormat
            ) {
                val auth = remember { FirebaseAuth.getInstance() }
                val signInHelper = remember { GoogleSignInHelper(this) }
                val scope = rememberCoroutineScope()

                var currentUser by remember { mutableStateOf<FirebaseUser?>(auth.currentUser) }
                var isSigningIn by remember { mutableStateOf(false) }
                var authError by remember { mutableStateOf<String?>(null) }

                DisposableEffect(auth) {
                    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                        currentUser = firebaseAuth.currentUser
                    }
                    auth.addAuthStateListener(listener)
                    onDispose { auth.removeAuthStateListener(listener) }
                }

                // Attempt silent Credential Manager sign-in on launch only when not in Guest Mode
                LaunchedEffect(Unit) {
                    if (currentUser == null && !prefs.guestModeEnabled) {
                        signInHelper.attemptAutoSignIn().onSuccess { user ->
                            if (user != null) currentUser = user
                        }
                    }
                }

                fun launchGoogleSignIn(onError: (String) -> Unit = { authError = it }) {
                    scope.launch {
                        isSigningIn = true
                        authError = null
                        signInHelper.signInWithGoogle()
                            .onSuccess { user ->
                                prefsRepo.setGuestModeEnabled(false)
                                currentUser = user
                            }
                            .onFailure { err ->
                                onError(err.message ?: "Google Sign-In did not complete.")
                            }
                        isSigningIn = false
                    }
                }

                val activeUser = currentUser
                when {
                    activeUser != null -> {
                        // Scope ViewModel strictly per signed-in UID
                        key(activeUser.uid) {
                            val relateYouViewModel: RelateYouViewModel = viewModel(key = activeUser.uid)
                            LaunchedEffect(activeUser.uid) {
                                if (prefs.guestModeEnabled) {
                                    prefsRepo.setGuestModeEnabled(false)
                                }
                                relateYouViewModel.bootstrapForUser(activeUser)
                            }

                            RelateYouAppShell(
                                viewModel = relateYouViewModel,
                                onSignOut = {
                                    scope.launch {
                                        signInHelper.signOut()
                                        prefsRepo.setGuestModeEnabled(false)
                                        currentUser = null
                                    }
                                },
                                onRetryBootstrap = {
                                    relateYouViewModel.bootstrapForUser(activeUser)
                                }
                            )
                        }
                    }

                    prefs.guestModeEnabled -> {
                        // Local-only Guest Mode backed by Room (zero Firestore calls)
                        key(FamilyRepository.GUEST_UID) {
                            val guestViewModel: RelateYouViewModel = viewModel(key = FamilyRepository.GUEST_UID)
                            LaunchedEffect(Unit) {
                                guestViewModel.bootstrapGuestMode()
                            }

                            RelateYouAppShell(
                                viewModel = guestViewModel,
                                onSignOut = {
                                    scope.launch {
                                        prefsRepo.setGuestModeEnabled(false)
                                    }
                                },
                                onSignInToSync = {
                                    launchGoogleSignIn { msg ->
                                        guestViewModel.showBannerMessage(msg)
                                    }
                                },
                                onRetryBootstrap = {
                                    guestViewModel.bootstrapGuestMode()
                                }
                            )
                        }
                    }

                    else -> {
                        AuthScreen(
                            isSigningIn = isSigningIn,
                            errorMessage = authError,
                            onGoogleSignInClick = { launchGoogleSignIn() },
                            onContinueAsGuestClick = {
                                scope.launch {
                                    authError = null
                                    prefsRepo.setGuestModeEnabled(true)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
