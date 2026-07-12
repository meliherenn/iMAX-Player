package com.imax.player.ui.tv

import android.app.Activity
import android.view.KeyEvent as AndroidKeyEvent
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.imax.player.R
import com.imax.player.core.common.StringUtils
import com.imax.player.core.designsystem.theme.ImaxColors
import com.imax.player.core.model.Channel
import com.imax.player.core.model.ContentType
import com.imax.player.core.model.Episode
import com.imax.player.core.player.AspectRatioMode
import com.imax.player.core.player.PlaybackState
import com.imax.player.core.player.PlaybackDiagnostics
import com.imax.player.core.player.PlayerState
import com.imax.player.core.player.resolveRelativeSeekPosition

import com.imax.player.ui.components.rememberTvFocusVisualState
import com.imax.player.ui.player.PlayerShellMode
import com.imax.player.ui.player.PlayerSurfaceHost
import com.imax.player.ui.player.PlayerSurfaceHostState
import com.imax.player.ui.player.PlayerViewModel
import kotlin.math.roundToInt
import timber.log.Timber

internal enum class TvPlayerPanel {
    NONE,
    CHANNELS,
    CATEGORIES,
    EPG,
    AUDIO,
    SUBTITLE,
    SCREEN_MODE,
    SPEED,
    SETTINGS,
    STREAM_INFO
}

private enum class TvPanelSide {
    START,
    END
}

private enum class TvOverlayAction {
    BACK,
    MAIN_PREVIOUS,
    PLAY_PAUSE,
    SEEK,
    MAIN_NEXT,
    CHANNELS,
    EPG,
    PREVIOUS_EPISODE,
    NEXT_EPISODE,
    AUDIO,
    SUBTITLE,
    SCREEN_MODE,
    SETTINGS
}

private const val TV_PLAYER_LOG_TAG = "TvPlayerScreen"
internal const val TV_PLAYER_SEEK_BAR_TEST_TAG = "tv_player_seek_bar"

/**
 * The player owns only these horizontal panel transitions. The action stays explicit even
 * when its destination is empty, so an edge key cannot fall through to a disappearing Lazy
 * item or the player root while a panel is refreshing.
 */
internal enum class TvPlayerPanelDirectionalAction {
    NONE,
    OPEN_CATEGORIES,
    OPEN_CHANNELS
}

internal enum class TvPlayerPanelDirection {
    LEFT,
    RIGHT
}

internal enum class TvPlayerHiddenDirectionalAction {
    NONE,
    SEEK_BACKWARD,
    SEEK_FORWARD,
    OPEN_CHANNELS,
    OPEN_EPG
}

internal fun tvPlayerHiddenDirectionalAction(
    isLivePlayback: Boolean,
    isSeekable: Boolean,
    direction: TvPlayerPanelDirection
): TvPlayerHiddenDirectionalAction = when {
    isLivePlayback && direction == TvPlayerPanelDirection.LEFT ->
        TvPlayerHiddenDirectionalAction.OPEN_CHANNELS

    isLivePlayback && direction == TvPlayerPanelDirection.RIGHT ->
        TvPlayerHiddenDirectionalAction.OPEN_EPG

    !isLivePlayback && isSeekable && direction == TvPlayerPanelDirection.LEFT ->
        TvPlayerHiddenDirectionalAction.SEEK_BACKWARD

    !isLivePlayback && isSeekable && direction == TvPlayerPanelDirection.RIGHT ->
        TvPlayerHiddenDirectionalAction.SEEK_FORWARD

    else -> TvPlayerHiddenDirectionalAction.NONE
}

internal fun tvSeekStepSeconds(stepMs: Long): Long =
    (((stepMs.coerceAtLeast(1L) - 1L) / 1_000L) + 1L).coerceAtLeast(1L)

internal fun tvPlayerPanelDirectionalAction(
    isLivePlayback: Boolean,
    activePanel: TvPlayerPanel,
    direction: TvPlayerPanelDirection
): TvPlayerPanelDirectionalAction = when {
    isLivePlayback && activePanel == TvPlayerPanel.CHANNELS &&
        direction == TvPlayerPanelDirection.LEFT -> TvPlayerPanelDirectionalAction.OPEN_CATEGORIES

    isLivePlayback && activePanel == TvPlayerPanel.CATEGORIES &&
        direction == TvPlayerPanelDirection.RIGHT -> TvPlayerPanelDirectionalAction.OPEN_CHANNELS

    else -> TvPlayerPanelDirectionalAction.NONE
}

/**
 * Lazy layouts need unique, stable keys. IPTV metadata can contain duplicate labels, so callers
 * provide a semantic id and duplicate ids are disambiguated deterministically.
 */
internal fun tvStablePlayerPanelKeys(rawKeys: List<String>): List<String> {
    val occurrences = mutableMapOf<String, Int>()
    return rawKeys.mapIndexed { index, rawKey ->
        val baseKey = rawKey.ifBlank { "option:$index" }
        val occurrence = occurrences.getOrDefault(baseKey, 0)
        occurrences[baseKey] = occurrence + 1
        "$baseKey#$occurrence"
    }
}

internal fun tvInitialPlayerPanelFocusIndex(
    selected: List<Boolean>,
    enabled: List<Boolean>
): Int? {
    if (selected.size != enabled.size) return null
    return selected.indices.firstOrNull { selected[it] && enabled[it] }
        ?: enabled.indices.firstOrNull { enabled[it] }
}

private data class TvPanelOption(
    val key: String,
    val title: String,
    val subtitle: String? = null,
    val progressFraction: Float? = null,
    val selected: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit
)

private fun TvPanelSide.edgeShape(cornerRadius: Dp): RoundedCornerShape {
    return when (this) {
        TvPanelSide.START -> RoundedCornerShape(
            topStart = 0.dp,
            topEnd = cornerRadius,
            bottomEnd = cornerRadius,
            bottomStart = 0.dp
        )

        TvPanelSide.END -> RoundedCornerShape(
            topStart = cornerRadius,
            topEnd = 0.dp,
            bottomEnd = 0.dp,
            bottomStart = cornerRadius
        )
    }
}


private fun nextAspectRatioMode(current: AspectRatioMode): AspectRatioMode {
    val modes = AspectRatioMode.entries
    val index = modes.indexOf(current).takeIf { it >= 0 } ?: 0
    return modes[(index + 1) % modes.size]
}

private fun tvChannelPanelSubtitle(
    epgProgram: com.imax.player.data.parser.EpgProgram?
): String? {
    if (epgProgram == null) {
        return null
    }

    val timeFormatter = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
    val startTime = timeFormatter.format(java.util.Date(epgProgram.startTime))
    val endTime = timeFormatter.format(java.util.Date(epgProgram.endTime))
    val progressPercent = (epgProgram.progressFraction * 100f).roundToInt().coerceIn(0, 100)
    return "${epgProgram.title} • $startTime - $endTime • $progressPercent%"
}

private fun tvEpgPanelSubtitle(
    epgProgram: com.imax.player.data.parser.EpgProgram
): String {
    val timeFormatter = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
    val startTime = timeFormatter.format(java.util.Date(epgProgram.startTime))
    val endTime = timeFormatter.format(java.util.Date(epgProgram.endTime))
    return buildString {
        append(startTime)
        append(" - ")
        append(endTime)
        if (epgProgram.genre.isNotBlank()) {
            append(" • ")
            append(epgProgram.genre)
        }
    }
}

private fun KeyEvent.isTvBackKey(): Boolean {
    return key == Key.Back ||
        key == Key.Escape ||
        nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_BACK
}

private fun KeyEvent.isTvPlayPauseToggleKey(): Boolean {
    return key == Key.MediaPlayPause ||
        key == Key.Spacebar ||
        nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
}

private fun KeyEvent.isTvPlayKey(): Boolean {
    return nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_MEDIA_PLAY
}

private fun KeyEvent.isTvPauseKey(): Boolean {
    return nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_MEDIA_PAUSE ||
        nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_MEDIA_STOP
}

private fun KeyEvent.isTvPreviousShortcutKey(): Boolean {
    return when (nativeKeyEvent.keyCode) {
        AndroidKeyEvent.KEYCODE_CHANNEL_DOWN,
        AndroidKeyEvent.KEYCODE_PAGE_DOWN,
        AndroidKeyEvent.KEYCODE_MEDIA_PREVIOUS,
        AndroidKeyEvent.KEYCODE_MEDIA_REWIND -> true
        else -> false
    }
}

private fun KeyEvent.isTvNextShortcutKey(): Boolean {
    return when (nativeKeyEvent.keyCode) {
        AndroidKeyEvent.KEYCODE_CHANNEL_UP,
        AndroidKeyEvent.KEYCODE_PAGE_UP,
        AndroidKeyEvent.KEYCODE_MEDIA_NEXT,
        AndroidKeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> true
        else -> false
    }
}

private fun KeyEvent.isTvMenuKey(): Boolean {
    return nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_MENU
}

private fun KeyEvent.isTvInfoKey(): Boolean {
    return nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_INFO
}

private fun KeyEvent.isTvCaptionsKey(): Boolean {
    return nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_CAPTIONS
}

private fun KeyEvent.isTvAudioTrackKey(): Boolean {
    return nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_MEDIA_AUDIO_TRACK
}

private fun KeyEvent.tvRemoteDigit(): String? {
    return when (nativeKeyEvent.keyCode) {
        AndroidKeyEvent.KEYCODE_0,
        AndroidKeyEvent.KEYCODE_NUMPAD_0 -> "0"
        AndroidKeyEvent.KEYCODE_1,
        AndroidKeyEvent.KEYCODE_NUMPAD_1 -> "1"
        AndroidKeyEvent.KEYCODE_2,
        AndroidKeyEvent.KEYCODE_NUMPAD_2 -> "2"
        AndroidKeyEvent.KEYCODE_3,
        AndroidKeyEvent.KEYCODE_NUMPAD_3 -> "3"
        AndroidKeyEvent.KEYCODE_4,
        AndroidKeyEvent.KEYCODE_NUMPAD_4 -> "4"
        AndroidKeyEvent.KEYCODE_5,
        AndroidKeyEvent.KEYCODE_NUMPAD_5 -> "5"
        AndroidKeyEvent.KEYCODE_6,
        AndroidKeyEvent.KEYCODE_NUMPAD_6 -> "6"
        AndroidKeyEvent.KEYCODE_7,
        AndroidKeyEvent.KEYCODE_NUMPAD_7 -> "7"
        AndroidKeyEvent.KEYCODE_8,
        AndroidKeyEvent.KEYCODE_NUMPAD_8 -> "8"
        AndroidKeyEvent.KEYCODE_9,
        AndroidKeyEvent.KEYCODE_NUMPAD_9 -> "9"
        else -> null
    }
}

