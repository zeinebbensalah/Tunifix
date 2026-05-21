package com.tunifix.app.presentation.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.tunifix.app.data.model.TunifixUser
import com.tunifix.app.data.model.UserRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

// ─────────────────────────────────────────────────────────────
// VIEWMODEL
// ─────────────────────────────────────────────────────────────

class ProfileViewModel : ViewModel() {

    private val firestore = Firebase.firestore
    private val auth = Firebase.auth

    // Current user profile
    private val _profile = MutableStateFlow<TunifixUser?>(null)
    val profile: StateFlow<TunifixUser?> = _profile

    // Leaderboard users
    private val _leaderboard = MutableStateFlow<List<TunifixUser>>(emptyList())
    val leaderboard: StateFlow<List<TunifixUser>> = _leaderboard

    // Loading state
    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    // Error message
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    init {
        loadProfile()
        loadLeaderboard()
    }

    // ─────────────────────────────────────────────────────────
    // LOAD USER PROFILE
    // ─────────────────────────────────────────────────────────

    fun loadProfile() {

        viewModelScope.launch {

            try {

                val uid = auth.currentUser?.uid

                if (uid == null) {
                    _error.value = "User not logged in"
                    return@launch
                }

                val snapshot = firestore
                    .collection("users")
                    .document(uid)
                    .get()
                    .await()

                if (snapshot.exists()) {
                    _profile.value = snapshot.toTunifixUser()
                }

            } catch (e: Exception) {

                _error.value =
                    e.message ?: "Failed to load profile"
            }
        }
    }

    // ─────────────────────────────────────────────────────────
    // LOAD LEADERBOARD
    // ─────────────────────────────────────────────────────────

    fun loadLeaderboard() {

        viewModelScope.launch {

            _loading.value = true
            _error.value = null

            try {

                val result = firestore
                    .collection("users")
                    .orderBy("points", Query.Direction.DESCENDING)
                    .limit(20)
                    .get()
                    .await()

                _leaderboard.value =
                    result.documents.mapNotNull {
                        it.toTunifixUser()
                    }

            } catch (e: Exception) {

                _error.value =
                    e.message ?: "Failed to load leaderboard"

            } finally {

                _loading.value = false
            }
        }
    }

    // ─────────────────────────────────────────────────────────
    // LOGOUT
    // ─────────────────────────────────────────────────────────

    fun logout() {
        auth.signOut()
    }
}

// ─────────────────────────────────────────────────────────────
// FIRESTORE → USER MAPPER
// ─────────────────────────────────────────────────────────────

private fun com.google.firebase.firestore.DocumentSnapshot.toTunifixUser(): TunifixUser {

    return TunifixUser(

        uid = getString("uid") ?: id,

        displayName =
            getString("displayName")
                ?: getString("email")
                    ?.substringBefore("@")
                ?: "User",

        email = getString("email") ?: "",

        points =
            getLong("points")
                ?.toInt()
                ?: 0,

        reportCount =
            getLong("reportCount")
                ?.toInt()
                ?: 0,

        role = try {

            UserRole.valueOf(
                getString("role") ?: "CITIZEN"
            )

        } catch (_: Exception) {

            UserRole.CITIZEN
        },

        watchedAreas =
            get("watchedAreas") as? List<String>
                ?: emptyList(),

        fcmToken =
            getString("fcmToken") ?: ""
    )
}

