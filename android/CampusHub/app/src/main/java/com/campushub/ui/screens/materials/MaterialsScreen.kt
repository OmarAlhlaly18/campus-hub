package com.campushub.ui.screens.materials

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campushub.BuildConfig
import com.campushub.data.remote.dto.CreateMaterialLinkRequest
import com.campushub.data.remote.dto.MaterialDto
import com.campushub.data.repository.AuthRepository
import com.campushub.data.repository.MaterialRepository
import com.campushub.ui.components.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

import android.content.Context
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.campushub.CampusHubApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

// Same types the backend allow-list accepts, so the picker cannot hand us a file the server rejects.
private val PICK_MIME_TYPES = arrayOf(
    "application/pdf",
    "application/msword",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "application/vnd.ms-powerpoint",
    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
    "application/vnd.ms-excel",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "text/plain",
    "application/zip",
    "image/*"
)
data class MaterialsUiState(
    val token: String? = null,
    val isLoading: Boolean = true,
    val error: String? = null,
    val materials: List<MaterialDto> = emptyList(),
    val userRole: String = "student",
    val isUploading: Boolean = false
)

class MaterialsViewModel : ViewModel() {
    private val repo = MaterialRepository()
    private val authRepo = AuthRepository()

    private val _uiState = MutableStateFlow(MaterialsUiState())
    val uiState: StateFlow<MaterialsUiState> = _uiState.asStateFlow()

    fun load(courseId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val role = authRepo.getUserRole().firstOrNull() ?: "student"
            val token = authRepo.getToken().firstOrNull()
            _uiState.update { it.copy(userRole = role, token = token) }
            repo.getCourseMaterials(courseId).fold(
                onSuccess = { resp -> _uiState.update { it.copy(isLoading = false, materials = resp.materials) } },
                onFailure = { err -> _uiState.update { it.copy(isLoading = false, error = err.message ?: "Failed to load materials") } }
            )
        }
    }

    fun addLink(courseId: Int, title: String, description: String, url: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUploading = true) }
            repo.createMaterialLink(
                CreateMaterialLinkRequest(
                    courseId = courseId,
                    title = title.trim(),
                    description = description.takeIf { it.isNotBlank() },
                    fileUrl = url.trim(),
                    fileType = url.trim().substringAfterLast('.', "").lowercase()
                        .takeIf { it in setOf("pdf", "doc", "docx", "ppt", "pptx", "xls", "xlsx", "zip") } ?: "other"
                )
            ).onSuccess {
                _uiState.update { it.copy(isUploading = false) }
                load(courseId)
            }.onFailure { err ->
                _uiState.update { it.copy(isUploading = false, error = err.message) }
            }
        }
    }
    fun uploadFile(courseId: Int, uri: Uri, title: String, description: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUploading = true, error = null) }
            val app = CampusHubApp.instance
            // The picker gives a content:// Uri, not a File: copy it into the app cache first.
            val file = withContext(Dispatchers.IO) {
                runCatching {
                    val temp = File(app.cacheDir, queryDisplayName(app, uri))
                    val input = app.contentResolver.openInputStream(uri) ?: error("Cannot open the selected file")
                    input.use { source ->
                        temp.outputStream().use { target -> source.copyTo(target) }
                    }
                    temp
                }.getOrNull()
            }
            if (file == null) {
                _uiState.update { it.copy(isUploading = false, error = "Could not read the selected file") }
                return@launch
            }
            repo.uploadMaterial(file, courseId, title.trim(), description.takeIf { it.isNotBlank() })
                .onSuccess {
                    file.delete()
                    _uiState.update { it.copy(isUploading = false) }
                    load(courseId)
                }
                .onFailure { err ->
                    file.delete()
                    _uiState.update { it.copy(isUploading = false, error = err.message ?: "Upload failed") }
                }
        }
    }

    fun deleteMaterial(courseId: Int, id: Int) {
        viewModelScope.launch {
            repo.deleteMaterial(id).onSuccess { load(courseId) }
        }
    }
}

@Composable
fun MaterialsScreen(
    courseId: Int,
    navController: NavController,
    viewModel: MaterialsViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }

    LaunchedEffect(courseId) {
        viewModel.load(courseId)
    }

    Scaffold(
        topBar = {
            CampusHubTopBar(
                title = "Course Materials",
                onBackClick = { navController.popBackStack() }
            )
        },
        floatingActionButton = {
            if (state.userRole in listOf("instructor", "admin")) {
                FloatingActionButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Material")
                }
            }
        }
    ) { padding ->
        when {
            state.isLoading || state.isUploading -> LoadingIndicator(Modifier.padding(padding))
            state.error != null -> ErrorMessage(state.error!!, onRetry = { viewModel.load(courseId) }, modifier = Modifier.padding(padding))
            state.materials.isEmpty() -> EmptyState(
                title = "No materials yet",
                subtitle = "Course materials uploaded by the instructor will appear here.",
                icon = Icons.Filled.FolderOpen,
                modifier = Modifier.padding(padding)
            )
            else -> {
                LazyColumn(
                    modifier = Modifier.padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.materials) { mat ->
                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mat.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    if (!mat.description.isNullOrBlank()) {
                                        Text(mat.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    StatusBadge(text = mat.fileType.uppercase())
                                }
                                IconButton(
                                    onClick = {
                                        val root = BuildConfig.BASE_URL.removeSuffix("/api/")
                                        val targetUrl = if (mat.fileUrl.startsWith("http")) mat.fileUrl
                                        else "$root/api/materials/download/${mat.id}?token=${state.token.orEmpty()}"
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
                                        runCatching { context.startActivity(intent) }
                                    }
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = "Open/Download")
                                }
                                if (state.userRole in listOf("instructor", "admin")) {
                                    IconButton(onClick = { viewModel.deleteMaterial(courseId, mat.id) }) {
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

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        var pickedUri by remember { mutableStateOf<Uri?>(null) }
        var pickedName by remember { mutableStateOf<String?>(null) }

        val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                pickedUri = uri
                pickedName = queryDisplayName(context, uri)
            }
        }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Course Material") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") })
                    OutlinedButton(
                        onClick = { pickFile.launch(PICK_MIME_TYPES) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(pickedName ?: "Choose file from device", maxLines = 1)
                    }
                    Text(
                        "A picked file is uploaded to the server (max 10 MB). A link is saved as a resource URL instead.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Resource URL") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank() && (pickedUri != null || url.isNotBlank()),
                    onClick = {
                        val fileUri = pickedUri
                        if (fileUri != null) {
                            viewModel.uploadFile(courseId, fileUri, title, description)
                        } else {
                            viewModel.addLink(courseId, title, description, url)
                        }
                        showAddDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}
// Reads the real file name (with its extension) from the content:// Uri the picker returned.
private fun queryDisplayName(context: Context, uri: Uri): String {
    var name = uri.lastPathSegment ?: "upload"
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (index >= 0 && cursor.moveToFirst()) name = cursor.getString(index)
    }
    return name.substringAfterLast('/')
}