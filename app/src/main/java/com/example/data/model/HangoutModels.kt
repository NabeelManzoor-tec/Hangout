package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.HangoutAmber
import com.example.ui.theme.HangoutCoralSoft
import com.example.ui.theme.HangoutMint
import com.example.ui.theme.HangoutPeach
import com.example.ui.theme.HangoutSky
import com.example.ui.theme.HangoutVioletSoft
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val city: String = "New York",
    val avatarUrl: String? = null,
    val passions: List<String> = emptyList(),
    val onboardingDone: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserEventRef(
    @DocumentId val id: String = "",
    val eventId: String = "",
    val title: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserGroupRef(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val groupName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class HangoutEvent(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Social activities",
    val timeBucket: String = "upcoming",
    val dateTimeLabel: String = "",
    val scheduledAtMillis: Long? = null,
    val venueName: String = "",
    val mapX: Double = 0.5,
    val mapY: Double = 0.5,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val groupId: String = "",
    val groupName: String = "",
    val rating: Double = 4.9,
    val attendeeCount: Long = 1L,
    val coverKey: String = "picnic",
    val coverUri: String? = null,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class EventAttendee(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarInitials: String = "",
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class HangoutGroup(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "Hobbies",
    val city: String = "New York",
    val memberCount: Long = 1L,
    val coverKey: String = "pottery",
    val nextSessionLabel: String = "",
    val nextSessionAtMillis: Long? = null,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GroupMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarInitials: String = "",
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val title: String = "",
    val groupChat: Boolean = false,
    val eventId: String? = null,
    val creatorUid: String = "",
    val participantUids: List<String> = emptyList(),
    val participantNames: List<String> = emptyList(),
    val lastMessage: String = "",
    val lastSenderUid: String = "",
    val unreadByUids: List<String> = emptyList(),
    val avatarKey: String = "picnic",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    val participantUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class PassionBadge(
    val label: String,
    val category: String,
    val color: Color,
    val rotationDeg: Float,
)

object HangoutCatalog {
    val passions: List<PassionBadge> = listOf(
        PassionBadge("Painting", "Arts & Culture", HangoutPeach, -3f),
        PassionBadge("Hiking", "Outdoors", HangoutAmber.copy(alpha = 0.72f), 2.5f),
        PassionBadge("Cinema", "Arts & Culture", HangoutCoralSoft, 4f),
        PassionBadge("Business", "Hobbies", HangoutMint.copy(alpha = 0.75f), 2f),
        PassionBadge("Anime", "Hobbies", HangoutMint.copy(alpha = 0.7f), -2.5f),
        PassionBadge("Cooking", "Food & Drink", HangoutAmber.copy(alpha = 0.7f), -4f),
        PassionBadge("Nature", "Outdoors", HangoutSky.copy(alpha = 0.75f), 1.5f),
        PassionBadge("Arts & Culture", "Arts & Culture", HangoutVioletSoft, -2f),
        PassionBadge("Finance", "Hobbies", HangoutMint.copy(alpha = 0.72f), 2.5f),
        PassionBadge("Gaming", "Hobbies", HangoutPeach, -4.5f),
        PassionBadge("Music", "Social activities", HangoutAmber.copy(alpha = 0.72f), 3f),
        PassionBadge("Coding", "Tech & Coding", HangoutVioletSoft, 3.5f),
        PassionBadge("Running", "Fitness", HangoutCoralSoft, -2f),
        PassionBadge("Ceramics", "Arts & Culture", HangoutCoralSoft, 1.5f),
        PassionBadge("House Plants", "Hobbies", HangoutMint.copy(alpha = 0.78f), 2f),
        PassionBadge("Boardgames", "Social activities", HangoutSky.copy(alpha = 0.75f), -3f),
    )

    val timeBuckets: List<Pair<String, String>> = listOf(
        "upcoming" to "Upcoming",
        "today" to "Today",
        "tomorrow" to "Tomorrow",
        "weekend" to "Weekend",
    )

    val eventTabs: List<String> = listOf(
        "All Events",
        "New groups",
        "Your groups",
        "Social activities",
        "Hobbies",
    )

    val eventCategories: List<String> = listOf(
        "Social activities",
        "Hobbies",
        "Arts & Culture",
        "Outdoors",
        "Food & Drink",
        "Fitness",
        "Tech & Coding",
    )
}