// ─────────────────────────────────────────────────────────────
// MAIN SCREEN
// ─────────────────────────────────────────────────────────────

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = viewModel(),
    onLogout: () -> Unit = {}
) {

    val profile by viewModel.profile.collectAsState()
    val leaderboard by viewModel.leaderboard.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val error by viewModel.error.collectAsState()

    val authUser = Firebase.auth.currentUser

    var selectedTab by remember {
        mutableIntStateOf(0)
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {

        // ─────────────────────────────────────────────────────
        // HEADER
        // ─────────────────────────────────────────────────────

        ProfileHeader(
            profile = profile,
            authUser = authUser,
            onLogout = {
                viewModel.logout()
                onLogout()
            }
        )

        // ─────────────────────────────────────────────────────
        // TABS
        // ─────────────────────────────────────────────────────

        TabRow(
            selectedTabIndex = selectedTab
        ) {

            Tab(
                selected = selectedTab == 0,
                onClick = {
                    selectedTab = 0
                },
                text = {
                    Text("Profile")
                }
            )

            Tab(
                selected = selectedTab == 1,
                onClick = {
                    selectedTab = 1
                    viewModel.loadLeaderboard()
                },
                text = {
                    Text("Leaderboard")
                }
            )
        }

        // ─────────────────────────────────────────────────────
        // CONTENT
        // ─────────────────────────────────────────────────────

        when (selectedTab) {

            0 -> {
                ProfileTab(
                    profile = profile,
                    authUser = authUser
                )
            }

            1 -> {
                LeaderboardTab(
                    leaderboard = leaderboard,
                    loading = loading,
                    error = error,
                    onRetry = {
                        viewModel.loadLeaderboard()
                    }
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
// HEADER
// ─────────────────────────────────────────────────────────────

@Composable
private fun ProfileHeader(
    profile: TunifixUser?,
    authUser: FirebaseUser?,
    onLogout: () -> Unit
) {

    val displayName =
        profile?.displayName
            ?: authUser?.displayName
            ?: authUser?.email
                ?.substringBefore("@")
            ?: "Guest"

    val email =
        profile?.email
            ?: authUser?.email
            ?: ""

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),

            verticalAlignment = Alignment.CenterVertically
        ) {

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleLarge
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = email,
                    style = MaterialTheme.typography.bodySmall
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text =
                        "${profile?.points ?: 0} pts • " +
                                "${profile?.reportCount ?: 0} reports",

                    style = MaterialTheme.typography.bodySmall
                )
            }

            IconButton(
                onClick = onLogout
            ) {

                Icon(
                    imageVector = Icons.Default.ExitToApp,
                    contentDescription = "Logout"
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
// PROFILE TAB
// ─────────────────────────────────────────────────────────────

@Composable
private fun ProfileTab(
    profile: TunifixUser?,
    authUser: FirebaseUser?
) {

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),

        verticalArrangement =
            Arrangement.spacedBy(12.dp)
    ) {

        item {

            Text(
                text = "Account Information",
                style = MaterialTheme.typography.titleMedium
            )
        }

        item {

            ProfileRow(
                label = "Display Name",
                value =
                    profile?.displayName
                        ?: authUser?.displayName
                        ?: "Unknown"
            )
        }

        item {

            ProfileRow(
                label = "Email",
                value =
                    profile?.email
                        ?: authUser?.email
                        ?: "Unknown"
            )
        }

        item {

            ProfileRow(
                label = "Role",
                value =
                    profile?.role?.name
                        ?: "CITIZEN"
            )
        }

        item {

            Divider()
        }

        item {

            Text(
                text = "Statistics",
                style = MaterialTheme.typography.titleMedium
            )
        }

        item {

            ProfileRow(
                label = "Points",
                value =
                    (profile?.points ?: 0).toString()
            )
        }

        item {

            ProfileRow(
                label = "Reports",
                value =
                    (profile?.reportCount ?: 0).toString()
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────
// PROFILE ROW
// ─────────────────────────────────────────────────────────────

@Composable
private fun ProfileRow(
    label: String,
    value: String
) {

    Row(
        modifier = Modifier.fillMaxWidth(),

        horizontalArrangement =
            Arrangement.SpaceBetween
    ) {

        Text(
            text = label
        )

        Text(
            text = value
        )
    }
}

// ─────────────────────────────────────────────────────────────
// LEADERBOARD TAB
// ─────────────────────────────────────────────────────────────

@Composable
private fun LeaderboardTab(
    leaderboard: List<TunifixUser>,
    loading: Boolean,
    error: String?,
    onRetry: () -> Unit
) {

    Box(
        modifier = Modifier.fillMaxSize()
    ) {

        when {

            loading -> {

                CircularProgressIndicator(
                    modifier =
                        Modifier.align(Alignment.Center)
                )
            }

            error != null -> {

                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),

                    horizontalAlignment =
                        Alignment.CenterHorizontally
                ) {

                    Text(
                        text = error,
                        color =
                            MaterialTheme.colorScheme.error
                    )

                    Spacer(
                        modifier = Modifier.height(12.dp)
                    )

                    Button(
                        onClick = onRetry
                    ) {

                        Text("Retry")
                    }
                }
            }

            leaderboard.isEmpty() -> {

                Text(
                    text = "No leaderboard data yet",
                    modifier =
                        Modifier.align(Alignment.Center)
                )
            }

            else -> {

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),

                    contentPadding =
                        PaddingValues(16.dp),

                    verticalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {

                    itemsIndexed(leaderboard) { index, user ->

                        Card(
                            modifier =
                                Modifier.fillMaxWidth()
                        ) {

                            Row(
                                modifier =
                                    Modifier.padding(16.dp),

                                verticalAlignment =
                                    Alignment.CenterVertically
                            ) {

                                Text(
                                    text = "#${index + 1}",

                                    style =
                                        MaterialTheme
                                            .typography
                                            .titleLarge,

                                    modifier =
                                        Modifier.width(48.dp)
                                )

                                Column(
                                    modifier =
                                        Modifier.weight(1f)
                                ) {

                                    Text(
                                        text =
                                            user.displayName,

                                        style =
                                            MaterialTheme
                                                .typography
                                                .titleMedium
                                    )

                                    Text(
                                        text =
                                            "Reports: ${user.reportCount}",

                                        style =
                                            MaterialTheme
                                                .typography
                                                .bodySmall
                                    )
                                }

                                Text(
                                    text =
                                        "${user.points} pts",

                                    style =
                                        MaterialTheme
                                            .typography
                                            .titleMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}