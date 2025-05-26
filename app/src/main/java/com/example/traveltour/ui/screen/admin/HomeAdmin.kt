package com.example.traveltour.ui.screen.admin

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeAdminScreen(navController: NavHostController) {
    val db = FirebaseFirestore.getInstance()

    // Trạng thái cho các số liệu thống kê
    var userCount by remember { mutableStateOf(0) }
    var totalRevenue by remember { mutableStateOf(0.0) }
    var tourCount by remember { mutableStateOf(0) }
    var bookingCount by remember { mutableStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }

    // Animation cho các số liệu
    val animatedUserCount by animateFloatAsState(targetValue = userCount.toFloat())
    val animatedRevenue by animateFloatAsState(targetValue = totalRevenue.toFloat())
    val animatedTourCount by animateFloatAsState(targetValue = tourCount.toFloat())
    val animatedBookingCount by animateFloatAsState(targetValue = bookingCount.toFloat())

    // Lấy dữ liệu từ Firestore
    LaunchedEffect(Unit) {
        try {
            // Fetch users
            val users = db.collection("users").get().await()
            userCount = users.size()

            // Fetch bookings
            val bookings = db.collection("bookings").get().await()
            bookingCount = bookings.size()
            totalRevenue = bookings.sumOf {
                val price = it.get("totalPrice")
                when (price) {
                    is Number -> price.toDouble()
                    is String -> price.toDoubleOrNull() ?: 0.0
                    else -> 0.0
                }
            }

            // Fetch tours
            val tours = db.collection("traveltour").get().await()
            tourCount = tours.size()

            isLoading = false
        } catch (e: Exception) {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin Dashboard", style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                actions = {
                    IconButton(onClick = {navController.navigate("login")}) {
                        Icon(
                            imageVector = Icons.Default.ExitToApp,
                            contentDescription = "Exit",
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
                    selected = true,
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
                    selected = false,
                    onClick = { navController.navigate("admin/banner_manager") }
                )
            }
        }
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
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("General statistics",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            StatCard(
                                title = "Total users",
                                value = animatedUserCount.toInt().toString(),
                                icon = Icons.Filled.Person,
                                colors = listOf(Color(0xFF6200EE), Color(0xFFBB86FC))
                            )
                        }

                        item {
                            StatCard(
                                title = "Total revenue",
                                value = "%,.0f VNĐ".format(animatedRevenue),
                                icon = Icons.Filled.AttachMoney,
                                colors = listOf(Color(0xFF03DAC5), Color(0xFF018786))
                            )
                        }

                        item {
                            StatCard(
                                title = "Total tours",
                                value = animatedTourCount.toInt().toString(),
                                icon = Icons.Filled.Bookmark,
                                colors = listOf(Color(0xFFFF5722), Color(0xFFFFB300))
                            )
                        }

                        item {
                            StatCard(
                                title = "Total tour booking",
                                value = animatedBookingCount.toInt().toString(),
                                icon = Icons.Filled.List,
                                colors = listOf(Color(0xFF2196F3), Color(0xFF3F51B5))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, colors: List<Color>) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        )
    ) {
        Box(
            modifier = Modifier
                .background(Brush.linearGradient(colors))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            fontSize = 14.sp
                        )
                    )
                    Text(
                        value,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                }
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    modifier = Modifier.size(40.dp),
                    tint = Color.White.copy(alpha = 0.8f)
                )
            }
        }
    }
}