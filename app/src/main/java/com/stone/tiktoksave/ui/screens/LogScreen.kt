package com.stone.tiktoksave.ui.screens

import com.stone.tiktoksave.ui.Texts
import androidx.compose.ui.res.stringResource
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stone.tiktoksave.BuildConfig
import com.stone.tiktoksave.R
import com.stone.tiktoksave.data.SettingsRepository
import com.stone.tiktoksave.log.AppLog
import com.stone.tiktoksave.log.LogEntry
import com.stone.tiktoksave.log.LogFormat
import com.stone.tiktoksave.log.LogLevel
import com.stone.tiktoksave.ui.components.ScreenHeader
import kotlinx.coroutines.launch

/** Log screen: view, filter by level, share, clear and switch logging on/off. The newest line is on top. */
@Composable
fun LogScreen(settings: SettingsRepository, onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val enabled by settings.logEnabled.collectAsStateWithLifecycle(initialValue = true)

    var entries by remember { mutableStateOf(AppLog.snapshot()) }
    var levelName by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener: (List<LogEntry>) -> Unit = { entries = it }
        AppLog.addListener(listener)
        entries = AppLog.snapshot()
        onDispose { AppLog.removeListener(listener) }
    }

    val level = levelName?.let { name -> LogLevel.entries.firstOrNull { it.name == name } }
    val filtered = remember(entries, level) { LogFormat.filter(entries, level) }
    val shown = remember(filtered) { filtered.asReversed() }

    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScreenHeader(title = stringResource(R.string.settings_log), onBack = onBack)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = stringResource(R.string.log_switch_label), modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Switch(
                    checked = enabled,
                    onCheckedChange = { value -> scope.launch { settings.setLogEnabled(value) } }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterButton(stringResource(R.string.log_filter_all), levelName == null) { levelName = null }
                FilterButton(Texts.logLevel(context, LogLevel.ERROR), levelName == LogLevel.ERROR.name) { levelName = LogLevel.ERROR.name }
                FilterButton(Texts.logLevel(context, LogLevel.WARN), levelName == LogLevel.WARN.name) { levelName = LogLevel.WARN.name }
                FilterButton(Texts.logLevel(context, LogLevel.INFO), levelName == LogLevel.INFO.name) { levelName = LogLevel.INFO.name }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = stringResource(R.string.log_lines_count, shown.size), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { shareLog(context, filtered) }, enabled = filtered.isNotEmpty()) { Text(stringResource(R.string.action_share)) }
                OutlinedButton(onClick = { confirmClear = true }, enabled = entries.isNotEmpty()) { Text(stringResource(R.string.action_delete)) }
            }

            if (shown.isEmpty()) {
                Text(
                    text = if (enabled) stringResource(R.string.log_empty) else stringResource(R.string.log_disabled),
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(shown) { entry -> LogRow(entry) }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = colors.surface,
            titleContentColor = colors.onSurface,
            textContentColor = colors.onSurface,
            title = { Text(stringResource(R.string.log_clear_title)) },
            text = { Text(stringResource(R.string.log_clear_message)) },
            confirmButton = {
                TextButton(onClick = {
                    AppLog.clear()
                    confirmClear = false
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

@Composable
private fun FilterButton(label: String, selected: Boolean, onClick: () -> Unit) {
    val padding = PaddingValues(horizontal = 14.dp)
    if (selected) {
        Button(onClick = onClick, contentPadding = padding) { Text(label) }
    } else {
        OutlinedButton(onClick = onClick, contentPadding = padding) { Text(label) }
    }
}

@Composable
private fun LogRow(entry: LogEntry) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val accent = if (entry.level == LogLevel.ERROR) colors.error else colors.onSurface
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surface)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "${LogFormat.time(entry.time)} · ${Texts.logLevel(context, entry.level)} · ${entry.tag}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = accent
        )
        SelectionContainer {
            Text(text = entry.message, style = MaterialTheme.typography.bodySmall, color = colors.onSurface)
        }
    }
}

/** Shares the log as text (with a version and device header), in chronological order. */
private fun shareLog(context: Context, entries: List<LogEntry>) {
    val header = "${context.getString(R.string.app_name)} ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}) · " +
        "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · ${Build.MANUFACTURER} ${Build.MODEL}"
    val text = LogFormat.toText(entries, header).takeLast(MAX_SHARE_CHARS)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.log_share_subject, context.getString(R.string.app_name)))
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(send, context.getString(R.string.log_share_chooser))
    if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(chooser)
}

private const val MAX_SHARE_CHARS = 150_000

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
