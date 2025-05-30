package com.example.traveltour.ui.screen.admin

import android.util.Log
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import coil.compose.rememberAsyncImagePainter
import com.example.traveltour.R
import com.example.traveltour.data.model.User
import com.example.traveltour.data.repository.UserRepository
import kotlinx.coroutines.launch

class UserViewModel : ViewModel() {
    private val userRepository = UserRepository()
    var users by mutableStateOf<List<User>>(emptyList())
    var isLoading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)
    var deletingUsers by mutableStateOf(setOf<String>())

    init {
        refresh()
    }

    fun refresh() = viewModelScope.launch {
        isLoading = true
        try {
            users = userRepository.getAllUsers()
            error = null
        } catch (e: Exception) {
            error = "Error refreshing user list: ${e.message}"
            Log.e("UserViewModel", "Failed to load users", e)
        } finally {
            isLoading = false
        }
    }

    fun updateUser(user: User) = viewModelScope.launch {
        try {
            userRepository.updateUser(user)
            refresh()
        } catch (e: Exception) {
            error = "User update error: ${e.message}"
            Log.e("UserViewModel", "Failed to update user", e)
        }
    }

    fun deleteUser(userId: String) = viewModelScope.launch {
        deletingUsers = deletingUsers + userId
        try {
            userRepository.deleteUser(userId)
            refresh()
        } catch (e: Exception) {
            error = "Error deleting user: ${e.message}"
            Log.e("UserViewModel", "Failed to delete user", e)
        } finally {
            deletingUsers = deletingUsers - userId
        }
    }

    fun updateUserRole(userId: String, isAdmin: Boolean) = viewModelScope.launch {
        try {
            userRepository.updateUserRole(userId, isAdmin)
            refresh()
        } catch (e: Exception) {
            error = "Error updating user role: ${e.message}"
            Log.e("UserViewModel", "Failed to update user role", e)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserManagerScreen(navController: NavHostController, viewModel: UserViewModel = viewModel()) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val users by remember { derivedStateOf { viewModel.users } }
    val isLoading by remember { derivedStateOf { viewModel.isLoading } }
    val error by remember { derivedStateOf { viewModel.error } }
    var searchQuery by remember { mutableStateOf("") }
    var showEditDialog by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<User?>(null) }
    var formName by remember { mutableStateOf(TextFieldValue("")) }
    var formPhone by remember { mutableStateOf(TextFieldValue("")) }
    var formEmail by remember { mutableStateOf(TextFieldValue("")) }
    var submitting by remember { mutableStateOf(false) }
    // New state for delete confirmation
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var userToDelete by remember { mutableStateOf<User?>(null) }

    LaunchedEffect(error) {
        if (error != null) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(error!!)
                viewModel.error = null
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("User Management", style = MaterialTheme.typography.titleLarge) },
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
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            )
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
                    selected = true,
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
                    selected = false,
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
                    SearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        onSearch = { /* No action needed as filtering is direct */ },
                        active = false,
                        onActiveChange = { /* No expansion for SearchBar */ },
                        placeholder = { Text("Search by name or ID") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        // No expanded content needed
                    }

                    val filtered = users.filter {
                        it.id.contains(searchQuery, ignoreCase = true) ||
                                it.name.contains(searchQuery, ignoreCase = true)
                    }
                    if (filtered.isEmpty()) {
                        Text(
                            text = stringResource(R.string.no_account),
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
                            itemsIndexed(filtered) { index, user ->
                                val animatedAlpha by animateFloatAsState(
                                    targetValue = 1f,
                                    animationSpec = tween(
                                        durationMillis = 300,
                                        delayMillis = index * 50
                                    )
                                )
                                UserCard(
                                    user = user,
                                    isDeleting = viewModel.deletingUsers.contains(user.id),
                                    onEdit = {
                                        editingUser = user
                                        formName = TextFieldValue(user.name)
                                        formPhone = TextFieldValue(user.phone)
                                        formEmail = TextFieldValue(user.email)
                                        showEditDialog = true
                                    },
                                    onDelete = {
                                        userToDelete = user
                                        showDeleteConfirm = true
                                    },
                                    onToggleRole = {
                                        viewModel.updateUserRole(user.id, user.role != "admin")
                                    },
                                    modifier = Modifier.graphicsLayer { alpha = animatedAlpha }
                                )
                            }
                        }
                    }
                }
            }

            if (showEditDialog && editingUser != null) {
                val user = editingUser!!
                AlertDialog(
                    onDismissRequest = {
                        if (!submitting) showEditDialog = false
                        else coroutineScope.launch {
                            snackbarHostState.showSnackbar("Processing, please wait...")
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                if (formName.text.isBlank() || formPhone.text.isBlank() || formEmail.text.isBlank()) {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Please fill in all information")
                                    }
                                    return@TextButton
                                }

                                submitting = true
                                viewModel.updateUser(
                                    user.copy(
                                        name = formName.text,
                                        phone = formPhone.text,
                                        email = formEmail.text
                                    )
                                )
                                submitting = false
                                showEditDialog = false
                            },
                            enabled = !submitting
                        ) {
                            if (submitting) {
                                CircularProgressIndicator(Modifier.size(20.dp))
                            } else {
                                Text("Save")
                            }
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { if (!submitting) showEditDialog = false }) {
                            Text("Cancel")
                        }
                    },
                    title = { Text("Edit user", style = MaterialTheme.typography.titleMedium) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = formName,
                                onValueChange = { formName = it },
                                label = { Text("Name") },
                                modifier = Modifier.fillMaxWidth(),
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) }
                            )
                            OutlinedTextField(
                                value = formPhone,
                                onValueChange = { formPhone = it },
                                label = { Text("Phone") },
                                modifier = Modifier.fillMaxWidth(),
                                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) }
                            )
                            OutlinedTextField(
                                value = formEmail,
                                onValueChange = { formEmail = it },
                                label = { Text("Email") },
                                modifier = Modifier.fillMaxWidth(),
                                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) }
                            )
                        }
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                )
            }

            // Delete confirmation dialog
            if (showDeleteConfirm && userToDelete != null) {
                AlertDialog(
                    onDismissRequest = { showDeleteConfirm = false },
                    title = { Text("Confirm Delete") },
                    text = { Text("Are you sure you want to delete this user?") },
                    confirmButton = {
                        TextButton(onClick = {
                            showDeleteConfirm = false
                            viewModel.deleteUser(userToDelete!!.id)
                            userToDelete = null
                        }) {
                            Text("Yes")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirm = false }) {
                            Text("No")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun UserCard(
    user: User,
    isDeleting: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleRole: () -> Unit,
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
                        Color(0xFF6200EE),
                        Color(0xFFBB86FC)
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
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (user.avatarUrl.isNotBlank()) {
                    Image(
                        painter = rememberAsyncImagePainter(user.avatarUrl),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(8.dp),
                        tint = Color.White
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column {
                    Text(
                        user.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                    Text(
                        user.email,
                        style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.8f))
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Role: ${user.role}",
                    style = MaterialTheme.typography.bodySmall.copy(color = Color.White),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (user.role == "admin") Color(0xFF03DAC5) else Color(0xFFFF5722))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .clickable { onToggleRole() }
                )

                Row {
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
}