package com.campushub.ui.screens.admin

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campushub.data.remote.dto.UserDto
import com.campushub.ui.components.*

@Composable
fun AdminUsersScreen(
    navController: NavController,
    viewModel: AdminUsersViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<UserDto?>(null) }

    Scaffold(
        topBar = {
            CampusHubTopBar(
                title = "Manage Users",
                onBackClick = { navController.popBackStack() }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Add User")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            SearchInputBar(
                query = state.searchQuery,
                onQueryChange = viewModel::onSearchChange,
                placeholder = "Search users..."
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(null to "All", "student" to "Students", "instructor" to "Instructors", "admin" to "Admins").forEach { (role, label) ->
                    FilterChip(
                        selected = state.roleFilter == role,
                        onClick = { viewModel.onRoleFilter(role) },
                        label = { Text(label) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            when {
                state.isLoading -> LoadingIndicator()
                state.error != null -> ErrorMessage(state.error!!, onRetry = viewModel::load)
                state.users.isEmpty() -> EmptyState("No users found", "Try another filter.", Icons.Filled.People)
                else -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.users) { u ->
                            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(u.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        val facultyLine = listOfNotNull(u.facultyName, u.departmentName).joinToString(" - ")
                                        if (facultyLine.isNotBlank()) {
                                            Text(
                                                facultyLine,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        StatusBadge(text = u.role.uppercase())
                                    }
                                    IconButton(onClick = { editingUser = u }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit faculty")
                                    }
                                    IconButton(onClick = { viewModel.deleteUser(u.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingUser?.let { target ->
        var fId by remember(target.id) { mutableStateOf(target.facultyId) }
        var dId by remember(target.id) { mutableStateOf(target.departmentId) }
        val fac = state.faculties.firstOrNull { it.id == fId }
        val deps = fac?.departments ?: emptyList()

        AlertDialog(
            onDismissRequest = { editingUser = null },
            title = { Text("Faculty of ${target.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Faculty", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.faculties.forEach { f ->
                            FilterChip(
                                selected = fId == f.id,
                                onClick = {
                                    fId = f.id
                                    dId = null
                                },
                                label = { Text(f.name) }
                            )
                        }
                    }
                    if (deps.isNotEmpty()) {
                        Text("Department", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            deps.forEach { d ->
                                FilterChip(
                                    selected = dId == d.id,
                                    onClick = { dId = d.id },
                                    label = { Text(d.name) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateUserFaculty(target.id, fId, dId)
                    editingUser = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingUser = null }) { Text("Cancel") } }
        )
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var role by remember { mutableStateOf("student") }
        var studentId by remember { mutableStateOf("") }
        var facultyId by remember { mutableStateOf<Int?>(null) }
        var departmentId by remember { mutableStateOf<Int?>(null) }
        val selectedFaculty = state.faculties.firstOrNull { it.id == facultyId }
        val emailDomain = "@campus.edu.eg"
        val finalEmail = if (role == "student") studentId.trim() + emailDomain else email.trim()

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Create User") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true)
                    if (role != "student") {
                        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true)
                    }
                    OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("student", "instructor", "admin").forEach { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r) })
                        }
                    }
                    if (role == "student") {
                        OutlinedTextField(value = studentId, onValueChange = { studentId = it }, label = { Text("Student ID") }, singleLine = true)
                        Text(
                            text = "Email: " + (if (studentId.isBlank()) "..." + emailDomain else finalEmail),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (state.faculties.isNotEmpty()) {
                        Text("Faculty", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            state.faculties.forEach { f ->
                                FilterChip(
                                    selected = facultyId == f.id,
                                    onClick = {
                                        facultyId = f.id
                                        departmentId = null
                                    },
                                    label = { Text(f.name) }
                                )
                            }
                        }
                    }

                    val deps = selectedFaculty?.departments ?: emptyList()
                    if (deps.isNotEmpty()) {
                        Text("Department", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            deps.forEach { d ->
                                FilterChip(
                                    selected = departmentId == d.id,
                                    onClick = { departmentId = d.id },
                                    label = { Text(d.name) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank() && finalEmail.isNotBlank() && password.length >= 6) {
                            viewModel.createUser(name, finalEmail, password, role, studentId, facultyId, departmentId)
                            showAddDialog = false
                        }
                    }
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}