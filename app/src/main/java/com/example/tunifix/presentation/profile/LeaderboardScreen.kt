package com.tunifix.app.presentation.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.tunifix.app.data.model.TunifixUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class LeaderboardViewModel : ViewModel() {
    private val _users = MutableStateFlow<List<TunifixUser>>(emptyList())
    val users: StateFlow<List<TunifixUser>> = _users

    init {
        viewModelScope.launch {
            val result = Firebase.firestore.collection("users")
                .orderBy("points", Query.Direction.DESCENDING)
                .limit(10)
                .get().await()
                .toObjects(TunifixUser::class.java)
            _users.value = result
        }
    }
}

@Composable
fun LeaderboardScreen(viewModel: LeaderboardViewModel = viewModel()) {
    val users by viewModel.users.collectAsState()

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Leaderboard", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))
        LazyColumn {
            itemsIndexed(users) { index, user ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "#${index + 1}",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.width(48.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(user.displayName, style = MaterialTheme.typography.titleMedium)
                            Text("Reports: ${user.reportCount}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("${user.points} pts", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}