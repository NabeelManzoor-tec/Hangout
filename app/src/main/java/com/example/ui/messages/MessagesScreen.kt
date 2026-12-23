package com.example.ui.messages

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.UiState
import com.example.ui.components.GroupChatMosaicAvatar
import com.example.ui.components.HangoutEmptyState
import com.example.ui.components.HangoutErrorState
import com.example.ui.components.HangoutLoadingState
import com.example.ui.components.MemberAvatarCircle
import com.example.ui.theme.HangoutAmber
import com.example.ui.theme.HangoutCoral
import com.example.ui.theme.HangoutInk
import com.example.ui.theme.HangoutMint
import com.example.ui.theme.HangoutPeach
import com.example.ui.theme.HangoutSurfaceSoft
import com.example.ui.theme.HangoutViolet
import com.example.ui.theme.HangoutVioletSoft
import com.example.ui.theme.HangoutWhite
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagesScreen(
    conversationsState: UiState<List<Conversation>>,
    currentUserId: String,
    unreadCount: Int,
    onConversationClick: (Conversation) -> Unit,
    onCreateConversation: (title: String, initialMsg: String, groupChat: Boolean, onDone: () -> Unit) -> Unit,
) {
    var unreadOnly by remember { mutableStateOf(false) }
    var showComposeSheet by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HangoutWhite),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.messages_title),
                style = MaterialTheme.typography.displayMedium,
                color = HangoutInk,
            )
            Spacer(Modifier.height(14.dp))

            // All messages / Unread filter pills matching Screenshot 4
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = if (!unreadOnly) HangoutViolet else HangoutSurfaceSoft,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { unreadOnly = false }
                        .testTag("messages_all_filter"),
                ) {
                    Text(
                        text = stringResource(R.string.messages_all),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (!unreadOnly) HangoutWhite else HangoutInk,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }

                Box {
                    Surface(
                        color = if (unreadOnly) HangoutViolet else HangoutSurfaceSoft,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { unreadOnly = true }
                            .testTag("messages_unread_filter"),
                    ) {
                        Text(
                            text = stringResource(R.string.messages_unread),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (unreadOnly) HangoutWhite else HangoutInk,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        )
                    }
                    if (unreadCount > 0) {
                        Surface(
                            color = HangoutCoral,
                            shape = CircleShape,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 4.dp, y = (-6).dp)
                                .size(22.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = unreadCount.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = HangoutWhite,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            when (conversationsState) {
                is UiState.Loading -> HangoutLoadingState("Loading conversations…")
                is UiState.Error -> HangoutErrorState(conversationsState.message)
                is UiState.Success -> {
                    val list = conversationsState.data.filter { conv ->
                        !unreadOnly || currentUserId in conv.unreadByUids
                    }
                    if (list.isEmpty()) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                            HangoutEmptyState(
                                title = if (unreadOnly) "You're all caught up!" else "No messages yet",
                                subtitle = if (unreadOnly) "No unread threads right now." else "Say hello to friends from your next hangout.",
                                actionLabel = "Start a chat",
                                onAction = { showComposeSheet = true },
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("conversations_list"),
                        ) {
                            items(list, key = { it.id }) { conversation ->
                                ConversationRow(
                                    conversation = conversation,
                                    currentUserId = currentUserId,
                                    onClick = { onConversationClick(conversation) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Dark circular compose FAB matching Screenshot 4
        FloatingActionButton(
            onClick = { showComposeSheet = true },
            containerColor = HangoutInk,
            contentColor = HangoutWhite,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 16.dp)
                .testTag("compose_message_fab"),
        ) {
            Icon(Icons.Rounded.Edit, contentDescription = "New message")
        }
    }

    if (showComposeSheet) {
        var title by remember { mutableStateOf("") }
        var initialMessage by remember { mutableStateOf("") }
        var isGroup by remember { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { showComposeSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = HangoutWhite,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
            ) {
                Text("New hangout chat", style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = { Text(if (isGroup) "Group chat name" else "Friend's name") },
                    placeholder = { Text(if (isGroup) "e.g., Sunday Ceramic Crew" else "e.g., Maya Lin") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HangoutViolet),
                    modifier = Modifier.fillMaxWidth().testTag("new_chat_title_input"),
                )
                OutlinedTextField(
                    value = initialMessage,
                    onValueChange = { if (it.length <= 300) initialMessage = it },
                    label = { Text("First message") },
                    placeholder = { Text("Hey! Want to grab coffee before the event?") },
                    minLines = 2,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HangoutViolet),
                    modifier = Modifier.fillMaxWidth().testTag("new_chat_message_input"),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Group chat", style = MaterialTheme.typography.titleMedium)
                    Switch(
                        checked = isGroup,
                        onCheckedChange = { isGroup = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = HangoutViolet),
                    )
                }
                Button(
                    onClick = {
                        if (title.trim().isNotEmpty()) {
                            onCreateConversation(title, initialMessage, isGroup) {
                                showComposeSheet = false
                            }
                        }
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = HangoutViolet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("start_chat_submit_button"),
                ) {
                    Text("Start chat", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ConversationRow(
    conversation: Conversation,
    currentUserId: String,
    onClick: () -> Unit,
) {
    val isUnread = currentUserId in conversation.unreadByUids
    val sentByMe = conversation.lastSenderUid == currentUserId
    val palette = listOf(HangoutViolet, HangoutCoral, HangoutMint, HangoutPeach, HangoutAmber)
    val avatarColor = palette[kotlin.math.abs(conversation.title.hashCode()) % palette.size]
    val timeLabel = remember(conversation.updatedAt, conversation.createdAt) {
        val ts = conversation.updatedAt ?: conversation.createdAt
        if (ts != null) SimpleDateFormat("HH:mm", Locale.getDefault()).format(ts.toDate()) else "Now"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp)
            .testTag("conversation_row_${conversation.id}"),
    ) {
        if (conversation.groupChat) {
            GroupChatMosaicAvatar(names = conversation.participantNames, size = 54.dp)
        } else {
            MemberAvatarCircle(name = conversation.title, color = avatarColor, size = 54.dp)
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = conversation.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                if (isUnread) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(HangoutViolet),
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    if (sentByMe) {
                        Icon(
                            imageVector = Icons.Rounded.DoneAll,
                            contentDescription = "Sent",
                            tint = HangoutViolet,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = conversation.lastMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isUnread) HangoutInk else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun ChatDetailScreen(
    conversation: Conversation,
    messagesState: UiState<List<ChatMessage>>,
    currentUserId: String,
    onBack: () -> Unit,
    onSendMessage: (String, () -> Unit) -> Unit,
) {
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    var listViewportHeight by remember { mutableIntStateOf(0) }

    val messages = (messagesState as? UiState.Success)?.data ?: emptyList()
    val hasStarterMessage = messages.isEmpty() && conversation.lastMessage.isNotBlank()
    val totalItems = if (hasStarterMessage) 1 else messages.size

    LaunchedEffect(totalItems) {
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    LaunchedEffect(listViewportHeight, totalItems) {
        if (totalItems > 0 && listViewportHeight > 0) {
            listState.scrollToItem(totalItems - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HangoutWhite),
    ) {
        // Pinned Header (stays visible below status bar even when keyboard opens)
        Surface(
            color = HangoutWhite,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("chat_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                if (conversation.groupChat) {
                    GroupChatMosaicAvatar(names = conversation.participantNames, size = 40.dp)
                } else {
                    MemberAvatarCircle(name = conversation.title, color = HangoutViolet, size = 40.dp)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = conversation.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (conversation.groupChat) "${conversation.participantNames.size} members" else "Connected on Hangout",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Messages list
        when (messagesState) {
            is UiState.Loading -> Box(modifier = Modifier.weight(1f).fillMaxWidth()) { HangoutLoadingState("Loading messages…") }
            is UiState.Error -> Box(modifier = Modifier.weight(1f).fillMaxWidth()) { HangoutErrorState(messagesState.message) }
            is UiState.Success -> {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.Bottom),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onSizeChanged { size ->
                            if (size.height != listViewportHeight) {
                                listViewportHeight = size.height
                            }
                        }
                        .testTag("chat_messages_list"),
                ) {
                    // Show conversation opener if starter messages haven't been added yet
                    if (hasStarterMessage) {
                        item {
                            MessageBubble(
                                text = conversation.lastMessage,
                                senderName = conversation.title,
                                isMe = conversation.lastSenderUid == currentUserId,
                            )
                        }
                    }
                    items(messages, key = { it.id }) { msg ->
                        MessageBubble(
                            text = msg.text,
                            senderName = msg.senderName,
                            isMe = msg.senderUid == currentUserId,
                        )
                    }
                }
            }
        }

        // Compose input bar anchored cleanly above IME or navigation bar
        Surface(
            color = HangoutWhite,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 1000) draft = it },
                    placeholder = { Text("Write a message…") },
                    shape = RoundedCornerShape(26.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HangoutViolet,
                        unfocusedContainerColor = HangoutSurfaceSoft,
                        focusedContainerColor = HangoutSurfaceSoft,
                    ),
                    maxLines = 4,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input"),
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    color = if (draft.isNotBlank()) HangoutViolet else HangoutSurfaceSoft,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(enabled = draft.isNotBlank()) {
                            val toSend = draft
                            onSendMessage(toSend) { draft = "" }
                        }
                        .testTag("chat_send_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send",
                            tint = if (draft.isNotBlank()) HangoutWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(
    text: String,
    senderName: String,
    isMe: Boolean,
) {
    Column(
        horizontalAlignment = if (isMe) Alignment.End else Alignment.Start,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (!isMe) {
            Text(
                text = senderName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, bottom = 2.dp),
            )
        }
        Surface(
            color = if (isMe) HangoutViolet else HangoutVioletSoft,
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isMe) 20.dp else 6.dp,
                bottomEnd = if (isMe) 6.dp else 20.dp,
            ),
            modifier = Modifier.widthIn(max = 300.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isMe) HangoutWhite else HangoutInk,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
            )
        }
    }
}
