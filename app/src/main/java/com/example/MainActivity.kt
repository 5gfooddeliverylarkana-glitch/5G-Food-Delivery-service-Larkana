package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.model.AppPanel
import com.example.data.remote.DeliveryRepository
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BrandedPortalHeader
import com.example.ui.screens.CustomerPanelScreen
import com.example.ui.screens.RiderPanelScreen
import com.example.ui.theme.BrandBlack
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.FiveGDeliveryTheme
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.CustomerViewModel
import com.example.viewmodel.RiderViewModel
import com.example.viewmodel.SessionViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FiveGDeliveryTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val auth = Firebase.auth
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedPortal(
                currentUserId = uid,
                userEmail = user.email.orEmpty(),
                displayName = user.displayName.orEmpty(),
                onSignOut = { signOut(credentialManager, scope) }
            )
        }
    }
}

@Composable
private fun AuthenticatedPortal(
    currentUserId: String,
    userEmail: String,
    displayName: String,
    onSignOut: () -> Unit,
) {
    val sessionViewModel: SessionViewModel = viewModel(
        key = "session_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                SessionViewModel(DeliveryRepository(db, Firebase.auth), currentUserId)
            }
        }
    )

    val accessState by sessionViewModel.accessState.collectAsStateWithLifecycle()

    if (accessState.selectedPanel != AppPanel.CUSTOMER) {
        BackHandler { sessionViewModel.selectPanel(AppPanel.CUSTOMER) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandBlack)
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
    ) {
        BrandedPortalHeader(
            userEmail = userEmail,
            availablePanels = accessState.availablePanels,
            selectedPanel = accessState.selectedPanel,
            onSelectPanel = { sessionViewModel.selectPanel(it) },
            onSignOut = onSignOut
        )

        if (accessState.isChecking) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = BrandOrange)
            }
        } else {
            when (accessState.selectedPanel) {
                AppPanel.CUSTOMER -> {
                    val customerVm: CustomerViewModel = viewModel(
                        key = "cust_$currentUserId",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                CustomerViewModel(DeliveryRepository(db, Firebase.auth), currentUserId)
                            }
                        }
                    )
                    CustomerPanelScreen(
                        viewModel = customerVm,
                        defaultCustomerName = displayName,
                        modifier = Modifier.weight(1f)
                    )
                }

                AppPanel.RIDER -> {
                    val riderVm: RiderViewModel = viewModel(
                        key = "rider_$currentUserId",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                RiderViewModel(DeliveryRepository(db, Firebase.auth), currentUserId)
                            }
                        }
                    )
                    RiderPanelScreen(
                        viewModel = riderVm,
                        modifier = Modifier.weight(1f)
                    )
                }

                AppPanel.ADMIN -> {
                    val adminVm: AdminViewModel = viewModel(
                        key = "admin_$currentUserId",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                AdminViewModel(DeliveryRepository(db, Firebase.auth), currentUserId)
                            }
                        }
                    )
                    AdminPanelScreen(
                        viewModel = adminVm,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
