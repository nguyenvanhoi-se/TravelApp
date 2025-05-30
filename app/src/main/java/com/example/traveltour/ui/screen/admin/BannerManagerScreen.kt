package com.example.traveltour.ui.screen.admin

import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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
import coil.compose.rememberAsyncImagePainter
import com.example.traveltour.R
import com.example.traveltour.data.model.Banner
import com.example.traveltour.data.repository.BannerRepository
import com.example.traveltour.data.source.cloudinary.CloudinaryImageUploader
import kotlinx.coroutines.launch
import java.util.UUID

class BannerViewModel : ViewModel() {
    private val repo = BannerRepository()
    var banners by mutableStateOf<List<Banner>>(emptyList())
    var isLoading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)

    init {
        refresh()
    }

    fun refresh(errorMessage: String = "Error loading banner list") = viewModelScope.launch {
        isLoading = true
        try {
            banners = repo.getAllBanners()
            error = null
        } catch (e: Exception) {
            error = "$errorMessage: ${e.message ?: "Unknown"}"
            Log.e("BannerViewModel", "Failed to load banners", e)
        } finally {
            isLoading = false
        }
    }

    fun addBanner(banner: Banner, errorMessage: String = "Error adding banner") = viewModelScope.launch {
        try {
            if (banner.id.isBlank() || banner.title.isBlank() || banner.imageUrl.isBlank()) {
                throw IllegalArgumentException("Invalid banner information")
            }
            repo.createBanner(banner)
            banners = banners + banner
            error = null
        } catch (e: Exception) {
            error = "$errorMessage: ${e.message ?: "Unknown"}"
            Log.e("BannerViewModel", "Failed to add banner", e)
        }
    }

    fun updateBanner(banner: Banner, errorMessage: String = "Banner update error") = viewModelScope.launch {
        try {
            if (banner.id.isBlank() || banner.title.isBlank() || banner.imageUrl.isBlank()) {
                throw IllegalArgumentException("Invalid banner information")
            }
            repo.updateBanner(banner)
            banners = banners.map { if (it.id == banner.id) banner else it }
            error = null
        } catch (e: Exception) {
            error = "$errorMessage: ${e.message ?: "Unknown"}"
            Log.e("BannerViewModel", "Failed to update banner", e)
        }
    }

    fun deleteBanner(bannerId: String, errorMessage: String = "Error deleting banner") = viewModelScope.launch {
        try {
            if (bannerId.isBlank()) {
                throw IllegalArgumentException("Invalid banner ID")
            }
            repo.deleteBanner(bannerId)
            banners = banners.filter { it.id != bannerId }
            error = null
        } catch (e: Exception) {
            error = "$errorMessage: ${e.message ?: "Unknown"}"
            Log.e("BannerViewModel", "Failed to delete banner", e)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BannerManagerScreen(navController: NavHostController, viewModel: BannerViewModel = viewModel()) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val banners by remember { derivedStateOf { viewModel.banners } }
    val isLoading by remember { derivedStateOf { viewModel.isLoading } }
    val error by remember { derivedStateOf { viewModel.error } }

    var searchQuery by remember { mutableStateOf("") }
    var deletingId by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var bannerToDelete by remember { mutableStateOf<Banner?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var currentEdit by remember { mutableStateOf<Banner?>(null) }
    var formTitle by remember { mutableStateOf("") }
    var formImage by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri: Uri? ->
            uri?.let {
                scope.launch {
                    submitting = true
                    try {
                        val file = CloudinaryImageUploader.uriToFile(context, uri)
                        if (file != null) {
                            val uploadedUrl = CloudinaryImageUploader.uploadImage(file)
                            if (uploadedUrl != null) {
                                formImage = uploadedUrl
                            } else {
                                scope.launch {
                                    snackbarHostState.showSnackbar(context.getString(R.string.error_upload_image_failed))
                                }
                            }
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar(context.getString(R.string.error_convert_uri))
                            }
                        }
                    } catch (e: Exception) {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(R.string.error_upload_image, e.message ?: "Unknown")
                            )
                        }
                        Log.e("BannerManagerScreen", "Image upload failed", e)
                    } finally {
                        submitting = false
                    }
                }
            }
        }
    )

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
                title = { Text(stringResource(R.string.banner_manager_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                actions = {
                    IconButton(onClick = { viewModel.refresh(context.getString(R.string.error_load_banners)) }) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.refresh),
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
                    formTitle = ""
                    formImage = ""
                    showAddDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.shadow(8.dp, RoundedCornerShape(16.dp))
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_banner))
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
                    selected = true,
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
            } else if (banners.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_banners_found),
                    modifier = Modifier.align(Alignment.Center),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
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
                    val filtered = banners.filter {
                        it.title.contains(searchQuery, ignoreCase = true)
                    }
                    if (filtered.isEmpty()) {
                        Text(
                            text = stringResource(R.string.no_banners_found),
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
                            itemsIndexed(filtered) { index, banner ->
                                val animatedAlpha by animateFloatAsState(
                                    targetValue = 1f,
                                    animationSpec = tween(
                                        durationMillis = 300,
                                        delayMillis = index * 50
                                    )
                                )
                                BannerCard(
                                    banner = banner,
                                    isDeleting = deletingId == banner.id,
                                    onEdit = {
                                        currentEdit = banner
                                        formTitle = banner.title
                                        formImage = banner.imageUrl
                                        showEditDialog = true
                                    },
                                    onDelete = {
                                        bannerToDelete = banner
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
    }

    if (showAddDialog) {
        BannerDialog(
            title = stringResource(R.string.add_banner),
            formTitle = formTitle,
            onTitleChange = { formTitle = it },
            formImage = formImage,
            submitting = submitting,
            onSelectImage = { imagePickerLauncher.launch("image/*") },
            onConfirm = {
                if (formTitle.isBlank() || formImage.isBlank()) {
                    scope.launch {
                        snackbarHostState.showSnackbar(context.getString(R.string.error_empty_fields))
                    }
                    return@BannerDialog
                }
                if (formTitle.length > 50) {
                    scope.launch {
                        snackbarHostState.showSnackbar(context.getString(R.string.error_title_too_long))
                    }
                    return@BannerDialog
                }
                submitting = true
                viewModel.addBanner(
                    Banner(
                        id = UUID.randomUUID().toString(),
                        title = formTitle,
                        imageUrl = formImage
                    ),
                    context.getString(R.string.error_add_banner)
                )
                submitting = false
                showAddDialog = false
            },
            onDismiss = { if (!submitting) showAddDialog = false },
            context = context
        )
    }

    if (showEditDialog && currentEdit != null) {
        BannerDialog(
            title = stringResource(R.string.edit_banner),
            formTitle = formTitle,
            onTitleChange = { formTitle = it },
            formImage = formImage,
            submitting = submitting,
            onSelectImage = { imagePickerLauncher.launch("image/*") },
            onConfirm = {
                if (formTitle.isBlank() || formImage.isBlank()) {
                    scope.launch {
                        snackbarHostState.showSnackbar(context.getString(R.string.error_empty_fields))
                    }
                    return@BannerDialog
                }
                if (formTitle.length > 50) {
                    scope.launch {
                        snackbarHostState.showSnackbar(context.getString(R.string.error_title_too_long))
                    }
                    return@BannerDialog
                }
                submitting = true
                viewModel.updateBanner(
                    currentEdit!!.copy(
                        title = formTitle,
                        imageUrl = formImage
                    ),
                    context.getString(R.string.error_update_banner)
                )
                submitting = false
                showEditDialog = false
            },
            onDismiss = { if (!submitting) showEditDialog = false },
            context = context
        )
    }

    // Thêm hộp thoại xác nhận xóa
    if (showDeleteConfirm && bannerToDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.confirm_delete_title)) },
            text = { Text(stringResource(R.string.confirm_delete_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    deletingId = bannerToDelete!!.id
                    viewModel.deleteBanner(bannerToDelete!!.id, context.getString(R.string.error_delete_banner))
                    deletingId = null
                    bannerToDelete = null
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

@Composable
private fun BannerCard(
    banner: Banner,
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
            Image(
                painter = rememberAsyncImagePainter(
                    model = banner.imageUrl,
                    placeholder = painterResource(R.drawable.placeholder),
                    error = painterResource(R.drawable.error)
                ),
                contentDescription = banner.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = banner.title,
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
                IconButton(
                    onClick = onDelete,
                    enabled = !isDeleting
                ) {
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
private fun BannerDialog(
    title: String,
    formTitle: String,
    onTitleChange: (String) -> Unit,
    formImage: String,
    submitting: Boolean,
    onSelectImage: () -> Unit,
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
                    value = formTitle,
                    onValueChange = onTitleChange,
                    label = { Text(stringResource(R.string.banner_manager_title)) },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Title, contentDescription = null) }
                )
                if (formImage.isNotBlank()) {
                    Image(
                        painter = rememberAsyncImagePainter(
                            model = formImage,
                            placeholder = painterResource(R.drawable.placeholder),
                            error = painterResource(R.drawable.error)
                        ),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                OutlinedButton(
                    onClick = onSelectImage,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !submitting
                ) {
                    Text(stringResource(R.string.select_image))
                }
            }
        },
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
    )
}