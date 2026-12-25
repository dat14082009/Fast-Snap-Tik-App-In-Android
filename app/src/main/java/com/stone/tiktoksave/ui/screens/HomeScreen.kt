package com.stone.tiktoksave.ui.screens

import kotlinx.coroutines.delay
import com.stone.tiktoksave.ui.effects.rememberSystemAnimationsEnabled
import com.stone.tiktoksave.ui.effects.LocalAdvancedEffects
import com.stone.tiktoksave.ui.effects.LoadingOrbit
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.LaunchedEffect
import com.stone.tiktoksave.extractor.MediaKind
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.Checkbox
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.res.stringResource
import com.stone.tiktoksave.R
import com.stone.tiktoksave.extractor.ExportOption
import com.stone.tiktoksave.ui.Texts
import com.stone.tiktoksave.extractor.ExportOptions
import com.stone.tiktoksave.extractor.web.TIKTOK_REFERER
import com.stone.tiktoksave.extractor.VideoInfo
import com.stone.tiktoksave.ui.DownloadStage
import com.stone.tiktoksave.ui.DownloadUi
import com.stone.tiktoksave.ui.HomeUiState
import com.stone.tiktoksave.ui.MainViewModel
import com.stone.tiktoksave.ui.MediaActions
import com.stone.tiktoksave.ui.Phase
import com.stone.tiktoksave.ui.VerifyAction
import com.stone.tiktoksave.ui.VerifyActivity
import com.stone.tiktoksave.ui.formatDuration
import com.stone.tiktoksave.ui.formatSize

