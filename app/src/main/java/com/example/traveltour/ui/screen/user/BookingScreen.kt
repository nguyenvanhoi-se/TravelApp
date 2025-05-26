package com.example.traveltour.ui.screen.user

import android.util.Log
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.traveltour.R
import com.example.traveltour.data.model.Booking
import com.example.traveltour.data.model.Tour
import com.example.traveltour.data.model.User
import com.example.traveltour.data.repository.ChatRepository
import com.example.traveltour.data.repository.UserRepository
import com.example.traveltour.data.source.firebase.FirebaseTourSource
import com.example.traveltour.navigation.Screen
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

// BookingViewModel remains unchanged
class BookingViewModel : ViewModel() {
    private val _bookedTours = mutableStateOf<List<Pair<Booking, Tour>>>(emptyList())
    val bookedTours: State<List<Pair<Booking, Tour>>> = _bookedTours

    private val _errorMessage = mutableStateOf<String?>(null)
    val errorMessage: State<String?> = _errorMessage

    private val db = FirebaseFirestore.getInstance()
    private val user = FirebaseAuth.getInstance().currentUser
    private val firebaseTourSource = FirebaseTourSource()

    init {
        loadBookings()
    }

    fun loadBookings() {
        if (user == null) {
            _errorMessage.value = "Vui lòng đăng nhập để xem danh sách tour đã đặt."
            _bookedTours.value = emptyList()
            Log.w("BookingViewModel", "Người dùng chưa đăng nhập")
            return
        }

        viewModelScope.launch {
            try {
                Log.d("BookingViewModel", "Đang tải đặt chỗ cho người dùng: ${user.uid}")
                val bookingsSnapshot = db.collection("bookings")
                    .whereEqualTo("userId", user.uid)
                    .get()
                    .await()

                val bookings = bookingsSnapshot.documents.mapNotNull { doc ->
                    doc.toObject(Booking::class.java)?.copy(id = doc.id)
                }
                Log.d("BookingViewModel", "Đã lấy được ${bookings.size} đặt chỗ")

                val bookingTourPairs = bookings.mapNotNull { booking ->
                    try {
                        val tour = booking.tourId?.let { tourId ->
                            firebaseTourSource.getTourById(tourId)?.also {
                                Log.d("BookingViewModel", "Đã lấy tour: $tourId - ${it.title}")
                            }
                        }
                        if (tour != null) Pair(booking, tour) else null
                    } catch (e: Exception) {
                        Log.e("BookingViewModel", "Lỗi khi lấy tour ${booking.tourId}: ${e.message}", e)
                        null
                    }
                }

                _bookedTours.value = bookingTourPairs
                _errorMessage.value = when {
                    bookingTourPairs.isEmpty() && bookings.isNotEmpty() -> {
                        "Không tìm thấy tour trong danh sách đã đặt."
                    }
                    bookings.isEmpty() -> {
                        "Bạn chưa đặt tour nào."
                    }
                    else -> null
                }
            } catch (e: Exception) {
                _errorMessage.value = "Lỗi khi tải danh sách tour: ${e.message}"
                Log.e("BookingViewModel", "Lỗi khi tải đặt chỗ: ${e.message}", e)
                _bookedTours.value = emptyList()
            }
        }
    }

