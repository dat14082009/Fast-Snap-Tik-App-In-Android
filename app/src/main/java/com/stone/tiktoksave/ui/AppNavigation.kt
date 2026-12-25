package com.stone.tiktoksave.ui

import com.stone.tiktoksave.ui.components.LocalAppLanguage
import com.stone.tiktoksave.ui.screens.LanguageScreen
import androidx.activity.compose.BackHandler
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.stone.tiktoksave.AppContainer
import com.stone.tiktoksave.BuildConfig
import com.stone.tiktoksave.log.UpdateNotice
import com.stone.tiktoksave.ui.components.ShareModeDialog
import com.stone.tiktoksave.ui.screens.AboutScreen
import com.stone.tiktoksave.ui.screens.HistoryScreen
import com.stone.tiktoksave.ui.screens.HomeScreen
import com.stone.tiktoksave.ui.screens.LogScreen
import com.stone.tiktoksave.ui.screens.SettingsScreen
import com.stone.tiktoksave.ui.screens.ShareSettingsScreen
import com.stone.tiktoksave.ui.screens.ThemeScreen
import com.stone.tiktoksave.ui.screens.UpdateDialog
import com.stone.tiktoksave.ui.screens.UpdatesScreen
import com.stone.tiktoksave.ui.screens.loadChangelog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private enum class Screen { HOME, SETTINGS, ABOUT, THEME, HISTORY, LOG, UPDATES, SHARE, LANGUAGE }

@Composable
fun AppNavigation(vm: MainViewModel, container: AppContainer) {
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    var showModeDialog by rememberSaveable { mutableStateOf(false) }
    var showUpdateNotice by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // After updating to a new version: show the notice once. A fresh install only remembers the version.
    LaunchedEffect(Unit) {
        val seen = container.settings.lastSeenVersionCode.first()
        if (UpdateNotice.shouldShow(seen, BuildConfig.VERSION_CODE, isUpgrade(context))) {
            showUpdateNotice = true
        } else if (seen != BuildConfig.VERSION_CODE) {
            container.settings.setLastSeenVersionCode(BuildConfig.VERSION_CODE)
        }
    }

    BackHandler(enabled = screen != Screen.HOME) {
        screen = when (screen) {
            Screen.ABOUT, Screen.THEME, Screen.HISTORY, Screen.LOG, Screen.UPDATES, Screen.SHARE, Screen.LANGUAGE -> Screen.SETTINGS
            else -> Screen.HOME
        }
    }

    when (screen) {
        Screen.HOME -> HomeScreen(
            vm = vm,
            onOpenSettings = { screen = Screen.SETTINGS },
            onGearLongPress = { showModeDialog = true }
        )
        Screen.SETTINGS -> SettingsScreen(
            settings = container.settings,
            onBack = { screen = Screen.HOME },
            onAbout = { screen = Screen.ABOUT },
            onTheme = { screen = Screen.THEME },
            onHistory = { screen = Screen.HISTORY },
            onLog = { screen = Screen.LOG },
            onUpdates = { screen = Screen.UPDATES },
            onShare = { screen = Screen.SHARE },
            onLanguage = { screen = Screen.LANGUAGE }
        )
        Screen.ABOUT -> AboutScreen(onBack = { screen = Screen.SETTINGS })
        Screen.THEME -> ThemeScreen(
            onBack = { screen = Screen.SETTINGS },
            onSelect = { choice -> scope.launch { container.settings.setTheme(choice) } }
        )
        Screen.HISTORY -> HistoryScreen(history = container.history, onBack = { screen = Screen.SETTINGS })
        Screen.LOG -> LogScreen(settings = container.settings, onBack = { screen = Screen.SETTINGS })
        Screen.UPDATES -> UpdatesScreen(onBack = { screen = Screen.SETTINGS })
        Screen.SHARE -> ShareSettingsScreen(settings = container.settings, onBack = { screen = Screen.SETTINGS })
        Screen.LANGUAGE -> LanguageScreen(settings = container.settings, onBack = { screen = Screen.SETTINGS })
    }

    if (showModeDialog) {
        val mode by container.settings.shareMode.collectAsState(initial = null)
        ShareModeDialog(
            current = mode,
            onSelect = { selected ->
                scope.launch { container.settings.setShareMode(selected) }
                showModeDialog = false
            },
            onDismiss = { showModeDialog = false }
        )
    }

    if (showUpdateNotice) {
        val language = LocalAppLanguage.current
        val latest = remember(language) { loadChangelog(context, language).firstOrNull { it.versionCode == BuildConfig.VERSION_CODE } }
        val close: () -> Unit = {
            showUpdateNotice = false
            scope.launch { container.settings.setLastSeenVersionCode(BuildConfig.VERSION_CODE) }
        }
        UpdateDialog(
            entry = latest,
            onOpenAll = {
                close()
                screen = Screen.UPDATES
            },
            onDismiss = close
        )
    }
}

/** The app was installed over an older version (not a fresh install): the last update is later than the first install. */
@Suppress("DEPRECATION")
private fun isUpgrade(context: Context): Boolean = try {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    info.lastUpdateTime > info.firstInstallTime
} catch (e: Exception) {
    false
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
