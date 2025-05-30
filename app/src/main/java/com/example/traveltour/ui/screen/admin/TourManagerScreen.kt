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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import coil.compose.rememberAsyncImagePainter
import com.example.traveltour.R
import com.example.traveltour.data.model.Topic
import com.example.traveltour.data.model.Tour
import com.example.traveltour.data.repository.TourRepository
import com.example.traveltour.data.source.cloudinary.CloudinaryImageUploader
import kotlinx.coroutines.launch
import java.util.UUID
import androidx.compose.material.icons.filled.AttachMoney

class TourViewModel : ViewModel() {
    private val repo = TourRepository()
    var tours by mutableStateOf<List<Tour>>(emptyList())
    var isLoading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)

    init {
        refresh()
    }

    fun refresh(errorMessage: String = "Error loading tour list") = viewModelScope.launch {
        isLoading = true
        try {
            tours = repo.getAllTours()?.map { tour ->
                tour.copy(price = tour.price.toString().toDoubleOrNull() ?: 0.0)
            } ?: emptyList()
            error = null
        } catch (e: Exception) {
            error = "$errorMessage: ${e.message ?: "Unknown"}"
            Log.e("TourViewModel", "Failed to load tours", e)
        } finally {
            isLoading = false
        }
    }

    fun addTour(tour: Tour, errorMessage: String = "Error adding tour") = viewModelScope.launch {
        try {
            repo.addTour(tour)
            refresh(errorMessage)
        } catch (e: Exception) {
            error = "$errorMessage: ${e.message ?: "Unknown"}"
            Log.e("TourViewModel", "Failed to add tour", e)
        }
    }

    fun updateTour(tour: Tour, errorMessage: String = "Tour update error") = viewModelScope.launch {
        try {
            repo.updateTour(tour)
            refresh(errorMessage)
        } catch (e: Exception) {
            error = "$errorMessage: ${e.message ?: "Unknown"}"
            Log.e("TourViewModel", "Failed to update tour", e)
        }
    }

    fun deleteTour(tourId: String, errorMessage: String = "Error deleting tour") = viewModelScope.launch {
        try {
            repo.deleteTour(tourId)
            refresh(errorMessage)
        } catch (e: Exception) {
            error = "$errorMessage: ${e.message ?: "Unknown"}"
            Log.e("TourViewModel", "Failed to delete tour", e)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TourManagerScreen(navController: NavHostController, viewModel: TourViewModel = viewModel()) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val topicViewModel: TopicViewModel = viewModel()
    val topics by remember { derivedStateOf { topicViewModel.topics } }
    val snackbarHostState = remember { SnackbarHostState() }

    val tours by remember { derivedStateOf { viewModel.tours } }
    val isLoading by remember { derivedStateOf { viewModel.isLoading } }
    val error by remember { derivedStateOf { viewModel.error } }

    var searchQuery by remember { mutableStateOf("") }
    var deletingId by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var currentEdit by remember { mutableStateOf<Tour?>(null) }
    var formTitle by remember { mutableStateOf("") }
    var formDesc by remember { mutableStateOf("") }
    var formLocation by remember { mutableStateOf("") }
    var formRating by remember { mutableStateOf("") }
    var formPrice by remember { mutableStateOf("") }
    var formTopicName by remember { mutableStateOf("") }
    var formImage by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var tourToDelete by remember { mutableStateOf<Tour?>(null) }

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
                        Log.e("TourManagerScreen", "Image upload failed", e)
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
                title = { Text(stringResource(R.string.tour_manager_title)) },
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
                    IconButton(onClick = { viewModel.refresh(context.getString(R.string.error_load_tours)) }) {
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
                    formTitle = ""
                    formDesc = ""
                    formLocation = ""
                    formPrice = ""
                    formTopicName = if (topics.isNotEmpty()) topics[0].name else ""
                    formRating = ""
                    formImage = ""
                    showAddDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.shadow(8.dp, RoundedCornerShape(16.dp))
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_tour))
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
                    selected = true,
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
                    val filtered = tours.filter {
                        it.title.contains(searchQuery, ignoreCase = true) ||
                                it.description.contains(searchQuery, ignoreCase = true) ||
                                it.location.contains(searchQuery, ignoreCase = true)
                    }
                    if (filtered.isEmpty()) {
                        Text(
                            text = stringResource(R.string.no_tours_found),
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
                            itemsIndexed(filtered) { index, tour ->
                                val animatedAlpha by animateFloatAsState(
                                    targetValue = 1f,
                                    animationSpec = tween(
                                        durationMillis = 300,
                                        delayMillis = index * 50
                                    )
                                )
                                TourCard(
                                    tour = tour,
                                    isDeleting = deletingId == tour.id,
                                    onEdit = {
                                        currentEdit = tour
                                        formTitle = tour.title
                                        formDesc = tour.description
                                        formLocation = tour.location
                                        formPrice = tour.price.toString()
                                        formTopicName = tour.topicName
                                        formRating = tour.rating.toString()
                                        formImage = tour.imageUrl
                                        showEditDialog = true
                                    },
                                    onDelete = {
                                        tourToDelete = tour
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

        if (showAddDialog) {
            TourDialog(
                title = stringResource(R.string.add_tour),
                formTitle = formTitle,
                onTitleChange = { formTitle = it },
                formDesc = formDesc,
                onDescChange = { formDesc = it },
                formLocation = formLocation,
                onLocationChange = { formLocation = it },
                formPrice = formPrice,
                onPriceChange = { formPrice = it },
                formRating = formRating,
                onRatingChange = { formRating = it },
                formTopicName = formTopicName,
                onTopicChange = { formTopicName = it },
                formImage = formImage,
                topics = topics,
                submitting = submitting,
                onSelectImage = { imagePickerLauncher.launch("image/*") },
                onConfirm = {
                    if (formTitle.isBlank() || formDesc.isBlank() || formLocation.isBlank() ||
                        formPrice.isBlank() || formRating.isBlank() || formTopicName.isBlank() ||
                        formImage.isBlank()) {
                        scope.launch {
                            snackbarHostState.showSnackbar(context.getString(R.string.error_empty_fields))
                        }
                        return@TourDialog
                    }
                    val price = formPrice.toDoubleOrNull()
                    val rating = formRating.toDoubleOrNull()
                    if (price == null || price < 0 || rating == null || rating < 0 || rating > 5.0) {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(
                                    if (rating == null || rating < 0 || rating > 5.0)
                                        R.string.error_invalid_rating
                                    else
                                        R.string.error_invalid_price
                                )
                            )
                        }
                        return@TourDialog
                    }
                    submitting = true
                    viewModel.addTour(
                        Tour(
                            id = UUID.randomUUID().toString(),
                            title = formTitle,
                            description = formDesc,
                            location = formLocation,
                            price = price,
                            topicName = formTopicName,
                            rating = rating,
                            imageUrl = formImage,
                            isFavorite = false
                        ),
                        context.getString(R.string.error_add_tour)
                    )
                    submitting = false
                    showAddDialog = false
                },
                onDismiss = { if (!submitting) showAddDialog = false },
                context = context
            )
        }

        if (showEditDialog && currentEdit != null) {
            TourDialog(
                title = stringResource(R.string.edit_tour),
                formTitle = formTitle,
                onTitleChange = { formTitle = it },
                formDesc = formDesc,
                onDescChange = { formDesc = it },
                formLocation = formLocation,
                onLocationChange = { formLocation = it },
                formPrice = formPrice,
                onPriceChange = { formPrice = it },
                formRating = formRating,
                onRatingChange = { formRating = it },
                formTopicName = formTopicName,
                onTopicChange = { formTopicName = it },
                formImage = formImage,
                topics = topics,
                submitting = submitting,
                onSelectImage = { imagePickerLauncher.launch("image/*") },
                onConfirm = {
                    if (formTitle.isBlank() || formDesc.isBlank() || formLocation.isBlank() ||
                        formPrice.isBlank() || formRating.isBlank() || formTopicName.isBlank() ||
                        formImage.isBlank()) {
                        scope.launch {
                            snackbarHostState.showSnackbar(context.getString(R.string.error_empty_fields))
                        }
                        return@TourDialog
                    }
                    val price = formPrice.toDoubleOrNull()
                    val rating = formRating.toDoubleOrNull()
                    if (price == null || price < 0 || rating == null || rating < 0 || rating > 5.0) {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(
                                    if (rating == null || rating < 0 || rating > 5.0)
                                        R.string.error_invalid_rating
                                    else
                                        R.string.error_invalid_price
                                )
                            )
                        }
                        return@TourDialog
                    }
                    submitting = true
                    viewModel.updateTour(
                        currentEdit!!.copy(
                            title = formTitle,
                            description = formDesc,
                            location = formLocation,
                            price = price,
                            topicName = formTopicName,
                            rating = rating,
                            imageUrl = formImage
                        ),
                        context.getString(R.string.error_update_tour)
                    )
                    submitting = false
                    showEditDialog = false
                },
                onDismiss = { if (!submitting) showEditDialog = false },
                context = context
            )
        }

        if (showDeleteConfirm && tourToDelete != null) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                title = { Text(stringResource(R.string.confirm_delete_title)) },
                text = { Text(stringResource(R.string.confirm_delete_message)) },
                confirmButton = {
                    TextButton(onClick = {
                        showDeleteConfirm = false
                        deletingId = tourToDelete!!.id
                        viewModel.deleteTour(tourToDelete!!.id, context.getString(R.string.error_delete_tour))
                        deletingId = null
                        tourToDelete = null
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
private fun TourCard(
    tour: Tour,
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
                    model = tour.imageUrl,
                    placeholder = painterResource(R.drawable.placeholder),
                    error = painterResource(R.drawable.error)
                ),
                contentDescription = tour.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = tour.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 16.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.location_label, tour.location),
                style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.8f)),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.price_label, tour.price),
                style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.8f)),
                maxLines = 1
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val rating = tour.rating.coerceIn(0.0, 5.0)
                val fullStars = rating.toInt()
                val hasHalfStar = (rating - fullStars) >= 0.5
                repeat(5) { index ->
                    val icon = when {
                        index < fullStars -> Icons.Default.Star
                        index == fullStars && hasHalfStar -> Icons.Default.StarHalf
                        else -> Icons.Default.StarOutline
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = "Evaluate",
                        tint = Color(0xFFFFC107),
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "%.1f".format(rating),
                    style = MaterialTheme.typography.bodySmall.copy(color = Color.White),
                    fontSize = 12.sp
                )
            }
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
fun TourDialog(
    title: String,
    formTitle: String,
    onTitleChange: (String) -> Unit,
    formDesc: String,
    onDescChange: (String) -> Unit,
    formLocation: String,
    onLocationChange: (String) -> Unit,
    formPrice: String,
    onPriceChange: (String) -> Unit,
    formRating: String,
    onRatingChange: (String) -> Unit,
    formTopicName: String,
    onTopicChange: (String) -> Unit,
    formImage: String,
    topics: List<Topic>,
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
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = formTitle,
                    onValueChange = onTitleChange,
                    label = { Text(stringResource(R.string.tour_manager_title)) },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Title, contentDescription = null) }
                )
                OutlinedTextField(
                    value = formDesc,
                    onValueChange = onDescChange,
                    label = { Text(stringResource(R.string.description)) },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) }
                )
                OutlinedTextField(
                    value = formLocation,
                    onValueChange = onLocationChange,
                    label = { Text(stringResource(R.string.location)) },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) }
                )
                OutlinedTextField(
                    value = formPrice,
                    onValueChange = {
                        if (it.isEmpty() || it.toDoubleOrNull() != null) {
                            onPriceChange(it)
                        }
                    },
                    label = { Text(stringResource(R.string.price)) },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.AttachMoney, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = formRating,
                    onValueChange = {
                        if (it.isEmpty() || it.toDoubleOrNull() != null) {
                            onRatingChange(it)
                        }
                    },
                    label = { Text(stringResource(R.string.rating)) },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Star, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expanded && topics.isNotEmpty(),
                    onExpandedChange = { if (topics.isNotEmpty()) expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = formTopicName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Topic") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                        },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Default.Category, contentDescription = null) },
                        enabled = topics.isNotEmpty(),
                        placeholder = { if (topics.isEmpty()) Text("No topic") }
                    )
                    DropdownMenu(
                        expanded = expanded && topics.isNotEmpty(),
                        onDismissRequest = { expanded = false }
                    ) {
                        topics.forEach { topic ->
                            DropdownMenuItem(
                                text = { Text(topic.name) },
                                onClick = {
                                    onTopicChange(topic.name)
                                    expanded = false
                                }
                            )
                        }
                    }
                }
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
                            .height(120.dp)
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
            .imePadding()
    )
}