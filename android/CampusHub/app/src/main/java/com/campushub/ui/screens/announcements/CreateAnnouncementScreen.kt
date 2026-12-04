package com.campushub.ui.screens.announcements

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campushub.ui.components.CampusHubButton
import com.campushub.ui.components.CampusHubTopBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateAnnouncementScreen(
    navController: NavController,
    viewModel: CreateAnnouncementViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var courseExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(state.isCreated) {
        if (state.isCreated) navController.popBackStack()
    }

    Scaffold(
        topBar = {
            CampusHubTopBar(
                title = "New Announcement",
                onBackClick = { navController.popBackStack() }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = state.title,
                onValueChange = viewModel::onTitleChange,
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.content,
                onValueChange = viewModel::onContentChange,
                label = { Text("Content") },
                minLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            ExposedDropdownMenuBox(
                expanded = courseExpanded,
                onExpandedChange = { courseExpanded = !courseExpanded }
            ) {
                val selectedLabel = state.courses.find { it.id == state.selectedCourseId }?.let { "${it.code} - ${it.name}" } ?: "General (All)"
                OutlinedTextField(
                    value = selectedLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Course (Optional)") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = courseExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = courseExpanded, onDismissRequest = { courseExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("General (All)") },
                        onClick = { viewModel.onCourseChange(null); courseExpanded = false }
                    )
                    state.courses.forEach { course ->
                        DropdownMenuItem(
                            text = { Text("${course.code} - ${course.name}") },
                            onClick = { viewModel.onCourseChange(course.id); courseExpanded = false }
                        )
                    }
                }
            }

            Text("Priority", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("low", "normal", "high", "urgent").forEach { p ->
                    FilterChip(
                        selected = state.priority == p,
                        onClick = { viewModel.onPriorityChange(p) },
                        label = { Text(p.replaceFirstChar { it.uppercase() }) }
                    )
                }
            }

            if (state.error != null) {
                Text(state.error!!, color = MaterialTheme.colorScheme.error)
            }

            CampusHubButton(
                text = "Publish Announcement",
                onClick = viewModel::submit,
                isLoading = state.isLoading
            )
        }
    }
}
