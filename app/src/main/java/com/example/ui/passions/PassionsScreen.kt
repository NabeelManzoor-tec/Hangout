package com.example.ui.passions

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.R
import com.example.data.model.HangoutCatalog
import com.example.ui.theme.CaveatFontFamily
import com.example.ui.theme.HangoutCoral
import com.example.ui.theme.HangoutInk
import com.example.ui.theme.HangoutSurfaceSoft
import com.example.ui.theme.HangoutViolet
import com.example.ui.theme.HangoutWhite

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun PassionsScreen(
    initialPassions: List<String>,
    initialCity: String,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onSave: (List<String>, String) -> Unit,
) {
    val selected = remember(initialPassions) {
        mutableStateListOf<String>().apply { addAll(initialPassions) }
    }
    var city by remember(initialCity) { mutableStateOf(initialCity.ifBlank { "New York" }) }
    val coroutineScope = rememberCoroutineScope()
    val cityBringIntoViewRequester = remember { BringIntoViewRequester() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .background(HangoutWhite)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
    ) {
        if (showBackButton) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("passions_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                    )
                }
                Text(
                    text = "Edit your passions",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        } else {
            Spacer(Modifier.height(16.dp))
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            // Top half tilted watercolor-like chips
            val topHalf = HangoutCatalog.passions.take(8)
            val bottomHalf = HangoutCatalog.passions.drop(8)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            ) {
                topHalf.forEach { badge ->
                    val isSelected = badge.label in selected
                    PassionStickerChip(
                        label = badge.label,
                        color = badge.color,
                        rotationDeg = badge.rotationDeg,
                        selected = isSelected,
                        onClick = {
                            if (isSelected) selected.remove(badge.label)
                            else if (selected.size < 20) selected.add(badge.label)
                        },
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = stringResource(R.string.passions_title),
                style = MaterialTheme.typography.displayMedium,
                color = HangoutInk,
                textAlign = TextAlign.Center,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = HangoutCoral,
                    modifier = Modifier.size(30.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.passions_subtitle),
                    style = MaterialTheme.typography.displayMedium,
                    color = HangoutInk,
                )
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.passions_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(18.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            ) {
                bottomHalf.forEach { badge ->
                    val isSelected = badge.label in selected
                    PassionStickerChip(
                        label = badge.label,
                        color = badge.color,
                        rotationDeg = badge.rotationDeg,
                        selected = isSelected,
                        onClick = {
                            if (isSelected) selected.remove(badge.label)
                            else if (selected.size < 20) selected.add(badge.label)
                        },
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            OutlinedTextField(
                value = city,
                onValueChange = { if (it.length <= 60) city = it },
                label = { Text("Your city") },
                leadingIcon = {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = HangoutViolet)
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = HangoutViolet,
                    unfocusedContainerColor = HangoutSurfaceSoft,
                    focusedContainerColor = HangoutSurfaceSoft,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(cityBringIntoViewRequester)
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused) {
                            coroutineScope.launch {
                                delay(200)
                                cityBringIntoViewRequester.bringIntoView()
                            }
                        }
                    }
                    .testTag("passions_city_input"),
            )

            Spacer(Modifier.height(24.dp))
        }

        // Bottom CTA
        Surface(
            color = HangoutWhite,
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
            ) {
                Button(
                    onClick = {
                        val finalSelection = if (selected.isEmpty()) listOf("Social activities") else selected.toList()
                        onSave(finalSelection, city)
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = HangoutViolet),
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_passions_button"),
                ) {
                    Text(
                        text = if (showBackButton) "Save passions (${selected.size})"
                        else "${stringResource(R.string.passions_continue)} (${selected.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun PassionStickerChip(
    label: String,
    color: androidx.compose.ui.graphics.Color,
    rotationDeg: Float,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1f,
        animationSpec = spring(),
        label = "passionScale",
    )
    Surface(
        color = color,
        shape = RoundedCornerShape(14.dp),
        border = if (selected) BorderStroke(2.5.dp, HangoutViolet) else null,
        shadowElevation = if (selected) 6.dp else 1.dp,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .scale(scale)
            .rotate(rotationDeg)
            .clickable(onClick = onClick)
            .testTag("passion_chip_${label.lowercase().replace(" ", "_")}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = HangoutViolet,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label.uppercase(),
                fontFamily = CaveatFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = HangoutInk,
            )
        }
    }
}