@Composable
fun HomeScreen(vm: MainViewModel, onOpenSettings: () -> Unit, onGearLongPress: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // When verification finishes (RESULT_OK), try again automatically.
    val verifyLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) vm.extract()
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                GearButton(onClick = onOpenSettings, onLongClick = onGearLongPress)
            }

            LinkInput(value = state.input, onChange = vm::onInputChange, onClear = vm::clear)

            Button(
                onClick = vm::extract,
                enabled = state.input.isNotBlank() && state.phase != Phase.LOADING,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(stringResource(R.string.btn_remove_watermark))
            }

            when (state.phase) {
                Phase.IDLE -> Unit
                Phase.LOADING -> LoadingRow()
                Phase.ERROR -> {
                    state.error?.let { MessageCard(text = Texts.error(context, it), isError = true) }
                    val verifyUrl = state.verifyUrl
                    if (verifyUrl != null) {
                        Button(
                            onClick = { verifyLauncher.launch(VerifyActivity.intent(context, verifyUrl)) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(
                                if (state.verifyAction == VerifyAction.VIEW_PAGE) {
                                    stringResource(R.string.open_page_button, state.verifySite)
                                } else {
                                    stringResource(R.string.verify_button, state.verifySite)
                                }
                            )
                        }
                    }
                }
                Phase.READY -> ResultCard(state = state, vm = vm)
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

/** Tap: open Settings. Long press: change the share mode (A/B). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GearButton(onClick: () -> Unit, onLongClick: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .combinedClickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.cd_settings_click),
                onLongClickLabel = stringResource(R.string.cd_settings_long_click),
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Settings,
            contentDescription = stringResource(R.string.cd_settings),
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun LinkInput(value: String, onChange: (String) -> Unit, onClear: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    val colors = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        placeholder = { Text(stringResource(R.string.input_placeholder)) },
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (value.isNotEmpty()) {
                    IconButton(onClick = onClear) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = stringResource(R.string.cd_clear))
                    }
                }
                TextButton(onClick = { clipboard.getText()?.text?.let(onChange) }) {
                    Text(stringResource(R.string.action_paste))
                }
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
            focusedBorderColor = colors.primary,
            unfocusedBorderColor = colors.outline
        )
    )
}

@Composable
private fun LoadingRow() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
        Text(stringResource(R.string.stage_processing))
    }
}

@Composable
private fun MessageCard(text: String, isError: Boolean) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = colors.surface,
            contentColor = if (isError) colors.error else colors.onSurface
        )
    ) {
        Text(text = text, modifier = Modifier.padding(16.dp))
    }
}

@Composable
private fun ResultCard(state: HomeUiState, vm: MainViewModel) {
    val info = state.info ?: return
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surface, contentColor = colors.onSurface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(info.posterUrl)
                        .addHeader("Referer", info.requestHeaders["Referer"] ?: TIKTOK_REFERER)
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(R.string.cd_video_poster),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(96.dp)
                        .height(128.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.onSurface.copy(alpha = 0.08f))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = info.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(text = "@${info.author}", style = MaterialTheme.typography.bodyMedium)
                    if (info.durationSec > 0) {
                        Text(text = formatDuration(info.durationSec), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (info.isPhotoPost) {
                // Photo post: the video option buttons are replaced by photo download buttons.
                PhotoSection(
                    info = info,
                    download = state.download,
                    extraOptions = state.options.filter {
                        it.enabled && it.kind != MediaKind.IMAGE && ExportOptions.clipIndex(it.id) == null
                    },
                    onDownload = vm::downloadOption,
                    onCancel = vm::cancelDownload
                )
            } else {
                Text(text = stringResource(R.string.export_options_title), style = MaterialTheme.typography.titleSmall)
                state.options.forEach { option ->
                    OptionRow(
                        option = option,
                        selected = option.id == state.selectedOptionId,
                        onSelect = { vm.selectOption(option.id) }
                    )
                }

                DownloadSection(
                    download = state.download,
                    canStart = state.options.any { it.id == state.selectedOptionId && it.enabled },
                    onStart = vm::startDownload,
                    onCancel = vm::cancelDownload
                )
            }
        }
    }
}

/** The five labels of the loading animation, in the order of the steps. */
@Composable
private fun loadingLabels(): List<String> = listOf(
    R.string.loading_step_preparing,
    R.string.loading_step_extracting,
    R.string.loading_step_downloading,
    R.string.loading_step_processing,
    R.string.loading_step_done
).map { stringResource(it) }

/**
 * Progress of a running download. With "Advanced effects" on: the orbiting balls, one per real stage, with the real
 * download percent in the core. Off: the plain text and progress bar used before 1.7.0.
 */
@Composable
private fun RunningProgress(download: DownloadUi.Running) {
    if (LocalAdvancedEffects.current) {
        val step = when (download.stage) {
            DownloadStage.PREPARING, DownloadStage.WAITING -> 0
            DownloadStage.EXTRACTING -> 1
            DownloadStage.DOWNLOADING -> 2
            DownloadStage.PROCESSING -> 3
        }
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            LoadingOrbit(
                activeIndex = step,
                labels = loadingLabels(),
                percentText = if (download.stage == DownloadStage.DOWNLOADING && download.percent >= 0) "${download.percent}%" else null,
                converging = false,
                animate = rememberSystemAnimationsEnabled()
            )
        }
        Text(
            text = stageText(download.stage),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    } else {
        Text(text = stageText(download.stage), style = MaterialTheme.typography.bodyMedium)
        if (download.percent >= 0) {
            LinearProgressIndicator(progress = { download.percent / 100f }, modifier = Modifier.fillMaxWidth())
            Text(text = "${download.percent}%", style = MaterialTheme.typography.bodySmall)
        } else {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
    }
}

/** When a download finishes with effects on: the balls spiral into the core for two seconds, then it goes away. */
@Composable
private fun FinishedOrbit(key: Any) {
    val effects = LocalAdvancedEffects.current
    var visible by remember(key) { mutableStateOf(effects) }
    LaunchedEffect(key) {
        if (visible) {
            delay(2_000)
            visible = false
        }
    }
    if (visible) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            LoadingOrbit(
                activeIndex = 4,
                labels = loadingLabels(),
                percentText = null,
                converging = true,
                animate = rememberSystemAnimationsEnabled()
            )
        }
    }
}

@Composable
private fun stageText(stage: DownloadStage): String = stringResource(
    when (stage) {
        DownloadStage.PREPARING -> R.string.stage_preparing
        DownloadStage.WAITING -> R.string.stage_waiting
        DownloadStage.EXTRACTING -> R.string.stage_extracting
        DownloadStage.DOWNLOADING -> R.string.stage_downloading
        DownloadStage.PROCESSING -> R.string.stage_processing
    }
)

@Composable
private fun OptionRow(option: ExportOption, selected: Boolean, onSelect: () -> Unit) {
    val content = LocalContentColor.current
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, enabled = option.enabled, role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null, enabled = option.enabled)
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                text = Texts.optionTitle(context, option),
                color = if (option.enabled) Color.Unspecified else content.copy(alpha = 0.5f)
            )
            val subtitle = if (option.enabled) {
                listOfNotNull(option.media?.resolution, option.media?.sizeBytes?.let(::formatSize))
                    .joinToString(" · ")
            } else {
                Texts.optionReason(context, option)
            }
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = content.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
private fun DownloadSection(
    download: DownloadUi,
    canStart: Boolean,
    onStart: () -> Unit,
    onCancel: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (download) {
            DownloadUi.None -> Button(
                onClick = onStart,
                enabled = canStart,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text(stringResource(R.string.btn_download)) }

            is DownloadUi.Running -> {
                RunningProgress(download)
                OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_cancel)) }
            }

            is DownloadUi.Done -> {
                FinishedOrbit(download.uri)
                Text(
                    text = if (download.label.isNotEmpty()) {
                        stringResource(R.string.saved_downloads_label, download.label)
                    } else {
                        stringResource(R.string.saved_downloads)
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { MediaActions.open(context, download.uri, download.mime) },
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.action_open)) }
                    OutlinedButton(onClick = onStart, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.btn_download_again)) }
                }
            }

            is DownloadUi.Failed -> {
                Text(text = download.message ?: stringResource(R.string.download_failed_generic), color = colors.error, style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.btn_retry)) }
            }

            DownloadUi.Canceled -> {
                Text(text = stringResource(R.string.download_canceled), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.btn_download_again)) }
            }
        }
    }
}

