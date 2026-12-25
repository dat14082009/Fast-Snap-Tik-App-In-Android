package com.stone.tiktoksave.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import com.stone.tiktoksave.App
import com.stone.tiktoksave.download.DownloadKeys
import com.stone.tiktoksave.download.DownloadScheduler
import com.stone.tiktoksave.extractor.ExportOption
import com.stone.tiktoksave.extractor.ErrorInfo
import com.stone.tiktoksave.extractor.ExportOptions
import com.stone.tiktoksave.extractor.ExtractorException
import com.stone.tiktoksave.extractor.LinkParser
import com.stone.tiktoksave.extractor.VideoInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class Phase { IDLE, LOADING, READY, ERROR }

/** Which step a running download is in. The UI turns it into text in the app language. */
enum class DownloadStage { PREPARING, WAITING, EXTRACTING, DOWNLOADING, PROCESSING }

/** What the button under an error does: verify with the site, or just open the page to see what it shows. */
enum class VerifyAction { VERIFY, VIEW_PAGE }

sealed interface DownloadUi {
    data object None : DownloadUi
    data class Running(val workId: UUID, val stage: DownloadStage, val percent: Int) : DownloadUi
    data class Done(val uri: String, val mime: String?, val label: String) : DownloadUi
    /** [message] is already in the app language (built by the worker); null means a generic failure. */
    data class Failed(val message: String?) : DownloadUi
    data object Canceled : DownloadUi
}

data class HomeUiState(
    val input: String = "",
    val phase: Phase = Phase.IDLE,
    val sourceUrl: String? = null,
    val info: VideoInfo? = null,
    val options: List<ExportOption> = emptyList(),
    val selectedOptionId: String? = null,
    val error: ErrorInfo? = null,
    /** Set when the site needs verification or the page could not be read: the UI shows a button that opens this link in the in-app WebView. */
    val verifyUrl: String? = null,
    val verifyAction: VerifyAction? = null,
    val verifySite: String = "",
    val download: DownloadUi = DownloadUi.None
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app: Application = application
    private val container = (application as App).container

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private var extractJob: Job? = null
    private var observeJob: Job? = null

    fun onInputChange(text: String) {
        _state.update { it.copy(input = text) }
    }

    /** A link handed over by the share flow (open-app mode): paste it into the input and process it right away. */
    fun onSharedLink(text: String) {
        val url = LinkParser.findSupportedUrl(text)
        if (url == null) {
            showError(ErrorInfo.INVALID_LINK)
            return
        }
        _state.update { it.copy(input = url) }
        extract()
    }

    fun clear() {
        extractJob?.cancel()
        observeJob?.cancel()
        _state.value = HomeUiState()
    }

    fun extract() {
        val url = LinkParser.findSupportedUrl(_state.value.input)
        if (url == null) {
            showError(ErrorInfo.INVALID_LINK)
            return
        }
        val site = LinkParser.platformOf(url)?.displayName ?: "TikTok"
        extractJob?.cancel()
        observeJob?.cancel()
        _state.update {
            it.copy(
                phase = Phase.LOADING,
                error = null,
                verifyUrl = null,
                verifyAction = null,
                verifySite = "",
                info = null,
                options = emptyList(),
                selectedOptionId = null,
                download = DownloadUi.None
            )
        }
        extractJob = viewModelScope.launch {
            try {
                val info = container.extractor.extract(url)
                val options = ExportOptions.build(info)
                val preferred = options.firstOrNull { it.id == ExportOptions.VIDEO_MAX && it.enabled }
                    ?: options.firstOrNull { it.enabled }
                _state.update {
                    it.copy(
                        phase = Phase.READY,
                        sourceUrl = url,
                        info = info,
                        options = options,
                        selectedOptionId = preferred?.id
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ExtractorException.VerificationRequired) {
                showError(ErrorInfo.from(e), verifyUrl = url, verifyAction = VerifyAction.VERIFY, verifySite = site)
            } catch (e: ExtractorException.Parse) {
                // The page answered but could not be read: let the user open it to see what the site shows.
                showError(ErrorInfo.from(e), verifyUrl = url, verifyAction = VerifyAction.VIEW_PAGE, verifySite = site)
            } catch (e: Exception) {
                showError(ErrorInfo.from(e))
            }
        }
    }

    fun selectOption(id: String) {
        _state.update { it.copy(selectedOptionId = id) }
    }

    fun startDownload() {
        val current = _state.value
        val url = current.sourceUrl ?: return
        val optionId = current.selectedOptionId ?: return
        observe(DownloadScheduler.enqueue(app, url, optionId))
    }

    /** Downloads one specific option (photo posts: a single photo, or all of them). */
    fun downloadOption(optionId: String) {
        val url = _state.value.sourceUrl ?: return
        observe(DownloadScheduler.enqueue(app, url, optionId))
    }

    fun cancelDownload() {
        (_state.value.download as? DownloadUi.Running)?.let { DownloadScheduler.cancel(app, it.workId) }
    }

    private fun observe(workId: UUID) {
        observeJob?.cancel()
        _state.update { it.copy(download = DownloadUi.Running(workId, DownloadStage.PREPARING, -1)) }
        observeJob = viewModelScope.launch {
            DownloadScheduler.observe(app, workId).collect { work ->
                if (work == null) return@collect
                val ui: DownloadUi = when (work.state) {
                    WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED ->
                        DownloadUi.Running(workId, DownloadStage.WAITING, -1)
                    WorkInfo.State.RUNNING -> DownloadUi.Running(
                        workId,
                        stageOf(work.progress.getString(DownloadKeys.STAGE)),
                        work.progress.getInt(DownloadKeys.PROGRESS, -1)
                    )
                    // A background-only outcome (asked the user to open the app) never applies to in-app downloads.
                    WorkInfo.State.SUCCEEDED -> if (work.outputData.getBoolean(DownloadKeys.NEEDS_APP, false)) DownloadUi.None else DownloadUi.Done(
                        uri = work.outputData.getString(DownloadKeys.FILE_URI).orEmpty(),
                        mime = work.outputData.getString(DownloadKeys.MIME),
                        label = work.outputData.getString(DownloadKeys.LABEL).orEmpty()
                    )
                    WorkInfo.State.FAILED -> DownloadUi.Failed(work.outputData.getString(DownloadKeys.ERROR))
                    WorkInfo.State.CANCELLED -> DownloadUi.Canceled
                }
                _state.update { it.copy(download = ui) }
            }
        }
    }

    private fun stageOf(stage: String?): DownloadStage = when (stage) {
        DownloadKeys.STAGE_EXTRACT -> DownloadStage.EXTRACTING
        DownloadKeys.STAGE_DOWNLOAD -> DownloadStage.DOWNLOADING
        else -> DownloadStage.PROCESSING
    }

    private fun showError(
        error: ErrorInfo,
        verifyUrl: String? = null,
        verifyAction: VerifyAction? = null,
        verifySite: String = ""
    ) {
        _state.update {
            it.copy(
                phase = Phase.ERROR,
                error = error,
                verifyUrl = verifyUrl,
                verifyAction = verifyAction,
                verifySite = verifySite,
                info = null,
                options = emptyList(),
                selectedOptionId = null,
                download = DownloadUi.None
            )
        }
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
