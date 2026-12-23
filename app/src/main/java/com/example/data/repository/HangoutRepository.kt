package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.EventAttendee
import com.example.data.model.GroupMember
import com.example.data.model.HangoutEvent
import com.example.data.model.HangoutGroup
import com.example.data.model.UserEventRef
import com.example.data.model.UserGroupRef
import com.example.data.model.UserProfile
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class HangoutRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Hangout.")
    }

    private fun <T> handleFlowError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        scopedUid: String,
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == scopedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error -> handleFlowError<UserProfile?>(error, OperationType.GET, path, uid) }
        )
    }

    fun observeUserRsvps(userId: String): Flow<Set<String>> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "users/$uid/rsvps"
        emitAll(
            db.collection("users").document(uid).collection("rsvps")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserEventRef::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.eventId.ifBlank { it.id } }
                        .toSet()
                }
                .catch { error -> handleFlowError<Set<String>>(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeUserBookmarks(userId: String): Flow<Set<String>> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "users/$uid/bookmarks"
        emitAll(
            db.collection("users").document(uid).collection("bookmarks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserEventRef::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.eventId.ifBlank { it.id } }
                        .toSet()
                }
                .catch { error -> handleFlowError<Set<String>>(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeUserJoinedGroups(userId: String): Flow<Set<String>> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "users/$uid/joinedGroups"
        emitAll(
            db.collection("users").document(uid).collection("joinedGroups")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserGroupRef::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.groupId.ifBlank { it.id } }
                        .toSet()
                }
                .catch { error -> handleFlowError<Set<String>>(error, OperationType.LIST, path, uid) }
        )
    }

    fun observePublicEvents(userId: String): Flow<List<HangoutEvent>> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "events"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(HangoutEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> handleFlowError<List<HangoutEvent>>(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeEventAttendees(eventId: String, userId: String): Flow<List<EventAttendee>> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "events/$eventId/attendees"
        emitAll(
            db.collection("events").document(eventId).collection("attendees")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(EventAttendee::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleFlowError<List<EventAttendee>>(error, OperationType.LIST, path, uid) }
        )
    }

    fun observePublicGroups(userId: String): Flow<List<HangoutGroup>> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "groups"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(HangoutGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.memberCount }
                }
                .catch { error -> handleFlowError<List<HangoutGroup>>(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeGroupMembers(groupId: String, userId: String): Flow<List<GroupMember>> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "groups/$groupId/members"
        emitAll(
            db.collection("groups").document(groupId).collection("members")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(GroupMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleFlowError<List<GroupMember>>(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeConversations(userId: String): Flow<List<Conversation>> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "conversations"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> handleFlowError<List<Conversation>>(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeMessages(conversationId: String, userId: String): Flow<List<ChatMessage>> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(Long.MAX_VALUE / 2, 0) }
                }
                .catch { error -> handleFlowError<List<ChatMessage>>(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun ensureUserProfileAndSeedStarterData(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        return try {
            val displayName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Hangout Member").take(60)
            val avatarUrl = user.photoUrl?.toString()?.take(500)

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "city" to "New York",
                    "avatarUrl" to avatarUrl,
                    "passions" to listOf("Social activities", "Hiking", "Ceramics"),
                    "onboardingDone" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                userRef.set(profilePayload).await()
            }

            // Seed starter groups if none exist yet
            val groupsEmpty = db.collection("groups")
                .whereEqualTo("visibility", "public")
                .limit(1)
                .get()
                .await()
                .isEmpty

            if (groupsEmpty) {
                seedStarterGroups(uid, displayName)
            }

            // Seed starter events if none exist yet
            val eventsEmpty = db.collection("events")
                .whereEqualTo("visibility", "public")
                .limit(1)
                .get()
                .await()
                .isEmpty

            if (eventsEmpty) {
                seedStarterEvents(uid, displayName)
            }

            // Seed starter conversations for this user if empty
            val convsEmpty = db.collection("conversations")
                .whereArrayContains("participantUids", uid)
                .limit(1)
                .get()
                .await()
                .isEmpty

            if (convsEmpty) {
                seedStarterConversations(uid, displayName)
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    private suspend fun seedStarterGroups(uid: String, displayName: String) {
        val safeName = displayName.trim().take(60).ifEmpty { "Hangout Member" }
        val initials = safeName.split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }.ifEmpty { "HM" }
        val starterGroups = listOf(
            "seed_grp_food" to mapOf(
                "ownerUid" to uid,
                "ownerName" to safeName,
                "name" to "NYC Food Fanatics",
                "description" to "Weekly park picnics, hidden supper clubs, and casual neighborhood bites.",
                "category" to "Food & Drink",
                "city" to "New York",
                "memberCount" to 248L,
                "coverKey" to "picnic",
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            "seed_grp_botanical" to mapOf(
                "ownerUid" to uid,
                "ownerName" to safeName,
                "name" to "Faye - Botanical Studio",
                "description" to "Plant swaps, ceramic planter workshops, and cozy Sunday creative mornings.",
                "category" to "Arts & Culture",
                "city" to "New York",
                "memberCount" to 35L,
                "coverKey" to "pottery",
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            "seed_grp_runners" to mapOf(
                "ownerUid" to uid,
                "ownerName" to safeName,
                "name" to "Runners of NY",
                "description" to "All-pace morning trail runs, sunset ridge hikes, and post-run iced matcha.",
                "category" to "Fitness",
                "city" to "New York",
                "memberCount" to 108L,
                "coverKey" to "hiking",
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
        starterGroups.forEach { (id, payload) ->
            db.collection("groups").document(id).set(payload).await()
        }
        // Pre-join NYC Food Fanatics so "Your groups" shows a rich Joined! card immediately
        db.collection("users").document(uid).collection("joinedGroups").document("seed_grp_food").set(
            mapOf(
                "groupId" to "seed_grp_food",
                "groupName" to "NYC Food Fanatics",
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        db.collection("groups").document("seed_grp_food").collection("members").document(uid).set(
            mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "avatarInitials" to initials,
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    private suspend fun seedStarterEvents(uid: String, displayName: String) {
        val starterEvents = listOf(
            "seed_evt_park" to mapOf(
                "hostUid" to uid,
                "hostName" to displayName,
                "title" to "Hang out at the park",
                "description" to "Bring a picnic blanket, grab a slice, and meet warm new faces on the Great Lawn.",
                "category" to "Social activities",
                "timeBucket" to "today",
                "dateTimeLabel" to "Tue, Jun 10 • 11:30 AM EDT",
                "venueName" to "Central Park",
                "mapX" to 0.44,
                "mapY" to 0.34,
                "latitude" to 40.7829,
                "longitude" to -73.9654,
                "groupId" to "seed_grp_food",
                "groupName" to "NYC Food Fanatics",
                "rating" to 4.9,
                "attendeeCount" to 107L,
                "coverKey" to "picnic",
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            "seed_evt_brunch" to mapOf(
                "hostUid" to uid,
                "hostName" to displayName,
                "title" to "Brunch & clay",
                "description" to "Hand-build your own mug over pastries and espresso in our sunny ceramic studio.",
                "category" to "Hobbies",
                "timeBucket" to "tomorrow",
                "dateTimeLabel" to "Wed, Jun 11 • 10:30 AM EDT",
                "venueName" to "West Village Studio",
                "mapX" to 0.26,
                "mapY" to 0.62,
                "latitude" to 40.7336,
                "longitude" to -74.0027,
                "groupId" to "seed_grp_botanical",
                "groupName" to "Faye - Botanical Studio",
                "rating" to 4.8,
                "attendeeCount" to 24L,
                "coverKey" to "pottery",
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            "seed_evt_hike" to mapOf(
                "hostUid" to uid,
                "hostName" to displayName,
                "title" to "Golden Hour Ridge Hike",
                "description" to "Scenic 5-mile coastal loop followed by sunset tacos. Beginners very welcome!",
                "category" to "Outdoors",
                "timeBucket" to "weekend",
                "dateTimeLabel" to "Sat, Jun 14 • 4:30 PM EDT",
                "venueName" to "Hudson Highlands Trail",
                "mapX" to 0.72,
                "mapY" to 0.28,
                "latitude" to 41.4290,
                "longitude" to -73.9560,
                "groupId" to "seed_grp_runners",
                "groupName" to "Runners of NY",
                "rating" to 4.9,
                "attendeeCount" to 42L,
                "coverKey" to "hiking",
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            "seed_evt_cafe" to mapOf(
                "hostUid" to uid,
                "hostName" to displayName,
                "title" to "Espresso & Sketchbook Social",
                "description" to "Casual courtyard table for sketching, swapping city tips, and making new friends.",
                "category" to "Arts & Culture",
                "timeBucket" to "upcoming",
                "dateTimeLabel" to "Sun, Jun 15 • 2:00 PM EDT",
                "venueName" to "SoHo Garden Cafe",
                "mapX" to 0.58,
                "mapY" to 0.72,
                "latitude" to 40.7233,
                "longitude" to -74.0030,
                "groupId" to "seed_grp_food",
                "groupName" to "NYC Food Fanatics",
                "rating" to 4.7,
                "attendeeCount" to 19L,
                "coverKey" to "welcome",
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
        starterEvents.forEach { (id, payload) ->
            db.collection("events").document(id).set(payload).await()
        }
    }

    private suspend fun seedStarterConversations(uid: String, displayName: String) {
        val convs = listOf(
            "seed_conv_isla_${uid.take(16)}" to mapOf(
                "title" to "Isla Banks",
                "groupChat" to false,
                "creatorUid" to uid,
                "participantUids" to listOf(uid, "member_isla"),
                "participantNames" to listOf(displayName, "Isla Banks"),
                "lastMessage" to "Nice to hear from you! Are you coming to the park?",
                "lastSenderUid" to "member_isla",
                "unreadByUids" to listOf(uid),
                "avatarKey" to "picnic",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            "seed_conv_ava_${uid.take(16)}" to mapOf(
                "title" to "Ava Taylor",
                "groupChat" to false,
                "creatorUid" to uid,
                "participantUids" to listOf(uid, "member_ava"),
                "participantNames" to listOf(displayName, "Ava Taylor"),
                "lastMessage" to "You know what to do :D",
                "lastSenderUid" to uid,
                "unreadByUids" to emptyList<String>(),
                "avatarKey" to "hiking",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            "seed_conv_freya_${uid.take(16)}" to mapOf(
                "title" to "Freya Miller",
                "groupChat" to false,
                "creatorUid" to uid,
                "participantUids" to listOf(uid, "member_freya"),
                "participantNames" to listOf(displayName, "Freya Miller"),
                "lastMessage" to "This is super nice!! I'm glad for you",
                "lastSenderUid" to "member_freya",
                "unreadByUids" to listOf(uid),
                "avatarKey" to "pottery",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            "seed_conv_crew_${uid.take(16)}" to mapOf(
                "title" to "Noe Jones, Kaya Hu, Albe Mayer",
                "groupChat" to true,
                "creatorUid" to uid,
                "participantUids" to listOf(uid, "member_noe", "member_kaya"),
                "participantNames" to listOf(displayName, "Noe Jones", "Kaya Hu"),
                "lastMessage" to "Guysss let's organize again!",
                "lastSenderUid" to "member_noe",
                "unreadByUids" to listOf(uid),
                "avatarKey" to "welcome",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
        convs.forEach { (id, payload) ->
            db.collection("conversations").document(id).set(payload).await()
        }
    }

    suspend fun savePassions(passions: List<String>, city: String, onboardingDone: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val cleaned = passions.map { it.trim().take(40) }.filter { it.isNotEmpty() }.distinct().take(20)
            db.collection("users").document(uid).update(
                mapOf(
                    "passions" to cleaned,
                    "city" to city.trim().take(60).ifEmpty { "New York" },
                    "onboardingDone" to onboardingDone,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(displayName: String, city: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val cleanName = displayName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty" }
            val cleanCity = city.trim().take(60).ifEmpty { "New York" }
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "city" to cleanCity,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleRsvp(event: HangoutEvent, currentlyGoing: Boolean, displayName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val eventPath = "events/${event.id}"
        return try {
            require(event.id.isNotBlank()) { "Event ID must not be blank" }
            if (currentlyGoing) {
                db.collection("users").document(uid).collection("rsvps").document(event.id).delete().await()
                db.collection("events").document(event.id).collection("attendees").document(uid).delete().await()
                if (event.attendeeCount > 0) {
                    db.collection("events").document(event.id).update(
                        mapOf(
                            "attendeeCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            } else {
                val safeName = displayName.trim().take(60).ifEmpty { "Hangout Member" }
                val initials = safeName.split(" ").filter { it.isNotBlank() }.take(2)
                    .joinToString("") { it.first().uppercaseChar().toString() }.ifEmpty { "HM" }
                db.collection("users").document(uid).collection("rsvps").document(event.id).set(
                    mapOf(
                        "eventId" to event.id,
                        "title" to event.title.take(80),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                db.collection("events").document(event.id).collection("attendees").document(uid).set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "avatarInitials" to initials,
                        "visibility" to "public",
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                db.collection("events").document(event.id).update(
                    mapOf(
                        "attendeeCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, eventPath)
            Result.failure(e)
        }
    }

    suspend fun toggleBookmark(event: HangoutEvent, currentlyBookmarked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/bookmarks/${event.id}"
        return try {
            require(event.id.isNotBlank()) { "Event ID must not be blank" }
            val ref = db.collection("users").document(uid).collection("bookmarks").document(event.id)
            if (currentlyBookmarked) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "eventId" to event.id,
                        "title" to event.title.take(80),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleJoinGroup(
        group: HangoutGroup,
        currentlyJoined: Boolean,
        displayName: String = "Hangout Member",
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "groups/${group.id}"
        return try {
            require(group.id.isNotBlank()) { "Group ID must not be blank" }
            val userGroupRef = db.collection("users").document(uid).collection("joinedGroups").document(group.id)
            val memberRef = db.collection("groups").document(group.id).collection("members").document(uid)
            if (currentlyJoined) {
                userGroupRef.delete().await()
                memberRef.delete().await()
                if (group.memberCount > 0) {
                    db.collection("groups").document(group.id).update(
                        mapOf(
                            "memberCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            } else {
                val safeName = displayName.trim().take(60).ifEmpty { "Hangout Member" }
                val initials = safeName.split(" ").filter { it.isNotBlank() }.take(2)
                    .joinToString("") { it.first().uppercaseChar().toString() }.ifEmpty { "HM" }
                userGroupRef.set(
                    mapOf(
                        "groupId" to group.id,
                        "groupName" to group.name.take(80),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                memberRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "avatarInitials" to initials,
                        "visibility" to "public",
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                db.collection("groups").document(group.id).update(
                    mapOf(
                        "memberCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createEvent(
        title: String,
        description: String,
        category: String,
        timeBucket: String,
        dateTimeLabel: String,
        venueName: String,
        groupName: String,
        coverKey: String,
        coverUri: String?,
        hostName: String,
        latitude: Double? = null,
        longitude: Double? = null,
        scheduledAtMillis: Long? = null,
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val eventId = "evt_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "events/$eventId"
        return try {
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.length >= 2) { "Event title must be at least 2 characters." }
            val cleanVenue = venueName.trim().take(80)
            require(cleanVenue.length >= 2) { "Venue name must be at least 2 characters." }
            val cleanDate = dateTimeLabel.trim().take(80).ifEmpty { "This Weekend • 3:00 PM" }
            val cleanGroup = groupName.trim().take(80).ifEmpty { "Hangout Community" }
            val safeHost = hostName.trim().take(60).ifEmpty { "Hangout Host" }

            // Spread newly created pins cleanly around the center of the map
            val hash = eventId.hashCode()
            val mapX = (0.20 + ((hash and 0xFF) / 255.0) * 0.60).coerceIn(0.15, 0.85)
            val mapY = (0.20 + (((hash shr 8) and 0xFF) / 255.0) * 0.60).coerceIn(0.15, 0.85)

            val payload = mapOf(
                "hostUid" to uid,
                "hostName" to safeHost,
                "title" to cleanTitle,
                "description" to description.trim().take(600),
                "category" to category.take(40).ifEmpty { "Social activities" },
                "timeBucket" to timeBucket.takeIf { it in listOf("upcoming", "today", "tomorrow", "weekend") }.orEmpty().ifEmpty { "upcoming" },
                "dateTimeLabel" to cleanDate,
                "scheduledAtMillis" to scheduledAtMillis?.coerceAtLeast(0L),
                "venueName" to cleanVenue,
                "mapX" to mapX,
                "mapY" to mapY,
                "latitude" to latitude?.coerceIn(-90.0, 90.0),
                "longitude" to longitude?.coerceIn(-180.0, 180.0),
                "groupId" to "community",
                "groupName" to cleanGroup,
                "rating" to 5.0,
                "attendeeCount" to 1L,
                "coverKey" to coverKey.take(40).ifEmpty { "picnic" },
                "coverUri" to coverUri?.takeIf { it.isNotBlank() }?.take(500),
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            db.collection("events").document(eventId).set(payload).await()
            val initials = safeHost.split(" ").filter { it.isNotBlank() }.take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }.ifEmpty { "HH" }
            db.collection("events").document(eventId).collection("attendees").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "displayName" to safeHost,
                    "avatarInitials" to initials,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            db.collection("users").document(uid).collection("rsvps").document(eventId).set(
                mapOf(
                    "eventId" to eventId,
                    "title" to cleanTitle,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(eventId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createGroup(
        name: String,
        description: String,
        category: String,
        city: String,
        coverKey: String,
        ownerName: String = "Hangout Organizer",
        nextSessionLabel: String = "",
        nextSessionAtMillis: Long? = null,
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val groupId = "grp_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "groups/$groupId"
        return try {
            val cleanName = name.trim().take(80)
            require(cleanName.length >= 2) { "Group name must be at least 2 characters." }
            val safeOwner = ownerName.trim().take(60).ifEmpty { "Hangout Organizer" }
            val initials = safeOwner.split(" ").filter { it.isNotBlank() }.take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }.ifEmpty { "HO" }
            val payload = mapOf(
                "ownerUid" to uid,
                "ownerName" to safeOwner,
                "name" to cleanName,
                "description" to description.trim().take(500),
                "category" to category.take(40).ifEmpty { "Hobbies" },
                "city" to city.trim().take(60).ifEmpty { "New York" },
                "memberCount" to 1L,
                "coverKey" to coverKey.take(40).ifEmpty { "pottery" },
                "nextSessionLabel" to nextSessionLabel.trim().take(80).takeIf { it.isNotEmpty() },
                "nextSessionAtMillis" to nextSessionAtMillis?.coerceAtLeast(0L),
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.collection("groups").document(groupId).set(payload).await()
            db.collection("groups").document(groupId).collection("members").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "displayName" to safeOwner,
                    "avatarInitials" to initials,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            db.collection("users").document(uid).collection("joinedGroups").document(groupId).set(
                mapOf(
                    "groupId" to groupId,
                    "groupName" to cleanName,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(groupId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGroup(
        groupId: String,
        name: String,
        description: String,
        category: String,
        city: String,
        coverKey: String,
    ): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "groups/$groupId"
        return try {
            val cleanName = name.trim().take(80)
            require(cleanName.length >= 2) { "Group name must be at least 2 characters." }
            db.collection("groups").document(groupId).update(
                mapOf(
                    "name" to cleanName,
                    "description" to description.trim().take(500),
                    "category" to category.take(40).ifEmpty { "Hobbies" },
                    "city" to city.trim().take(60).ifEmpty { "New York" },
                    "coverKey" to coverKey.take(40).ifEmpty { "pottery" },
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rescheduleGroup(
        groupId: String,
        nextSessionLabel: String,
        nextSessionAtMillis: Long?,
    ): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "groups/$groupId"
        return try {
            val cleanLabel = nextSessionLabel.trim().take(80)
            val updates = mutableMapOf<String, Any>(
                "nextSessionLabel" to cleanLabel,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (nextSessionAtMillis != null && nextSessionAtMillis >= 0L) {
                updates["nextSessionAtMillis"] = nextSessionAtMillis
            }
            db.collection("groups").document(groupId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun passGroupOrganizer(
        groupId: String,
        newOwnerUid: String,
        newOwnerName: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "groups/$groupId"
        return try {
            val cleanNewUid = newOwnerUid.trim().take(128)
            require(cleanNewUid.isNotEmpty() && cleanNewUid != uid) { "Select another member to become organizer." }
            val cleanNewName = newOwnerName.trim().take(60).ifEmpty { "Group Member" }
            db.collection("groups").document(groupId).update(
                mapOf(
                    "ownerUid" to cleanNewUid,
                    "ownerName" to cleanNewName,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun stepDownAndLeaveGroup(group: HangoutGroup, alsoLeaveMembership: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "groups/${group.id}"
        return try {
            val updates = mutableMapOf<String, Any>(
                "ownerUid" to "",
                "ownerName" to "",
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (alsoLeaveMembership) {
                if (group.memberCount > 0) {
                    updates["memberCount"] = FieldValue.increment(-1L)
                }
                db.collection("users").document(uid).collection("joinedGroups").document(group.id).delete().await()
                db.collection("groups").document(group.id).collection("members").document(uid).delete().await()
            }
            db.collection("groups").document(group.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimGroupOrganizer(
        group: HangoutGroup,
        displayName: String,
        currentlyJoined: Boolean,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "groups/${group.id}"
        return try {
            val safeName = displayName.trim().take(60).ifEmpty { "Hangout Member" }
            val initials = safeName.split(" ").filter { it.isNotBlank() }.take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }.ifEmpty { "HM" }
            val updates = mutableMapOf<String, Any>(
                "ownerUid" to uid,
                "ownerName" to safeName,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!currentlyJoined) {
                updates["memberCount"] = FieldValue.increment(1L)
                db.collection("users").document(uid).collection("joinedGroups").document(group.id).set(
                    mapOf(
                        "groupId" to group.id,
                        "groupName" to group.name.take(80),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                db.collection("groups").document(group.id).collection("members").document(uid).set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "avatarInitials" to initials,
                        "visibility" to "public",
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            db.collection("groups").document(group.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGroup(groupId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "groups/$groupId"
        return try {
            db.collection("users").document(uid).collection("joinedGroups").document(groupId).delete().await()
            db.collection("groups").document(groupId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateEvent(
        eventId: String,
        title: String,
        description: String,
        category: String,
        timeBucket: String,
        dateTimeLabel: String,
        scheduledAtMillis: Long?,
        venueName: String,
    ): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "events/$eventId"
        return try {
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.length >= 2) { "Event title must be at least 2 characters." }
            val cleanVenue = venueName.trim().take(80)
            require(cleanVenue.length >= 2) { "Venue name must be at least 2 characters." }
            val updates = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "description" to description.trim().take(600),
                "category" to category.take(40).ifEmpty { "Social activities" },
                "timeBucket" to timeBucket.takeIf { it in listOf("upcoming", "today", "tomorrow", "weekend") }.orEmpty().ifEmpty { "upcoming" },
                "dateTimeLabel" to dateTimeLabel.trim().take(80).ifEmpty { "Upcoming" },
                "venueName" to cleanVenue,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (scheduledAtMillis != null && scheduledAtMillis >= 0L) {
                updates["scheduledAtMillis"] = scheduledAtMillis
            }
            db.collection("events").document(eventId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteEvent(eventId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "events/$eventId"
        return try {
            db.collection("users").document(uid).collection("rsvps").document(eventId).delete().await()
            db.collection("events").document(eventId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(conversation: Conversation, text: String, senderName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "conversations/${conversation.id}/messages/$msgId"
        return try {
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty()) { "Message cannot be empty." }
            val safeSender = senderName.trim().take(60).ifEmpty { "Hangout Member" }

            db.collection("conversations").document(conversation.id)
                .collection("messages").document(msgId)
                .set(
                    mapOf(
                        "conversationId" to conversation.id,
                        "senderUid" to uid,
                        "senderName" to safeSender,
                        "text" to cleanText,
                        "participantUids" to conversation.participantUids.take(20),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()

            val otherUnread = conversation.participantUids.filter { it != uid }.take(20)
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "lastMessage" to cleanText.take(300),
                    "lastSenderUid" to uid,
                    "unreadByUids" to otherUnread,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markConversationRead(conversation: Conversation): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (uid !in conversation.unreadByUids) return Result.success(Unit)
        val path = "conversations/${conversation.id}"
        return try {
            val updatedUnread = conversation.unreadByUids.filter { it != uid }
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "unreadByUids" to updatedUnread,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createConversation(
        title: String,
        initialMessage: String,
        groupChat: Boolean,
        senderName: String,
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val convId = "conv_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "conversations/$convId"
        return try {
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Recipient or group name is required." }
            val cleanMsg = initialMessage.trim().take(300).ifEmpty { "Hey! Excited to hang out!" }
            val safeSender = senderName.trim().take(60).ifEmpty { "Hangout Member" }

            val participants = listOf(uid, "member_community")
            db.collection("conversations").document(convId).set(
                mapOf(
                    "title" to cleanTitle,
                    "groupChat" to groupChat,
                    "creatorUid" to uid,
                    "participantUids" to participants,
                    "participantNames" to listOf(safeSender, cleanTitle),
                    "lastMessage" to cleanMsg,
                    "lastSenderUid" to uid,
                    "unreadByUids" to emptyList<String>(),
                    "avatarKey" to if (groupChat) "welcome" else "picnic",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            db.collection("conversations").document(convId).collection("messages").document(msgId).set(
                mapOf(
                    "conversationId" to convId,
                    "senderUid" to uid,
                    "senderName" to safeSender,
                    "text" to cleanMsg,
                    "participantUids" to participants,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun openOrCreateDirectConversation(
        targetUid: String,
        targetName: String,
        myName: String,
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanTargetUid = targetUid.trim().take(128)
        if (cleanTargetUid.isEmpty() || cleanTargetUid == uid) {
            return Result.failure(IllegalArgumentException("Select another participant to chat with."))
        }
        val safeMyName = myName.trim().take(60).ifEmpty { "Hangout Member" }
        val safeTargetName = targetName.trim().take(60).ifEmpty { "Hangout Member" }
        val path = "conversations"
        return try {
            val existingSnap = db.collection("conversations")
                .whereArrayContains("participantUids", uid)
                .get()
                .await()
            val existing = existingSnap.toObjects(Conversation::class.java)
                .firstOrNull { conv ->
                    !conv.groupChat &&
                        conv.participantUids.size == 2 &&
                        cleanTargetUid in conv.participantUids
                }
            if (existing != null) {
                if (uid in existing.unreadByUids) {
                    markConversationRead(existing)
                }
                return Result.success(existing.id)
            }

            val convId = "conv_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val participants = listOf(uid, cleanTargetUid)
            val initialMsg = "Hey $safeTargetName! Excited for the hangout."
            db.collection("conversations").document(convId).set(
                mapOf(
                    "title" to safeTargetName.take(80),
                    "groupChat" to false,
                    "creatorUid" to uid,
                    "participantUids" to participants,
                    "participantNames" to listOf(safeMyName, safeTargetName),
                    "lastMessage" to initialMsg.take(300),
                    "lastSenderUid" to uid,
                    "unreadByUids" to listOf(cleanTargetUid),
                    "avatarKey" to "picnic",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            db.collection("conversations").document(convId).collection("messages").document(msgId).set(
                mapOf(
                    "conversationId" to convId,
                    "senderUid" to uid,
                    "senderName" to safeMyName,
                    "text" to initialMsg,
                    "participantUids" to participants,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun openOrCreateEventGroupChat(
        event: HangoutEvent,
        attendees: List<EventAttendee>,
        myName: String,
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeMyName = myName.trim().take(60).ifEmpty { "Hangout Member" }
        val convId = "conv_evt_${event.id}".take(128)
        val path = "conversations/$convId"
        return try {
            // Ensure current user has an attendee entry if they joined via host/legacy flow
            if (attendees.none { it.userId == uid }) {
                val initials = safeMyName.split(" ").filter { it.isNotBlank() }.take(2)
                    .joinToString("") { it.first().uppercaseChar().toString() }.ifEmpty { "HM" }
                db.collection("events").document(event.id).collection("attendees").document(uid).set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeMyName,
                        "avatarInitials" to initials,
                        "visibility" to "public",
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            val convRef = db.collection("conversations").document(convId)
            val snap = convRef.get().await()
            if (!snap.exists()) {
                val paired = linkedMapOf<String, String>()
                paired[uid] = safeMyName
                attendees.forEach { att ->
                    val attUid = att.userId.trim()
                    if (attUid.isNotEmpty() && !paired.containsKey(attUid)) {
                        paired[attUid] = att.displayName.trim().take(60).ifEmpty { "Member" }
                    }
                }
                val participantUids = paired.keys.take(20)
                val participantNames = participantUids.map { paired[it] ?: "Member" }
                val welcomeMsg = "Welcome to ${event.title.take(48)} group chat!"
                convRef.set(
                    mapOf(
                        "title" to event.title.trim().take(80).ifEmpty { "Event Chat" },
                        "groupChat" to true,
                        "eventId" to event.id,
                        "creatorUid" to uid,
                        "participantUids" to participantUids,
                        "participantNames" to participantNames,
                        "lastMessage" to welcomeMsg.take(300),
                        "lastSenderUid" to uid,
                        "unreadByUids" to participantUids.filter { it != uid },
                        "avatarKey" to event.coverKey.take(40).ifEmpty { "welcome" },
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()

                val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                convRef.collection("messages").document(msgId).set(
                    mapOf(
                        "conversationId" to convId,
                        "senderUid" to uid,
                        "senderName" to safeMyName,
                        "text" to welcomeMsg,
                        "participantUids" to participantUids,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val existing = snap.toObject(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null && uid !in existing.participantUids && existing.participantUids.size < 20) {
                    val updatedUids = existing.participantUids + uid
                    val updatedNames = existing.participantNames + safeMyName
                    convRef.update(
                        mapOf(
                            "participantUids" to updatedUids,
                            "participantNames" to updatedNames,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