/** Photo post: a Download all button and the list of photos, each with its own Download button. */
@Composable
private fun PhotoSection(
    info: VideoInfo,
    download: DownloadUi,
    extraOptions: List<ExportOption>,
    onDownload: (String) -> Unit,
    onCancel: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val running = download is DownloadUi.Running
    // The photos the user ticked (0-based); starts empty for every new post.
    var selected by remember(info.id) { mutableStateOf(emptySet<Int>()) }
    val referer = info.requestHeaders["Referer"] ?: TIKTOK_REFERER

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = stringResource(R.string.photos_title, info.images.size), style = MaterialTheme.typography.titleSmall)

        when (download) {
            is DownloadUi.Running -> {
                RunningProgress(download)
                OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_cancel)) }
            }

            is DownloadUi.Done -> {
                FinishedOrbit(download.uri)
                // Photos go to Pictures; a video, a live clip or audio from this post goes to Download.
                val isPhoto = download.mime.orEmpty().startsWith("image/")
                Text(
                    text = when {
                        isPhoto && download.label.isNotEmpty() -> stringResource(R.string.saved_pictures_label, download.label)
                        isPhoto -> stringResource(R.string.saved_pictures)
                        download.label.isNotEmpty() -> stringResource(R.string.saved_downloads_label, download.label)
                        else -> stringResource(R.string.saved_downloads)
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedButton(
                    onClick = { MediaActions.open(context, download.uri, download.mime) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.action_open)) }
            }

            is DownloadUi.Failed ->
                Text(text = download.message ?: stringResource(R.string.download_failed_generic), color = colors.error, style = MaterialTheme.typography.bodyMedium)

            DownloadUi.Canceled -> Text(text = stringResource(R.string.download_canceled), style = MaterialTheme.typography.bodyMedium)

            DownloadUi.None -> Unit
        }

        Button(
            onClick = { onDownload(ExportOptions.IMAGE_ALL) },
            enabled = !running,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(stringResource(R.string.photos_download_all, info.images.size))
        }

        // Choose some photos: tick them, then download only those.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { selected = info.images.indices.toSet() }, enabled = !running) {
                Text(stringResource(R.string.photo_select_all))
            }
            TextButton(onClick = { selected = emptySet() }, enabled = !running && selected.isNotEmpty()) {
                Text(stringResource(R.string.photo_select_none))
            }
        }
        OutlinedButton(
            onClick = { onDownload(ExportOptions.selectionId(selected)) },
            enabled = !running && selected.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(stringResource(R.string.photo_download_selected, selected.size))
        }

        info.images.forEachIndexed { index, image ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Checkbox(
                    checked = index in selected,
                    onCheckedChange = { checked -> selected = if (checked) selected + index else selected - index },
                    enabled = !running
                )
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(image.urls.first())
                        .addHeader("Referer", referer)
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(R.string.photo_n, index + 1),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(56.dp)
                        .height(72.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.onSurface.copy(alpha = 0.08f))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = stringResource(R.string.photo_n, index + 1), style = MaterialTheme.typography.bodyMedium)
                    if (image.isLive) {
                        // Animated (live) photo: it also has a short video clip.
                        Text(text = stringResource(R.string.photo_live_badge), style = MaterialTheme.typography.labelMedium, color = colors.primary)
                    }
                    if (image.width > 0 && image.height > 0) {
                        Text(text = "${image.width}x${image.height}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.End) {
                    OutlinedButton(onClick = { onDownload(ExportOptions.imageId(index)) }, enabled = !running) {
                        Text(stringResource(R.string.action_download))
                    }
                    if (image.isLive) {
                        OutlinedButton(onClick = { onDownload(ExportOptions.clipId(index)) }, enabled = !running) {
                            Text(stringResource(R.string.photo_download_live))
                        }
                    }
                }
            }
        }

        // The video and audio of the post itself, when it has them (for example a slideshow video).
        if (extraOptions.isNotEmpty()) {
            Text(text = stringResource(R.string.photos_other_title), style = MaterialTheme.typography.titleSmall)
            extraOptions.forEach { option ->
                OutlinedButton(
                    onClick = { onDownload(option.id) },
                    enabled = !running,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(Texts.optionTitle(context, option))
                }
            }
        }
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
