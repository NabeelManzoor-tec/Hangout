package com.example.ui.auth

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.ui.components.StickerBadge
import com.example.ui.profile.PrivacyPolicyConfig
import com.example.ui.profile.PrivacyPolicyScreen
import com.example.ui.profile.openLegalPage
import com.example.ui.theme.HangoutAmber
import com.example.ui.theme.HangoutCoral
import com.example.ui.theme.HangoutCoralHero
import com.example.ui.theme.HangoutCoralSoft
import com.example.ui.theme.HangoutInk
import com.example.ui.theme.HangoutMint
import com.example.ui.theme.HangoutPeach
import com.example.ui.theme.HangoutViolet
import com.example.ui.theme.HangoutVioletHero
import com.example.ui.theme.HangoutWhite

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onContinueAsGuest: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showEmailSignInSheet by remember { mutableStateOf(false) }
    var showPrivacyPolicy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope,
        )
    }

    val pagerState = rememberPagerState(pageCount = { 3 })

    val bgBrush = when (pagerState.currentPage) {
        0 -> Brush.verticalGradient(listOf(HangoutVioletHero, HangoutViolet))
        1 -> Brush.verticalGradient(listOf(HangoutWhite, Color(0xFFF3EEFF)))
        else -> Brush.verticalGradient(listOf(HangoutCoralHero, HangoutCoral))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 10.dp),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("onboarding_pager"),
            ) { page ->
                when (page) {
                    0 -> WelcomeSlideFindPeople()
                    1 -> WelcomeSlideDiscoverEvents()
                    else -> WelcomeSlideRealLifeFriends()
                }
            }

            // Pager dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 12.dp),
            ) {
                val activeColor = if (pagerState.currentPage == 1) HangoutViolet else HangoutWhite
                repeat(3) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(if (selected) 24.dp else 8.dp)
                            .clip(CircleShape)
                            .background(activeColor.copy(alpha = if (selected) 1f else 0.4f))
                    )
                }
            }

            if (errorMessage != null) {
                Surface(
                    color = HangoutWhite.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 6.dp)
                        .widthIn(max = 460.dp),
                ) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = HangoutCoral,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }

            // Visible interactive Sign in with Google button
            Button(
                onClick = {
                    errorMessage = null
                    isLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        },
                        scope = scope,
                        onAuthCancelled = { isLoading = false },
                    )
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (pagerState.currentPage == 1) HangoutViolet else HangoutInk,
                    contentColor = HangoutWhite,
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("google_sign_in_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = HangoutWhite,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp),
                    )
                } else {
                    Text(
                        text = "G",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = HangoutAmber,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.sign_in_with_google),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            androidx.compose.material3.OutlinedButton(
                onClick = onContinueAsGuest,
                enabled = !isLoading,
                shape = RoundedCornerShape(50),
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.5.dp,
                    color = if (pagerState.currentPage == 1) HangoutViolet.copy(alpha = 0.55f) else HangoutWhite.copy(alpha = 0.85f),
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (pagerState.currentPage == 1) HangoutWhite else HangoutWhite.copy(alpha = 0.16f),
                    contentColor = if (pagerState.currentPage == 1) HangoutViolet else HangoutWhite,
                ),
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("continue_as_guest_button"),
            ) {
                Text(
                    text = stringResource(R.string.continue_as_guest),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(Modifier.height(4.dp))

            TextButton(
                onClick = {
                    errorMessage = null
                    showEmailSignInSheet = true
                },
                enabled = !isLoading,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = if (pagerState.currentPage == 1) HangoutViolet else HangoutWhite,
                ),
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .height(48.dp)
                    .testTag("open_email_sign_in_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Email,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.sign_in_with_email),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            TextButton(
                onClick = {
                    openLegalPage(
                        context = context,
                        hostedUrl = PrivacyPolicyConfig.HOSTED_URL,
                        onFallback = { showPrivacyPolicy = true },
                    )
                },
                enabled = !isLoading,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = if (pagerState.currentPage == 1) {
                        HangoutViolet.copy(alpha = 0.85f)
                    } else {
                        HangoutWhite.copy(alpha = 0.9f)
                    },
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("auth_privacy_policy_button"),
            ) {
                Text(
                    text = stringResource(R.string.privacy_policy_title),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }

    if (showEmailSignInSheet) {
        EmailPasswordSignInSheet(
            onDismiss = { showEmailSignInSheet = false },
            onSignInSuccess = {
                showEmailSignInSheet = false
                onAuthSuccess()
            },
        )
    }

    if (showPrivacyPolicy) {
        Dialog(
            onDismissRequest = { showPrivacyPolicy = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            PrivacyPolicyScreen(onBack = { showPrivacyPolicy = false })
        }
    }
}

@Composable
private fun WelcomeSlideFindPeople() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        // Brand badge
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Surface(
                color = HangoutWhite,
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 4.dp,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "h",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = HangoutViolet,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "hangout",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = HangoutWhite,
            )
        }

        Spacer(Modifier.height(22.dp))

        Text(
            text = stringResource(R.string.tagline_find_your_people),
            style = MaterialTheme.typography.displayLarge,
            color = HangoutInk,
            textAlign = TextAlign.Center,
        )
        // Hand-drawn white underline curve
        Canvas(modifier = Modifier.width(180.dp).height(12.dp)) {
            val path = Path().apply {
                moveTo(0f, size.height * 0.6f)
                quadraticTo(size.width * 0.5f, 0f, size.width, size.height * 0.65f)
            }
            drawPath(path, color = HangoutWhite, style = Stroke(width = 6f, cap = StrokeCap.Round))
        }

        Spacer(Modifier.height(18.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            // Collage photo at bottom
            Image(
                painter = painterResource(id = R.drawable.img_welcome_friends),
                contentDescription = "Friends laughing together at an outdoor cafe",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .border(3.dp, HangoutWhite, RoundedCornerShape(28.dp)),
            )

            // Tilted playful stickers
            StickerBadge(
                text = "FIND NEW FRIENDS",
                backgroundColor = HangoutCoralSoft,
                rotationDeg = -2.5f,
                modifier = Modifier.align(Alignment.TopStart).padding(top = 6.dp, start = 8.dp),
            )
            StickerBadge(
                text = "CONNECT WITH PEOPLE",
                backgroundColor = HangoutAmber,
                rotationDeg = -4.5f,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 52.dp, end = 4.dp),
            )
            StickerBadge(
                text = "IN YOUR CITY",
                backgroundColor = HangoutPeach,
                rotationDeg = 4f,
                modifier = Modifier.align(Alignment.TopStart).padding(top = 104.dp, start = 4.dp),
            )
        }
    }
}

