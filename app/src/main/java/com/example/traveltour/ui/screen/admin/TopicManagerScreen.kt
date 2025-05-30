package com.example.traveltour.ui.screen.admin

import android.util.Log
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.traveltour.R
import com.example.traveltour.data.model.Topic
import com.example.traveltour.data.repository.TopicRepository
import com.example.traveltour.data.repository.TourRepository
import kotlinx.coroutines.launch
import java.util.UUID

class TopicViewModel : ViewModel() {
    private val repo = TopicRepository()
    var topics by mutableStateOf<List<Topic>>(emptyList())
    var isLoading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    init {
        refresh()
    }

    fun refresh(errorMessage: String = "Error loading topic list") = viewModelScope.launch {
        isLoading = true
        try {
            topics = repo.getAllTopics()
            error = null
        } catch (e: Exception) {
            error = "$errorMessage: ${e.message ?: "Unknown"}"
            topics = emptyList()
            Log.e("TopicViewModel", "Unable to load theme", e)
        } finally {
            isLoading = false
        }
    }

    fun addTopic(topic: Topic, errorMessage: String = "Error adding topic") = viewModelScope.launch {
        try {
            repo.addTopic(topic)
            refresh(errorMessage)
        } catch (e: Exception) {
            error = "$errorMessage: ${e.message ?: "Unknown"}"
            Log.e("TopicViewModel", "Unable to add topic", e)
        }
    }

    fun updateTopic(topic: Topic, errorMessage: String = "Error updating theme") = viewModelScope.launch {
        try {
            repo.updateTopic(topic)
            refresh(errorMessage)
        } catch (e: Exception) {
            error = "$errorMessage: ${e.message ?: "Unknown"}"
            Log.e("TopicViewModel", "Unable to update topic", e)
        }
    }

    fun deleteTopic(topicId: String, errorMessage: String = "Error deleting topic") = viewModelScope.launch {
        try {
            val tourRepo = TourRepository()
            val tours = tourRepo.getAllTours()
            val topic = repo.getTopicById(topicId)
            if (topic != null && tours.any { it.topicName == topic.name }) {
                error = "Cannot delete topic because tour is in use."
                return@launch
            }
            repo.deleteTopic(topicId)
            refresh(errorMessage)
        } catch (e: Exception) {
            error = "$errorMessage: ${e.message ?: "Unknown"}"
            Log.e("TopicViewModel", "Cannot delete topic", e)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicManagerScreen(navController: NavHostController, viewModel: TopicViewModel = viewModel()) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // State from ViewModel
    val topics by remember { derivedStateOf { viewModel.topics } }
    val isLoading by remember { derivedStateOf { viewModel.isLoading } }
    val error by remember { derivedStateOf { viewModel.error } }

    // Local state
    var searchQuery by remember { mutableStateOf("") }
    var deletingId by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var currentEdit by remember { mutableStateOf<Topic?>(null) }
    var formName by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) } // Thêm trạng thái xác nhận
    var topicToDelete by remember { mutableStateOf<Topic?>(null) } // Thêm chủ đề cần xóa

