package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.CaveatFontFamily
import com.example.ui.theme.HangoutAmber
import com.example.ui.theme.HangoutCoral
import com.example.ui.theme.HangoutCoralSoft
import com.example.ui.theme.HangoutInk
import com.example.ui.theme.HangoutMint
import com.example.ui.theme.HangoutPeach
import com.example.ui.theme.HangoutViolet
import com.example.ui.theme.HangoutVioletSoft
import com.example.ui.theme.HangoutWhite

fun resolveCoverDrawable(coverKey: String): Int = when (coverKey.lowercase()) {
    "pottery", "clay", "ceramics" -> R.drawable.img_event_pottery
    "hiking", "outdoors", "runners" -> R.drawable.img_event_hiking
    "welcome", "cafe", "social" -> R.drawable.img_welcome_friends
    else -> R.drawable.img_event_picnic
}

@Composable
fun HangoutCoverImage(
    coverKey: String,
    coverUri: String? = null,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val parsedUri = coverUri?.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
    if (parsedUri != null) {
        AsyncImage(
            model = parsedUri,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
            placeholder = painterResource(id = resolveCoverDrawable(coverKey)),
            error = painterResource(id = resolveCoverDrawable(coverKey)),
        )
    } else {
        Image(
            painter = painterResource(id = resolveCoverDrawable(coverKey)),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    }
}

@Composable
fun StickerBadge(
    text: String,
    backgroundColor: Color,
    rotationDeg: Float = 0f,
    modifier: Modifier = Modifier,
    textColor: Color = HangoutInk,
) {
    Surface(
        color = backgroundColor,
        shape = RoundedCornerShape(10.dp),
        shadowElevation = 2.dp,
        modifier = modifier.rotate(rotationDeg),
    ) {
        Text(
            text = text,
            fontFamily = CaveatFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = textColor,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
        )
    }
}

@Composable
fun AttendeeAvatarStack(
    attendeeCount: Long,
    modifier: Modifier = Modifier,
    avatarSize: Dp = 28.dp,
) {
    val colors = listOf(HangoutViolet, HangoutCoral, HangoutPeach, HangoutMint)
    val initials = listOf("A", "M", "R", "K")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        Box(modifier = Modifier.width(avatarSize * 2.5f).height(avatarSize)) {
            for (i in 0 until 3) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset(x = (i * 18).dp)
                        .size(avatarSize)
                        .clip(CircleShape)
                        .background(colors[i % colors.size])
                        .border(2.dp, HangoutWhite, CircleShape),
                ) {
                    Text(
                        text = initials[i],
                        style = MaterialTheme.typography.labelMedium,
                        color = if (i < 2) HangoutWhite else HangoutInk,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = "$attendeeCount going",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun RatingPill(rating: Double, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        Text(
            text = String.format("%.1f", rating),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(3.dp))
        Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = "Rating",
            tint = HangoutCoral,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
fun HangoutLoadingState(
    message: String = "Loading hangouts…",
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxSize().padding(32.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
                color = HangoutViolet,
                strokeWidth = 3.dp,
                modifier = Modifier.size(40.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun HangoutEmptyState(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.fillMaxWidth().padding(32.dp),
    ) {
        Surface(
            color = HangoutVioletSoft,
            shape = CircleShape,
            modifier = Modifier.size(72.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = HangoutViolet,
                    modifier = Modifier.size(34.dp),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = HangoutViolet),
                modifier = Modifier.testTag("empty_state_action_button"),
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun HangoutErrorState(
    message: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = HangoutCoralSoft,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, HangoutCoral.copy(alpha = 0.3f)),
        modifier = modifier.fillMaxWidth().padding(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = "Error",
                tint = HangoutCoral,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = HangoutInk,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun MemberAvatarCircle(
    name: String,
    color: Color,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier,
) {
    val initials = name.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "H" }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = HangoutWhite,
        )
    }
}

@Composable
fun GroupChatMosaicAvatar(
    names: List<String>,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
) {
    val palette = listOf(HangoutViolet, HangoutCoral, HangoutAmber, HangoutMint)
    val subSize = (size - 2.dp) / 2
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier.size(size),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            MemberAvatarCircle(
                name = names.getOrElse(0) { "N" },
                color = palette[0],
                size = subSize,
            )
            MemberAvatarCircle(
                name = names.getOrElse(1) { "K" },
                color = palette[1],
                size = subSize,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            MemberAvatarCircle(
                name = names.getOrElse(2) { "M" },
                color = palette[2],
                size = subSize,
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(subSize)
                    .clip(CircleShape)
                    .background(HangoutCoral),
            ) {
                Text(
                    text = "+9",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = HangoutWhite,
                )
            }
        }
    }
}
