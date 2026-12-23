package com.example.ui.groups

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GroupMember
import com.example.data.model.HangoutCatalog
import com.example.data.model.HangoutGroup
import com.example.ui.components.MemberAvatarCircle
import com.example.ui.theme.HangoutAmber
import com.example.ui.theme.HangoutCoral
import com.example.ui.theme.HangoutInk
import com.example.ui.theme.HangoutMint
import com.example.ui.theme.HangoutOutline
import com.example.ui.theme.HangoutSurfaceSoft
import com.example.ui.theme.HangoutViolet
import com.example.ui.theme.HangoutVioletSoft
import com.example.ui.theme.HangoutWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun GroupEditorBottomSheet(
    group: HangoutGroup,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String, category: String, city: String, coverKey: String) -> Unit,
) {
    var name by remember(group.id) { mutableStateOf(group.name) }
    var description by remember(group.id) { mutableStateOf(group.description) }
    var city by remember(group.id) { mutableStateOf(group.city) }
    var category by remember(group.id) { mutableStateOf(group.category) }
    var coverKey by remember(group.id) { mutableStateOf(group.coverKey) }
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
                .padding(horizontal = 24.dp, vertical = 10.dp)
                .testTag("edit_group_sheet"),
        ) {
            Text("Edit group", style = MaterialTheme.typography.headlineMedium, color = HangoutInk)

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 80) name = it; error = null },
                label = { Text("Group name") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HangoutViolet),
                modifier = Modifier.fillMaxWidth().testTag("edit_group_name_input"),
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
                    .testTag("edit_group_city_input"),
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
                        error = "Group name must be at least 2 characters."
                    } else {
                        onSave(name.trim(), description.trim(), category, city.trim().ifEmpty { "New York" }, coverKey)
                    }
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = HangoutViolet),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_edit_group_button"),
            ) {
                Text(stringResource(R.string.save_changes), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RescheduleGroupBottomSheet(
    group: HangoutGroup,
    onDismiss: () -> Unit,
    onSave: (nextSessionLabel: String, nextSessionAtMillis: Long?) -> Unit,
) {
    val context = LocalContext.current
    var scheduleLabel by remember(group.id) {
        mutableStateOf(group.nextSessionLabel.ifBlank { "This Saturday • 11:00 AM" })
    }
    var scheduledMillis by remember(group.id) { mutableStateOf(group.nextSessionAtMillis) }
    val formatter = remember { SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault()) }

    fun openDateTimePicker() {
        val cal = Calendar.getInstance()
        if (scheduledMillis != null && scheduledMillis!! > 0L) {
            cal.timeInMillis = scheduledMillis!!
        }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                cal.set(Calendar.YEAR, year)
                cal.set(Calendar.MONTH, month)
                cal.set(Calendar.DAY_OF_MONTH, day)
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        cal.set(Calendar.HOUR_OF_DAY, hour)
                        cal.set(Calendar.MINUTE, minute)
                        cal.set(Calendar.SECOND, 0)
                        scheduledMillis = cal.timeInMillis
                        scheduleLabel = formatter.format(cal.time)
                    },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    false,
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH),
        ).show()
    }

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
                .padding(horizontal = 24.dp, vertical = 10.dp)
                .testTag("reschedule_group_sheet"),
        ) {
            Text("Reschedule group meetup", style = MaterialTheme.typography.headlineMedium, color = HangoutInk)
            Text(
                text = "Update the next session date & time shown to members of ${group.name}.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedButton(
                onClick = ::openDateTimePicker,
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("reschedule_group_pick_datetime_button"),
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = HangoutViolet, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Pick date & time", color = HangoutViolet, fontWeight = FontWeight.SemiBold)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "Tomorrow • 6:00 PM",
                    "This Saturday • 10:00 AM",
                    "This Sunday • 2:00 PM",
                    "Next Wednesday • 7:00 PM",
                ).forEach { preset ->
                    FilterChip(
                        selected = scheduleLabel == preset,
                        onClick = { scheduleLabel = preset },
                        label = { Text(preset) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = HangoutVioletSoft,
                            selectedLabelColor = HangoutViolet,
                        ),
                    )
                }
            }

            OutlinedTextField(
                value = scheduleLabel,
                onValueChange = { if (it.length <= 80) scheduleLabel = it },
                label = { Text("Schedule label") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HangoutViolet),
                modifier = Modifier.fillMaxWidth().testTag("reschedule_group_label_input"),
            )

            Button(
                onClick = { onSave(scheduleLabel.trim(), scheduledMillis) },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = HangoutViolet),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_reschedule_group_button"),
            ) {
                Text("Save schedule", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PassOrganizerBottomSheet(
    group: HangoutGroup,
    members: List<GroupMember>,
    currentUserId: String,
    onDismiss: () -> Unit,
    onSelectMember: (GroupMember) -> Unit,
    onStepDownWithoutOrganizer: () -> Unit,
) {
    val candidates = remember(members, currentUserId) {
        members.filter { it.userId.isNotBlank() && it.userId != currentUserId }
    }
    val palette = listOf(HangoutViolet, HangoutCoral, HangoutMint, HangoutAmber)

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
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 10.dp)
                .testTag("pass_organizer_sheet"),
        ) {
            Text("Pass organizer role", style = MaterialTheme.typography.headlineMedium, color = HangoutInk)
            Text(
                text = "Choose another member to run ${group.name}, or step down so any member can claim it later.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (candidates.isEmpty()) {
                Surface(
                    color = HangoutSurfaceSoft,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, HangoutOutline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No other members have joined yet. You can leave the group open so the next member can tap \"Become organizer\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            } else {
                candidates.forEachIndexed { idx, member ->
                    Surface(
                        color = HangoutSurfaceSoft,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, HangoutOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectMember(member) }
                            .testTag("pass_organizer_member_${member.userId}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp),
                        ) {
                            MemberAvatarCircle(
                                name = member.displayName,
                                color = palette[idx % palette.size],
                                size = 40.dp,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = member.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = HangoutInk,
                                )
                                Text(
                                    text = "Tap to transfer organizer",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = HangoutViolet)
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onStepDownWithoutOrganizer,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, HangoutCoral.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = HangoutCoral),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("step_down_leave_button"),
            ) {
                Text("Leave without organizer", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
