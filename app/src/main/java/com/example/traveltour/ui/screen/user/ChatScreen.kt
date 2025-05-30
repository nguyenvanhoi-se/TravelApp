package com.example.traveltour.ui.screen.user

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.traveltour.data.model.Chat
import com.example.traveltour.data.model.Message
import com.example.traveltour.data.repository.ChatRepository
import com.example.traveltour.data.repository.MessageRepository
import com.example.traveltour.data.repository.UserRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class ChatViewModel(
    private val chatRepository: ChatRepository = ChatRepository(),
    private val messageRepository: MessageRepository = MessageRepository(),
    private val userRepository: UserRepository = UserRepository()
) : ViewModel() {
    var chat by mutableStateOf<Chat?>(null)
        private set
    var messages by mutableStateOf<List<Message>>(emptyList())
        private set
    var messageText by mutableStateOf("")
        private set
    var errorMessage by mutableStateOf<String?>(null)
    var otherParticipantName by mutableStateOf("Đang tải...")
        private set
    private var messagesListener: ListenerRegistration? = null

    fun loadChat(chatId: String) {
        viewModelScope.launch {
            try {
                val currentUserId = FirebaseAuth.getInstance().currentUser?.uid
                if (currentUserId == null) {
                    errorMessage = "Vui lòng đăng nhập"
                    Log.w("ChatViewModel", "Không có người dùng xác thực")
                    return@launch
                }

                chat = chatRepository.getChatById(chatId)
                if (chat == null) {
                    Log.w("ChatViewModel", "Không tìm thấy chat $chatId, đang tạo chat mới")
                    val adminId = "wqizB19H39N2CQCcrMfPVW2S91r1"
                    val newChat = Chat(
                        id = chatId,
                        userId = if (currentUserId == adminId) "" else currentUserId,
                        adminId = adminId,
                        bookingId = chatId,
                        participants = listOf(currentUserId, adminId),
                        lastMessage = "",
                        lastMessageTimestamp = System.currentTimeMillis()
                    )
                    chatRepository.createChat(newChat)
                    userRepository.addChatToUser(currentUserId, chatId)
                    userRepository.addChatToUser(adminId, chatId)
                    chat = newChat
                }

                val adminId = "wqizB19H39N2CQCcrMfPVW2S91r1"
                val otherId = if (currentUserId == chat?.userId || chat?.userId.isNullOrEmpty()) chat?.adminId else chat?.userId
                otherParticipantName = if (otherId == adminId) "Admin" else userRepository.getUserById(otherId ?: "")?.name ?: "User"
                Log.d("ChatViewModel", "Người tham gia khác: $otherParticipantName ($otherId)")
                listenForMessages(chatId)
            } catch (e: Exception) {
                errorMessage = "Lỗi khi tải chat: ${e.message}"
                Log.e("ChatViewModel", "Lỗi tải chat $chatId: ${e.message}", e)
            }
        }
    }

    fun sendMessage(chatId: String, senderId: String, senderName: String) {
        if (messageText.isBlank()) {
            Log.w("ChatViewModel", "Empty message, not sending")
            return
        }
        viewModelScope.launch {
            try {
                val message = Message(
                    id = "",
                    chatId = chatId,
                    senderId = senderId,
                    senderName = senderName,
                    content = messageText,
                    timestamp = System.currentTimeMillis(),
                    isRead = false
                )
                messageRepository.sendMessage(message, chatId, messageText)
                messageText = ""
                Log.d("ChatViewModel", "Message sent in chat $chatId")
            } catch (e: Exception) {
                errorMessage = "Lỗi khi gửi tin nhắn: ${e.message}"
                Log.e("ChatViewModel", "Error sending message: ${e.message}", e)
            }
        }
    }

    fun updateMessageText(newText: String) {
        messageText = newText
    }

    fun markMessageAsRead(messageId: String, chatId: String) {
        viewModelScope.launch {
            try {
                messageRepository.markMessageAsRead(messageId, chatId)
                Log.d("ChatViewModel", "Marked message $messageId as read in chat $chatId")
            } catch (e: Exception) {
                errorMessage = "Lỗi khi đánh dấu tin nhắn đã đọc: ${e.message}"
                Log.e("ChatViewModel", "Error marking message as read: ${e.message}", e)
            }
        }
    }

    private fun listenForMessages(chatId: String) {
        messagesListener?.remove()
        messagesListener = FirebaseFirestore.getInstance()
            .collection("chats").document(chatId)
            .collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    errorMessage = "Lỗi khi tải tin nhắn: ${error.message}"
                    Log.e("ChatViewModel", "Error loading messages for chat $chatId: ${error.message}", error)
                    return@addSnapshotListener
                }
                snapshot?.let {
                    messages = it.toObjects(Message::class.java)
                    Log.d("ChatViewModel", "Received ${messages.size} messages for chat $chatId")
                }
            }
    }

    override fun onCleared() {
        messagesListener?.remove()
        super.onCleared()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    navController: NavHostController,
    chatId: String?,
    viewModel: ChatViewModel = viewModel()
) {
    val currentUser = FirebaseAuth.getInstance().currentUser
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    LaunchedEffect(viewModel.errorMessage) {
        viewModel.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.errorMessage = null
        }
    }

    LaunchedEffect(viewModel.messages.size) {
        if (viewModel.messages.isNotEmpty()) {
            listState.animateScrollToItem(viewModel.messages.size - 1)
        }
    }

    LaunchedEffect(chatId, currentUser) {
        if (chatId == null || currentUser == null) {
            snackbarHostState.showSnackbar("Cuộc trò chuyện không hợp lệ hoặc chưa đăng nhập")
            navController.navigateUp()
        } else {
            viewModel.loadChat(chatId)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            viewModel.chat?.let {
                TopAppBar(
                    title = {
                        Text(
                            text = "Chat với ${viewModel.otherParticipantName}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { navController.navigateUp() }) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Quay lại",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                state = listState,
                // reverseLayout = true
            ) {
                items(viewModel.messages) { message ->
                    MessageItem(
                        message = message,
                        isCurrentUser = message.senderId == currentUser?.uid
                    )
                    LaunchedEffect(message.id) {
                        if (!message.isRead && message.senderId != currentUser?.uid && chatId != null) {
                            viewModel.markMessageAsRead(message.id, chatId)
                        }
                    }
                }
            }
            MessageInput(
                messageText = viewModel.messageText,
                onMessageTextChange = viewModel::updateMessageText,
                onSendClick = {
                    if (chatId != null && currentUser != null) {
                        val senderName = if (currentUser.uid == "wqizB19H39N2CQCcrMfPVW2S91r1") {
                            "Admin"
                        } else {
                            currentUser.displayName ?: "User"
                        }
                        viewModel.sendMessage(
                            chatId = chatId,
                            senderId = currentUser.uid,
                            senderName = senderName
                        )
                    }
                }
            )
        }
    }
}

@Composable
fun MessageItem(message: Message, isCurrentUser: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = if (isCurrentUser) Arrangement.End else Arrangement.Start
    ) {
        Card(
            shape = RoundedCornerShape(
                topStart = if (isCurrentUser) 16.dp else 4.dp,
                topEnd = if (isCurrentUser) 4.dp else 16.dp,
                bottomStart = 16.dp,
                bottomEnd = 16.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = if (isCurrentUser) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = message.senderName,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isCurrentUser) Color.White else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isCurrentUser) Color.White else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = SimpleDateFormat("HH:mm").format(Date(message.timestamp)),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isCurrentUser) Color.White.copy(alpha = 0.7f) else Color.Gray
                )
                if (!isCurrentUser && !message.isRead) {
                    Text(
                        text = "",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Red,
                        modifier = Modifier.padding(top = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MessageInput(
    messageText: String,
    onMessageTextChange: (String) -> Unit,
    onSendClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextField(
            value = messageText,
            onValueChange = onMessageTextChange,
            modifier = Modifier
                .weight(1f)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)),
            placeholder = { Text("Nhập tin nhắn...", color = MaterialTheme.colorScheme.onSurfaceVariant) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            colors = TextFieldDefaults.colors(
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            shape = RoundedCornerShape(24.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        FloatingActionButton(
            onClick = onSendClick,
            shape = CircleShape,
            containerColor = if (messageText.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            contentColor = Color.White,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Send,
                contentDescription = "Gửi",
                modifier = Modifier.size(24.dp)
            )
        }
    }
}