    fun removeBooking(bookingId: String) {
        if (user == null) {
            _errorMessage.value = "Vui lòng đăng nhập để xóa đặt chỗ."
            Log.w("BookingViewModel", "Người dùng chưa đăng nhập")
            return
        }

        viewModelScope.launch {
            try {
                Log.d("BookingViewModel", "Đang xóa đặt chỗ: $bookingId")
                val bookingDoc = db.collection("bookings").document(bookingId).get().await()
                if (bookingDoc.exists()) {
                    val tourId = bookingDoc.getString("tourId")
                    db.collection("bookings").document(bookingId).delete().await()

                    if (tourId != null) {
                        db.collection("users").document(user.uid)
                            .update("booking", com.google.firebase.firestore.FieldValue.arrayRemove(tourId))
                            .await()
                    }
                }

                _bookedTours.value = _bookedTours.value.filter { it.first.id != bookingId }
                _errorMessage.value = null
                Log.d("BookingViewModel", "Đã xóa thành công đặt chỗ: $bookingId")
            } catch (e: Exception) {
                _errorMessage.value = "Lỗi khi xóa đặt chỗ: ${e.message}"
                Log.e("BookingViewModel", "Lỗi khi xóa đặt chỗ: ${e.message}", e)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingScreen(
    navController: NavHostController,
    viewModel: BookingViewModel = viewModel()
) {
    val bookedTours by viewModel.bookedTours
    val errorMessage by viewModel.errorMessage
    var isLoading by remember { mutableStateOf(true) }
    val snackbarHostState = remember { SnackbarHostState() }
    val currentUser = FirebaseAuth.getInstance().currentUser

    // Lấy thông tin người dùng
    var user by remember { mutableStateOf<User?>(null) }
    var isUserLoading by remember { mutableStateOf(true) }
    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()

    LaunchedEffect(Unit) {
        try {
            auth.currentUser?.uid?.let { uid ->
                val snapshot = db.collection("users").document(uid).get().await()
                user = snapshot.toObject(User::class.java)
            }
        } catch (e: Exception) {
            Log.e("BookingScreen", "Lỗi khi lấy thông tin người dùng: ${e.message}")
        } finally {
            isUserLoading = false
        }
    }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadBookings()
        isLoading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Danh sách tour đã đặt") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.Home, contentDescription = "Trang chủ") },
                    label = { Text("Trang chủ") },
                    selected = false,
                    onClick = { navController.navigate("dashboard") }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.Bookmark, contentDescription = "Đặt chỗ") },
                    label = { Text("Đặt chỗ") },
                    selected = true,
                    onClick = { navController.navigate("booking") }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.Favorite, contentDescription = "Yêu thích") },
                    label = { Text("Yêu thích") },
                    selected = false,
                    onClick = { navController.navigate("favorite") }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.Person, contentDescription = "Tài khoản") },
                    label = { Text("Tài khoản") },
                    selected = false,
                    onClick = {
                        if (currentUser != null) {
                            navController.navigate("accountdetail")
                        } else {
                            navController.navigate("login")
                        }
                    }
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF81C784),
                            Color(0xFFB2DFDB)
                        )
                    )
                )
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                errorMessage != null -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = errorMessage ?: "Lỗi không xác định",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = {
                            isLoading = true
                            viewModel.loadBookings()
                        }) {
                            Text("Thử lại")
                        }
                    }
                }
                bookedTours.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Bạn chưa đặt tour nào.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
                    ) {
                        items(bookedTours, key = { (booking, _) -> booking.id }) { (booking, tour) ->
                            val alpha by animateFloatAsState(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 300)
                            )
                            BookingTourItem(
                                navController = navController,
                                booking = booking,
                                tour = tour,
                                onRemoveBooking = { viewModel.removeBooking(booking.id) },
                                snackbarHostState = snackbarHostState,
                                modifier = Modifier.graphicsLayer { this.alpha = alpha }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BookingTourItem(
    navController: NavHostController,
    booking: Booking,
    tour: Tour,
    onRemoveBooking: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Xóa đặt chỗ") },
            text = { Text("Bạn có chắc muốn xóa đặt chỗ cho tour ${tour.title ?: "Không xác định"}?") },
            confirmButton = {
                TextButton(onClick = {
                    onRemoveBooking()
                    showDialog = false
                }) {
                    Text("Xóa")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Hủy")
                }
            }
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, MaterialTheme.shapes.medium)
            .clickable {
                tour.id?.let { id ->
                    try {
                        Log.d("BookingTourItem", "Điều hướng đến ${Screen.TourDetail.createRoute(id)}")
                        navController.navigate(Screen.TourDetail.createRoute(id))
                    } catch (e: Exception) {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Lỗi điều hướng: ${e.message}")
                        }
                    }
                } ?: run {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("ID tour không hợp lệ")
                    }
                }
            },
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = rememberAsyncImagePainter(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(tour.imageUrl ?: "")
                        .size(100)
                        .placeholder(R.drawable.placeholder)
                        .error(R.drawable.placeholder)
                        .build()
                ),
                contentDescription = tour.title,
                modifier = Modifier
                    .size(100.dp)
                    .clip(MaterialTheme.shapes.medium),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tour.title ?: "Tour không xác định",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = tour.location ?: "Vị trí không xác định",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${booking.totalPrice.let { "%,.0f".format(it) } ?: "0"} VNĐ",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = "Đã đặt",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF4CAF50)
            )
            Spacer(modifier = Modifier.width(8.dp))

            // Contact Admin Icon
            IconButton(onClick = {
                coroutineScope.launch {
                    val currentUser = FirebaseAuth.getInstance().currentUser
                    if (currentUser != null) {
                        try {
                            val adminId = UserRepository().findAdminId()
                            if (adminId != null) {
                                val chatId = ChatRepository().startChatWithAdmin(currentUser.uid, adminId, tour.id)
                                if (chatId != null) {
                                    navController.navigate("chat_screen/$chatId")
                                } else {
                                    snackbarHostState.showSnackbar("Không thể bắt đầu trò chuyện")
                                }
                            } else {
                                snackbarHostState.showSnackbar("Không tìm thấy admin")
                            }
                        } catch (e: Exception) {
                            snackbarHostState.showSnackbar("Lỗi khi bắt đầu trò chuyện: ${e.message}")
                            Log.e("BookingTourItem", "Lỗi khi bắt đầu trò chuyện: ${e.message}", e)
                        }
                    } else {
                        snackbarHostState.showSnackbar("Vui lòng đăng nhập để trò chuyện với admin")
                    }
                }
            }) {
                Icon(
                    imageVector = Icons.Filled.Message,
                    contentDescription = "Liên hệ Admin",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Delete Icon
            IconButton(onClick = { showDialog = true }) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Xóa đặt chỗ",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}