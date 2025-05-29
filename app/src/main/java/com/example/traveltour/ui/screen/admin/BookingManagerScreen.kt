package com.example.traveltour.ui.screen.admin

import android.util.Log
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import com.example.traveltour.data.model.Booking
import com.example.traveltour.data.model.Tour
import com.example.traveltour.data.model.User
import com.example.traveltour.data.repository.BookingRepository
import com.example.traveltour.data.repository.ChatRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class BookingViewModel : ViewModel() {
    private val repository = BookingRepository()

    var bookings by mutableStateOf<List<Booking>>(emptyList())
    var isLoading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    fun loadAllBookings(errorMessage: String = "Error loading tour booking list") = viewModelScope.launch {
        isLoading = true
        try {
            bookings = repository.getAllBookings()
            Log.d("BookingViewModel", "Bookings: ${bookings.map { it.id to it.totalPrice }}")
            error = null
        } catch (exception: Exception) {
            Log.e("BookingViewModel", "Error loading bookings", exception)
            error = "$errorMessage: ${exception.message ?: "Unknown"}"
        } finally {
            isLoading = false
        }
    }

    fun updateBookingStatus(bookingId: String, newStatus: String, errorMessage: String = "Status update error") = viewModelScope.launch {
        try {
            repository.updateBookingStatus(bookingId, newStatus)
            loadAllBookings(errorMessage)
        } catch (exception: Exception) {
            Log.e("BookingViewModel", "Error updating booking status", exception)
            error = "$errorMessage: ${exception.message ?: "Unknown"}"
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingManagerScreen(navController: NavHostController) {
    val bookingViewModel: BookingViewModel = viewModel()
    val userViewModel: UserViewModel = viewModel()
    val tourViewModel: TourViewModel = viewModel()
    val chatRepository = ChatRepository()
    val bookingRepository = BookingRepository()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val bookings by remember { derivedStateOf { bookingViewModel.bookings } }
    val users by remember { derivedStateOf { userViewModel.users } }
    val tours by remember { derivedStateOf { tourViewModel.tours } }
    val isLoading by remember { derivedStateOf { bookingViewModel.isLoading } }
    val error by remember { derivedStateOf { bookingViewModel.error } }

    LaunchedEffect(Unit) {
        bookingViewModel.loadAllBookings(context.getString(R.string.error_load_bookings))
        tourViewModel.refresh(context.getString(R.string.error_load_tours))
    }

    LaunchedEffect(error) {
        if (error != null) {
            scope.launch {
                snackbarHostState.showSnackbar(error!!)
                bookingViewModel.error = null
            }
        }
    }

    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.booking_manager_title)) },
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
                    IconButton(onClick = {
                        bookingViewModel.loadAllBookings(context.getString(R.string.error_load_bookings))
                        tourViewModel.refresh(context.getString(R.string.error_load_tours))
                    }) {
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
                    selected = true,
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
            } else if (bookings.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_bookings_found),
                    modifier = Modifier.align(Alignment.Center),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    itemsIndexed(bookings) { index, booking ->
                        val user = users.firstOrNull { it.id == booking.userId }
                        val tour = tours.firstOrNull { it.id == booking.tourId }
                        val bookingDate = try {
                            dateFormat.format(Date(booking.bookingDate))
                        } catch (e: Exception) {
                            "Unknown"
                        }
                        val animatedAlpha by animateFloatAsState(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 300, delayMillis = index * 50)
                        )
                        BookingItem(
                            booking = booking,
                            user = user,
                            tour = tour,
                            bookingDate = bookingDate,
                            onStatusUpdate = { newStatus ->
                                booking.id?.let { id ->
                                    bookingViewModel.updateBookingStatus(
                                        id,
                                        newStatus,
                                        context.getString(R.string.error_update_booking_status)
                                    )
                                }
                            },
                            onChatClick = { booking ->
                                scope.launch {
                                    val adminId = FirebaseAuth.getInstance().currentUser?.uid
                                    if (adminId != null) {
                                        val chatId = booking.chatId ?: booking.id
                                        if (booking.chatId == null) {
                                            val newChatId = chatRepository.createChatForBooking(booking)
                                            if (newChatId != null) {
                                                bookingRepository.updateBookingChatId(booking.id, newChatId)
                                            }
                                        }
                                        navController.navigate("chat_screen/$chatId")
                                    } else {
                                        snackbarHostState.showSnackbar("Admin chưa đăng nhập")
                                    }
                                }
                            },
                            modifier = Modifier.graphicsLayer { alpha = animatedAlpha }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BookingItem(
    booking: Booking,
    user: User?,
    tour: Tour?,
    bookingDate: String,
    onStatusUpdate: (String) -> Unit,
    onChatClick: (Booking) -> Unit,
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
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "👤 ${user?.name ?: stringResource(R.string.unknown)}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 16.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "📧 ${user?.email ?: stringResource(R.string.unknown)}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White.copy(alpha = 0.8f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "📞 ${user?.phone ?: stringResource(R.string.unknown)}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White.copy(alpha = 0.8f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "🏞️ ${tour?.title ?: stringResource(R.string.unknown)}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 16.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "👥 ${booking.numberOfPeople} People",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color.White.copy(alpha = 0.8f)
                    )
                )
                Text(
                    text = "📅 $bookingDate",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color.White.copy(alpha = 0.8f)
                    )
                )
                val statusColor = if (booking.status == "completed")
                    Color(0xFFFFC107)
                else
                    MaterialTheme.colorScheme.error
                Text(
                    text = if (booking.status == "completed") stringResource(R.string.status_completed)
                    else stringResource(R.string.status_pending),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onChatClick(booking) }) {
                    Icon(
                        imageVector = Icons.Default.Message,
                        contentDescription = "Trò chuyện với người dùng",
                        tint = Color.White
                    )
                }
                Spacer(Modifier.width(8.dp))
                if (booking.status != "completed") {
                    Button(
                        onClick = { onStatusUpdate("completed") },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.mark_completed))
                    }
                } else {
                    OutlinedButton(
                        onClick = { onStatusUpdate("pending") },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        border = ButtonDefaults.outlinedButtonBorder.copy(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            )
                        )
                    ) {
                        Text(
                            stringResource(R.string.mark_pending),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}