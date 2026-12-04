package com.campushub.ui.screens.notifications

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campushub.data.remote.dto.NotificationDto
import com.campushub.data.repository.NotificationRepository
import com.campushub.ui.components.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class NotificationsUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val notifications: List<NotificationDto> = emptyList()
)

class NotificationsViewModel : ViewModel() {
    private val repo = NotificationRepository()
    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repo.getNotifications().fold(
                onSuccess = { resp -> _uiState.update { it.copy(isLoading = false, notifications = resp.notifications) } },
                onFailure = { err -> _uiState.update { it.copy(isLoading = false, error = err.message ?: "Failed to load") } }
            )
        }
    }

    fun markRead(id: Int) {
        viewModelScope.launch {
            repo.markAsRead(id).onSuccess { load() }
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            repo.markAllAsRead().onSuccess { load() }
        }
    }
}

@Composable
fun NotificationsScreen(
    navController: NavController,
    viewModel: NotificationsViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            CampusHubTopBar(
                title = "Notifications",
                onBackClick = { navController.popBackStack() },
                actions = {
                    IconButton(onClick = viewModel::markAllRead) {
                        Icon(Icons.Filled.DoneAll, contentDescription = "Mark All Read")
                    }
                }
            )
        }
    ) { padding ->
        when {
            state.isLoading -> LoadingIndicator(Modifier.padding(padding))
            state.error != null -> ErrorMessage(state.error!!, onRetry = viewModel::load, modifier = Modifier.padding(padding))
            state.notifications.isEmpty() -> EmptyState(
                title = "No notifications",
                subtitle = "You're all caught up!",
                icon = Icons.Filled.NotificationsNone,
                modifier = Modifier.padding(padding)
            )
            else -> {
                LazyColumn(
                    modifier = Modifier.padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.notifications) { item ->
                        ElevatedCard(
                            colors = if (item.isRead == 0) {
                                CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                            } else CardDefaults.elevatedCardColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.markRead(item.id) }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(item.message, style = MaterialTheme.typography.bodyMedium)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(item.createdAt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
