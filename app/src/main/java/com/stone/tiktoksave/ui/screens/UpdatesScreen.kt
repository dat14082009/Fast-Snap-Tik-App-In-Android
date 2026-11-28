package com.stone.tiktoksave.ui.screens

import com.stone.tiktoksave.ui.components.LocalAppLanguage
import com.stone.tiktoksave.i18n.AppLanguage
import com.stone.tiktoksave.R
import androidx.compose.ui.res.stringResource
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stone.tiktoksave.BuildConfig
import com.stone.tiktoksave.log.ChangelogEntry
import com.stone.tiktoksave.log.ChangelogParser
import com.stone.tiktoksave.ui.components.ScreenHeader

/** Reads the version history in the given language: assets/changelog.md (Vietnamese) or assets/changelog.en.md (English). */
fun loadChangelog(context: Context, language: AppLanguage): List<ChangelogEntry> = try {
    val file = if (language == AppLanguage.EN) "changelog.en.md" else "changelog.md"
    context.assets.open(file).bufferedReader(Charsets.UTF_8).use { ChangelogParser.parse(it.readText()) }
} catch (e: Exception) {
    emptyList()
}

/** Update overview: the current version and the history of changes of every version. */
@Composable
fun UpdatesScreen(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val entries = remember(language) { loadChangelog(context, language) }

    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ScreenHeader(title = stringResource(R.string.settings_updates), onBack = onBack)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(text = stringResource(R.string.updates_current_version), style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
                Text(
                    text = stringResource(R.string.updates_version_build, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface
                )
            }

            if (entries.isEmpty()) {
                Text(text = stringResource(R.string.updates_load_failed), style = MaterialTheme.typography.bodyMedium)
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(entries) { entry ->
                        UpdateCard(entry = entry, current = entry.versionCode == BuildConfig.VERSION_CODE)
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateCard(entry: ChangelogEntry, current: Boolean) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(
                if (current) R.string.updates_entry_current else R.string.updates_version_build,
                entry.versionName,
                entry.versionCode
            ),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface
        )
        entry.items.forEach { item ->
            Text(text = "• $item", style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
        }
    }
}

/** Dialog shown once after the app is updated to a new version. */
@Composable
fun UpdateDialog(entry: ChangelogEntry?, onOpenAll: () -> Unit, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.onSurface,
        textContentColor = colors.onSurface,
        title = { Text(stringResource(R.string.updates_dialog_title, BuildConfig.VERSION_NAME)) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (entry == null) {
                    Text(text = stringResource(R.string.updates_dialog_hint), style = MaterialTheme.typography.bodyMedium)
                } else {
                    entry.items.forEach { item ->
                        Text(text = "• $item", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onOpenAll) { Text(stringResource(R.string.updates_dialog_all)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } }
    )
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
