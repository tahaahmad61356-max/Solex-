package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.database.AppPreferences
import com.example.core.database.SolexFirestoreRepository
import com.example.core.database.UserPreferencesDataStore
import com.example.core.designsystem.SolexTheme
import com.example.core.telecom.RemoteTelecomGateway
import com.example.feature.auth.AuthScreen
import com.example.feature.auth.authStateFlow
import com.example.feature.onboarding.OnboardingScreen
import com.example.feature.splash.SplashScreen
import com.example.navigation.SolexAuthenticatedShell
import com.example.navigation.SolexViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SolexRootApp()
        }
    }
}

@Composable
private fun SolexRootApp() {
    val context = LocalContext.current
    val prefsDataStore = remember(context) { UserPreferencesDataStore(context) }
    val preferences by prefsDataStore.preferences.collectAsStateWithLifecycle(initialValue = AppPreferences())
    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var splashFinished by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    SolexTheme(darkTheme = preferences.darkTheme) {
        if (!splashFinished) {
            SplashScreen(onFinished = { splashFinished = true })
        } else {
            val user = currentUser
            if (user == null) {
                if (!preferences.onboardingCompleted) {
                    OnboardingScreen(
                        initialCountryIso = preferences.selectedCountryIso,
                        onComplete = { chosenIso ->
                            scope.launch {
                                prefsDataStore.setSelectedCountryIso(chosenIso)
                                prefsDataStore.setOnboardingCompleted(true)
                            }
                        }
                    )
                } else {
                    AuthScreen(onAuthSuccess = {})
                }
            } else {
                key(user.uid) {
                    val viewModel: SolexViewModel = viewModel(
                        key = user.uid,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY]) {
                                    "APPLICATION_KEY missing from CreationExtras"
                                }
                                val dbId = app.getString(R.string.firestore_database_id)
                                val db = FirebaseFirestore.getInstance(dbId)
                                val repo = SolexFirestoreRepository(db)
                                SolexViewModel(
                                    repository = repo,
                                    prefsDataStore = UserPreferencesDataStore(app),
                                    telecomGateway = RemoteTelecomGateway(),
                                    currentUserId = user.uid,
                                    userEmail = user.email.orEmpty(),
                                    userDisplayName = user.displayName.orEmpty()
                                )
                            }
                        }
                    )
                    SolexAuthenticatedShell(viewModel = viewModel)
                }
            }
        }
    }
}
