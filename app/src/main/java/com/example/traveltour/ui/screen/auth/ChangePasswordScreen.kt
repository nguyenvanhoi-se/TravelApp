package com.example.traveltour.ui.screen.auth

import android.util.Log
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import com.example.traveltour.R
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class ChangePasswordViewModel : ViewModel() {
    private val auth = Firebase.auth

    var currentPassword by mutableStateOf("")
    var newPassword by mutableStateOf("")
    var confirmNewPassword by mutableStateOf("")
    var isLoading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var success by mutableStateOf<String?>(null)

    fun updateCurrentPassword(newValue: String) {
        currentPassword = newValue
    }

    fun updateNewPassword(newValue: String) {
        newPassword = newValue
    }

    fun updateConfirmNewPassword(newValue: String) {
        confirmNewPassword = newValue
    }

    fun clearMessages() {
        error = null
        success = null
    }

    fun changePassword(
        onSuccess: () -> Unit,
        errorMessageEmpty: String,
        errorMessageInvalidPassword: String,
        errorMessagePasswordMismatch: String,
        errorMessageTimeout: String,
        errorMessageLoginFailed: String,
        errorMessageNoUser: String
    ) = viewModelScope.launch {
        clearMessages()

        if (currentPassword.isBlank() || newPassword.isBlank() || confirmNewPassword.isBlank()) {
            error = errorMessageEmpty
            return@launch
        }

        if (newPassword.length < 6) {
            error = errorMessageInvalidPassword
            return@launch
        }

        if (newPassword != confirmNewPassword) {
            error = errorMessagePasswordMismatch
            return@launch
        }

        isLoading = true
        try {
            val user = auth.currentUser
            if (user == null || user.email == null) {
                error = errorMessageNoUser
                return@launch
            }

            // Re-authenticate user
            val reAuthResult = withTimeoutOrNull(15000) {
                auth.signInWithEmailAndPassword(user.email!!, currentPassword).await()
            }
            if (reAuthResult == null) {
                error = errorMessageTimeout
                return@launch
            }

            // Update password
            val updateResult = withTimeoutOrNull(15000) {
                user.updatePassword(newPassword).await()
            }
            if (updateResult == null) {
                error = errorMessageTimeout
                return@launch
            }

            success = "Password changed successfully"
            onSuccess()
        } catch (e: Exception) {
            error = when {
                e.message?.contains("wrong password") == true -> "Incorrect current password"
                else -> "$errorMessageLoginFailed: ${e.message}"
            }
            Log.e("ChangePasswordViewModel", "Password change failed: ${e.message}", e)
        } finally {
            isLoading = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangePasswordScreen(
    navController: NavHostController,
    viewModel: ChangePasswordViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val isLoading by remember { derivedStateOf { viewModel.isLoading } }
    val error by remember { derivedStateOf { viewModel.error } }
    val success by remember { derivedStateOf { viewModel.success } }

    LaunchedEffect(error) {
        if (error != null) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(error!!)
                viewModel.clearMessages()
            }
        }
    }

    LaunchedEffect(success) {
        if (success != null) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(success!!)
                viewModel.clearMessages()
                navController.navigate("dashboard") {
                    popUpTo("changePassword") { inclusive = true }
                }
            }
        }
    }

    val logoAlpha by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 500)
    )
    val formAlpha by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 500, delayMillis = 100)
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF81C784))
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(40.dp))

                Image(
                    painter = painterResource(id = R.drawable.travel_logo),
                    contentDescription = stringResource(R.string.app_logo),
                    modifier = Modifier
                        .size(180.dp)
                        .graphicsLayer { alpha = logoAlpha }
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Change Password",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                )

                Spacer(modifier = Modifier.height(30.dp))

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            )
                        )
                        .graphicsLayer { alpha = formAlpha },
                    colors = CardDefaults.cardColors(
                        containerColor = Color.Transparent
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        var isCurrentPasswordVisible by remember { mutableStateOf(false) }
                        var isNewPasswordVisible by remember { mutableStateOf(false) }
                        var isConfirmPasswordVisible by remember { mutableStateOf(false) }

                        PasswordTextField(
                            label = "Current Password",
                            password = viewModel.currentPassword,
                            onPasswordChange = { viewModel.updateCurrentPassword(it) },
                            isPasswordVisible = isCurrentPasswordVisible,
                            onVisibilityChange = { isCurrentPasswordVisible = it },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Next
                            )
                        )

                        PasswordTextField(
                            label = "New Password",
                            password = viewModel.newPassword,
                            onPasswordChange = { viewModel.updateNewPassword(it) },
                            isPasswordVisible = isNewPasswordVisible,
                            onVisibilityChange = { isNewPasswordVisible = it },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Next
                            )
                        )

                        PasswordTextField(
                            label = "Confirm New Password",
                            password = viewModel.confirmNewPassword,
                            onPasswordChange = { viewModel.updateConfirmNewPassword(it) },
                            isPasswordVisible = isConfirmPasswordVisible,
                            onVisibilityChange = { isConfirmPasswordVisible = it },
                            keyboardActions = KeyboardActions(onDone = { keyboardController?.hide() }),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            )
                        )

                        Button(
                            onClick = {
                                keyboardController?.hide()
                                viewModel.changePassword(
                                    onSuccess = {  },
                                    errorMessageEmpty = context.getString(R.string.error_empty_fields),
                                    errorMessageInvalidPassword = context.getString(R.string.error_invalid_password),
                                    errorMessagePasswordMismatch = context.getString(R.string.error_password_mismatch),
                                    errorMessageTimeout = context.getString(R.string.error_timeout),
                                    errorMessageLoginFailed = "Password change failed",
                                    errorMessageNoUser = "User not found. Please login again."
                                )
                                navController.navigate("accountdetail")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .shadow(4.dp, RoundedCornerShape(12.dp)),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = Color.White
                            ),
                            enabled = !isLoading
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = Color.White
                                )
                            } else {
                                Text(
                                    text = "Change Password",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Back to",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            )
                            Text(
                                text = "Account information",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                ),
                                modifier = Modifier
                                    .clickable { navController.navigate("accountdetail") }
                                    .padding(start = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}