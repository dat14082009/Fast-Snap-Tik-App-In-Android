package com.stone.tiktoksave.ui.screens

import androidx.compose.foundation.layout.heightIn
import kotlinx.coroutines.launch
import com.stone.tiktoksave.ui.effects.rememberSystemAnimationsEnabled
import com.stone.tiktoksave.ui.effects.StatusBarIcons
import com.stone.tiktoksave.ui.effects.LocalAdvancedEffects
import com.stone.tiktoksave.ui.effects.LiquidBackground
import com.stone.tiktoksave.ui.effects.GlassInk
import com.stone.tiktoksave.ui.effects.GlassCard
import com.stone.tiktoksave.data.SettingsRepository
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.Switch
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.stone.tiktoksave.BuildConfig
import com.stone.tiktoksave.R
import com.stone.tiktoksave.data.ThemeChoice
import com.stone.tiktoksave.ui.components.ScreenHeader
import com.stone.tiktoksave.ui.theme.LocalThemeChoice
import androidx.compose.ui.res.stringResource
import com.stone.tiktoksave.ui.Texts

/**
 * Settings has 7 items, in this order: About, Theme, History, Log, Update overview, Share link prompt, Language,
 * followed by the "Advanced effects" switch.
 */
@Composable
fun SettingsScreen(
    settings: SettingsRepository,
    onBack: () -> Unit,
    onAbout: () -> Unit,
    onTheme: () -> Unit,
    onHistory: () -> Unit,
    onLog: () -> Unit,
    onUpdates: () -> Unit,
    onShare: () -> Unit,
    onLanguage: () -> Unit
) {
    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ScreenHeader(title = stringResource(R.string.settings_title), onBack = onBack)
            SettingsRow(title = stringResource(R.string.settings_about), onClick = onAbout)
            SettingsRow(title = stringResource(R.string.settings_theme), onClick = onTheme)
            SettingsRow(title = stringResource(R.string.settings_history), onClick = onHistory)
            SettingsRow(title = stringResource(R.string.settings_log), onClick = onLog)
            SettingsRow(title = stringResource(R.string.settings_updates), onClick = onUpdates)
            SettingsRow(title = stringResource(R.string.settings_share), onClick = onShare)
            SettingsRow(title = stringResource(R.string.settings_language), onClick = onLanguage)
            val scope = rememberCoroutineScope()
            SwitchRow(
                title = stringResource(R.string.settings_effects),
                description = stringResource(R.string.settings_effects_desc),
                checked = LocalAdvancedEffects.current,
                onCheckedChange = { scope.launch { settings.setEffectsEnabled(it) } }
            )
        }
    }
}

/** A settings row with a switch on the right and a short explanation under the title. */
@Composable
private fun SwitchRow(title: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            Spacer(Modifier.height(4.dp))
            Text(text = description, style = MaterialTheme.typography.bodySmall, color = colors.onSurface.copy(alpha = 0.7f))
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun SettingsRow(title: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.onSurface
        )
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    // "Advanced effects" on: the liquid background and a glass card. Off: the plain screen used before 1.6.0.
    if (LocalAdvancedEffects.current) AboutGlassScreen(onBack) else AboutPlainScreen(onBack)
}

/** The About screen of the effects design: four drifting colour blobs and a frosted-glass card. */
@Composable
private fun AboutGlassScreen(onBack: () -> Unit) {
    StatusBarIcons(light = true)
    Box(modifier = Modifier.fillMaxSize()) {
        LiquidBackground(modifier = Modifier.fillMaxSize(), animate = rememberSystemAnimationsEnabled())
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val screenHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = screenHeight)
                    .statusBarsPadding()
                    .padding(vertical = 64.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth(0.82f).widthIn(max = 340.dp)) {
                    Text(
                        text = stringResource(R.string.settings_about),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GlassInk,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            shadow = Shadow(color = Color.White.copy(alpha = 0.6f), offset = Offset(0f, 2f), blurRadius = 10f)
                        )
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = GlassInk,
                        textAlign = TextAlign.Center
                    )
                    for (resource in listOf(R.string.about_description, R.string.about_douyin, R.string.about_note, R.string.about_owner)) {
                        Spacer(Modifier.height(8.dp))
                        Text(text = stringResource(resource), style = MaterialTheme.typography.bodyMedium, color = GlassInk, textAlign = TextAlign.Center)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.labelLarge,
                        color = GlassInk,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        IconButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(4.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                tint = Color.White
            )
        }
    }
}

/** The About screen without effects: a plain list on the theme background. */
@Composable
private fun AboutPlainScreen(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ScreenHeader(title = stringResource(R.string.settings_about), onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface
                )
                Text(
                    text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface
                )
                Text(
                    text = stringResource(R.string.about_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface
                )
                Text(
                    text = stringResource(R.string.about_douyin),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface
                )
                Text(
                    text = stringResource(R.string.about_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface
                )
                Text(
                    text = stringResource(R.string.about_owner),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface
                )
            }
        }
    }
}

@Composable
fun ThemeScreen(onBack: () -> Unit, onSelect: (ThemeChoice) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val current = LocalThemeChoice.current
    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ScreenHeader(title = stringResource(R.string.settings_theme), onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface)
                    .padding(vertical = 8.dp)
            ) {
                ThemeChoice.entries.forEach { choice ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = choice == current,
                                role = Role.RadioButton,
                                onClick = { onSelect(choice) }
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = choice == current, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Text(text = Texts.theme(LocalContext.current, choice), style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    }
                }
            }
        }
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