@Composable
private fun WelcomeSlideDiscoverEvents() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Spacer(Modifier.height(20.dp))
        Text(
            text = "Discover events",
            style = MaterialTheme.typography.displayMedium,
            color = HangoutInk,
            textAlign = TextAlign.Center,
        )
        Canvas(modifier = Modifier.width(170.dp).height(10.dp)) {
            val path = Path().apply {
                moveTo(0f, size.height * 0.7f)
                quadraticTo(size.width * 0.5f, 0f, size.width, size.height * 0.7f)
            }
            drawPath(path, color = HangoutPeach, style = Stroke(width = 6f, cap = StrokeCap.Round))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = HangoutPeach,
                modifier = Modifier.size(34.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "near you",
                style = MaterialTheme.typography.displayMedium,
                color = HangoutInk,
            )
        }

        Spacer(Modifier.height(20.dp))

        // Mock preview phone card matching Screenshot 1
        Surface(
            color = HangoutWhite,
            shape = RoundedCornerShape(28.dp),
            shadowElevation = 10.dp,
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .weight(1f),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(color = HangoutViolet, shape = RoundedCornerShape(50)) {
                        Text(
                            "Upcoming",
                            color = HangoutWhite,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    Surface(color = Color(0xFFF3F1F8), shape = RoundedCornerShape(50)) {
                        Text(
                            "Today",
                            color = HangoutInk,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    Surface(color = Color(0xFFF3F1F8), shape = RoundedCornerShape(50)) {
                        Text(
                            "Weekend",
                            color = HangoutInk,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Image(
                    painter = painterResource(id = R.drawable.img_event_picnic),
                    contentDescription = "Picnic at Central Park",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp)),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Hang out at the park",
                    style = MaterialTheme.typography.titleLarge,
                    color = HangoutInk,
                )
                Text(
                    text = "Central Park • 107 going",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WelcomeSlideRealLifeFriends() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Spacer(Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            // Connecting hand-drawn white curves
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p1 = Path().apply {
                    moveTo(size.width * 0.25f, size.height * 0.24f)
                    quadraticTo(size.width * 0.5f, size.height * 0.1f, size.width * 0.72f, size.height * 0.28f)
                }
                val p2 = Path().apply {
                    moveTo(size.width * 0.22f, size.height * 0.62f)
                    quadraticTo(size.width * 0.5f, size.height * 0.78f, size.width * 0.78f, size.height * 0.58f)
                }
                drawPath(p1, color = HangoutWhite.copy(alpha = 0.8f), style = Stroke(width = 5f, cap = StrokeCap.Round))
                drawPath(p2, color = HangoutWhite.copy(alpha = 0.8f), style = Stroke(width = 5f, cap = StrokeCap.Round))
            }

            Image(
                painter = painterResource(id = R.drawable.img_event_pottery),
                contentDescription = "Pottery workshop friends",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 12.dp, start = 8.dp)
                    .size(136.dp)
                    .rotate(-4f)
                    .clip(CircleShape)
                    .border(4.dp, HangoutWhite, CircleShape),
            )
            Image(
                painter = painterResource(id = R.drawable.img_event_hiking),
                contentDescription = "Friends hiking together",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 64.dp, end = 6.dp)
                    .size(144.dp)
                    .rotate(3f)
                    .clip(CircleShape)
                    .border(4.dp, HangoutWhite, CircleShape),
            )
            Image(
                painter = painterResource(id = R.drawable.img_event_picnic),
                contentDescription = "Park picnic crew",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
                    .size(152.dp)
                    .clip(CircleShape)
                    .border(4.dp, HangoutWhite, CircleShape),
            )
            Surface(
                color = HangoutAmber,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = 16.dp, y = 20.dp)
                    .size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = HangoutInk,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.tagline_meet_friends),
            style = MaterialTheme.typography.displayMedium,
            color = HangoutInk,
            textAlign = TextAlign.Center,
        )
        Canvas(modifier = Modifier.width(200.dp).height(12.dp)) {
            val path = Path().apply {
                moveTo(0f, size.height * 0.6f)
                quadraticTo(size.width * 0.5f, 0f, size.width, size.height * 0.65f)
            }
            drawPath(path, color = HangoutWhite, style = Stroke(width = 6f, cap = StrokeCap.Round))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Join local groups, RSVP to hangouts, and keep chatting beyond the event.",
            style = MaterialTheme.typography.bodyLarge,
            color = HangoutWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
    }
}
