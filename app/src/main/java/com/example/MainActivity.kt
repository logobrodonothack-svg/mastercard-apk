package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ui.AppNavigation
import com.example.ui.theme.MasterCardTheme

class MainActivity : ComponentActivity() {
    private var deepLinkChannelSlug by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        deepLinkChannelSlug = extractChannelSlug(intent)
        enableEdgeToEdge()
        setContent {
            MasterCardTheme {
                AppNavigation(
                    initialChannelSlug = deepLinkChannelSlug,
                    onConsumeDeepLink = { deepLinkChannelSlug = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkChannelSlug = extractChannelSlug(intent)
    }

    private fun extractChannelSlug(intent: Intent?): String? {
        val data = intent?.data ?: return null
        val raw = data.toString()
        val marker = "/u/channel/"
        val idx = raw.indexOf(marker)
        if (idx >= 0) {
            return raw.substring(idx + marker.length)
                .trim('/')
                .substringBefore('?')
                .substringBefore('#')
                .ifBlank { null }
        }
        if (data.scheme == "mastercard" && data.host == "u" && data.path?.startsWith("/channel/") == true) {
            return data.path
                ?.removePrefix("/channel/")
                ?.trim('/')
                ?.ifBlank { null }
        }
        return null
    }
}
