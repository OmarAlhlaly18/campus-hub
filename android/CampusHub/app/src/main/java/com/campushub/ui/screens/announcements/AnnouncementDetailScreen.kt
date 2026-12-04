package com.campushub.ui.screens.announcements

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campushub.ui.components.*

@Composable
fun AnnouncementDetailScreen(
    announcementId: Int,
    navController: NavController,
    viewModel: AnnouncementDetailViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(announcementId) {
        viewModel.load(announcementId)
    }

    LaunchedEffect(state.isDeleted) {
        if (state.isDeleted) navController.popBackStack()
    }

    Scaffold(
        topBar = {
            CampusHubTopBar(
                title = "Announcement",
                onBackClick = { navController.popBackStack() },
                actions = {
                    if (state.canDelete) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete")
                        }
                    }
                }
            )
        }
    ) { padding ->
        when {
            state.isLoading -> LoadingIndicator(Modifier.padding(padding))
            state.error != null -> ErrorMessage(state.error!!, onRetry = { viewModel.load(announcementId) }, modifier = Modifier.padding(padding))
            state.announcement != null -> {
                val ann = state.announcement!!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusBadge(text = ann.priority.uppercase())
                        ann.courseCode?.let { StatusBadge(text = it) }
                        ann.facultyName?.let { StatusBadge(text = it) }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = ann.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(ann.authorName ?: "University Staff", style = MaterialTheme.typography.titleMedium)
                            Text(ann.createdAt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
                    Text(
                        text = ann.content,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }

    if (showDeleteDialog) {
        ConfirmDialog(
            title = "Delete Announcement",
            message = "Are you sure you want to delete this announcement?",
            confirmText = "Delete",
            onConfirm = {
                showDeleteDialog = false
                viewModel.delete(announcementId)
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}