    // Hiển thị lỗi trong Snackbar
    LaunchedEffect(error) {
        if (error != null) {
            scope.launch {
                snackbarHostState.showSnackbar(error!!)
                viewModel.error = null
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.topic_manager_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Come back",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                actions = {
                    IconButton(onClick = { viewModel.refresh(context.getString(R.string.error_load_topics)) }) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    formName = ""
                    showAddDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.shadow(8.dp, RoundedCornerShape(16.dp))
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_topic))
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.Home, contentDescription = "Management") },
                    label = { Text("home") },
                    selected = false,
                    onClick = { navController.navigate("admin/TrangChu") }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.Person, contentDescription = "User Management") },
                    label = { Text("Users") },
                    selected = false,
                    onClick = { navController.navigate("admin/user_manager") }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.Bookmark, contentDescription = "Tour management") },
                    label = { Text("Tours") },
                    selected = false,
                    onClick = { navController.navigate("admin/tour_manager") }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.Category, contentDescription = "Topic Management") },
                    label = { Text("Topics") },
                    selected = true,
                    onClick = { navController.navigate("admin/topic_manager") }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.List, contentDescription = "Tour booking management") },
                    label = { Text("Bookings") },
                    selected = false,
                    onClick = { navController.navigate("admin/booking_manager") }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.Bookmarks, contentDescription = "Banner management") },
                    label = { Text("Banners") },
                    selected = false,
                    onClick = { navController.navigate("admin/banner_manager") }
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    )
                )
                .padding(padding)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text(stringResource(R.string.search_placeholder)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp)),
                        singleLine = true
                    )
                    val filtered = topics.filter {
                        it.id.contains(searchQuery, ignoreCase = true) ||
                                it.name.contains(searchQuery, ignoreCase = true)
                    }
                    if (filtered.isEmpty()) {
                        Text(
                            text = stringResource(R.string.no_topics_found),
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(filtered) { index, topic ->
                                val animatedAlpha by animateFloatAsState(
                                    targetValue = 1f,
                                    animationSpec = tween(
                                        durationMillis = 300,
                                        delayMillis = index * 50
                                    )
                                )
                                TopicCard(
                                    topic = topic,
                                    isDeleting = deletingId == topic.id,
                                    onEdit = {
                                        currentEdit = topic
                                        formName = topic.name
                                        showEditDialog = true
                                    },
                                    onDelete = {
                                        topicToDelete = topic
                                        showDeleteConfirm = true
                                    },
                                    modifier = Modifier.graphicsLayer { alpha = animatedAlpha }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Dialog thêm topic
        if (showAddDialog) {
            TopicDialog(
                title = stringResource(R.string.add_topic),
                formName = formName,
                onNameChange = { formName = it },
                submitting = submitting,
                onConfirm = {
                    if (formName.isBlank()) {
                        scope.launch {
                            snackbarHostState.showSnackbar(context.getString(R.string.error_empty_fields))
                        }
                        return@TopicDialog
                    }
                    if (formName.length > 50) {
                        scope.launch {
                            snackbarHostState.showSnackbar(context.getString(R.string.error_name_too_long))
                        }
                        return@TopicDialog
                    }
                    submitting = true
                    viewModel.addTopic(
                        Topic(
                            id = UUID.randomUUID().toString(),
                            name = formName
                        ),
                        context.getString(R.string.error_add_topic)
                    )
                    submitting = false
                    showAddDialog = false
                },
                onDismiss = { if (!submitting) showAddDialog = false },
                context = context
            )
        }

        // Dialog chỉnh sửa topic
        if (showEditDialog && currentEdit != null) {
            TopicDialog(
                title = stringResource(R.string.edit_topic),
                formName = formName,
                onNameChange = { formName = it },
                submitting = submitting,
                onConfirm = {
                    if (formName.isBlank()) {
                        scope.launch {
                            snackbarHostState.showSnackbar(context.getString(R.string.error_empty_fields))
                        }
                        return@TopicDialog
                    }
                    if (formName.length > 50) {
                        scope.launch {
                            snackbarHostState.showSnackbar(context.getString(R.string.error_name_too_long))
                        }
                        return@TopicDialog
                    }
                    submitting = true
                    viewModel.updateTopic(
                        currentEdit!!.copy(name = formName),
                        context.getString(R.string.error_update_topic)
                    )
                    submitting = false
                    showEditDialog = false
                },
                onDismiss = { if (!submitting) showEditDialog = false },
                context = context
            )
        }

        // Hộp thoại xác nhận xóa
        if (showDeleteConfirm && topicToDelete != null) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                title = { Text(stringResource(R.string.confirm_delete_title)) },
                text = { Text(stringResource(R.string.confirm_delete_message)) },
                confirmButton = {
                    TextButton(onClick = {
                        showDeleteConfirm = false
                        deletingId = topicToDelete!!.id
                        viewModel.deleteTopic(topicToDelete!!.id, context.getString(R.string.error_delete_topic))
                        deletingId = null
                        topicToDelete = null
                    }) {
                        Text(stringResource(R.string.yes))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) {
                        Text(stringResource(R.string.no))
                    }
                }
            )
        }
    }
}

@Composable
private fun TopicCard(
    topic: Topic,
    isDeleting: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.secondary
                    )
                )
            ),
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Text(
                text = topic.name,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 16.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = stringResource(R.string.edit),
                        tint = Color.White
                    )
                }
                IconButton(onClick = onDelete, enabled = !isDeleting) {
                    if (isDeleting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color.White
                        )
                    } else {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = stringResource(R.string.delete),
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopicDialog(
    title: String,
    formName: String,
    onNameChange: (String) -> Unit,
    submitting: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    context: android.content.Context
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !submitting
            ) {
                if (submitting) {
                    CircularProgressIndicator(Modifier.size(20.dp))
                } else {
                    Text(stringResource(if (title.contains("Add")) R.string.add else R.string.save))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !submitting) {
                Text(stringResource(R.string.cancel))
            }
        },
        title = {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = formName,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.name)) },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Category, contentDescription = null) }
                )
            }
        },
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
    )
}