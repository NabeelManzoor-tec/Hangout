package com.example.ui.profile

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ui.theme.HangoutInk
import com.example.ui.theme.HangoutOutline
import com.example.ui.theme.HangoutViolet
import com.example.ui.theme.HangoutWhite

/**
 * Single source of truth for Hangout's legal & GitHub Pages URLs.
 *
 * After pushing the `docs/` folder to GitHub and enabling GitHub Pages
 * (Settings -> Pages -> Branch: main, Folder: /docs), paste your base URL here
 * without a trailing slash (for example: "https://yourname.github.io/hangout").
 *
 * Once set, tapping Privacy Policy or Delete account anywhere in Hangout
 * opens directly in Chrome / the default browser.
 */
object PrivacyPolicyConfig {
    const val APP_NAME = "Hangout"
    const val EFFECTIVE_DATE = "December 22, 2026"
    const val CONTACT_EMAIL = "nabeeljuttm424@gmail.com"
    const val GITHUB_PAGES_BASE_URL = "https://nabeelmanzoor-tec.github.io/Hangout"

    private val normalizedBaseUrl: String
        get() = GITHUB_PAGES_BASE_URL.trim().trimEnd('/')

    val HOSTED_URL: String
        get() = if (normalizedBaseUrl.startsWith("https://")) {
            "$normalizedBaseUrl/privacy-policy.html"
        } else {
            ""
        }

    val DELETE_ACCOUNT_URL: String
        get() = if (normalizedBaseUrl.startsWith("https://")) {
            "$normalizedBaseUrl/delete-account.html"
        } else {
            ""
        }

    const val LOCAL_ASSET_URL = "file:///android_asset/privacy-policy.html"
    const val DELETE_ACCOUNT_ASSET_URL = "file:///android_asset/delete-account.html"
}

/**
 * Opens [hostedUrl] directly in Chrome / the system browser when a live HTTPS URL
 * is configured. Otherwise runs [onFallback] to show the bundled offline HTML page
 * so users never hit a dead link or 404 page.
 */
fun openLegalPage(
    context: Context,
    hostedUrl: String,
    onFallback: () -> Unit,
) {
    if (hostedUrl.startsWith("https://")) {
        if (openExternalUri(context, Uri.parse(hostedUrl))) return
    }
    onFallback()
}

@Composable
fun PrivacyPolicyScreen(
    onBack: () -> Unit,
    titleRes: Int = R.string.privacy_policy_title,
    localAssetUrl: String = PrivacyPolicyConfig.LOCAL_ASSET_URL,
    hostedUrl: String = PrivacyPolicyConfig.HOSTED_URL,
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HangoutWhite)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("privacy_policy_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = HangoutInk,
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = HangoutInk,
                modifier = Modifier.weight(1f),
            )
            if (hostedUrl.startsWith("https://")) {
                IconButton(
                    onClick = { openExternalUri(context, Uri.parse(hostedUrl)) },
                    modifier = Modifier.testTag("privacy_open_web_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInBrowser,
                        contentDescription = stringResource(R.string.privacy_policy_open_online),
                        tint = HangoutViolet,
                    )
                }
            }
        }

        HorizontalDivider(color = HangoutOutline)

        AndroidView(
            factory = { viewContext ->
                WebView(viewContext).apply {
                    settings.javaScriptEnabled = false
                    settings.allowContentAccess = false
                    settings.allowFileAccess = false
                    settings.domStorageEnabled = false
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?,
                        ): Boolean {
                            val uri = request?.url ?: return true
                            return handlePolicyLink(viewContext, uri)
                        }
                    }
                    loadUrl(localAssetUrl)
                }
            },
            onRelease = { webView ->
                webView.stopLoading()
                webView.destroy()
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("privacy_policy_webview"),
        )
    }
}

private fun handlePolicyLink(context: Context, uri: Uri): Boolean {
    val scheme = uri.scheme?.lowercase()
    return when {
        scheme == "file" && uri.toString().startsWith("file:///android_asset/") -> false
        scheme == "mailto" -> {
            val mailIntent = Intent(Intent.ACTION_SENDTO, uri)
            try {
                context.startActivity(Intent.createChooser(mailIntent, "Contact Hangout support"))
            } catch (_: ActivityNotFoundException) {
                // No email app installed
            }
            true
        }
        scheme == "https" -> {
            openExternalUri(context, uri)
            true
        }
        else -> true
    }
}

private fun openExternalUri(context: Context, uri: Uri): Boolean {
    return try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
