package com.example.ui.groups

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.R
import com.example.data.model.GroupMember
import com.example.data.model.HangoutCatalog
import com.example.data.model.HangoutEvent
import com.example.data.model.HangoutGroup
import com.example.data.model.UiState
import com.example.ui.components.HangoutCoverImage
import com.example.ui.components.HangoutEmptyState
import com.example.ui.components.HangoutErrorState
import com.example.ui.components.HangoutLoadingState
import com.example.ui.theme.HangoutAmberSoft
import com.example.ui.theme.HangoutCoral
import com.example.ui.theme.HangoutInk
import com.example.ui.theme.HangoutOutline
import com.example.ui.theme.HangoutSurfaceSoft
import com.example.ui.theme.HangoutViolet
import com.example.ui.theme.HangoutVioletSoft
import com.example.ui.theme.HangoutWhite

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GroupsScreen(
    groupsState: UiState<List<HangoutGroup>>,
    eventsState: UiState<List<HangoutEvent>>,
    joinedGroupIds: Set<String>,
    currentUserId: String = "",
    activeGroupMembers: List<GroupMember> = emptyList(),
    onGroupSelected: (String?) -> Unit = {},
    onToggleJoinGroup: (HangoutGroup) -> Unit,
    onCreateGroup: (name: String, description: String, category: String, city: String, coverKey: String, onDone: () -> Unit) -> Unit,
    onUpdateGroup: (groupId: String, name: String, description: String, category: String, city: String, coverKey: String, onDone: () -> Unit) -> Unit = { _, _, _, _, _, _, onDone -> onDone() },
    onRescheduleGroup: (groupId: String, nextSessionLabel: String, nextSessionAtMillis: Long?, onDone: () -> Unit) -> Unit = { _, _, _, onDone -> onDone() },
    onPassOrganizer: (groupId: String, newOwnerUid: String, newOwnerName: String, onDone: () -> Unit) -> Unit = { _, _, _, onDone -> onDone() },
    onStepDownAndLeave: (group: HangoutGroup, alsoLeaveMembership: Boolean, onDone: () -> Unit) -> Unit = { _, _, onDone -> onDone() },
    onClaimOrganizer: (group: HangoutGroup) -> Unit = {},
    onDeleteGroup: (groupId: String, groupName: String, onDone: () -> Unit) -> Unit = { _, _, onDone -> onDone() },
    onEventClick: (HangoutEvent) -> Unit,
) {
    var selectedGroup by remember { mutableStateOf<HangoutGroup?>(null) }
    var showCreateGroupSheet by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<HangoutGroup?>(null) }
    var reschedulingGroup by remember { mutableStateOf<HangoutGroup?>(null) }
    var passingOrganizerGroup by remember { mutableStateOf<HangoutGroup?>(null) }
    var deletingGroup by remember { mutableStateOf<HangoutGroup?>(null) }
    var organizerLeavePromptGroup by remember { mutableStateOf<HangoutGroup?>(null) }

    fun openGroupDetail(group: HangoutGroup) {
        selectedGroup = group
        onGroupSelected(group.id)
    }

    fun closeGroupDetail() {
        selectedGroup = null
        onGroupSelected(null)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HangoutWhite),
    ) {
        when (groupsState) {
            is UiState.Loading -> HangoutLoadingState("Loading groups…")
            is UiState.Error -> HangoutErrorState(groupsState.message)
            is UiState.Success -> {
                val allGroups = groupsState.data
                val yourGroups = allGroups.filter { it.id in joinedGroupIds }
                val moreGroups = allGroups.filter { it.id !in joinedGroupIds }

                if (allGroups.isEmpty()) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        HangoutEmptyState(
                            title = "No groups yet",
                            subtitle = "Start a community around what you love.",
                            actionLabel = "Start a Group",
                            onAction = { showCreateGroupSheet = true },
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("groups_list"),
                    ) {
                        item {
                            Column(modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
                                Text(
                                    text = "Join groups of like-minded people",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = HangoutInk,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Connect locally and get ready for meaningful conversations.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (yourGroups.isNotEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.groups_your_groups),
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                                )
                            }
                            items(yourGroups, key = { "joined_${it.id}" }) { group ->
                                JoinedGroupHeroCard(
                                    group = group,
                                    isOrganizer = currentUserId.isNotBlank() && group.ownerUid == currentUserId,
                                    onClick = { openGroupDetail(group) },
                                )
                            }
                        }

                        item {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.groups_find_more),
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                            )
                        }

                        items(moreGroups, key = { "more_${it.id}" }) { group ->
                            GroupDirectoryRowCard(
                                group = group,
                                isJoined = false,
                                isOrganizer = currentUserId.isNotBlank() && group.ownerUid == currentUserId,
                                onCardClick = { openGroupDetail(group) },
                                onToggleJoin = { onToggleJoinGroup(group) },
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateGroupSheet = true },
            containerColor = HangoutViolet,
            contentColor = HangoutWhite,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 16.dp)
                .testTag("create_group_fab"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Start a Group")
        }
    }

    // Group Detail Modal Sheet
    val detailGroup = selectedGroup?.let { current ->
        (groupsState as? UiState.Success)?.data?.firstOrNull { it.id == current.id } ?: current
    }
    if (detailGroup != null) {
        val isJoined = detailGroup.id in joinedGroupIds
        val isOrganizer = currentUserId.isNotBlank() && detailGroup.ownerUid == currentUserId
        val needsOrganizer = detailGroup.ownerUid.isBlank()
        val groupEvents = (eventsState as? UiState.Success)?.data?.filter {
            it.groupId == detailGroup.id || it.groupName.equals(detailGroup.name, ignoreCase = true)
        } ?: emptyList()

        ModalBottomSheet(
            onDismissRequest = ::closeGroupDetail,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = HangoutWhite,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 12.dp),
            ) {
                HangoutCoverImage(
                    coverKey = detailGroup.coverKey,
                    contentDescription = detailGroup.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(20.dp)),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(color = HangoutVioletSoft, shape = RoundedCornerShape(50)) {
                        Text(
                            text = detailGroup.category,
                            style = MaterialTheme.typography.labelMedium,
                            color = HangoutViolet,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                    Surface(color = HangoutSurfaceSoft, shape = RoundedCornerShape(50)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = HangoutCoral, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(detailGroup.city, style = MaterialTheme.typography.labelMedium, color = HangoutInk)
                        }
                    }
                    if (isOrganizer) {
                        Surface(color = HangoutAmberSoft, shape = RoundedCornerShape(50)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = HangoutInk, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Organizer", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = HangoutInk)
                            }
                        }
                    }
                }
                Text(detailGroup.name, style = MaterialTheme.typography.headlineMedium)
                val orgText = when {
                    needsOrganizer -> "${detailGroup.memberCount} members • No organizer"
                    isOrganizer -> "${detailGroup.memberCount} members • Organized by you"
                    detailGroup.ownerName.isNotBlank() -> "${detailGroup.memberCount} members • Organizer: ${detailGroup.ownerName}"
                    else -> "${detailGroup.memberCount} members"
                }
                Text(orgText, style = MaterialTheme.typography.labelLarge, color = if (needsOrganizer) HangoutCoral else HangoutViolet)

                if (detailGroup.nextSessionLabel.isNotBlank()) {
                    Surface(
                        color = HangoutVioletSoft,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("group_next_session_card"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = HangoutViolet, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Next meetup: ${detailGroup.nextSessionLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                color = HangoutViolet,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                if (needsOrganizer) {
                    Surface(
                        color = HangoutAmberSoft,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, HangoutViolet.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth().testTag("group_needs_organizer_banner"),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.group_needs_organizer),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = HangoutInk,
                            )
                            Button(
                                onClick = { onClaimOrganizer(detailGroup) },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = HangoutViolet),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("become_organizer_button"),
                            ) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.group_become_organizer), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (isOrganizer) {
                    Surface(
                        color = HangoutSurfaceSoft,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, HangoutOutline),
                        modifier = Modifier.fillMaxWidth().testTag("group_organizer_tools_card"),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp),
                        ) {
                            Text("Organizer controls", style = MaterialTheme.typography.labelLarge, color = HangoutInk)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { editingGroup = detailGroup },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.testTag("organizer_edit_group_button"),
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.group_edit))
                                }
                                OutlinedButton(
                                    onClick = { reschedulingGroup = detailGroup },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.testTag("organizer_reschedule_group_button"),
                                ) {
                                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.group_reschedule))
                                }
                                OutlinedButton(
                                    onClick = { passingOrganizerGroup = detailGroup },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.testTag("organizer_pass_role_button"),
                                ) {
                                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.group_pass_organizer))
                                }
                                OutlinedButton(
                                    onClick = { deletingGroup = detailGroup },
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, HangoutCoral.copy(alpha = 0.7f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = HangoutCoral),
                                    modifier = Modifier.testTag("organizer_delete_group_button"),
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.group_delete))
                                }
                            }
                        }
                    }
                }

                Text(
                    text = detailGroup.description.ifBlank { "A welcoming local group gathering around shared interests." },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (groupEvents.isNotEmpty()) {
                    Text("Upcoming group hangouts", style = MaterialTheme.typography.titleMedium)
                    groupEvents.forEach { evt ->
                        Surface(
                            color = HangoutSurfaceSoft,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    closeGroupDetail()
                                    onEventClick(evt)
                                },
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(evt.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${evt.dateTimeLabel} • ${evt.venueName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        if (isOrganizer && isJoined) {
                            organizerLeavePromptGroup = detailGroup
                        } else {
                            onToggleJoinGroup(detailGroup)
                        }
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isJoined) HangoutVioletSoft else HangoutViolet,
                        contentColor = if (isJoined) HangoutViolet else HangoutWhite,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("group_detail_join_button"),
                ) {
                    Text(
                        text = if (isJoined) "Leave group" else stringResource(R.string.action_join_group),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showCreateGroupSheet) {
        CreateGroupBottomSheet(
            onDismiss = { showCreateGroupSheet = false },
            onSubmit = { name, desc, cat, city, coverKey ->
                onCreateGroup(name, desc, cat, city, coverKey) {
                    showCreateGroupSheet = false
                }
            },
        )
    }

    editingGroup?.let { group ->
        GroupEditorBottomSheet(
            group = group,
            onDismiss = { editingGroup = null },
            onSave = { name, desc, cat, city, coverKey ->
                onUpdateGroup(group.id, name, desc, cat, city, coverKey) {
                    editingGroup = null
                }
            },
        )
    }

    reschedulingGroup?.let { group ->
        RescheduleGroupBottomSheet(
            group = group,
            onDismiss = { reschedulingGroup = null },
            onSave = { label, millis ->
                onRescheduleGroup(group.id, label, millis) {
                    reschedulingGroup = null
                }
            },
        )
    }

    passingOrganizerGroup?.let { group ->
        PassOrganizerBottomSheet(
            group = group,
            members = activeGroupMembers,
            currentUserId = currentUserId,
            onDismiss = { passingOrganizerGroup = null },
            onSelectMember = { member ->
                onPassOrganizer(group.id, member.userId, member.displayName) {
                    passingOrganizerGroup = null
                }
            },
            onStepDownWithoutOrganizer = {
                onStepDownAndLeave(group, true) {
                    passingOrganizerGroup = null
                    closeGroupDetail()
                }
            },
        )
    }

    organizerLeavePromptGroup?.let { group ->
        AlertDialog(
            onDismissRequest = { organizerLeavePromptGroup = null },
            title = { Text("Leave as organizer?") },
            text = {
                Text("You're currently the organizer of ${group.name}. Pass the role to another member, or leave the group open so someone else can become organizer.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        organizerLeavePromptGroup = null
                        passingOrganizerGroup = group
                    },
                ) {
                    Text("Pass role", color = HangoutViolet, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { organizerLeavePromptGroup = null }) {
                        Text("Cancel")
                    }
                    TextButton(
                        onClick = {
                            organizerLeavePromptGroup = null
                            onStepDownAndLeave(group, true) {
                                closeGroupDetail()
                            }
                        },
                    ) {
                        Text("Leave open", color = HangoutCoral)
                    }
                }
            },
        )
    }

    deletingGroup?.let { group ->
        AlertDialog(
            onDismissRequest = { deletingGroup = null },
            title = { Text("Delete ${group.name}?") },
            text = { Text("This permanently deletes the group for all members. This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        deletingGroup = null
                        onDeleteGroup(group.id, group.name) {
                            closeGroupDetail()
                        }
                    },
                    modifier = Modifier.testTag("confirm_delete_group_button"),
                ) {
                    Text("Delete", color = HangoutCoral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingGroup = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun JoinedGroupHeroCard(
    group: HangoutGroup,
    isOrganizer: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        color = HangoutWhite,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, HangoutOutline),
        shadowElevation = 4.dp,
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("joined_group_card_${group.id}"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(16.dp)),
            ) {
                HangoutCoverImage(
                    coverKey = group.coverKey,
                    contentDescription = group.name,
                    modifier = Modifier.fillMaxSize(),
                )
                Surface(
                    color = HangoutAmberSoft,
                    shape = RoundedCornerShape(50),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = if (isOrganizer) Icons.Rounded.Shield else Icons.Rounded.Check,
                            contentDescription = null,
                            tint = HangoutInk,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isOrganizer) "Organizer" else stringResource(R.string.groups_joined_badge),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = HangoutInk,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (isOrganizer) group.name else "Welcome to ${group.name}!",
                style = MaterialTheme.typography.titleLarge,
                color = HangoutInk,
            )
            Spacer(Modifier.height(4.dp))
            val subtitle = buildString {
                append("${group.memberCount} members • ${group.city}")
                if (group.nextSessionLabel.isNotBlank()) append(" • ${group.nextSessionLabel}")
                else if (group.ownerUid.isBlank()) append(" • Needs organizer")
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = if (group.ownerUid.isBlank()) HangoutCoral else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GroupDirectoryRowCard(
    group: HangoutGroup,
    isJoined: Boolean,
    isOrganizer: Boolean,
    onCardClick: () -> Unit,
    onToggleJoin: () -> Unit,
) {
    Surface(
        color = HangoutWhite,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, HangoutOutline),
        shadowElevation = 2.dp,
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
            .testTag("group_card_${group.id}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = buildString {
                        append("${group.memberCount} members • ${group.category}")
                        if (group.ownerUid.isBlank()) append(" • Open organizer")
                        else if (isOrganizer) append(" • You lead")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (group.ownerUid.isBlank()) HangoutCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (group.nextSessionLabel.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = group.nextSessionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = HangoutViolet,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = if (isJoined) HangoutVioletSoft else HangoutViolet,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onToggleJoin)
                        .testTag("group_join_pill_${group.id}"),
                ) {
                    Text(
                        text = if (isJoined) stringResource(R.string.action_leave_group) else stringResource(R.string.action_join_group),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isJoined) HangoutViolet else HangoutWhite,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            HangoutCoverImage(
                coverKey = group.coverKey,
                contentDescription = group.name,
                modifier = Modifier
                    .size(width = 112.dp, height = 84.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun CreateGroupBottomSheet(
    onDismiss: () -> Unit,
    onSubmit: (name: String, description: String, category: String, city: String, coverKey: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("New York") }
    var category by remember { mutableStateOf("Hobbies") }
    var coverKey by remember { mutableStateOf("pottery") }
    var error by remember { mutableStateOf<String?>(null) }
    val sheetScope = rememberCoroutineScope()
    val cityBringIntoViewRequester = remember { BringIntoViewRequester() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = HangoutWhite,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            Text(stringResource(R.string.create_group_title), style = MaterialTheme.typography.headlineMedium)

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 80) name = it },
                label = { Text("Group name") },
                placeholder = { Text("e.g., Brooklyn Ceramic Makers") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HangoutViolet),
                modifier = Modifier.fillMaxWidth().testTag("create_group_name_input"),
            )

            OutlinedTextField(
                value = city,
                onValueChange = { if (it.length <= 60) city = it },
                label = { Text("City") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HangoutViolet),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(cityBringIntoViewRequester)
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused) {
                            sheetScope.launch {
                                delay(200)
                                cityBringIntoViewRequester.bringIntoView()
                            }
                        }
                    }
                    .testTag("create_group_city_input"),
            )

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 500) description = it },
                label = { Text("About this group") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HangoutViolet),
                modifier = Modifier.fillMaxWidth(),
            )

            Text("Topic", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                HangoutCatalog.eventCategories.forEach { item ->
                    FilterChip(
                        selected = category == item,
                        onClick = { category = item },
                        label = { Text(item) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = HangoutVioletSoft,
                            selectedLabelColor = HangoutViolet,
                        ),
                    )
                }
            }

            Text("Cover style", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                listOf("pottery" to "Studio", "picnic" to "Park", "hiking" to "Trail", "welcome" to "Social").forEach { (key, label) ->
                    FilterChip(
                        selected = coverKey == key,
                        onClick = { coverKey = key },
                        label = { Text(label) },
                    )
                }
            }

            if (error != null) {
                Text(error!!, style = MaterialTheme.typography.bodySmall, color = HangoutCoral)
            }

            Button(
                onClick = {
                    if (name.trim().length < 2) {
                        error = "Please enter a group name (2+ characters)."
                    } else {
                        onSubmit(name, description, category, city, coverKey)
                    }
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = HangoutViolet),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_create_group_button"),
            ) {
                Text("Create Group", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
