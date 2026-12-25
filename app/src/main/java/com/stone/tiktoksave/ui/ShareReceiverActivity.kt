package com.stone.tiktoksave.ui

import com.stone.tiktoksave.R
import androidx.annotation.StringRes
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.stone.tiktoksave.App
import com.stone.tiktoksave.AppContainer
import com.stone.tiktoksave.data.ShareFlow
import com.stone.tiktoksave.data.ShareMode
import com.stone.tiktoksave.download.DownloadScheduler
import com.stone.tiktoksave.extractor.ExportOptions
import com.stone.tiktoksave.extractor.LinkParser
import com.stone.tiktoksave.log.AppLog
import com.stone.tiktoksave.ui.components.ShareModeDialog
import com.stone.tiktoksave.ui.theme.ThemedContent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Target of the Share menu. A transparent activity: it receives the link, picks the mode and closes at once.
 * A: open the app and paste the link. B: schedule a background download (MP4, best quality).
 */
class ShareReceiverActivity : ComponentActivity() {

    private lateinit var container: AppContainer
    private var sharedUrl: String? = null
    private var showDialog by mutableStateOf(false)

    /** True for the very first share only: the answer in the dialog becomes the saved default. */
    private var promptRemembers = false

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { startBackgroundDownload() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        container = (application as App).container

        val url = LinkParser.findSupportedUrl(intent?.getStringExtra(Intent.EXTRA_TEXT).orEmpty())
        if (url == null) {
            toastAndFinish(R.string.toast_invalid_link, Toast.LENGTH_LONG)
            return
        }
        sharedUrl = url
        AppLog.i("Share", "Received a link from the Share menu: $url")

        setContent {
            ThemedContent(container.settings) {
                if (showDialog) {
                    ShareModeDialog(
                        current = null,
                        onSelect = ::onModeChosen,
                        onDismiss = { finish() }
                    )
                }
            }
        }

        lifecycleScope.launch {
            when (val step = ShareFlow.next(container.settings.shareMode.first())) {
                // First ever share: ask once and remember. "Ask again": ask every time, remember nothing.
                ShareFlow.Step.AskAndRemember, ShareFlow.Step.AskOnly -> {
                    promptRemembers = ShareFlow.remembers(step)
                    showDialog = true
                }
                is ShareFlow.Step.Run -> dispatch(step.mode)
            }
        }
    }

    private fun onModeChosen(mode: ShareMode) {
        showDialog = false
        lifecycleScope.launch {
            if (promptRemembers) container.settings.setShareMode(mode)
            dispatch(mode)
        }
    }

    private fun dispatch(mode: ShareMode) {
        AppLog.i("Share", "Mode ${mode.key}: ${if (mode == ShareMode.OPEN_APP) "open the app and paste the link" else "download in the background"}")
        when (mode) {
            ShareMode.OPEN_APP -> {
                val open = Intent(this, MainActivity::class.java)
                    .putExtra(MainActivity.EXTRA_SHARED_URL, sharedUrl)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                startActivity(open)
                finish()
            }
            // The dialog only offers the two real modes; treat ASK defensively as "ask again".
            ShareMode.ASK -> {
                promptRemembers = false
                showDialog = true
            }
            ShareMode.BACKGROUND -> {
                val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED
                if (needsPermission) {
                    // Whether the user allows or denies it, the download goes on.
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    startBackgroundDownload()
                }
            }
        }
    }

    private fun startBackgroundDownload() {
        val url = sharedUrl
        if (url != null) {
            DownloadScheduler.enqueue(applicationContext, url, ExportOptions.VIDEO_MAX)
            toastAndFinish(R.string.toast_background_started, Toast.LENGTH_SHORT)
        } else {
            finish()
        }
    }

    /** Shows a toast in the app language (not the system one), then closes this transparent activity. */
    private fun toastAndFinish(@StringRes resId: Int, duration: Int) {
        lifecycleScope.launch {
            val localized = container.localizedContext()
            Toast.makeText(localized, localized.getString(resId), duration).show()
            finish()
        }
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
