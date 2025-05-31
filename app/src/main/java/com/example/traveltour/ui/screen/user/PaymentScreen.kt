package com.example.traveltour.ui.screen.user

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import com.example.traveltour.data.model.Booking
import com.example.traveltour.data.source.firebase.FirebaseTourSource
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*
import android.util.Log
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import com.example.traveltour.R
import java.util.UUID

class PaymentViewModel : ViewModel() {
    private val firebaseTourSource = FirebaseTourSource()
    private val db = FirebaseFirestore.getInstance()

    private val _tour = MutableStateFlow<com.example.traveltour.data.model.Tour?>(null)
    val tour: StateFlow<com.example.traveltour.data.model.Tour?> = _tour.asStateFlow()

    private val _numberOfPeople = MutableStateFlow(1)
    val numberOfPeople: StateFlow<Int> = _numberOfPeople.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun loadTour(tourId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                _tour.value = firebaseTourSource.getTourById(tourId)
                if (_tour.value == null) {
                    _errorMessage.value = "Không tìm thấy tour."
                } else {
                    _errorMessage.value = null
                }
            } catch (e: Exception) {
                _errorMessage.value = "Lỗi khi tải thông tin tour: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateNumberOfPeople(number: Int) {
        if (number >= 1) {
            _numberOfPeople.value = number
        }
    }

    fun createBooking(booking: Booking) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val bookingWithId = booking.copy(id = UUID.randomUUID().toString())

                db.collection("bookings").document(bookingWithId.id).set(bookingWithId).await()

                val userId = FirebaseAuth.getInstance().currentUser?.uid
                if (userId != null) {
                    val userRef = db.collection("users").document(userId)
                    val userDoc = userRef.get().await()
                    if (userDoc.exists()) {
                        userRef.update("booking", com.google.firebase.firestore.FieldValue.arrayUnion(booking.tourId)).await()
                    } else {
                        userRef.set(mapOf("booking" to listOf(booking.tourId))).await()
                    }
                }
                _errorMessage.value = null
            } catch (e: Exception) {
                _errorMessage.value = "Lỗi đặt tour: ${e.message}"
                Log.e("PaymentViewModel", "Lỗi khi tạo đặt chỗ: ${e.message}", e)
            } finally {
                _isLoading.value = false
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentScreen(
    navController: NavHostController,
    tourId: String,
    userName: String,
    userEmail: String,
    userPhone: String,
    viewModel: PaymentViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val tour by viewModel.tour.collectAsState()
    val numberOfPeople by viewModel.numberOfPeople.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    // Thêm trạng thái để kiểm soát dialog
    var showSuccessDialog by remember { mutableStateOf(false) }

    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
    val bookingDate = dateFormat.format(Date(System.currentTimeMillis()))

    val alpha by animateFloatAsState(
        targetValue = if (isLoading || tour == null) 0f else 1f,
        animationSpec = tween(durationMillis = 300)
    )

    LaunchedEffect(tourId) {
        viewModel.loadTour(tourId)
    }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Thanh toán") },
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
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        }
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
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = errorMessage ?: "Đã xảy ra lỗi.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = { viewModel.loadTour(tourId) }) {
                            Text("Thử lại")
                        }
                    }
                }
                tour != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .graphicsLayer { this.alpha = alpha },
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "Thông tin đặt chỗ",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Họ tên: $userName",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Email: $userEmail",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Số điện thoại: $userPhone",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Tên tour: ${tour?.title ?: "Không xác định"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Giá mỗi người: ${tour?.price?.toInt()?.let { "%,d".format(it) } ?: 0} VNĐ",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        OutlinedTextField(
                            value = numberOfPeople.toString(),
                            onValueChange = { value ->
                                viewModel.updateNumberOfPeople(value.toIntOrNull() ?: 1)
                            },
                            label = { Text("Số lượng người") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            isError = numberOfPeople < 1,
                            supportingText = {
                                if (numberOfPeople < 1) {
                                    Text("Vui lòng nhập số lượng hợp lệ", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        )

                        val pricePerPerson = tour?.price ?: 0.0
                        val discountRate = when {
                            numberOfPeople >= 10 -> 0.8
                            numberOfPeople >= 3 -> 0.9
                            else -> 1.0
                        }
                        val totalPrice = pricePerPerson * numberOfPeople * discountRate

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Tổng tiền: ${totalPrice.toInt().let { "%,d".format(it) }} VNĐ",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Ngày đặt: $bookingDate",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val currentUser = FirebaseAuth.getInstance().currentUser
                                if (currentUser == null) {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Vui lòng đăng nhập để đặt tour!")
                                    }
                                    return@Button
                                }
                                if (numberOfPeople < 1) {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Vui lòng chọn số lượng người hợp lệ!")
                                    }
                                    return@Button
                                }

                                coroutineScope.launch {
                                    viewModel.createBooking(
                                        Booking(
                                            userId = currentUser.uid,
                                            tourId = tourId,
                                            numberOfPeople = numberOfPeople,
                                            bookingDate = System.currentTimeMillis(),
                                            status = "pending",
                                            totalPrice = totalPrice
                                        )
                                    )
                                    if (viewModel.errorMessage.value == null) {
                                        // Hiển thị dialog thành công thay vì snackbar
                                        showSuccessDialog = true
                                    } else {
                                        snackbarHostState.showSnackbar("Lỗi đặt tour: ${viewModel.errorMessage.value}")
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            enabled = !isLoading && numberOfPeople >= 1,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Xác nhận đặt tour")
                        }
                    }
                }
            }

            if (showSuccessDialog) {
                AlertDialog(
                    onDismissRequest = { /* Không cho phép đóng dialog bằng cách nhấn ra ngoài */ },
                    title = {
                        Text(
                            text = "Đặt tour thành công",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    text = {
                        Text(
                            text = "Cảm ơn bạn đã đặt tour! Chúng tôi sẽ liên hệ sớm để xác nhận chi tiết.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showSuccessDialog = false
                                // Điều hướng về TourDetailScreen với tourId
                                navController.navigate("tourDetail/$tourId") {
                                    popUpTo(navController.graph.startDestinationId) {
                                        inclusive = false
                                    }
                                    launchSingleTop = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("OK")
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium
                )
            }
        }
    }
}