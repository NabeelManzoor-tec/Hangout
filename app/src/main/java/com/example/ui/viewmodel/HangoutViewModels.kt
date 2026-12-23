package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.EventAttendee
import com.example.data.model.GroupMember
import com.example.data.model.HangoutEvent
import com.example.data.model.HangoutGroup
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.repository.HangoutRepository
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val STOP_TIMEOUT_MS = 5000L

private fun <T> Flow<T>.toUiState(tag: String, fallbackError: String): Flow<UiState<T>> =
    this.map<T, UiState<T>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(tag, fallbackError, rootError)
            emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
        }

data class DiscoverFilters(
    val query: String = "",
    val timeBucket: String = "upcoming",
    val selectedTab: String = "All Events",
    val savedOnly: Boolean = false,
    val matchPassionsOnly: Boolean = false,
    val mapMode: Boolean = false,
    val nearMeEnabled: Boolean = false,
    val radiusKm: Int? = null,
)

data class DiscoverBundle(
    val events: List<HangoutEvent>,
    val rsvpIds: Set<String>,
    val bookmarkIds: Set<String>,
    val joinedGroupIds: Set<String>,
    val passions: List<String>,
)

class HangoutMainViewModel(
    private val repository: HangoutRepository,
    private val currentUserId: String,
    private val currentUser: FirebaseUser,
) : ViewModel() {

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages = _toastMessages.asSharedFlow()

    private val _filters = MutableStateFlow(DiscoverFilters())
    val filters: StateFlow<DiscoverFilters> = _filters.asStateFlow()

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _activeEventId = MutableStateFlow<String?>(null)
    private val _activeGroupId = MutableStateFlow<String?>(null)

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiState("ProfileVM", "Failed to load profile")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val rsvpIds: StateFlow<Set<String>> =
        repository.observeUserRsvps(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val bookmarkIds: StateFlow<Set<String>> =
        repository.observeUserBookmarks(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val joinedGroupIds: StateFlow<Set<String>> =
        repository.observeUserJoinedGroups(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val eventsState: StateFlow<UiState<List<HangoutEvent>>> =
        repository.observePublicEvents(currentUserId)
            .toUiState("DiscoverVM", "Failed to load events")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val groupsState: StateFlow<UiState<List<HangoutGroup>>> =
        repository.observePublicGroups(currentUserId)
            .toUiState("GroupsVM", "Failed to load groups")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        repository.observeConversations(currentUserId)
            .toUiState("MessagesVM", "Failed to load messages")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        _activeConversationId
            .flatMapLatest { convId ->
                if (convId.isNullOrBlank()) {
                    flowOf(UiState.Success(emptyList()))
                } else {
                    repository.observeMessages(convId, currentUserId)
                        .toUiState("ChatVM", "Failed to load messages")
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val activeEventAttendees: StateFlow<List<EventAttendee>> =
        _activeEventId
            .flatMapLatest { eventId ->
                if (eventId.isNullOrBlank()) {
                    flowOf(emptyList())
                } else {
                    repository.observeEventAttendees(eventId, currentUserId)
                        .catch { error ->
                            if (error is CancellationException) throw error
                            emit(emptyList())
                        }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val activeGroupMembers: StateFlow<List<GroupMember>> =
        _activeGroupId
            .flatMapLatest { groupId ->
                if (groupId.isNullOrBlank()) {
                    flowOf(emptyList())
                } else {
                    repository.observeGroupMembers(groupId, currentUserId)
                        .catch { error ->
                            if (error is CancellationException) throw error
                            emit(emptyList())
                        }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val unreadCount: StateFlow<Int> = conversationsState
        .map { state ->
            when (state) {
                is UiState.Success -> state.data.count { currentUserId in it.unreadByUids }
                else -> 0
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0)

    init {
        viewModelScope.launch {
            repository.ensureUserProfileAndSeedStarterData(currentUser)
                .onFailure { err ->
                    _toastMessages.tryEmit(err.localizedMessage ?: "Sync error")
                }
        }
    }

    fun updateSearchQuery(query: String) {
        _filters.value = _filters.value.copy(query = query)
    }

    fun updateTimeBucket(bucket: String) {
        _filters.value = _filters.value.copy(timeBucket = bucket)
    }

    fun updateEventTab(tab: String) {
        _filters.value = _filters.value.copy(selectedTab = tab)
    }

    fun updateSavedOnly(savedOnly: Boolean) {
        _filters.value = _filters.value.copy(savedOnly = savedOnly)
    }

    fun updateMatchPassionsOnly(matchOnly: Boolean) {
        _filters.value = _filters.value.copy(matchPassionsOnly = matchOnly)
    }

    fun toggleMapMode() {
        _filters.value = _filters.value.copy(mapMode = !_filters.value.mapMode)
    }

    fun updateNearMeEnabled(enabled: Boolean) {
        _filters.value = _filters.value.copy(nearMeEnabled = enabled)
    }

    fun updateRadiusKm(radiusKm: Int?) {
        _filters.value = _filters.value.copy(radiusKm = radiusKm)
    }

    fun setActiveEvent(eventId: String?) {
        _activeEventId.value = eventId
    }

    fun setActiveGroup(groupId: String?) {
        _activeGroupId.value = groupId
    }

    fun openConversation(conversation: Conversation) {
        _activeConversationId.value = conversation.id
        viewModelScope.launch {
            repository.markConversationRead(conversation)
        }
    }

    fun closeConversation() {
        _activeConversationId.value = null
    }

    fun savePassions(passions: List<String>, city: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.savePassions(passions, city, onboardingDone = true)
                .onSuccess {
                    _toastMessages.tryEmit("Passions updated!")
                    onSuccess()
                }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Could not save passions") }
        }
    }

    fun updateProfile(displayName: String, city: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateProfile(displayName, city)
                .onSuccess {
                    _toastMessages.tryEmit("Profile updated!")
                    onSuccess()
                }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Could not update profile") }
        }
    }

    fun toggleRsvp(event: HangoutEvent) {
        val currentlyGoing = event.id in rsvpIds.value
        val name = (userProfileState.value as? UiState.Success)?.data?.displayName
            ?: currentUser.displayName
            ?: "Hangout Member"
        viewModelScope.launch {
            repository.toggleRsvp(event, currentlyGoing, name)
                .onSuccess {
                    _toastMessages.tryEmit(if (currentlyGoing) "RSVP canceled" else "You're going to ${event.title}!")
                }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Failed to update RSVP") }
        }
    }

    fun toggleBookmark(event: HangoutEvent) {
        val currentlyBookmarked = event.id in bookmarkIds.value
        viewModelScope.launch {
            repository.toggleBookmark(event, currentlyBookmarked)
                .onSuccess {
                    _toastMessages.tryEmit(if (currentlyBookmarked) "Removed from saved" else "Saved ${event.title}")
                }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Failed to update bookmark") }
        }
    }

    fun toggleJoinGroup(group: HangoutGroup) {
        val currentlyJoined = group.id in joinedGroupIds.value
        val displayName = (userProfileState.value as? UiState.Success)?.data?.displayName
            ?: currentUser.displayName
            ?: "Hangout Member"
        viewModelScope.launch {
            repository.toggleJoinGroup(group, currentlyJoined, displayName)
                .onSuccess {
                    _toastMessages.tryEmit(if (currentlyJoined) "Left ${group.name}" else "Joined ${group.name}!")
                }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Failed to update membership") }
        }
    }

    fun createEvent(
        title: String,
        description: String,
        category: String,
        timeBucket: String,
        dateTimeLabel: String,
        venueName: String,
        groupName: String,
        coverKey: String,
        coverUri: String?,
        latitude: Double? = null,
        longitude: Double? = null,
        scheduledAtMillis: Long? = null,
        onCreated: () -> Unit,
    ) {
        val hostName = (userProfileState.value as? UiState.Success)?.data?.displayName
            ?: currentUser.displayName
            ?: "Hangout Host"
        viewModelScope.launch {
            repository.createEvent(
                title = title,
                description = description,
                category = category,
                timeBucket = timeBucket,
                dateTimeLabel = dateTimeLabel,
                venueName = venueName,
                groupName = groupName,
                coverKey = coverKey,
                coverUri = coverUri,
                hostName = hostName,
                latitude = latitude,
                longitude = longitude,
                scheduledAtMillis = scheduledAtMillis,
            ).onSuccess {
                _toastMessages.tryEmit("Event published!")
                onCreated()
            }.onFailure {
                _toastMessages.tryEmit(it.localizedMessage ?: "Failed to create event")
            }
        }
    }

    fun createGroup(
        name: String,
        description: String,
        category: String,
        city: String,
        coverKey: String,
        onCreated: () -> Unit,
    ) {
        val ownerName = (userProfileState.value as? UiState.Success)?.data?.displayName
            ?: currentUser.displayName
            ?: "Hangout Organizer"
        viewModelScope.launch {
            repository.createGroup(name, description, category, city, coverKey, ownerName = ownerName)
                .onSuccess {
                    _toastMessages.tryEmit("Group created!")
                    onCreated()
                }
                .onFailure {
                    _toastMessages.tryEmit(it.localizedMessage ?: "Failed to create group")
                }
        }
    }

    fun updateGroup(
        groupId: String,
        name: String,
        description: String,
        category: String,
        city: String,
        coverKey: String,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            repository.updateGroup(groupId, name, description, category, city, coverKey)
                .onSuccess {
                    _toastMessages.tryEmit("Group updated!")
                    onDone()
                }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Could not update group") }
        }
    }

    fun rescheduleGroup(
        groupId: String,
        nextSessionLabel: String,
        nextSessionAtMillis: Long?,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            repository.rescheduleGroup(groupId, nextSessionLabel, nextSessionAtMillis)
                .onSuccess {
                    _toastMessages.tryEmit("Group rescheduled!")
                    onDone()
                }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Could not reschedule group") }
        }
    }

    fun passGroupOrganizer(
        groupId: String,
        newOwnerUid: String,
        newOwnerName: String,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            repository.passGroupOrganizer(groupId, newOwnerUid, newOwnerName)
                .onSuccess {
                    _toastMessages.tryEmit("Passed organizer role to $newOwnerName")
                    onDone()
                }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Could not transfer organizer") }
        }
    }

    fun stepDownAndLeaveGroup(
        group: HangoutGroup,
        alsoLeaveMembership: Boolean,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            repository.stepDownAndLeaveGroup(group, alsoLeaveMembership)
                .onSuccess {
                    _toastMessages.tryEmit(
                        if (alsoLeaveMembership) "Left ${group.name}. Another member can now become organizer."
                        else "Stepped down as organizer."
                    )
                    onDone()
                }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Could not leave as organizer") }
        }
    }

    fun claimGroupOrganizer(
        group: HangoutGroup,
        onDone: () -> Unit = {},
    ) {
        val myName = (userProfileState.value as? UiState.Success)?.data?.displayName
            ?: currentUser.displayName
            ?: "Hangout Organizer"
        val currentlyJoined = group.id in joinedGroupIds.value
        viewModelScope.launch {
            repository.claimGroupOrganizer(group, myName, currentlyJoined)
                .onSuccess {
                    _toastMessages.tryEmit("You are now the organizer of ${group.name}!")
                    onDone()
                }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Could not claim organizer role") }
        }
    }

    fun deleteGroup(
        groupId: String,
        groupName: String,
        onDeleted: () -> Unit,
    ) {
        viewModelScope.launch {
            repository.deleteGroup(groupId)
                .onSuccess {
                    _toastMessages.tryEmit("Deleted $groupName")
                    onDeleted()
                }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Could not delete group") }
        }
    }

    fun updateEvent(
        eventId: String,
        title: String,
        description: String,
        category: String,
        timeBucket: String,
        dateTimeLabel: String,
        scheduledAtMillis: Long?,
        venueName: String,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            repository.updateEvent(eventId, title, description, category, timeBucket, dateTimeLabel, scheduledAtMillis, venueName)
                .onSuccess {
                    _toastMessages.tryEmit("Event updated!")
                    onDone()
                }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Could not update event") }
        }
    }

    fun deleteEvent(
        eventId: String,
        title: String,
        onDeleted: () -> Unit,
    ) {
        viewModelScope.launch {
            repository.deleteEvent(eventId)
                .onSuccess {
                    _toastMessages.tryEmit("Deleted $title")
                    onDeleted()
                }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Could not delete event") }
        }
    }

    fun sendMessage(conversation: Conversation, text: String, onSent: () -> Unit) {
        val senderName = (userProfileState.value as? UiState.Success)?.data?.displayName
            ?: currentUser.displayName
            ?: "Hangout Member"
        viewModelScope.launch {
            repository.sendMessage(conversation, text, senderName)
                .onSuccess { onSent() }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Failed to send message") }
        }
    }

    fun createConversation(
        title: String,
        initialMessage: String,
        groupChat: Boolean,
        onCreated: (String) -> Unit,
    ) {
        val senderName = (userProfileState.value as? UiState.Success)?.data?.displayName
            ?: currentUser.displayName
            ?: "Hangout Member"
        viewModelScope.launch {
            repository.createConversation(title, initialMessage, groupChat, senderName)
                .onSuccess { convId ->
                    _activeConversationId.value = convId
                    onCreated(convId)
                }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Failed to start chat") }
        }
    }

    fun openOrCreateDirectConversation(
        targetUid: String,
        targetName: String,
        onReady: (String) -> Unit,
    ) {
        val myName = (userProfileState.value as? UiState.Success)?.data?.displayName
            ?: currentUser.displayName
            ?: "Hangout Member"
        viewModelScope.launch {
            repository.openOrCreateDirectConversation(targetUid, targetName, myName)
                .onSuccess { convId ->
                    _activeConversationId.value = convId
                    onReady(convId)
                }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Could not open chat") }
        }
    }

    fun openOrCreateEventGroupChat(
        event: HangoutEvent,
        attendees: List<EventAttendee>,
        onReady: (String) -> Unit,
    ) {
        val myName = (userProfileState.value as? UiState.Success)?.data?.displayName
            ?: currentUser.displayName
            ?: "Hangout Member"
        viewModelScope.launch {
            repository.openOrCreateEventGroupChat(event, attendees, myName)
                .onSuccess { convId ->
                    _activeConversationId.value = convId
                    onReady(convId)
                }
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Could not open event chat") }
        }
    }
}
