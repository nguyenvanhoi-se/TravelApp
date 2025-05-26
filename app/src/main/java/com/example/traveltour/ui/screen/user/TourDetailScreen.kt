package com.example.traveltour.ui.screen.user

import android.net.Uri
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import coil.compose.rememberAsyncImagePainter
import com.example.traveltour.data.model.Comment
import com.example.traveltour.data.model.Tour
import com.example.traveltour.data.model.User
import com.example.traveltour.data.repository.ChatRepository
import com.example.traveltour.data.repository.UserRepository
import com.example.traveltour.data.source.firebase.FirebaseTourSource
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TourDetailScreen(
    navController: NavHostController,
    tourId: String,
    viewModel: FavoriteViewModel = viewModel()
) {
    val firebaseTourSource = FirebaseTourSource()
    var tour by remember { mutableStateOf<Tour?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var isDescriptionExpanded by remember { mutableStateOf(false) }
    var commentText by remember { mutableStateOf("") }
    var rating by remember { mutableStateOf(0f) }
    var userName by remember { mutableStateOf<String?>(null) } // Cache user name

    // Fetch tour and user data
    LaunchedEffect(tourId) {
        isLoading = true
        try {
            tour = firebaseTourSource.getTourById(tourId)
            if (tour == null) {
                errorMessage = "Tour not found."
            }
            // Fetch user name once
            val currentUser = FirebaseAuth.getInstance().currentUser
            if (currentUser != null) {
                val db = FirebaseFirestore.getInstance()
                val userDoc = db.collection("users").document(currentUser.uid).get().await()
                val user = userDoc.toObject(User::class.java)
                userName = user?.name
            }
        } catch (e: Exception) {
            errorMessage = "Error fetching tour: ${e.message}"
            Log.e("TourDetailScreen", "Error fetching tour: ${e.message}", e)
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tour Details") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        viewModel.toggleFavorite(tourId)
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                if (viewModel.isFavorite(tourId)) "Removed from favorites" else "Added to favorites"
                            )
                        }
                    }) {
                        Icon(
                            imageVector = if (viewModel.isFavorite(tourId)) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (viewModel.isFavorite(tourId)) Color.Red else Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                }
                errorMessage != null -> {
                    Text(
                        text = errorMessage ?: "An error occurred.",
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                tour != null -> {
                    tour?.let { tourData ->
                        // Image
                        Image(
                            painter = rememberAsyncImagePainter(tourData.imageUrl),
                            contentDescription = tourData.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp),
                            contentScale = ContentScale.Crop
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Tour Info
                        Text(
                            text = tourData.title,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Location
                        Text(
                            text = buildAnnotatedString {
                                withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                                    append("Location: ")
                                }
                                append(tourData.location)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Price
                        Text(
                            text = buildAnnotatedString {
                                withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                                    append("Price: ")
                                }
                                append("${tourData.price} VND")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Description
                        Text(
                            text = tourData.description,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 16.dp),
                            maxLines = if (isDescriptionExpanded) Int.MAX_VALUE else 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = { isDescriptionExpanded = !isDescriptionExpanded },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Text(if (isDescriptionExpanded) "Show Less" else "Show More")
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Comments Section
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            // Average Rating
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(bottom = 8.dp)
                            ) {
                                Text(
                                    text = "Average Rating: ",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = String.format("%.1f", tourData.rating),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = "Rating",
                                    tint = Color(0xFFFFD700)
                                )
                            }

                            // Comment Input
                            val currentUser = FirebaseAuth.getInstance().currentUser
                            if (currentUser != null && userName != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextField(
                                        value = commentText,
                                        onValueChange = { commentText = it },
                                        label = { Text("Write a comment") },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp),
                                        maxLines = 3
                                    )
                                    IconButton(
                                        onClick = {
                                            if (commentText.isNotBlank() && rating > 0) {
                                                coroutineScope.launch {
                                                    try {
                                                        val comment = Comment(
                                                            userId = currentUser.uid,
                                                            userName = userName ?: "Unknown",
                                                            commentText = commentText,
                                                            rating = rating,
                                                            timestamp = System.currentTimeMillis()
                                                        )
                                                        firebaseTourSource.addComment(tourId, comment)
                                                        // Fetch updated comments from Firestore
                                                        val updatedComments = try {
                                                            firebaseTourSource.getTourById(tourId)?.comments ?: tourData.comments
                                                        } catch (e: Exception) {
                                                            tourData.comments
                                                        }
                                                        // Update tourData
                                                        tour = tourData.copy(
                                                            comments = updatedComments + comment,
                                                            rating = calculateAverageRating(updatedComments + comment)
                                                        )
                                                        // Update rating on Firestore
                                                        firebaseTourSource.updateRating(tourId, calculateAverageRating(updatedComments + comment))
                                                        commentText = ""
                                                        rating = 0f
                                                        snackbarHostState.showSnackbar("Comment added successfully")
                                                    } catch (e: Exception) {
                                                        snackbarHostState.showSnackbar("Error adding comment: ${e.message}")
                                                        Log.e("TourDetailScreen", "Error adding comment: ${e.message}", e)
                                                    }
                                                }
                                            } else {
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar(
                                                        if (commentText.isBlank()) "Please enter a comment"
                                                        else "Please select a rating"
                                                    )
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Send,
                                            contentDescription = "Send Comment",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Rating Input
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Rating: ")
                                    (1..5).forEach { star ->
                                        IconButton(onClick = { rating = star.toFloat() }) {
                                            Icon(
                                                imageVector = if (star <= rating) Icons.Filled.Star else Icons.Filled.StarBorder,
                                                contentDescription = "Star $star",
                                                tint = if (star <= rating) Color(0xFFFFD700) else Color.Gray
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                // Display Comments
                                tourData.comments.sortedByDescending { it.timestamp }.forEach { comment ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp)
                                        ) {
                                            Text(
                                                text = comment.userName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Row {
                                                (1..5).forEach { star ->
                                                    Icon(
                                                        imageVector = if (star <= comment.rating) Icons.Filled.Star else Icons.Filled.StarBorder,
                                                        contentDescription = null,
                                                        tint = if (star <= comment.rating) Color(0xFFFFD700) else Color.Gray,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = comment.commentText,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            Text(
                                                text = SimpleDateFormat("dd/MM/yyyy HH:mm").format(Date(comment.timestamp)),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.Gray
                                            )
                                        }
                                    }
                                }
                            } else if (currentUser == null) {
                                Text(
                                    text = "Please login to comment.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Book Tour Button
                            Button(
                                onClick = {
                                    val currentUser = FirebaseAuth.getInstance().currentUser
                                    if (currentUser == null) {
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar("Please login to book tour!")
                                        }
                                    } else {
                                        coroutineScope.launch {
                                            try {
                                                val db = FirebaseFirestore.getInstance()
                                                val userDoc = db.collection("users").document(currentUser.uid).get().await()
                                                val user = userDoc.toObject(User::class.java)
                                                user?.let {
                                                    val encodedName = Uri.encode(it.name)
                                                    val encodedEmail = Uri.encode(it.email)
                                                    val encodedPhone = Uri.encode(it.phone)
                                                    navController.navigate(
                                                        "payment_screen/$tourId/$encodedName/$encodedEmail/$encodedPhone"
                                                    )
                                                } ?: snackbarHostState.showSnackbar("User information not found.")
                                            } catch (e: Exception) {
                                                snackbarHostState.showSnackbar("Error loading user information: ${e.message}")
                                                Log.e("TourDetailScreen", "Error loading user info: ${e.message}", e)
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Text("Book Tour")
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
                else -> {
                    Text(
                        text = "Tour not found.",
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }
}

private fun calculateAverageRating(comments: List<Comment>): Double {
    return if (comments.isEmpty()) 0.0
    else comments.map { it.rating }.average()
}

class FavoriteViewModel : ViewModel() {
    private val _favoriteTours = mutableStateOf<List<Tour>>(emptyList())
    val favoriteTours: State<List<Tour>> = _favoriteTours

    private val _errorMessage = mutableStateOf<String?>(null)
    val errorMessage: State<String?> = _errorMessage

    private val db = FirebaseFirestore.getInstance()
    private val user = FirebaseAuth.getInstance().currentUser
    private val firebaseTourSource = FirebaseTourSource()

    init {
        loadFavorites()
    }

    fun loadFavorites() {
        if (user == null) {
            _errorMessage.value = "Please login to view your favorites list."
            _favoriteTours.value = emptyList()
            Log.w("FavoriteViewModel", "User not logged in")
            return
        }

        viewModelScope.launch {
            try {
                val document = db.collection("users").document(user.uid).get().await()
                val favoriteIds = document.get("favorite") as? List<String> ?: emptyList()
                val tours = favoriteIds.mapNotNull { tourId ->
                    try {
                        firebaseTourSource.getTourById(tourId)
                    } catch (e: Exception) {
                        Log.e("FavoriteViewModel", "Error fetching tour $tourId: ${e.message}", e)
                        null
                    }
                }
                _favoriteTours.value = tours
            } catch (e: Exception) {
                _errorMessage.value = "Error loading wishlist: ${e.message}"
                Log.e("FavoriteViewModel", "Error loading favorites: ${e.message}", e)
            }
        }
    }

    fun isFavorite(tourId: String): Boolean {
        return _favoriteTours.value.any { it.id == tourId }
    }

    fun toggleFavorite(tourId: String) {
        if (user == null) {
            _errorMessage.value = "Please login to manage your wishlist."
            Log.w("FavoriteViewModel", "User not logged in")
            return
        }

        if (tourId.isBlank()) {
            _errorMessage.value = "Invalid tour ID."
            Log.e("FavoriteViewModel", "Invalid tourId: $tourId")
            return
        }

        viewModelScope.launch {
            try {
                val ref = db.collection("users").document(user.uid)
                if (isFavorite(tourId)) {
                    ref.update("favorite", com.google.firebase.firestore.FieldValue.arrayRemove(tourId)).await()
                    _favoriteTours.value = _favoriteTours.value.filter { it.id != tourId }
                } else {
                    ref.update("favorite", com.google.firebase.firestore.FieldValue.arrayUnion(tourId)).await()
                    val tour = firebaseTourSource.getTourById(tourId)
                    if (tour != null) {
                        _favoriteTours.value = _favoriteTours.value + tour
                    }
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error updating favorites: ${e.message}"
                Log.e("FavoriteViewModel", "Error toggling favorite: ${e.message}", e)
            }
        }
    }
}