package com.stone.tiktoksave.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stone.tiktoksave.R
import com.stone.tiktoksave.data.SettingsRepository
import com.stone.tiktoksave.data.ShareMode
import com.stone.tiktoksave.ui.components.ScreenHeader
import kotlinx.coroutines.launch

/**
 * Settings item "Share link prompt": how a link shared from TikTok or Douyin is handled.
 * Ask again (ask every time), background download, or open the app.
 */
@Composable
fun ShareSettingsScreen(settings: SettingsRepository, onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val stored by settings.shareMode.collectAsStateWithLifecycle(initialValue = null)
    // "Never chosen" behaves like "ask again": the first share asks once and saves the answer.
    val current = stored ?: ShareMode.ASK
    var expanded by remember { mutableStateOf(false) }

    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ScreenHeader(title = stringResource(R.string.settings_share), onBack = onBack)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.share_choose_method),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    Box {
                        OutlinedButton(onClick = { expanded = true }) {
                            Text(text = "${modeLabel(current)}  ▾")
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            CHOICES.forEach { mode ->
                                DropdownMenuItem(
                                    text = { Text(modeLabel(mode)) },
                                    onClick = {
                                        expanded = false
                                        scope.launch { settings.setShareMode(mode) }
                                    }
                                )
                            }
                        }
                    }
                }
                Text(
                    text = modeDescription(current),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface
                )
            }
        }
    }
}

private val CHOICES = listOf(ShareMode.ASK, ShareMode.BACKGROUND, ShareMode.OPEN_APP)

@Composable
private fun modeLabel(mode: ShareMode): String = stringResource(
    when (mode) {
        ShareMode.ASK -> R.string.share_mode_ask
        ShareMode.BACKGROUND -> R.string.share_mode_background
        ShareMode.OPEN_APP -> R.string.share_mode_open_app
    }
)

@Composable
private fun modeDescription(mode: ShareMode): String = stringResource(
    when (mode) {
        ShareMode.ASK -> R.string.share_desc_ask
        ShareMode.BACKGROUND -> R.string.share_desc_background
        ShareMode.OPEN_APP -> R.string.share_desc_open_app
    }
)

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
