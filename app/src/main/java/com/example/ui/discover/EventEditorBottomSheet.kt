package com.example.ui.discover

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.HangoutCatalog
import com.example.data.model.HangoutEvent
import com.example.ui.theme.HangoutCoral
import com.example.ui.theme.HangoutInk
import com.example.ui.theme.HangoutViolet
import com.example.ui.theme.HangoutVioletSoft
import com.example.ui.theme.HangoutWhite
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun EventEditorBottomSheet(
    event: HangoutEvent,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        category: String,
        timeBucket: String,
        dateTimeLabel: String,
        scheduledAtMillis: Long?,
        venueName: String,
    ) -> Unit,
) {
    val context = LocalContext.current
    var title by remember(event.id) { mutableStateOf(event.title) }
    var description by remember(event.id) { mutableStateOf(event.description) }
    var category by remember(event.id) { mutableStateOf(event.category) }
    var timeBucket by remember(event.id) { mutableStateOf(event.timeBucket) }
    var dateTimeLabel by remember(event.id) { mutableStateOf(event.dateTimeLabel) }
    var scheduledMillis by remember(event.id) { mutableStateOf(event.scheduledAtMillis) }
    var venueName by remember(event.id) { mutableStateOf(event.venueName) }
    var error by remember { mutableStateOf<String?>(null) }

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
                        dateTimeLabel = formatter.format(cal.time)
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
                .testTag("edit_event_sheet"),
        ) {
            Text("Edit / reschedule event", style = MaterialTheme.typography.headlineMedium, color = HangoutInk)

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 80) title = it; error = null },
                label = { Text("Event title") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HangoutViolet),
                modifier = Modifier.fillMaxWidth().testTag("edit_event_title_input"),
            )

            OutlinedTextField(
                value = venueName,
                onValueChange = { if (it.length <= 80) venueName = it; error = null },
                label = { Text("Venue") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HangoutViolet),
                modifier = Modifier.fillMaxWidth().testTag("edit_event_venue_input"),
            )

            OutlinedButton(
                onClick = ::openDateTimePicker,
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("edit_event_pick_datetime_button"),
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = HangoutViolet, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Reschedule date & time", color = HangoutViolet, fontWeight = FontWeight.SemiBold)
            }

            OutlinedTextField(
                value = dateTimeLabel,
                onValueChange = { if (it.length <= 80) dateTimeLabel = it },
                label = { Text("Date & time label") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HangoutViolet),
                modifier = Modifier.fillMaxWidth().testTag("edit_event_datetime_input"),
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                HangoutCatalog.timeBuckets.forEach { (key, label) ->
                    FilterChip(
                        selected = timeBucket == key,
                        onClick = { timeBucket = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = HangoutVioletSoft,
                            selectedLabelColor = HangoutViolet,
                        ),
                    )
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 600) description = it },
                label = { Text("Description") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = HangoutViolet),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                HangoutCatalog.eventCategories.forEach { item ->
                    FilterChip(
                        selected = category == item,
                        onClick = { category = item },
                        label = { Text(item) },
                    )
                }
            }

            if (error != null) {
                Text(error!!, style = MaterialTheme.typography.bodySmall, color = HangoutCoral)
            }

            Button(
                onClick = {
                    when {
                        title.trim().length < 2 -> error = "Event title must be at least 2 characters."
                        venueName.trim().length < 2 -> error = "Venue name must be at least 2 characters."
                        else -> onSave(title.trim(), description.trim(), category, timeBucket, dateTimeLabel.trim(), scheduledMillis, venueName.trim())
                    }
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = HangoutViolet),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_edit_event_button"),
            ) {
                Text(stringResource(R.string.save_changes), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