@Composable
fun TvPlayerScreen(
    url: String,
    title: String,
    contentId: Long,
    contentType: String,
    startPosition: Long,
    groupContext: String,
    onBack: () -> Unit,
    viewModel: PlayerViewModel = hiltViewModel()
) {
    val playerState by viewModel.state.collectAsStateWithLifecycle()
    val diagnostics by viewModel.diagnostics.collectAsStateWithLifecycle()
    val playerReady by viewModel.playerReady.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val liveChannelSwitch by viewModel.liveChannelSwitch.collectAsStateWithLifecycle()
    val currentEpgProgram by viewModel.currentEpgProgram.collectAsStateWithLifecycle()
    val nextEpgProgram by viewModel.nextEpgProgram.collectAsStateWithLifecycle()
    val channelListEpgPrograms by viewModel.channelListEpgPrograms.collectAsStateWithLifecycle()
    val currentChannelEpgPrograms by viewModel.currentChannelEpgPrograms.collectAsStateWithLifecycle()
    val channelBrowserChannels by viewModel.channelBrowserChannels.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val activity = context as? Activity
    val insetsController = remember(activity) {
        activity?.window?.let { window ->
            WindowCompat.getInsetsController(window, window.decorView)
        }
    }

    val isLivePlayback = contentType == ContentType.LIVE.name || session.currentChannel != null
    val isSeriesPlayback = contentType == ContentType.SERIES.name || session.currentEpisode != null
    val isChannelSwitching = liveChannelSwitch.isSwitching
    val liveChannelAnchorId = liveChannelSwitch.targetChannelId ?: session.currentChannel?.id ?: contentId
    val previousLiveChannel = com.imax.player.ui.player.adjacentLiveChannel(
        session.availableChannels,
        liveChannelAnchorId,
        -1
    )
    val nextLiveChannel = com.imax.player.ui.player.adjacentLiveChannel(
        session.availableChannels,
        liveChannelAnchorId,
        1
    )
    val showSwitchingOverlay = isChannelSwitching && !playerState.isPlaybackConfirmed
    val showBlockingPlaybackOverlay = !playerReady ||
        (playerState.playbackState == PlaybackState.BUFFERING && !playerState.isPlaybackConfirmed) ||
        showSwitchingOverlay
    val displayTitle = session.title.ifBlank { title }
    val playbackActive = playerState.playbackState == PlaybackState.PLAYING ||
        playerState.playbackState == PlaybackState.BUFFERING ||
        isChannelSwitching
    val availableOverlayActions = remember(
        isLivePlayback,
        isSeriesPlayback,
        playerState.isSeekable,
        previousLiveChannel?.id,
        nextLiveChannel?.id,
        session.previousEpisode?.id,
        session.nextEpisode?.id
    ) {
        buildSet {
            add(TvOverlayAction.BACK)
            add(TvOverlayAction.PLAY_PAUSE)
            if (isLivePlayback) {
                if (previousLiveChannel != null) add(TvOverlayAction.MAIN_PREVIOUS)
                if (nextLiveChannel != null) add(TvOverlayAction.MAIN_NEXT)
                add(TvOverlayAction.CHANNELS)
                add(TvOverlayAction.EPG)
            } else {
                if (playerState.isSeekable) {
                    add(TvOverlayAction.MAIN_PREVIOUS)
                    add(TvOverlayAction.MAIN_NEXT)
                    add(TvOverlayAction.SEEK)
                }
            }
            if (isSeriesPlayback && session.previousEpisode != null) {
                add(TvOverlayAction.PREVIOUS_EPISODE)
            }
            if (isSeriesPlayback && session.nextEpisode != null) {
                add(TvOverlayAction.NEXT_EPISODE)
            }
            add(TvOverlayAction.AUDIO)
            add(TvOverlayAction.SUBTITLE)
            add(TvOverlayAction.SCREEN_MODE)
            add(TvOverlayAction.SETTINGS)
        }
    }

    val rootFocusRequester = remember { FocusRequester() }
    val overlayActionRequesters = remember {
        TvOverlayAction.entries.associateWith { FocusRequester() }
    }

    var overlayVisible by rememberSaveable { mutableStateOf(true) }
    var activePanel by rememberSaveable { mutableStateOf(TvPlayerPanel.NONE) }
    var channelPanelGroup by rememberSaveable { mutableStateOf<String?>(null) }
    val sessionPanelGroup = session.liveGroup
        .takeIf { it.isNotBlank() }
        ?: session.currentChannel?.groupTitle?.takeIf { it.isNotBlank() }
    val channelPanelChannels = channelBrowserChannels.ifEmpty {
        if (channelPanelGroup == sessionPanelGroup) {
            session.availableChannels
        } else {
            emptyList()
        }
    }
    var lastOverlayAction by rememberSaveable {
        mutableStateOf(if (isLivePlayback) TvOverlayAction.CHANNELS else TvOverlayAction.PLAY_PAUSE)
    }
    var requestedOverlayAction by rememberSaveable {
        mutableStateOf(if (isLivePlayback) TvOverlayAction.CHANNELS else TvOverlayAction.PLAY_PAUSE)
    }
    var interactionVersion by remember { mutableIntStateOf(0) }
    var isExiting by rememberSaveable { mutableStateOf(false) }
    var channelNumberInput by remember { mutableStateOf("") }
    var transientZapAction by rememberSaveable { mutableStateOf<TvOverlayAction?>(null) }
    var transientZapTitle by rememberSaveable { mutableStateOf("") }
    var transientZapVersion by remember { mutableIntStateOf(0) }
    var transientSeekPosition by remember { mutableStateOf<Long?>(null) }
    val showPlaybackError =
        (playerState.playbackState == PlaybackState.ERROR || !liveChannelSwitch.errorMessage.isNullOrBlank()) &&
            !isChannelSwitching &&
            !(
                isLivePlayback &&
                    activePanel in listOf(TvPlayerPanel.CHANNELS, TvPlayerPanel.CATEGORIES) &&
                    session.availableChannels.isNotEmpty()
                )

    fun registerInteraction() {
        interactionVersion += 1
    }

    LaunchedEffect(url, contentId, isLivePlayback, settings.startFullscreenLive) {
        overlayVisible = !(isLivePlayback && settings.startFullscreenLive)
        val defaultAction = if (isLivePlayback) TvOverlayAction.CHANNELS else TvOverlayAction.PLAY_PAUSE
        lastOverlayAction = defaultAction
        requestedOverlayAction = defaultAction
        if (!overlayVisible) {
            activePanel = TvPlayerPanel.NONE
        }
        channelPanelGroup = groupContext.takeIf { it.isNotBlank() }
        transientZapAction = null
        transientZapTitle = ""
        transientSeekPosition = null
    }

    fun showOverlay(action: TvOverlayAction = lastOverlayAction) {
        Timber.tag(TV_PLAYER_LOG_TAG).d(
            "showOverlay action=%s panel=%s visible=%s",
            action,
            activePanel,
            overlayVisible
        )
        requestedOverlayAction = action
        overlayVisible = true
        registerInteraction()
    }

    fun hideOverlay() {
        Timber.tag(TV_PLAYER_LOG_TAG).d("hideOverlay panel=%s", activePanel)
        overlayVisible = false
        activePanel = TvPlayerPanel.NONE
        registerInteraction()
    }

    fun closePanel() {
        activePanel = TvPlayerPanel.NONE
        showOverlay(lastOverlayAction)
    }

    fun showTransientZapFeedback(action: TvOverlayAction, title: String) {
        transientZapAction = action
        transientZapTitle = title
        transientZapVersion += 1
        Timber.tag(TV_PLAYER_LOG_TAG).d(
            "showTransientZapFeedback action=%s title=%s",
            action,
            title
        )
    }

    fun clearTransientZapFeedback() {
        transientZapAction = null
        transientZapTitle = ""
        transientSeekPosition = null
    }

    fun resolvedOverlayAction(action: TvOverlayAction): TvOverlayAction {
        return when {
            action in availableOverlayActions -> action
            lastOverlayAction in availableOverlayActions -> lastOverlayAction
            isLivePlayback && TvOverlayAction.CHANNELS in availableOverlayActions -> TvOverlayAction.CHANNELS
            else -> TvOverlayAction.PLAY_PAUSE
        }
    }

    fun exitPlayer() {
        if (isExiting) return
        isExiting = true
        hideOverlay()
        viewModel.exitPlayer(onBack)
    }

    fun handleBack(): Boolean {
        return when {
            showPlaybackError -> {
                // The error surface is modal. Hiding an underlying overlay leaves the error in
                // place and makes Back feel ignored; match its visible Cancel action instead.
                exitPlayer()
                true
            }

            activePanel == TvPlayerPanel.CATEGORIES -> {
                activePanel = TvPlayerPanel.CHANNELS
                true
            }

            activePanel != TvPlayerPanel.NONE -> {
                closePanel()
                true
            }

            overlayVisible -> {
                hideOverlay()
                true
            }

            else -> {
                exitPlayer()
                true
            }
        }
    }

    DisposableEffect(activity, playbackActive) {
        if (playbackActive) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    DisposableEffect(activity) {
        activity?.window?.let { window ->
            WindowCompat.setDecorFitsSystemWindows(window, false)
        }
        insetsController?.let { controller ->
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }

        onDispose {
            activity?.window?.let { window ->
                WindowCompat.setDecorFitsSystemWindows(window, true)
            }
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    LaunchedEffect(insetsController, overlayVisible, activePanel, playbackActive) {
        if (playbackActive) {
            insetsController?.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.saveProgress()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(viewModel) {
        viewModel.configureTvPlayback(true)
        onDispose {
            viewModel.configureTvPlayback(false)
        }
    }

    LaunchedEffect(url, title, contentId, contentType, startPosition, groupContext) {
        viewModel.init(url, title, startPosition, contentId, contentType, groupContext)
    }

    val currentChannel = session.currentChannel
    LaunchedEffect(currentChannel?.id, currentChannel?.epgChannelId, currentChannel?.name) {
        viewModel.loadEpgForChannel(currentChannel)
    }

    LaunchedEffect(activePanel, session.liveGroup, currentChannel?.groupTitle) {
        if (activePanel != TvPlayerPanel.CHANNELS && activePanel != TvPlayerPanel.CATEGORIES) {
            channelPanelGroup = session.liveGroup
                .takeIf { it.isNotBlank() }
                ?: currentChannel?.groupTitle?.takeIf { it.isNotBlank() }
        }
    }

    LaunchedEffect(overlayVisible, activePanel, requestedOverlayAction, availableOverlayActions) {
        val targetAction = resolvedOverlayAction(requestedOverlayAction)
        if (requestedOverlayAction != targetAction) {
            requestedOverlayAction = targetAction
            return@LaunchedEffect
        }
        if (lastOverlayAction !in availableOverlayActions) {
            lastOverlayAction = targetAction
        }

        when {
            activePanel != TvPlayerPanel.NONE -> Unit
            overlayVisible -> {
                Timber.tag(TV_PLAYER_LOG_TAG).d(
                    "requestOverlayFocus action=%s panel=%s",
                    targetAction,
                    activePanel
                )
                val focused = overlayActionRequesters
                    .getValue(targetAction)
                    .requestFocusWhenReady("player overlay action $targetAction")
                if (!focused) {
                    val fallbackAction = if (isLivePlayback) {
                        TvOverlayAction.CHANNELS
                    } else {
                        TvOverlayAction.PLAY_PAUSE
                    }
                    if (fallbackAction != targetAction && fallbackAction in availableOverlayActions) {
                        requestedOverlayAction = fallbackAction
                    }
                }
            }
            else -> {
                rootFocusRequester.requestFocusWhenReady("player root surface")
            }
        }
    }

    LaunchedEffect(overlayVisible, activePanel, interactionVersion, playerState.isPlaying) {
        if (overlayVisible && activePanel == TvPlayerPanel.NONE && playerState.isPlaying) {
            kotlinx.coroutines.delay(6500)
            if (overlayVisible && activePanel == TvPlayerPanel.NONE && playerState.isPlaying) {
                overlayVisible = false
            }
        }
    }

    LaunchedEffect(playerState.playbackState, isChannelSwitching) {
        if (
            playerState.playbackState == PlaybackState.ERROR &&
            !isChannelSwitching
        ) {
            showOverlay(TvOverlayAction.PLAY_PAUSE)
        }
    }

    LaunchedEffect(liveChannelSwitch.errorMessage) {
        if (!liveChannelSwitch.errorMessage.isNullOrBlank()) {
            if (isLivePlayback && session.availableChannels.isNotEmpty()) {
                clearTransientZapFeedback()
                requestedOverlayAction = TvOverlayAction.CHANNELS
                overlayVisible = true
                activePanel = TvPlayerPanel.CHANNELS
                channelPanelGroup = session.liveGroup
                    .takeIf { it.isNotBlank() }
                    ?: session.currentChannel?.groupTitle?.takeIf { it.isNotBlank() }
                viewModel.loadChannelBrowser(channelPanelGroup)
                registerInteraction()
            } else {
                showOverlay(TvOverlayAction.CHANNELS)
            }
        }
    }

    LaunchedEffect(activePanel, session.availableChannels.map(Channel::id), channelBrowserChannels.map(Channel::id)) {
        if (activePanel == TvPlayerPanel.CHANNELS) {
            if (channelPanelChannels.isNotEmpty()) {
                viewModel.loadEpgForChannels(channelPanelChannels)
            }
        }
    }

    LaunchedEffect(activePanel, currentChannel?.id, currentChannel?.epgChannelId, currentChannel?.name) {
        if (activePanel == TvPlayerPanel.EPG) {
            viewModel.loadEpgProgramsForChannel(currentChannel)
        }
    }

    LaunchedEffect(transientZapVersion) {
        if (transientZapAction == null) return@LaunchedEffect
        val version = transientZapVersion
        kotlinx.coroutines.delay(900)
        if (transientZapVersion == version) {
            clearTransientZapFeedback()
        }
    }

    BackHandler(enabled = !isExiting, onBack = ::handleBack)

    // Channel number input timeout — navigate after 2 seconds
    LaunchedEffect(channelNumberInput) {
        if (channelNumberInput.isNotBlank() && isLivePlayback) {
            kotlinx.coroutines.delay(2000)
            val targetNumber = channelNumberInput.toIntOrNull()
            channelNumberInput = ""
            if (targetNumber != null && targetNumber > 0) {
                val channels = session.availableChannels
                val targetIndex = targetNumber - 1
                if (targetIndex in channels.indices) {
                    viewModel.playChannel(channels[targetIndex])
                }
            }
        }
    }

    fun openRemotePanel(panel: TvPlayerPanel, action: TvOverlayAction = TvOverlayAction.SETTINGS): Boolean {
        clearTransientZapFeedback()
        requestedOverlayAction = action
        overlayVisible = true
        activePanel = panel
        registerInteraction()
        return true
    }

    fun selectedLiveChannelGroup(): String? {
        return channelPanelGroup
            ?: session.liveGroup.takeIf { it.isNotBlank() }
            ?: session.currentChannel?.groupTitle?.takeIf { it.isNotBlank() }
    }

    fun openLiveChannelPanel(group: String? = selectedLiveChannelGroup()): Boolean {
        if (!isLivePlayback || session.availableChannels.isEmpty()) return false
        channelPanelGroup = group?.takeIf { it.isNotBlank() }
        viewModel.loadChannelBrowser(channelPanelGroup)
        return openRemotePanel(TvPlayerPanel.CHANNELS, TvOverlayAction.CHANNELS)
    }

    fun openLiveCategoryPanel(): Boolean {
        if (!isLivePlayback || session.liveGroups.isEmpty()) return false
        return openRemotePanel(TvPlayerPanel.CATEGORIES, TvOverlayAction.CHANNELS)
    }

    fun selectLiveChannelGroup(group: String?) {
        channelPanelGroup = group?.takeIf { it.isNotBlank() }
        viewModel.loadChannelBrowser(channelPanelGroup)
        requestedOverlayAction = TvOverlayAction.CHANNELS
        overlayVisible = true
        activePanel = TvPlayerPanel.CHANNELS
        registerInteraction()
    }

    fun openLiveEpgPanel(): Boolean {
        if (!isLivePlayback) return false
        viewModel.loadEpgProgramsForChannel(session.currentChannel)
        return openRemotePanel(TvPlayerPanel.EPG, TvOverlayAction.EPG)
    }

    fun handleRemotePlayPause(forcePlay: Boolean? = null): Boolean {
        registerInteraction()
        clearTransientZapFeedback()
        showOverlay(TvOverlayAction.PLAY_PAUSE)

        val shouldToggle = when (forcePlay) {
            true -> !playerState.isPlaying
            false -> playerState.isPlaying
            null -> true
        }
        if (shouldToggle) {
            viewModel.togglePlayPause()
        }
        return true
    }

    fun seekVodWithoutInterruptingPlayback(
        deltaMs: Long,
        action: TvOverlayAction,
        revealOverlay: Boolean
    ): Boolean {
        val duration = playerState.duration
        val basePosition = if (revealOverlay) {
            playerState.currentPosition
        } else {
            transientSeekPosition ?: playerState.currentPosition
        }
        val target = resolveRelativeSeekPosition(
            currentPosition = basePosition,
            deltaMs = deltaMs,
            duration = duration,
            isSeekable = playerState.isSeekable
        )
        if (target == null) {
            Timber.tag(TV_PLAYER_LOG_TAG).d("Ignoring TV seek without a finite seek window")
            return true
        }

        viewModel.seekTo(target)
        if (revealOverlay) {
            clearTransientZapFeedback()
            showOverlay(action)
        } else {
            transientSeekPosition = target
            showTransientZapFeedback(action, StringUtils.formatDuration(target))
        }
        return true
    }

    fun handleRemotePrevious(revealOverlayForVodSeek: Boolean = overlayVisible): Boolean {
        if (activePanel != TvPlayerPanel.NONE) return false

        registerInteraction()
        if (isLivePlayback) {
            val targetChannel = previousLiveChannel
            Timber.tag(TV_PLAYER_LOG_TAG).d(
                "remote previous live current=%s target=%s switching=%s",
                session.currentChannel?.name,
                targetChannel?.name,
                isChannelSwitching
            )
            if (targetChannel != null) {
                showTransientZapFeedback(TvOverlayAction.MAIN_PREVIOUS, targetChannel.name)
                viewModel.playPreviousChannel()
            } else {
                clearTransientZapFeedback()
                showOverlay(TvOverlayAction.MAIN_PREVIOUS)
            }
        } else {
            seekVodWithoutInterruptingPlayback(
                deltaMs = -settings.seekBackwardMs,
                action = TvOverlayAction.MAIN_PREVIOUS,
                revealOverlay = revealOverlayForVodSeek
            )
        }
        return true
    }

    fun handleRemoteNext(revealOverlayForVodSeek: Boolean = overlayVisible): Boolean {
        if (activePanel != TvPlayerPanel.NONE) return false

        registerInteraction()
        if (isLivePlayback) {
            val targetChannel = nextLiveChannel
            Timber.tag(TV_PLAYER_LOG_TAG).d(
                "remote next live current=%s target=%s switching=%s",
                session.currentChannel?.name,
                targetChannel?.name,
                isChannelSwitching
            )
            if (targetChannel != null) {
                showTransientZapFeedback(TvOverlayAction.MAIN_NEXT, targetChannel.name)
                viewModel.playNextChannel()
            } else {
                clearTransientZapFeedback()
                showOverlay(TvOverlayAction.MAIN_NEXT)
            }
        } else {
            seekVodWithoutInterruptingPlayback(
                deltaMs = settings.seekForwardMs,
                action = TvOverlayAction.MAIN_NEXT,
                revealOverlay = revealOverlayForVodSeek
            )
        }
        return true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (isExiting) {
                    return@onPreviewKeyEvent true
                }
                if (event.type != KeyEventType.KeyDown) {
                    return@onPreviewKeyEvent false
                }
                val isRepeatedKeyDown = event.nativeKeyEvent.repeatCount > 0

                when {
                    // Back and media/menu shortcuts are actions, not continuous navigation.
                    // Consume Android auto-repeat so holding one key cannot chain hide/exit or
                    // toggle playback twice. D-pad channel/seek navigation remains repeatable.
                    event.isTvBackKey() && isRepeatedKeyDown -> true

                    event.isTvBackKey() -> handleBack()

                    event.isTvPlayPauseToggleKey() && isRepeatedKeyDown -> true

                    event.isTvPlayKey() && isRepeatedKeyDown -> true

                    event.isTvPauseKey() && isRepeatedKeyDown -> true

                    (event.isTvMenuKey() || event.isTvInfoKey() || event.isTvCaptionsKey() ||
                        event.isTvAudioTrackKey()) && isRepeatedKeyDown -> true

                    // A visible error owns the interaction. Keep remote media shortcuts from
                    // changing the hidden player state while its Retry/Cancel actions own focus.
                    showPlaybackError && (
                        event.isTvPlayPauseToggleKey() ||
                            event.isTvPlayKey() ||
                            event.isTvPauseKey() ||
                            event.isTvPreviousShortcutKey() ||
                            event.isTvNextShortcutKey() ||
                            event.isTvMenuKey() ||
                            event.isTvInfoKey() ||
                            event.isTvCaptionsKey() ||
                            event.isTvAudioTrackKey()
                        ) -> true

                    // Let the error surface's focused Retry/Cancel controls receive D-pad and
                    // confirm events, but never run the player-root shortcuts behind it.
                    showPlaybackError && event.key in listOf(
                        Key.DirectionUp,
                        Key.DirectionDown,
                        Key.DirectionLeft,
                        Key.DirectionRight,
                        Key.DirectionCenter,
                        Key.Enter
                    ) -> false

                    // While the player surface is not ready there are no visible controls to
                    // navigate. Consume D-pad/confirm input rather than dispatching it to an
                    // obscured overlay action.
                    showBlockingPlaybackOverlay && event.key in listOf(
                        Key.DirectionUp,
                        Key.DirectionDown,
                        Key.DirectionLeft,
                        Key.DirectionRight,
                        Key.DirectionCenter,
                        Key.Enter
                    ) -> true

                    event.isTvPlayPauseToggleKey() -> handleRemotePlayPause()

                    event.isTvPlayKey() -> handleRemotePlayPause(forcePlay = true)

                    event.isTvPauseKey() -> handleRemotePlayPause(forcePlay = false)

                    event.isTvPreviousShortcutKey() -> handleRemotePrevious()

                    event.isTvNextShortcutKey() -> handleRemoteNext()

                    event.isTvMenuKey() && activePanel == TvPlayerPanel.NONE -> {
                        openRemotePanel(TvPlayerPanel.SETTINGS, TvOverlayAction.SETTINGS)
                    }

                    event.isTvInfoKey() -> {
                        openRemotePanel(TvPlayerPanel.STREAM_INFO, TvOverlayAction.SETTINGS)
                    }

                    event.isTvCaptionsKey() -> {
                        openRemotePanel(TvPlayerPanel.SUBTITLE, TvOverlayAction.SUBTITLE)
                    }

                    event.isTvAudioTrackKey() -> {
                        openRemotePanel(TvPlayerPanel.AUDIO, TvOverlayAction.AUDIO)
                    }

                    event.key == Key.DirectionCenter || event.key == Key.Enter -> {
                        if (!overlayVisible && activePanel == TvPlayerPanel.NONE) {
                            clearTransientZapFeedback()
                            Timber.tag(TV_PLAYER_LOG_TAG).d("remote center opens overlay")
                            showOverlay(
                                if (isLivePlayback) {
                                    TvOverlayAction.CHANNELS
                                } else {
                                    TvOverlayAction.PLAY_PAUSE
                                }
                            )
                            true
                        } else {
                            false
                        }
                    }

                    event.key == Key.DirectionUp || event.key == Key.DirectionDown -> {
                        if (!overlayVisible && activePanel == TvPlayerPanel.NONE) {
                            clearTransientZapFeedback()
                            if (isLivePlayback) {
                                Timber.tag(TV_PLAYER_LOG_TAG).d("remote %s switches live channel", event.key)
                                if (event.key == Key.DirectionUp) {
                                    handleRemotePrevious()
                                } else {
                                    handleRemoteNext()
                                }
                            } else {
                                Timber.tag(TV_PLAYER_LOG_TAG).d("remote %s opens overlay", event.key)
                                showOverlay(TvOverlayAction.PLAY_PAUSE)
                                true
                            }
                        } else {
                            false
                        }
                    }

                    event.key == Key.DirectionLeft -> {
                        if (
                            tvPlayerPanelDirectionalAction(
                                isLivePlayback = isLivePlayback,
                                activePanel = activePanel,
                                direction = TvPlayerPanelDirection.LEFT
                            ) == TvPlayerPanelDirectionalAction.OPEN_CATEGORIES
                        ) {
                            // Consume the edge key even if the category list is temporarily
                            // empty. Otherwise Compose can try to move focus out of a panel that
                            // is being replaced by the channel LazyColumn.
                            openLiveCategoryPanel()
                            true
                        } else if (!overlayVisible && activePanel == TvPlayerPanel.NONE) {
                            when (
                                tvPlayerHiddenDirectionalAction(
                                    isLivePlayback = isLivePlayback,
                                    isSeekable = playerState.isSeekable,
                                    direction = TvPlayerPanelDirection.LEFT
                                )
                            ) {
                                TvPlayerHiddenDirectionalAction.OPEN_CHANNELS -> openLiveChannelPanel()
                                TvPlayerHiddenDirectionalAction.SEEK_BACKWARD ->
                                    handleRemotePrevious(revealOverlayForVodSeek = false)
                                else -> true
                            }
                        } else {
                            false
                        }
                    }

                    event.key == Key.DirectionRight -> {
                        if (
                            tvPlayerPanelDirectionalAction(
                                isLivePlayback = isLivePlayback,
                                activePanel = activePanel,
                                direction = TvPlayerPanelDirection.RIGHT
                            ) == TvPlayerPanelDirectionalAction.OPEN_CHANNELS
                        ) {
                            // See the matching LEFT branch: this is the safety boundary for the
                            // reported right-D-pad escape/crash path.
                            openLiveChannelPanel(channelPanelGroup)
                            true
                        } else if (!overlayVisible && activePanel == TvPlayerPanel.NONE) {
                            when (
                                tvPlayerHiddenDirectionalAction(
                                    isLivePlayback = isLivePlayback,
                                    isSeekable = playerState.isSeekable,
                                    direction = TvPlayerPanelDirection.RIGHT
                                )
                            ) {
                                TvPlayerHiddenDirectionalAction.OPEN_EPG -> openLiveEpgPanel()
                                TvPlayerHiddenDirectionalAction.SEEK_FORWARD ->
                                    handleRemoteNext(revealOverlayForVodSeek = false)
                                else -> true
                            }
                        } else {
                            false
                        }
                    }

                    else -> {
                        // Digit keys for channel number input (TV remote)
                        if (isLivePlayback && activePanel == TvPlayerPanel.NONE && event.nativeKeyEvent.repeatCount == 0) {
                            val digit = event.tvRemoteDigit()
                            if (digit != null && channelNumberInput.length < 4) {
                                clearTransientZapFeedback()
                                channelNumberInput += digit
                                registerInteraction()
                                true
                            } else {
                                false
                            }
                        } else {
                            false
                        }
                    }
                }
            }
    ) {
        PlayerSurfaceHost(
            modifier = Modifier.fillMaxSize(),
            playerEngine = viewModel.playerManager.getEngine(),
            playerState = playerState,
            surfaceState = PlayerSurfaceHostState(
                playerReady = playerReady,
                playbackActive = playbackActive,
                shellMode = PlayerShellMode.TV
            )
        )

        if (showBlockingPlaybackOverlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (showSwitchingOverlay || playerState.playbackState == PlaybackState.BUFFERING) {
                            Color.Black.copy(alpha = 0.18f)
                        } else {
                            Color.Transparent
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(54.dp),
                        color = ImaxColors.Primary
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = when {
                            showSwitchingOverlay -> liveChannelSwitch.targetTitle.ifBlank {
                                stringResource(R.string.channel_list)
                            }

                            !playerReady -> stringResource(R.string.loading)
                            else -> stringResource(R.string.buffering)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
            }
        }

        if (showPlaybackError) {
            TvErrorState(
                message = liveChannelSwitch.errorMessage
                    ?: playerState.errorMessage
                    ?: stringResource(R.string.playback_error),
                onRetry = {
                    showOverlay(TvOverlayAction.PLAY_PAUSE)
                    viewModel.clearLiveChannelSwitchError()
                    viewModel.retryCurrent()
                },
                onExit = ::exitPlayer
            )
        }

        AnimatedVisibility(
            visible = !showPlaybackError && overlayVisible && activePanel == TvPlayerPanel.NONE,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            TvPlaybackOverlay(
                title = displayTitle,
                subtitle = tvPlaybackSubtitle(
                    isLivePlayback = isLivePlayback,
                    isSeriesPlayback = isSeriesPlayback,
                    sessionEpisode = session.currentEpisode,
                    currentChannel = session.currentChannel,
                    liveGroup = session.liveGroup
                ),
                playerState = playerState,
                isLivePlayback = isLivePlayback,
                isSeriesPlayback = isSeriesPlayback,
                isChannelSwitching = isChannelSwitching,
                currentEpgProgram = currentEpgProgram,
                nextEpgProgram = nextEpgProgram,
                hasPreviousChannel = previousLiveChannel != null,
                hasNextChannel = nextLiveChannel != null,
                hasPreviousEpisode = session.previousEpisode != null,
                hasNextEpisode = session.nextEpisode != null,
                overlayActionRequesters = overlayActionRequesters,
                onActionFocused = { action ->
                    lastOverlayAction = action
                    registerInteraction()
                },
                seekBackwardMs = settings.seekBackwardMs,
                seekForwardMs = settings.seekForwardMs,
                onBack = ::exitPlayer,
                onPrevious = {
                    registerInteraction()
                    if (isLivePlayback) {
                        viewModel.playPreviousChannel()
                    } else {
                        viewModel.seekBackward()
                    }
                },
                onPlayPause = {
                    registerInteraction()
                    viewModel.togglePlayPause()
                },
                onSeekTo = { position ->
                    registerInteraction()
                    viewModel.seekTo(position)
                },
                onNext = {
                    registerInteraction()
                    if (isLivePlayback) {
                        viewModel.playNextChannel()
                    } else {
                        viewModel.seekForward()
                    }
                },
                onOpenChannels = {
                    registerInteraction()
                    openLiveChannelPanel()
                },
                onOpenEpg = {
                    registerInteraction()
                    viewModel.loadEpgProgramsForChannel(session.currentChannel)
                    activePanel = TvPlayerPanel.EPG
                    overlayVisible = true
                },
                onOpenAudio = {
                    registerInteraction()
                    activePanel = TvPlayerPanel.AUDIO
                    overlayVisible = true
                },
                onOpenSubtitle = {
                    registerInteraction()
                    activePanel = TvPlayerPanel.SUBTITLE
                    overlayVisible = true
                },
                onOpenScreenMode = {
                    registerInteraction()
                    activePanel = TvPlayerPanel.SCREEN_MODE
                    overlayVisible = true
                },
                onOpenSettings = {
                    registerInteraction()
                    activePanel = TvPlayerPanel.SETTINGS
                    overlayVisible = true
                },
                onPreviousEpisode = {
                    registerInteraction()
                    viewModel.playPreviousEpisode()
                },
                onNextEpisode = {
                    registerInteraction()
                    viewModel.playNextEpisode()
                }
            )
        }

        if (!showPlaybackError && activePanel != TvPlayerPanel.NONE) {
            TvPlayerPanelHost(
                modifier = Modifier.fillMaxSize(),
                activePanel = activePanel,
                playerState = playerState,
                diagnostics = diagnostics,
                channels = channelPanelChannels,
                channelGroups = session.liveGroups,
                selectedChannelGroup = channelPanelGroup,
                currentChannelId = liveChannelSwitch.targetChannelId ?: session.currentChannel?.id ?: contentId,
                epgPrograms = channelListEpgPrograms,
                currentChannelTitle = session.currentChannel?.name ?: displayTitle,
                currentChannelEpgPrograms = currentChannelEpgPrograms.ifEmpty {
                    listOfNotNull(currentEpgProgram, nextEpgProgram)
                },
                isChannelSwitching = isChannelSwitching,
                onDismiss = ::closePanel,
                onSelectChannel = { channel ->
                    viewModel.playChannel(channel)
                    hideOverlay()
                    showTransientZapFeedback(TvOverlayAction.MAIN_NEXT, channel.name)
                },
                onSelectChannelGroup = ::selectLiveChannelGroup,
                onSelectAudio = {
                    if (playerState.selectedAudioTrack != it) {
                        viewModel.selectAudio(it)
                    }
                },
                onSelectSubtitle = {
                    if (playerState.selectedSubtitleTrack != it) {
                        viewModel.selectSubtitle(it)
                    }
                },
                onDisableSubtitles = {
                    viewModel.disableSubtitles()
                },
                onSelectAspectRatio = {
                    if (playerState.aspectRatioMode != it) {
                        viewModel.setAspectRatio(it)
                    }
                    closePanel()
                },
                onSelectSpeed = {
                    viewModel.setSpeed(it)
                    closePanel()
                },
                onOpenAudioPanel = { activePanel = TvPlayerPanel.AUDIO },
                onOpenSubtitlePanel = { activePanel = TvPlayerPanel.SUBTITLE },
                onOpenSpeedPanel = { activePanel = TvPlayerPanel.SPEED },
                onOpenStreamInfoPanel = { activePanel = TvPlayerPanel.STREAM_INFO },
                onRetry = {
                    viewModel.retryCurrent()
                    closePanel()
                },
                onCopyDiagnostics = {
                    clipboardManager.setText(AnnotatedString(viewModel.buildDiagnosticsReport()))
                    Toast.makeText(
                        context,
                        context.getString(R.string.playback_diagnostics_copied),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )
        }

        // Channel number overlay
        AnimatedVisibility(
            visible = channelNumberInput.isNotBlank(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopEnd).padding(40.dp)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.85f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(2.dp, ImaxColors.Primary)
            ) {
                Text(
                    text = channelNumberInput,
                    style = MaterialTheme.typography.displayMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 14.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = transientZapAction != null && !overlayVisible && activePanel == TvPlayerPanel.NONE,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 72.dp)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.82f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, ImaxColors.Primary.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when {
                            isLivePlayback && transientZapAction == TvOverlayAction.MAIN_PREVIOUS ->
                                Icons.Filled.SkipPrevious
                            isLivePlayback -> Icons.Filled.SkipNext
                            transientZapAction == TvOverlayAction.MAIN_PREVIOUS -> Icons.Filled.Replay10
                            else -> Icons.Filled.Forward10
                        },
                        contentDescription = null,
                        tint = ImaxColors.Primary
                    )
                    Column {
                        Text(
                            text = when {
                                isLivePlayback && transientZapAction == TvOverlayAction.MAIN_PREVIOUS ->
                                    stringResource(R.string.previous_channel)
                                isLivePlayback -> stringResource(R.string.next_channel)
                                transientZapAction == TvOverlayAction.MAIN_PREVIOUS ->
                                    stringResource(
                                        R.string.seek_backward_feedback,
                                        tvSeekStepSeconds(settings.seekBackwardMs)
                                    )
                                else -> stringResource(
                                    R.string.seek_forward_feedback,
                                    tvSeekStepSeconds(settings.seekForwardMs)
                                )
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = ImaxColors.TextSecondary
                        )
                        Text(
                            text = transientZapTitle.ifBlank { displayTitle },
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalComposeUiApi::class)
private fun TvPlaybackOverlay(
    title: String,
    subtitle: String,
    playerState: PlayerState,
    isLivePlayback: Boolean,
    isSeriesPlayback: Boolean,
    isChannelSwitching: Boolean,
    currentEpgProgram: com.imax.player.data.parser.EpgProgram?,
    nextEpgProgram: com.imax.player.data.parser.EpgProgram?,
    hasPreviousChannel: Boolean,
    hasNextChannel: Boolean,
    hasPreviousEpisode: Boolean,
    hasNextEpisode: Boolean,
    overlayActionRequesters: Map<TvOverlayAction, FocusRequester>,
    onActionFocused: (TvOverlayAction) -> Unit,
    seekBackwardMs: Long,
    seekForwardMs: Long,
    onBack: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onNext: () -> Unit,
    onOpenChannels: () -> Unit,
    onOpenEpg: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenSubtitle: () -> Unit,
    onOpenScreenMode: () -> Unit,
    onOpenSettings: () -> Unit,
    onPreviousEpisode: () -> Unit,
    onNextEpisode: () -> Unit
) {
    val shouldShowProgress = !isLivePlayback && playerState.duration > 0L && playerState.isSeekable
    val utilityActions = remember(
        isLivePlayback,
        isSeriesPlayback,
        hasPreviousEpisode,
        hasNextEpisode
    ) {
        buildList {
            if (isLivePlayback) {
                add(TvOverlayAction.CHANNELS)
                add(TvOverlayAction.EPG)
            }
            if (isSeriesPlayback && hasPreviousEpisode) {
                add(TvOverlayAction.PREVIOUS_EPISODE)
            }
            if (isSeriesPlayback && hasNextEpisode) {
                add(TvOverlayAction.NEXT_EPISODE)
            }
            add(TvOverlayAction.AUDIO)
            add(TvOverlayAction.SUBTITLE)
            add(TvOverlayAction.SCREEN_MODE)
            add(TvOverlayAction.SETTINGS)
        }
    }



    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ImaxColors.Background.copy(alpha = 0.92f),
                        Color.Transparent,
                        Color.Transparent,
                        ImaxColors.Background.copy(alpha = 0.92f)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 54.dp, vertical = 38.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvActionChip(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        label = stringResource(R.string.cancel),
                        focusRequester = overlayActionRequesters.getValue(TvOverlayAction.BACK),
                        onFocused = { onActionFocused(TvOverlayAction.BACK) },
                        onClick = onBack
                    )
                    Spacer(modifier = Modifier.width(18.dp))
                    Column(modifier = Modifier.widthIn(max = 900.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subtitle.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = ImaxColors.TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (playerState.currentVideoResolution.isNotBlank()) {
                        TvStatusBadge(label = playerState.currentVideoResolution)
                    }
                    if (isChannelSwitching) {
                        TvStatusBadge(
                            label = stringResource(R.string.buffering),
                            background = ImaxColors.Warning.copy(alpha = 0.22f),
                            contentColor = ImaxColors.Warning
                        )
                    } else if (playerState.playbackState == PlaybackState.BUFFERING) {
                        TvStatusBadge(
                            label = stringResource(R.string.buffering),
                            background = ImaxColors.Secondary.copy(alpha = 0.22f),
                            contentColor = ImaxColors.Secondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                if (isLivePlayback && currentEpgProgram != null) {
                    TvEpgStrip(
                        currentProgram = currentEpgProgram,
                        nextProgram = nextEpgProgram
                    )
                }

                if (shouldShowProgress) {
                    TvSeekBar(
                        currentPosition = playerState.currentPosition,
                        duration = playerState.duration,
                        backwardStepMs = seekBackwardMs,
                        forwardStepMs = seekForwardMs,
                        focusRequester = overlayActionRequesters.getValue(TvOverlayAction.SEEK),
                        downFocusRequester = overlayActionRequesters.getValue(TvOverlayAction.PLAY_PAUSE),
                        onSeekTo = onSeekTo,
                        onFocused = { onActionFocused(TvOverlayAction.SEEK) }
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvActionButton(
                        icon = if (isLivePlayback) Icons.Filled.SkipPrevious else Icons.Filled.Replay10,
                        label = if (isLivePlayback) {
                            stringResource(R.string.previous_channel)
                        } else {
                            "${tvSeekStepSeconds(seekBackwardMs)}s"
                        },
                        enabled = if (isLivePlayback) hasPreviousChannel else playerState.isSeekable,
                        focusRequester = overlayActionRequesters.getValue(TvOverlayAction.MAIN_PREVIOUS),
                        upFocusRequester = overlayActionRequesters
                            .getValue(TvOverlayAction.SEEK)
                            .takeIf { shouldShowProgress },
                        onFocused = { onActionFocused(TvOverlayAction.MAIN_PREVIOUS) },
                        onClick = onPrevious
                    )
                    TvActionButton(
                        icon = if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        label = if (playerState.isPlaying) stringResource(R.string.action_pause) else stringResource(R.string.action_play),
                        enabled = true,
                        primary = true,
                        focusRequester = overlayActionRequesters.getValue(TvOverlayAction.PLAY_PAUSE),
                        upFocusRequester = overlayActionRequesters
                            .getValue(TvOverlayAction.SEEK)
                            .takeIf { shouldShowProgress },
                        onFocused = { onActionFocused(TvOverlayAction.PLAY_PAUSE) },
                        onClick = onPlayPause
                    )
                    TvActionButton(
                        icon = if (isLivePlayback) Icons.Filled.SkipNext else Icons.Filled.Forward10,
                        label = if (isLivePlayback) {
                            stringResource(R.string.next_channel)
                        } else {
                            "${tvSeekStepSeconds(seekForwardMs)}s"
                        },
                        enabled = if (isLivePlayback) hasNextChannel else playerState.isSeekable,
                        focusRequester = overlayActionRequesters.getValue(TvOverlayAction.MAIN_NEXT),
                        upFocusRequester = overlayActionRequesters
                            .getValue(TvOverlayAction.SEEK)
                            .takeIf { shouldShowProgress },
                        onFocused = { onActionFocused(TvOverlayAction.MAIN_NEXT) },
                        onClick = onNext
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    utilityActions.forEachIndexed { index, action ->
                        when (action) {
                            TvOverlayAction.CHANNELS -> TvActionChip(
                                icon = Icons.AutoMirrored.Filled.List,
                                label = stringResource(R.string.channel_list),
                                focusRequester = overlayActionRequesters.getValue(action),
                                onFocused = { onActionFocused(action) },
                                onClick = onOpenChannels
                            )

                            TvOverlayAction.EPG -> TvActionChip(
                                icon = Icons.Filled.Info,
                                label = stringResource(R.string.epg),
                                focusRequester = overlayActionRequesters.getValue(action),
                                onFocused = { onActionFocused(action) },
                                onClick = onOpenEpg
                            )

                            TvOverlayAction.PREVIOUS_EPISODE -> TvActionChip(
                                icon = Icons.Filled.SkipPrevious,
                                label = stringResource(R.string.previous_episode),
                                focusRequester = overlayActionRequesters.getValue(action),
                                onFocused = { onActionFocused(action) },
                                onClick = onPreviousEpisode
                            )

                            TvOverlayAction.NEXT_EPISODE -> TvActionChip(
                                icon = Icons.Filled.SkipNext,
                                label = stringResource(R.string.next_episode),
                                focusRequester = overlayActionRequesters.getValue(action),
                                onFocused = { onActionFocused(action) },
                                onClick = onNextEpisode
                            )

                            TvOverlayAction.AUDIO -> TvActionChip(
                                icon = Icons.Filled.Audiotrack,
                                label = stringResource(R.string.setting_audio_track),
                                focusRequester = overlayActionRequesters.getValue(action),
                                onFocused = { onActionFocused(action) },
                                onClick = onOpenAudio
                            )

                            TvOverlayAction.SUBTITLE -> TvActionChip(
                                icon = Icons.Filled.Subtitles,
                                label = stringResource(R.string.setting_subtitles),
                                focusRequester = overlayActionRequesters.getValue(action),
                                onFocused = { onActionFocused(action) },
                                onClick = onOpenSubtitle
                            )

                            TvOverlayAction.SCREEN_MODE -> TvActionChip(
                                icon = Icons.Filled.AspectRatio,
                                label = stringResource(R.string.setting_display_mode),
                                focusRequester = overlayActionRequesters.getValue(action),
                                onFocused = { onActionFocused(action) },
                                onClick = onOpenScreenMode
                            )

                            TvOverlayAction.SETTINGS -> TvActionChip(
                                icon = Icons.Filled.Settings,
                                label = stringResource(R.string.nav_settings),
                                focusRequester = overlayActionRequesters.getValue(action),
                                onFocused = { onActionFocused(action) },
                                onClick = onOpenSettings
                            )

                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvEpgStrip(
    currentProgram: com.imax.player.data.parser.EpgProgram,
    nextProgram: com.imax.player.data.parser.EpgProgram?
) {
    val nowMs = System.currentTimeMillis()
    val duration = (currentProgram.endTime - currentProgram.startTime).coerceAtLeast(1L)
    val progress = ((nowMs - currentProgram.startTime).toFloat() / duration.toFloat())
        .coerceIn(0f, 1f)
    val timeFormatter = remember { java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()) }
    val startTime = remember(currentProgram.startTime) {
        timeFormatter.format(java.util.Date(currentProgram.startTime))
    }
    val endTime = remember(currentProgram.endTime) {
        timeFormatter.format(java.util.Date(currentProgram.endTime))
    }

    Surface(
        color = Color.Black.copy(alpha = 0.48f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = ImaxColors.Primary.copy(alpha = 0.9f)
                ) {
                    Text(
                        text = "CANLI",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = currentProgram.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "$startTime - $endTime",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ImaxColors.TextSecondary
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = ImaxColors.Primary,
                trackColor = Color.White.copy(alpha = 0.2f)
            )

            nextProgram?.let { next ->
                Text(
                    text = "Sonraki: ${next.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ImaxColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TvPlayerPanelHost(
    modifier: Modifier,
    activePanel: TvPlayerPanel,
    playerState: PlayerState,
    diagnostics: PlaybackDiagnostics,
    channels: List<Channel>,
    channelGroups: List<String>,
    selectedChannelGroup: String?,
    currentChannelId: Long,
    epgPrograms: Map<Long, com.imax.player.data.parser.EpgProgram>,
    currentChannelTitle: String,
    currentChannelEpgPrograms: List<com.imax.player.data.parser.EpgProgram>,
    isChannelSwitching: Boolean,
    onDismiss: () -> Unit,
    onSelectChannel: (Channel) -> Unit,
    onSelectChannelGroup: (String?) -> Unit,
    onSelectAudio: (Int) -> Unit,
    onSelectSubtitle: (Int) -> Unit,
    onDisableSubtitles: () -> Unit,
    onSelectAspectRatio: (AspectRatioMode) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onOpenAudioPanel: () -> Unit,
    onOpenSubtitlePanel: () -> Unit,
    onOpenSpeedPanel: () -> Unit,
    onOpenStreamInfoPanel: () -> Unit,
    onRetry: () -> Unit,
    onCopyDiagnostics: () -> Unit
) {
    Box(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.44f)),
        contentAlignment = when (activePanel) {
            TvPlayerPanel.CHANNELS,
            TvPlayerPanel.CATEGORIES -> Alignment.CenterStart
            else -> Alignment.CenterEnd
        }
    ) {
        when (activePanel) {
            TvPlayerPanel.NONE -> Unit

            TvPlayerPanel.CHANNELS -> {
                val panelTitle = selectedChannelGroup
                    ?.takeIf { it.isNotBlank() }
                    ?.let { group -> "${stringResource(R.string.channels)} • $group" }
                    ?: stringResource(R.string.channel_list)
                TvOptionPanel(
                    title = panelTitle,
                    onDismiss = onDismiss,
                    edgeToEdge = true,
                    panelSide = TvPanelSide.START,
                    width = 420.dp,
                    items = channels.map { channel ->
                        val epgProgram = epgPrograms[channel.id]
                        TvPanelOption(
                            key = "channel:${channel.id}",
                            title = channel.name,
                            subtitle = tvChannelPanelSubtitle(epgProgram),
                            progressFraction = epgProgram?.progressFraction,
                            selected = channel.id == currentChannelId,
                            enabled = channel.id != currentChannelId,
                            onClick = { onSelectChannel(channel) }
                        )
                    }
                )
            }

            TvPlayerPanel.CATEGORIES -> {
                val categoryItems = buildList {
                    add(
                        TvPanelOption(
                            key = "channel-group:all",
                            title = stringResource(R.string.category_all),
                            selected = selectedChannelGroup.isNullOrBlank(),
                            onClick = { onSelectChannelGroup(null) }
                        )
                    )
                    addAll(
                        channelGroups.map { group ->
                            TvPanelOption(
                                key = "channel-group:$group",
                                title = group,
                                selected = group == selectedChannelGroup,
                                onClick = { onSelectChannelGroup(group) }
                            )
                        }
                    )
                }

                TvOptionPanel(
                    title = stringResource(R.string.categories),
                    onDismiss = onDismiss,
                    edgeToEdge = true,
                    panelSide = TvPanelSide.START,
                    width = 380.dp,
                    items = if (categoryItems.isNotEmpty()) {
                        categoryItems
                    } else {
                        listOf(
                            TvPanelOption(
                                key = "channel-group:empty",
                                title = stringResource(R.string.no_content),
                                enabled = false,
                                onClick = {}
                            )
                        )
                    }
                )
            }

            TvPlayerPanel.EPG -> {
                val nowMs = System.currentTimeMillis()
                TvOptionPanel(
                    title = "${stringResource(R.string.epg)} • $currentChannelTitle",
                    onDismiss = onDismiss,
                    edgeToEdge = true,
                    panelSide = TvPanelSide.END,
                    width = 520.dp,
                    items = if (currentChannelEpgPrograms.isNotEmpty()) {
                        currentChannelEpgPrograms.map { program ->
                            val isCurrent = program.startTime <= nowMs && program.endTime > nowMs
                            TvPanelOption(
                                key = "epg:${program.startTime}:${program.endTime}:${program.title}",
                                title = if (isCurrent) {
                                    "Şu an • ${program.title}"
                                } else {
                                    program.title
                                },
                                subtitle = tvEpgPanelSubtitle(program),
                                progressFraction = program.progressFraction.takeIf { isCurrent },
                                selected = isCurrent,
                                onClick = {}
                            )
                        }
                    } else {
                        listOf(
                            TvPanelOption(
                                key = "epg:empty",
                                title = stringResource(R.string.epg_no_data),
                                enabled = false,
                                onClick = {}
                            )
                        )
                    }
                )
            }

            TvPlayerPanel.AUDIO -> {
                val options = if (playerState.audioTracks.isNotEmpty()) {
                    playerState.audioTracks.map { track ->
                        TvPanelOption(
                            key = "audio:${track.index}",
                            title = track.name,
                            subtitle = track.language.ifBlank { null },
                            selected = track.isSelected,
                            onClick = { onSelectAudio(track.index) }
                        )
                    }
                } else {
                    listOf(
                        TvPanelOption(
                            key = "audio:empty",
                            title = stringResource(R.string.no_content),
                            enabled = false,
                            onClick = {}
                        )
                    )
                }

                TvOptionPanel(
                    title = stringResource(R.string.setting_audio_track),
                    onDismiss = onDismiss,
                    items = options
                )
            }

            TvPlayerPanel.SUBTITLE -> {
                val options = buildList {
                    add(
                        TvPanelOption(
                            key = "subtitle:disabled",
                            title = stringResource(R.string.language_off),
                            selected = playerState.selectedSubtitleTrack == -1,
                            onClick = onDisableSubtitles
                        )
                    )
                    addAll(
                        playerState.subtitleTracks.map { track ->
                            TvPanelOption(
                                key = "subtitle:${track.index}",
                                title = track.name,
                                subtitle = track.language.ifBlank { null },
                                selected = track.isSelected,
                                onClick = { onSelectSubtitle(track.index) }
                            )
                        }
                    )
                }

                TvOptionPanel(
                    title = stringResource(R.string.setting_subtitles),
                    onDismiss = onDismiss,
                    items = options
                )
            }

            TvPlayerPanel.SCREEN_MODE -> {
                TvOptionPanel(
                    title = stringResource(R.string.setting_display_mode),
                    onDismiss = onDismiss,
                    items = AspectRatioMode.entries.map { mode ->
                        TvPanelOption(
                            key = "aspect-ratio:${mode.name}",
                            title = mode.label,
                            selected = playerState.aspectRatioMode == mode,
                            onClick = { onSelectAspectRatio(mode) }
                        )
                    }
                )
            }

            TvPlayerPanel.SPEED -> {
                TvOptionPanel(
                    title = stringResource(R.string.setting_playback_speed),
                    onDismiss = onDismiss,
                    items = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).map { speed ->
                        TvPanelOption(
                            key = "speed:$speed",
                            title = "${speed}x",
                            selected = playerState.playbackSpeed == speed,
                            onClick = { onSelectSpeed(speed) }
                        )
                    }
                )
            }

            TvPlayerPanel.SETTINGS -> {
                TvOptionPanel(
                    title = stringResource(R.string.nav_settings),
                    onDismiss = onDismiss,
                    items = listOf(
                        TvPanelOption(
                            key = "settings:aspect-ratio",
                            title = stringResource(R.string.setting_display_mode),
                            subtitle = playerState.aspectRatioMode.label,
                            onClick = { onSelectAspectRatio(nextAspectRatioMode(playerState.aspectRatioMode)) }
                        ),
                        TvPanelOption(
                            key = "settings:speed",
                            title = stringResource(R.string.setting_playback_speed),
                            subtitle = "${playerState.playbackSpeed}x",
                            onClick = onOpenSpeedPanel
                        ),
                        TvPanelOption(
                            key = "settings:audio",
                            title = stringResource(R.string.setting_audio_track),
                            subtitle = playerState.audioTracks.firstOrNull { it.isSelected }?.name ?: "—",
                            enabled = playerState.audioTracks.isNotEmpty(),
                            onClick = onOpenAudioPanel
                        ),
                        TvPanelOption(
                            key = "settings:subtitle",
                            title = stringResource(R.string.setting_subtitles),
                            subtitle = playerState.subtitleTracks.firstOrNull { it.isSelected }?.name
                                ?: stringResource(R.string.language_off),
                            onClick = onOpenSubtitlePanel
                        ),
                        TvPanelOption(
                            key = "settings:stream-info",
                            title = stringResource(R.string.setting_stream_info),
                            subtitle = playerState.currentVideoResolution.ifBlank { "—" },
                            onClick = onOpenStreamInfoPanel
                        ),
                        TvPanelOption(
                            key = "settings:retry",
                            title = stringResource(R.string.retry),
                            onClick = onRetry
                        )
                    )
                )
            }

            TvPlayerPanel.STREAM_INFO -> {
                TvInfoPanel(
                    title = stringResource(R.string.setting_stream_info),
                    rows = listOf(
                        "Engine" to diagnostics.engineName,
                        "Playback" to playerState.playbackState.name,
                        "Confirmed" to if (playerState.isPlaybackConfirmed) "Yes" else "No",
                        "Resolution" to playerState.currentVideoResolution.ifBlank { "—" },
                        "Bitrate" to playerState.currentVideoBitrate.ifBlank { "—" },
                        "Codec" to playerState.currentVideoCodec.ifBlank { "—" },
                        "FPS" to playerState.currentVideoFps.ifBlank { "—" },
                        "Buffer" to "${(playerState.bufferedPosition - playerState.currentPosition).coerceAtLeast(0L)} ms",
                        "Source" to "${diagnostics.streamProtocol}:${diagnostics.streamHost}",
                        "Recovery" to when {
                            diagnostics.recovery.isRecovering -> "In progress"
                            diagnostics.recovery.automaticFallbackUsed -> "VLC fallback used"
                            else -> "Not used"
                        }
                    ),
                    onCopy = onCopyDiagnostics,
                    onClose = onDismiss
                )
            }
        }
    }
}

@Composable
private fun TvOptionPanel(
    title: String,
    items: List<TvPanelOption>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    edgeToEdge: Boolean = false,
    panelSide: TvPanelSide = TvPanelSide.END,
    width: Dp = 460.dp
) {
    val optionKeys = tvStablePlayerPanelKeys(items.map(TvPanelOption::key))
    val rememberedRequesters = remember { mutableMapOf<String, FocusRequester>() }
    val optionRequesters = optionKeys.associateWith { key ->
        rememberedRequesters.getOrPut(key) { FocusRequester() }
    }
    val closeRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val initialFocusIndex = tvInitialPlayerPanelFocusIndex(
        selected = items.map(TvPanelOption::selected),
        enabled = items.map(TvPanelOption::enabled)
    )
    val firstEnabledIndex = items.indexOfFirst { it.enabled }.takeIf { it >= 0 }
    val lastEnabledIndex = items.indexOfLast { it.enabled }.takeIf { it >= 0 }

    var visualFocusIndex by remember(title, optionKeys) {
        mutableStateOf(initialFocusIndex)
    }

    LaunchedEffect(optionKeys, initialFocusIndex) {
        visualFocusIndex = initialFocusIndex

        if (initialFocusIndex != null) {
            // The selected item can be outside the composed LazyColumn viewport. Scroll first,
            // then wait for a frame so requestFocus never targets an unattached requester.
            listState.scrollToItem(initialFocusIndex)
            optionRequesters
                .getValue(optionKeys[initialFocusIndex])
                .requestFocusWhenReady("player option panel $title")
        } else {
            // Empty and fully disabled panels still need an obvious, safe focus target.
            closeRequester.requestFocusWhenReady("player option panel close $title")
        }
    }

    val panelModifier = if (edgeToEdge) {
        modifier
            .fillMaxHeight()
            .width(width)
    } else {
        modifier
            .padding(horizontal = 54.dp, vertical = 44.dp)
            .width(width)
            .fillMaxHeight(0.78f)
    }

    Surface(
        modifier = panelModifier,
        shape = if (edgeToEdge) panelSide.edgeShape(28.dp) else RoundedCornerShape(26.dp),
        color = ImaxColors.Surface.copy(alpha = 0.98f),
        tonalElevation = 8.dp,
        border = BorderStroke(1.dp, ImaxColors.CardBorder)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (edgeToEdge) 32.dp else 24.dp,
                        end = if (edgeToEdge) 24.dp else 18.dp,
                        top = if (edgeToEdge) 20.dp else 14.dp,
                        bottom = if (edgeToEdge) 20.dp else 14.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TvActionChip(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    label = stringResource(R.string.cancel),
                    focusRequester = closeRequester,
                    downFocusRequester = firstEnabledIndex?.let { index ->
                        optionRequesters.getValue(optionKeys[index])
                    },
                    trapDirectionalFocus = true,
                    onFocused = { visualFocusIndex = null },
                    onClick = onDismiss
                )
            }
            HorizontalDivider(color = ImaxColors.DividerColor)
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = if (edgeToEdge) 14.dp else 10.dp,
                    bottom = if (edgeToEdge) 30.dp else 10.dp
                )
            ) {
                if (items.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.no_content),
                            style = MaterialTheme.typography.bodyLarge,
                            color = ImaxColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp)
                        )
                    }
                } else {
                    itemsIndexed(
                        items = items,
                        key = { index, item -> optionKeys[index] }
                    ) { index, item ->
                        TvPanelOptionRow(
                            title = item.title,
                            subtitle = item.subtitle,
                            progressFraction = item.progressFraction,
                            selected = item.selected,
                            enabled = item.enabled,
                            visuallyFocused = visualFocusIndex == index,
                            onClick = item.onClick,
                            focusRequester = optionRequesters.getValue(optionKeys[index]),
                            isFirstFocusable = index == firstEnabledIndex,
                            isLastFocusable = index == lastEnabledIndex,
                            closeRequester = closeRequester,
                            onFocused = {
                                visualFocusIndex = index
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvInfoPanel(
    title: String,
    rows: List<Pair<String, String>>,
    onCopy: () -> Unit,
    onClose: () -> Unit
) {
    val closeRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        closeRequester.requestFocusWhenReady("player info panel close action")
    }

    Surface(
        modifier = Modifier
            .padding(horizontal = 54.dp, vertical = 44.dp)
            .width(460.dp)
            .fillMaxHeight(0.82f),
        shape = RoundedCornerShape(26.dp),
        color = ImaxColors.Surface.copy(alpha = 0.98f),
        tonalElevation = 8.dp,
        border = BorderStroke(1.dp, ImaxColors.CardBorder)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp)
            )
            HorizontalDivider(color = ImaxColors.DividerColor)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                TvActionChip(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    label = stringResource(R.string.cancel),
                    focusRequester = closeRequester,
                    onFocused = {},
                    onClick = onClose
                )
                TvActionChip(
                    icon = Icons.Filled.ContentCopy,
                    label = stringResource(R.string.copy_playback_diagnostics),
                    onFocused = {},
                    onClick = onCopy
                )
                rows.forEach { (label, value) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ImaxColors.TextSecondary
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvErrorState(
    message: String,
    onRetry: () -> Unit,
    onExit: () -> Unit
) {
    val retryRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        retryRequester.requestFocusWhenReady("player error retry action")
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 740.dp),
            shape = RoundedCornerShape(28.dp),
            color = ImaxColors.Surface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, ImaxColors.Error.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = ImaxColors.Error,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvActionChip(
                        icon = Icons.Filled.PlayArrow,
                        label = stringResource(R.string.retry),
                        focusRequester = retryRequester,
                        onFocused = {},
                        onClick = onRetry
                    )
                    TvActionChip(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        label = stringResource(R.string.cancel),
                        onFocused = {},
                        onClick = onExit
                    )
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalComposeUiApi::class)
private fun TvActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    focusRequester: FocusRequester,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    upFocusRequester: FocusRequester? = null,
    primary: Boolean = false
) {
    // Focus belongs to this stable control node; changing Play/Pause text must not erase the
    // visual state while the actual Compose focus remains on the same node.
    var isFocused by remember { mutableStateOf(false) }
    val focusState = rememberTvFocusVisualState(
        isFocused = isFocused,
        isSelected = primary,
        defaultSurface = Color.Black.copy(alpha = 0.36f),
        selectedSurface = ImaxColors.Primary,
        focusedSurface = Color(0xFF2D2D34),
        selectedFocusedSurface = ImaxColors.PrimaryVariant,
        defaultContentColor = Color.White,
        defaultSecondaryContentColor = Color.White.copy(alpha = 0.82f),
        selectedContentColor = Color.White,
        focusedContentColor = Color.White,
        selectedFocusedContentColor = Color.White,
        selectedBorderColor = Color.White.copy(alpha = 0.12f),
        focusedBorderColor = ImaxColors.FocusBorder,
        selectedFocusedBorderColor = Color(0xFFFFE1C8),
        selectedAccentColor = Color.Transparent,
        focusedAccentColor = Color.Transparent,
        selectedFocusedAccentColor = Color.Transparent
    )

    Surface(
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.42f)
            .graphicsLayer {
                scaleX = focusState.scale
                scaleY = focusState.scale
                shadowElevation = focusState.shadowElevation.toPx()
            }
            .focusRequester(focusRequester)
            .then(
                if (upFocusRequester != null) {
                    Modifier.focusProperties { up = upFocusRequester }
                } else {
                    Modifier
                }
            )
            .onFocusChanged {
                isFocused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        color = focusState.backgroundColor,
        border = BorderStroke(
            width = focusState.borderWidth.coerceAtLeast(1.dp),
            color = if (focusState.borderWidth > 0.dp) {
                focusState.borderColor
            } else {
                Color.White.copy(alpha = 0.08f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = focusState.contentColor,
                modifier = Modifier.size(if (primary) 42.dp else 34.dp)
            )
            Text(
                text = label,
                style = if (primary) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                color = focusState.contentColor,
                fontWeight = if (primary) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}

@Composable
@OptIn(ExperimentalComposeUiApi::class)
private fun TvActionChip(
    icon: ImageVector,
    label: String,
    focusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null,
    trapDirectionalFocus: Boolean = false,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    var isFocused by remember(label) { mutableStateOf(false) }
    val focusState = rememberTvFocusVisualState(
        isFocused = isFocused,
        defaultSurface = Color.Black.copy(alpha = 0.34f),
        selectedSurface = Color.Black.copy(alpha = 0.34f),
        focusedSurface = Color(0xFF2D2D34),
        selectedFocusedSurface = Color(0xFF2D2D34),
        defaultContentColor = Color.White,
        defaultSecondaryContentColor = Color.White.copy(alpha = 0.82f),
        selectedContentColor = Color.White,
        focusedContentColor = Color.White,
        selectedFocusedContentColor = Color.White,
        selectedBorderColor = Color.White.copy(alpha = 0.1f),
        focusedBorderColor = ImaxColors.FocusBorder,
        selectedFocusedBorderColor = ImaxColors.FocusBorder,
        selectedAccentColor = Color.Transparent,
        focusedAccentColor = Color.Transparent,
        selectedFocusedAccentColor = Color.Transparent
    )

    Surface(
        modifier = Modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .then(
                if (trapDirectionalFocus || downFocusRequester != null) {
                    Modifier.focusProperties {
                        if (trapDirectionalFocus) {
                            up = FocusRequester.Cancel
                            left = FocusRequester.Cancel
                            right = FocusRequester.Cancel
                        }
                        down = downFocusRequester ?: FocusRequester.Cancel
                    }
                } else {
                    Modifier
                }
            )
            .graphicsLayer {
                scaleX = focusState.scale
                scaleY = focusState.scale
                shadowElevation = focusState.shadowElevation.toPx()
            }
            .onFocusChanged {
                isFocused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = focusState.backgroundColor,
        border = BorderStroke(
            width = focusState.borderWidth.coerceAtLeast(1.dp),
            color = if (focusState.borderWidth > 0.dp) {
                focusState.borderColor
            } else {
                Color.White.copy(alpha = 0.1f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = focusState.contentColor,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = focusState.contentColor
            )
        }
    }
}

private fun FocusRequester.requestFocusOnce(reason: String): Boolean {
    return runCatching {
        requestFocus()
        true
    }
        .getOrElse { error ->
            Timber.tag(TV_PLAYER_LOG_TAG).w(error, "Unable to request focus for %s", reason)
            false
        }
}

private suspend fun FocusRequester.requestFocusWhenReady(
    reason: String,
    maximumFrames: Int = 3
): Boolean {
    repeat(maximumFrames.coerceAtLeast(1)) {
        withFrameNanos { }
        if (requestFocusOnce(reason)) return true
    }
    Timber.tag(TV_PLAYER_LOG_TAG).w("Focus target was not attached after composition: %s", reason)
    return false
}

@Composable
@OptIn(ExperimentalComposeUiApi::class)
private fun TvPanelOptionRow(
    title: String,
    subtitle: String?,
    progressFraction: Float?,
    selected: Boolean,
    enabled: Boolean,
    visuallyFocused: Boolean,
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null,
    isFirstFocusable: Boolean,
    isLastFocusable: Boolean,
    closeRequester: FocusRequester,
    onFocused: () -> Unit = {}
) {
    var hasRealFocus by remember(title, subtitle, selected, enabled) {
        mutableStateOf(false)
    }

    val isVisuallyFocused = hasRealFocus || visuallyFocused

    val focusState = rememberTvFocusVisualState(
        isFocused = isVisuallyFocused,
        isSelected = selected,
        defaultSurface = Color.Transparent,
        selectedSurface = ImaxColors.Primary.copy(alpha = 0.16f),
        focusedSurface = Color(0xFF3A2A22),
        selectedFocusedSurface = Color(0xFF6A3F2A),
        defaultContentColor = Color.White,
        defaultSecondaryContentColor = ImaxColors.TextSecondary,
        selectedContentColor = Color(0xFFFFE4D3),
        focusedContentColor = Color.White,
        selectedFocusedContentColor = Color.White,
        focusedBorderColor = Color(0xFFFFC98F),
        selectedFocusedBorderColor = Color(0xFFFFE1BC)
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .alpha(if (enabled) 1f else 0.52f)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .focusProperties {
                // The panel header exposes an explicit close affordance. At list boundaries
                // keep focus inside the panel instead of letting a D-pad event reach the player
                // root or a removed Lazy item.
                if (isFirstFocusable) up = closeRequester
                if (isLastFocusable) down = FocusRequester.Cancel
                left = FocusRequester.Cancel
                right = FocusRequester.Cancel
            }
            .graphicsLayer {
                scaleX = focusState.scale
                scaleY = focusState.scale
                shadowElevation = focusState.shadowElevation.toPx()
            }
            .onFocusChanged {
                hasRealFocus = it.isFocused
                if (it.isFocused) {
                    onFocused()
                }
            }
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = focusState.backgroundColor,
        border = BorderStroke(
            width = focusState.borderWidth,
            color = focusState.borderColor
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(if (isVisuallyFocused) 8.dp else if (selected) 4.dp else 0.dp)
                    .height(42.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        when {
                            isVisuallyFocused -> Color(0xFFFFC98F)
                            selected -> ImaxColors.Primary
                            else -> Color.Transparent
                        }
                    )
            )

            if (isVisuallyFocused || selected) {
                Spacer(modifier = Modifier.width(12.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = focusState.contentColor
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = focusState.secondaryContentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                progressFraction?.let { progress ->
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .height(2.dp)
                            .clip(RoundedCornerShape(1.dp)),
                        color = ImaxColors.Primary,
                        trackColor = Color.White.copy(alpha = 0.14f)
                    )
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = ImaxColors.Primary
                )
            }
        }
    }
}

@Composable
private fun TvStatusBadge(
    label: String,
    background: Color = Color.White.copy(alpha = 0.08f),
    contentColor: Color = Color.White
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = background,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

private fun tvPlaybackSubtitle(
    isLivePlayback: Boolean,
    isSeriesPlayback: Boolean,
    sessionEpisode: Episode?,
    currentChannel: Channel?,
    liveGroup: String
): String {
    return when {
        isLivePlayback -> {
            listOfNotNull(
                currentChannel?.groupTitle?.takeIf { it.isNotBlank() },
                liveGroup.takeIf { it.isNotBlank() }
            ).distinct().joinToString(" • ")
        }

        isSeriesPlayback && sessionEpisode != null -> {
            buildString {
                append("S")
                append(sessionEpisode.seasonNumber)
                append("E")
                append(sessionEpisode.episodeNumber)
                if (sessionEpisode.name.isNotBlank()) {
                    append(" • ")
                    append(sessionEpisode.name)
                }
            }
        }

        else -> ""
    }
}


// ─── TV D-pad Seek Bar ─────────────────────────────────────────────────────────
// Intercepts Left / Right D-pad key presses to seek ±10s.
// Highlights in primary color when TV focus is on it.
@Composable
@OptIn(ExperimentalComposeUiApi::class)
internal fun TvSeekBar(
    currentPosition: Long,
    duration: Long,
    backwardStepMs: Long,
    forwardStepMs: Long,
    focusRequester: FocusRequester,
    downFocusRequester: FocusRequester,
    onSeekTo: (Long) -> Unit,
    onFocused: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var scrubPosition by remember { mutableStateOf(currentPosition.coerceIn(0L, duration)) }

    LaunchedEffect(currentPosition, duration, isFocused) {
        if (!isFocused) {
            scrubPosition = currentPosition.coerceIn(0L, duration)
        } else {
            scrubPosition = scrubPosition.coerceIn(0L, duration)
        }
    }

    val progress = if (duration > 0L) {
        (scrubPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(TV_PLAYER_SEEK_BAR_TEST_TAG)
            .focusRequester(focusRequester)
            .focusProperties {
                left = FocusRequester.Cancel
                right = FocusRequester.Cancel
                down = downFocusRequester
            }
            .onFocusChanged {
                isFocused = it.isFocused
                if (it.isFocused) {
                    onFocused()
                    scrubPosition = currentPosition.coerceIn(0L, duration)
                }
            }
            .onPreviewKeyEvent { event ->
                if (!isFocused) return@onPreviewKeyEvent false
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionLeft -> {
                        scrubPosition = resolveRelativeSeekPosition(
                            currentPosition = scrubPosition,
                            deltaMs = -backwardStepMs.coerceAtLeast(0L),
                            duration = duration,
                            isSeekable = true
                        ) ?: scrubPosition
                        onSeekTo(scrubPosition)
                        true
                    }
                    Key.DirectionRight -> {
                        scrubPosition = resolveRelativeSeekPosition(
                            currentPosition = scrubPosition,
                            deltaMs = forwardStepMs.coerceAtLeast(0L),
                            duration = duration,
                            isSeekable = true
                        ) ?: scrubPosition
                        onSeekTo(scrubPosition)
                        true
                    }
                    Key.DirectionCenter, Key.Enter -> {
                        onSeekTo(scrubPosition)
                        true
                    }
                    else -> false
                }
            }
            .focusable()
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isFocused) 10.dp else 6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = if (isFocused) ImaxColors.Primary else Color.White.copy(alpha = 0.85f),
            trackColor = Color.White.copy(alpha = if (isFocused) 0.28f else 0.18f)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = StringUtils.formatDuration(scrubPosition),
                style = MaterialTheme.typography.labelLarge,
                color = if (isFocused) ImaxColors.Primary else Color.White
            )
            if (isFocused) {
                Text(
                    text = stringResource(
                        R.string.tv_seek_controls_hint,
                        tvSeekStepSeconds(backwardStepMs),
                        tvSeekStepSeconds(forwardStepMs)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = ImaxColors.Primary.copy(alpha = 0.8f)
                )
            }
            Text(
                text = StringUtils.formatDuration(duration),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White
            )
        }
    }
}
