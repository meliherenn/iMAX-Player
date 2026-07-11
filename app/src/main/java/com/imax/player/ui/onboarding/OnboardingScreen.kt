package com.imax.player.ui.onboarding

import android.graphics.Bitmap
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.imax.player.core.common.Resource
import com.imax.player.core.common.rethrowIfCancellation
import com.imax.player.core.designsystem.theme.ImaxColors
import com.imax.player.core.designsystem.theme.LocalImaxDimens
import com.imax.player.core.model.Playlist
import com.imax.player.core.model.PlaylistType
import com.imax.player.data.repository.ConnectedSetupRepository
import com.imax.player.data.repository.ConnectedSetupRepository.Companion.PAIRING_POLL_INTERVAL_MS
import com.imax.player.data.repository.ConnectedSetupRepository.Companion.PAIRING_STATUS_COMPLETED
import com.imax.player.data.repository.ConnectedSetupRepository.Companion.PAIRING_STATUS_ERROR
import com.imax.player.data.repository.ConnectedSetupRepository.Companion.PAIRING_STATUS_EXPIRED
import com.imax.player.data.repository.ConnectedSetupRepository.Companion.PAIRING_STATUS_PENDING
import com.imax.player.data.repository.PlaylistRepository
import com.imax.player.ui.components.GradientButton
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

private const val TV_ONBOARDING_LOG_TAG = "TvOnboarding"

data class OnboardingState(
    val playlists: List<Playlist> = emptyList(),
    val isLoading: Boolean = true,
    val showAddDialog: Boolean = false,
    val isSyncing: Boolean = false,
    val syncMessage: String = "",
    val syncError: String? = null,
    val pairingCode: String? = null,
    val pairingUrl: String? = null,
    val pairingWebBaseUrl: String? = null,
    val pairingExpiresAtMs: Long = 0L,
    val pairingStatus: String? = null,
    val pairingErrorMessage: String? = null,
    val isRemoteSetupAvailable: Boolean = false
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val playlistRepository: PlaylistRepository,
    private val connectedSetupRepository: ConnectedSetupRepository
) : ViewModel() {
    private val _state = MutableStateFlow(
        OnboardingState(isRemoteSetupAvailable = connectedSetupRepository.isEnabled)
    )
    val state: StateFlow<OnboardingState> = _state.asStateFlow()

    private var pairingJob: Job? = null

    init {
        viewModelScope.launch {
            try {
                Timber.d("Starting playlist collection")
                playlistRepository.getAllPlaylists().collect { playlists ->
                    Timber.d("Collected playlists: count=%d", playlists.size)
                    _state.update { it.copy(playlists = playlists, isLoading = false) }
                }
            } catch(e: Exception) {
                Timber.e(e, "Error collecting playlists")
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    fun startQrPairing(onPlaylistSelected: () -> Unit) {
        if (!connectedSetupRepository.isEnabled) {
            _state.update {
                it.copy(pairingErrorMessage = "Connected iMAX bu build için yapılandırılmamış.")
            }
            return
        }
        pairingJob?.cancel()

        val session = runCatching { connectedSetupRepository.createPairingSession() }
            .getOrElse { error ->
                error.rethrowIfCancellation()
                Timber.w("Connected iMAX pairing session could not be created: %s", error.javaClass.simpleName)
                _state.update {
                    it.copy(
                        pairingStatus = PAIRING_STATUS_ERROR,
                        pairingErrorMessage = "Connected iMAX bağlantı adresleri doğrulanamadı."
                    )
                }
                return
            }

        _state.update {
            it.copy(
                pairingCode = session.code,
                pairingUrl = session.url,
                pairingWebBaseUrl = session.webBaseUrl,
                pairingExpiresAtMs = session.expiresAtMs,
                pairingStatus = PAIRING_STATUS_PENDING,
                pairingErrorMessage = null
            )
        }

        pairingJob = viewModelScope.launch {
            if (!connectedSetupRepository.openPairing(session.code)) {
                _state.update {
                    it.copy(
                        pairingStatus = PAIRING_STATUS_ERROR,
                        pairingErrorMessage = "Connected iMAX sunucusuna bağlanılamadı."
                    )
                }
                return@launch
            }

            var isCompleted = false
            while (System.currentTimeMillis() < session.expiresAtMs) {
                delay(PAIRING_POLL_INTERVAL_MS)
                val response = connectedSetupRepository.pollPairing(session.code) ?: continue

                when (response.status) {
                    PAIRING_STATUS_COMPLETED -> {
                        isCompleted = true
                        val payload = response.payload
                        if (payload == null) {
                            _state.update {
                                it.copy(
                                    pairingStatus = PAIRING_STATUS_ERROR,
                                    pairingErrorMessage = "Sunucudan boş Connected iMAX paketi döndü."
                                )
                            }
                            break
                        }

                        _state.update { it.copy(pairingStatus = PAIRING_STATUS_COMPLETED) }
                        try {
                            val playlist = connectedSetupRepository.saveConnectedPlaylist(session.code, payload)
                            _state.update {
                                it.copy(
                                    pairingCode = null,
                                    pairingUrl = null,
                                    pairingWebBaseUrl = null,
                                    pairingExpiresAtMs = 0L,
                                    pairingStatus = PAIRING_STATUS_COMPLETED,
                                    pairingErrorMessage = null
                                )
                            }
                            selectPlaylist(playlist, onPlaylistSelected)
                        } catch (error: Exception) {
                            error.rethrowIfCancellation()
                            Timber.e("Failed to save Connected iMAX playlist: %s", error.javaClass.simpleName)
                            _state.update {
                                it.copy(
                                    pairingStatus = PAIRING_STATUS_ERROR,
                                    pairingErrorMessage = "Playlist kaydedilemedi: ${error.localizedMessage ?: "Geçersiz paket."}"
                                )
                            }
                        }
                        break
                    }

                    PAIRING_STATUS_ERROR, PAIRING_STATUS_EXPIRED -> {
                        isCompleted = true
                        _state.update {
                            it.copy(
                                pairingStatus = PAIRING_STATUS_ERROR,
                                pairingErrorMessage = if (response.status == PAIRING_STATUS_EXPIRED) {
                                    "Eşleşme süresi doldu."
                                } else {
                                    "Connected iMAX oturumu hata döndürdü."
                                }
                            )
                        }
                        break
                    }
                }
            }

            if (!isCompleted && _state.value.pairingStatus == PAIRING_STATUS_PENDING) {
                _state.update {
                    it.copy(
                        pairingStatus = PAIRING_STATUS_ERROR,
                        pairingErrorMessage = "Eşleşme süresi doldu."
                    )
                }
            }
        }
    }

    fun cancelPairing() {
        pairingJob?.cancel()
        pairingJob = null
        _state.update {
            it.copy(
                pairingCode = null,
                pairingUrl = null,
                pairingWebBaseUrl = null,
                pairingExpiresAtMs = 0L,
                pairingStatus = "idle",
                pairingErrorMessage = null
            )
        }
    }

    fun showAddDialog() = _state.update { it.copy(showAddDialog = true, syncError = null) }
    fun hideAddDialog() = _state.update { it.copy(showAddDialog = false) }

    fun addPlaylist(
        name: String,
        type: PlaylistType,
        url: String,
        server: String,
        username: String,
        password: String,
        epgUrl: String,
        onSuccess: () -> Unit
    ) {
        Timber.d("Adding playlist")
        viewModelScope.launch {
            try {
                val playlist = Playlist(
                    name = name,
                    type = type,
                    url = if (type == PlaylistType.M3U_URL) url else "",
                    filePath = if (type == PlaylistType.M3U_FILE) url else "",
                    epgUrl = epgUrl,
                    serverUrl = if (type == PlaylistType.XTREAM_CODES) server else "",
                    username = if (type == PlaylistType.XTREAM_CODES) username else "",
                    password = if (type == PlaylistType.XTREAM_CODES) password else ""
                )
                val id = playlistRepository.savePlaylist(playlist)
                val savedPlaylist = playlist.copy(id = id)
                _state.update { it.copy(showAddDialog = false) }
                selectPlaylist(savedPlaylist, onSuccess)
            } catch (e: Exception) {
                Timber.e(e, "Failed to add playlist")
                _state.update { it.copy(syncError = e.localizedMessage ?: "Failed to add playlist") }
            }
        }
    }

    fun selectPlaylist(playlist: Playlist, onSelected: () -> Unit) {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isSyncing = true,
                    syncMessage = "Syncing playlist...",
                    syncError = null
                )
            }
            try {
                when (val syncResult = playlistRepository.syncPlaylist(playlist)) {
                    is Resource.Success -> {
                        playlistRepository.activatePlaylist(playlist.id)
                        _state.update { it.copy(isSyncing = false, syncMessage = "") }
                        onSelected()
                    }

                    is Resource.Error -> {
                        Timber.w(syncResult.throwable, "Playlist sync failed, checking existing content")
                        if (playlistRepository.hasSyncedContent(playlist.id)) {
                            playlistRepository.activatePlaylist(playlist.id)
                            _state.update { it.copy(isSyncing = false, syncMessage = "") }
                            onSelected()
                        } else {
                            _state.update {
                                it.copy(
                                    isSyncing = false,
                                    syncMessage = "",
                                    syncError = syncResult.message
                                )
                            }
                        }
                    }

                    Resource.Loading -> Unit
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to sync selected playlist")
                _state.update {
                    it.copy(
                        isSyncing = false,
                        syncMessage = "",
                        syncError = e.localizedMessage ?: "Playlist sync failed"
                    )
                }
            }
        }
    }

    fun deletePlaylist(playlist: Playlist) {
        viewModelScope.launch {
            playlistRepository.deletePlaylist(playlist)
        }
    }

    fun editPlaylist(
        playlist: Playlist,
        name: String,
        type: PlaylistType,
        url: String,
        server: String,
        username: String,
        password: String,
        epgUrl: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            try {
                playlistRepository.updatePlaylist(
                    playlist.copy(
                        name = name,
                        type = type,
                        url = if (type == PlaylistType.M3U_URL) url else "",
                        filePath = if (type == PlaylistType.M3U_FILE) url else "",
                        epgUrl = epgUrl,
                        serverUrl = if (type == PlaylistType.XTREAM_CODES) server else "",
                        username = if (type == PlaylistType.XTREAM_CODES) username else "",
                        password = if (type == PlaylistType.XTREAM_CODES) password else "",
                        lastUpdated = System.currentTimeMillis()
                    )
                )
                onSuccess()
            } catch (e: Exception) {
                Timber.e(e, "Failed to edit playlist")
                _state.update { it.copy(syncError = e.localizedMessage ?: "Failed to edit playlist") }
            }
        }
    }

    fun testDraftConnection(
        name: String,
        type: PlaylistType,
        url: String,
        server: String,
        username: String,
        password: String,
        onResult: (String) -> Unit
    ) {
        viewModelScope.launch {
            val draft = Playlist(
                name = name.ifBlank { "Test Playlist" },
                type = type,
                url = url,
                serverUrl = server,
                username = username,
                password = password
            )
            val result = playlistRepository.testConnection(draft)
            onResult(result.fold({ it }, { it.message ?: "Connection failed" }))
        }
    }
}

@Composable
fun OnboardingScreen(
    isTv: Boolean,
    onPlaylistSelected: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    if (isTv) {
        TvOnboardingContent(
            state = state,
            viewModel = viewModel,
            onPlaylistSelected = onPlaylistSelected
        )
    } else {
        MobileOnboardingContent(
            state = state,
            viewModel = viewModel,
            onPlaylistSelected = onPlaylistSelected
        )
    }
}

@Composable
private fun MobileOnboardingContent(
    state: OnboardingState,
    viewModel: OnboardingViewModel,
    onPlaylistSelected: () -> Unit
) {
    val dimens = LocalImaxDimens.current
    var editingPlaylist by remember { mutableStateOf<Playlist?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ImaxColors.Background)
    ) {
        SharedOnboardingBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(dimens.screenPadding),
            horizontalAlignment = Alignment.Start
        ) {
            Spacer(modifier = Modifier.height(34.dp))

            MobilePlaylistTopBar(
                playlistCount = state.playlists.size,
                onAdd = { viewModel.showAddDialog() }
            )

            Spacer(modifier = Modifier.height(28.dp))

            if (state.isSyncing) {
                CircularProgressIndicator(color = ImaxColors.Primary)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    state.syncMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ImaxColors.TextSecondary
                )
            } else {
                state.syncError?.let { error ->
                    SyncErrorPanel(message = error)
                    Spacer(modifier = Modifier.height(20.dp))
                }

                if (state.playlists.isEmpty() && !state.isLoading) {
                    EmptyMobilePlaylistState(
                        onAdd = { viewModel.showAddDialog() },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Text(
                        "Listelerim",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ImaxColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Aktif kaynak, içerik sayıları ve hızlı işlemler tek ekranda.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ImaxColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(18.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(state.playlists, key = { it.id }) { playlist ->
                            PlaylistCard(
                                playlist = playlist,
                                isTv = false,
                                onSelect = { viewModel.selectPlaylist(playlist, onPlaylistSelected) },
                                onEdit = { editingPlaylist = playlist },
                                onDelete = { viewModel.deletePlaylist(playlist) }
                            )
                        }
                    }
                }
            }
        }

        if (state.showAddDialog) {
            AddPlaylistDialog(
                isTv = false,
                onDismiss = { viewModel.hideAddDialog() },
                onAdd = { name, type, url, server, user, pass, epgUrl ->
                    viewModel.addPlaylist(name, type, url, server, user, pass, epgUrl, onPlaylistSelected)
                },
                onTest = { name, type, url, server, user, pass, onResult ->
                    viewModel.testDraftConnection(name, type, url, server, user, pass, onResult)
                }
            )
        }

        editingPlaylist?.let { playlist ->
            MobileEditPlaylistDialog(
                playlist = playlist,
                onDismiss = { editingPlaylist = null },
                onSave = { name, type, url, server, user, pass, epgUrl ->
                    viewModel.editPlaylist(
                        playlist = playlist,
                        name = name,
                        type = type,
                        url = url,
                        server = server,
                        username = user,
                        password = pass,
                        epgUrl = epgUrl,
                        onSuccess = { editingPlaylist = null }
                    )
                },
                onTest = { name, type, url, server, user, pass, onResult ->
                    viewModel.testDraftConnection(name, type, url, server, user, pass, onResult)
                }
            )
        }
    }
}

@Composable
private fun TvOnboardingContent(
    state: OnboardingState,
    viewModel: OnboardingViewModel,
    onPlaylistSelected: () -> Unit
) {
    val addPlaylistFocusRequester = remember { FocusRequester() }
    val playlistIds = remember(state.playlists) { state.playlists.map(Playlist::id) }
    val playlistFocusRequesters = remember(playlistIds) {
        playlistIds.associateWith { FocusRequester() }
    }
    var editingPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var hasRequestedEntryFocus by remember { mutableStateOf(false) }
    var waitingToRestoreFocus by remember { mutableStateOf(false) }
    var restorePlaylistFocusId by remember { mutableStateOf<Long?>(null) }
    var deletedPlaylistIdAwaitingFocus by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(
        state.showAddDialog,
        editingPlaylist?.id,
        state.isSyncing,
        state.isLoading,
        state.pairingCode,
        playlistIds,
        waitingToRestoreFocus,
        restorePlaylistFocusId
    ) {
        val modalOrBlockingState =
            state.showAddDialog || editingPlaylist != null || state.isSyncing || state.pairingCode != null

        if (modalOrBlockingState) {
            waitingToRestoreFocus = true
        } else if (!state.isLoading && (!hasRequestedEntryFocus || waitingToRestoreFocus)) {
            // Playlist/EPG flows continue to update after entry. Focusing the first card on
            // each update used to pull focus away from Edit/Delete controls, so only enter once
            // and restore once after a modal or blocking sync state has gone away.
            withFrameNanos { }
            if (state.playlists.isNotEmpty()) {
                val targetId = restorePlaylistFocusId?.takeIf { it in playlistFocusRequesters }
                    ?: state.playlists.first().id
                playlistFocusRequesters[targetId]
                    ?.requestFocusSafely("TV onboarding playlist $targetId")
            } else {
                addPlaylistFocusRequester.requestFocusSafely("TV onboarding add source card")
            }
            hasRequestedEntryFocus = true
            waitingToRestoreFocus = false
            restorePlaylistFocusId = null
        }
    }

    LaunchedEffect(deletedPlaylistIdAwaitingFocus, playlistIds) {
        val deletedPlaylistId = deletedPlaylistIdAwaitingFocus ?: return@LaunchedEffect
        if (deletedPlaylistId !in playlistFocusRequesters) {
            // The focused delete action is removed with its row. Wait until the replacement
            // row/add card has entered composition, then move focus to a live target.
            withFrameNanos { }
            val replacementId = state.playlists.firstOrNull()?.id
            if (replacementId != null) {
                playlistFocusRequesters[replacementId]
                    ?.requestFocusSafely("TV onboarding playlist after delete $replacementId")
            } else {
                addPlaylistFocusRequester.requestFocusSafely("TV onboarding add source after delete")
            }
            deletedPlaylistIdAwaitingFocus = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ImaxColors.Background)
    ) {
        SharedOnboardingBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 40.dp)
        ) {
            TvPlaylistHeader(
                playlists = state.playlists,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 72.dp),
                onAddPlaylist = { viewModel.showAddDialog() }
            )
            Spacer(modifier = Modifier.height(24.dp))

            state.syncError?.let { error ->
                Box(modifier = Modifier.padding(horizontal = 72.dp)) {
                    SyncErrorPanel(message = error)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (state.playlists.isEmpty() && !state.isLoading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 72.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    if (state.isRemoteSetupAvailable) {
                        TvQrPairingCard(
                            modifier = Modifier
                                .weight(1.2f)
                                .focusRequester(addPlaylistFocusRequester),
                            onClick = { viewModel.startQrPairing(onPlaylistSelected) }
                        )
                    }
                    TvAddPlaylistCard(
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (state.isRemoteSetupAvailable) Modifier
                                else Modifier.focusRequester(addPlaylistFocusRequester)
                            ),
                        onClick = { viewModel.showAddDialog() }
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 72.dp)
                ) {
                    Text(
                        "Listelerim",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ImaxColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Kumandayla liste seç, bilgileri düzenle veya yeni kaynak ekle.",
                        style = MaterialTheme.typography.titleMedium,
                        color = ImaxColors.TextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(start = 72.dp, end = 72.dp, bottom = 24.dp)
                ) {
                    items(state.playlists, key = { it.id }) { playlist ->
                        val playlistModifier = playlistFocusRequesters[playlist.id]
                            ?.let { requester -> Modifier.focusRequester(requester) }
                            ?: Modifier
                        TvPlaylistRow(
                            playlist = playlist,
                            modifier = playlistModifier,
                            onSelect = { viewModel.selectPlaylist(playlist, onPlaylistSelected) },
                            onEdit = {
                                restorePlaylistFocusId = playlist.id
                                editingPlaylist = playlist
                            },
                            onDelete = {
                                deletedPlaylistIdAwaitingFocus = playlist.id
                                viewModel.deletePlaylist(playlist)
                            }
                        )
                    }
                }
            }
        }

        if (state.isSyncing) {
            TvSyncingOverlay(message = state.syncMessage)
        }

        if (state.showAddDialog) {
            AddPlaylistDialog(
                isTv = true,
                onDismiss = { viewModel.hideAddDialog() },
                onAdd = { name, type, url, server, user, pass, epgUrl ->
                    viewModel.addPlaylist(name, type, url, server, user, pass, epgUrl, onPlaylistSelected)
                },
                onTest = { name, type, url, server, user, pass, onResult ->
                    viewModel.testDraftConnection(name, type, url, server, user, pass, onResult)
                },
                onQrClick = if (state.isRemoteSetupAvailable) {
                    {
                        viewModel.hideAddDialog()
                        viewModel.startQrPairing(onPlaylistSelected)
                    }
                } else null
            )
        }

        if (state.pairingCode != null && state.pairingUrl != null && state.pairingWebBaseUrl != null) {
            TvQrPairingDialog(
                pairingCode = state.pairingCode,
                pairingUrl = state.pairingUrl,
                pairingWebBaseUrl = state.pairingWebBaseUrl,
                pairingStatus = state.pairingStatus ?: "pending",
                errorMessage = state.pairingErrorMessage,
                onDismiss = { viewModel.cancelPairing() }
            )
        }

        editingPlaylist?.let { playlist ->
            EditPlaylistDialog(
                playlist = playlist,
                onDismiss = { editingPlaylist = null },
                onSave = { name, type, url, server, user, pass, epgUrl ->
                    viewModel.editPlaylist(
                        playlist = playlist,
                        name = name,
                        type = type,
                        url = url,
                        server = server,
                        username = user,
                        password = pass,
                        epgUrl = epgUrl,
                        onSuccess = { editingPlaylist = null }
                    )
                },
                onTest = { name, type, url, server, user, pass, onResult ->
                    viewModel.testDraftConnection(name, type, url, server, user, pass, onResult)
                }
            )
        }
    }
}

@Composable
private fun SyncErrorPanel(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = ImaxColors.Error.copy(alpha = 0.12f),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = ImaxColors.Error.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = ImaxColors.Error,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = ImaxColors.Error
            )
        }
    }
}

@Composable
private fun SharedOnboardingBackground() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ImaxColors.Primary.copy(alpha = 0.05f),
                        ImaxColors.Background,
                        ImaxColors.Secondary.copy(alpha = 0.03f)
                    )
                )
            )
    )
}

@Composable
private fun MobilePlaylistTopBar(
    playlistCount: Int,
    onAdd: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "iMAX",
                    style = MaterialTheme.typography.headlineLarge,
                    color = ImaxColors.Primary
                )
                Text(
                    " Player",
                    style = MaterialTheme.typography.headlineLarge,
                    color = ImaxColors.Secondary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (playlistCount > 0) {
                    "$playlistCount kaynak hazır"
                } else {
                    "Kendi oynatma listelerini ekle"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = ImaxColors.TextTertiary
            )
        }

        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onAdd),
            shape = RoundedCornerShape(18.dp),
            color = ImaxColors.Primary.copy(alpha = 0.16f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = null,
                    tint = ImaxColors.Primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    "Yeni",
                    style = MaterialTheme.typography.labelLarge,
                    color = ImaxColors.TextPrimary
                )
            }
        }
    }
}

@Composable
private fun EmptyMobilePlaylistState(
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = ImaxColors.SurfaceVariant.copy(alpha = 0.72f),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = ImaxColors.CardBorder.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(28.dp)
                )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = ImaxColors.Primary.copy(alpha = 0.16f)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.PlaylistAdd,
                        contentDescription = null,
                        tint = ImaxColors.Primary,
                        modifier = Modifier
                            .padding(18.dp)
                            .size(42.dp)
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    "Henüz liste yok",
                    style = MaterialTheme.typography.headlineSmall,
                    color = ImaxColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "M3U, dosya veya Xtream hesabını ekleyerek başla.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ImaxColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(22.dp))
                GradientButton(
                    text = "Liste Ekle",
                    icon = Icons.Filled.Add,
                    onClick = onAdd
                )
            }
        }
    }
}

@Composable
private fun PlaylistCard(
    playlist: Playlist,
    isTv: Boolean,
    onSelect: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: () -> Unit
) {
    if (isTv) {
        TvPlaylistRow(
            playlist = playlist,
            onSelect = onSelect,
            onDelete = onDelete
        )
        return
    }

    var isFocused by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 176.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ImaxColors.SurfaceVariant.copy(alpha = if (isFocused) 0.98f else 0.82f),
                        ImaxColors.CardBackground.copy(alpha = 0.96f)
                    )
                )
            )
            .then(
                Modifier.border(
                    width = if (isFocused) 2.dp else 1.dp,
                    color = if (isFocused) ImaxColors.FocusBorder else ImaxColors.CardBorder.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(26.dp)
                )
            )
            .clickable(onClick = onSelect)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .padding(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ImaxColors.Primary.copy(alpha = 0.16f),
                    modifier = Modifier.size(58.dp)
                ) {
                    Icon(
                        imageVector = playlistTypeIcon(playlist.type),
                        contentDescription = null,
                        tint = ImaxColors.Primary,
                        modifier = Modifier.padding(15.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        playlist.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = ImaxColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        playlistTypeLabel(playlist.type),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ImaxColors.TextSecondary
                    )
                }

                if (playlist.isActive) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ImaxColors.Success.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = ImaxColors.Success,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                "Aktif",
                                style = MaterialTheme.typography.labelMedium,
                                color = ImaxColors.Success
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PlaylistStatPill(
                    label = "Kanal",
                    value = playlist.channelCount,
                    modifier = Modifier.weight(1f)
                )
                PlaylistStatPill(
                    label = "Film",
                    value = playlist.movieCount,
                    modifier = Modifier.weight(1f)
                )
                PlaylistStatPill(
                    label = "Dizi",
                    value = playlist.seriesCount,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onSelect),
                    shape = RoundedCornerShape(16.dp),
                    color = ImaxColors.Primary.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = ImaxColors.Primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Aç",
                            style = MaterialTheme.typography.labelLarge,
                            color = ImaxColors.TextPrimary
                        )
                    }
                }

                if (onEdit != null) {
                    PlaylistIconAction(
                        icon = Icons.Filled.Edit,
                        contentDescription = "Düzenle",
                        tint = ImaxColors.TextPrimary,
                        onClick = onEdit
                    )
                }

                PlaylistIconAction(
                    icon = Icons.Filled.Delete,
                    contentDescription = "Sil",
                    tint = ImaxColors.Error.copy(alpha = 0.86f),
                    onClick = onDelete
                )
            }
        }
    }
}

@Composable
private fun PlaylistStatPill(
    label: String,
    value: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = ImaxColors.Background.copy(alpha = 0.38f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleSmall,
                color = ImaxColors.TextPrimary,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ImaxColors.TextTertiary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PlaylistIconAction(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = ImaxColors.Background.copy(alpha = 0.42f)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
private fun TvPlaylistHeader(
    playlists: List<Playlist>,
    modifier: Modifier = Modifier,
    addButtonModifier: Modifier = Modifier,
    onAddPlaylist: () -> Unit
) {
    val totalChannels = playlists.sumOf { it.channelCount }
    val totalMovies = playlists.sumOf { it.movieCount }
    val totalSeries = playlists.sumOf { it.seriesCount }
    val activePlaylist = playlists.firstOrNull { it.isActive }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(32.dp),
        color = Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = ImaxColors.CardBorder.copy(alpha = 0.75f)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            ImaxColors.SurfaceVariant.copy(alpha = 0.95f),
                            ImaxColors.CardBackground.copy(alpha = 0.98f)
                        )
                    )
                )
                .padding(horizontal = 32.dp, vertical = 22.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "iMAX",
                                style = MaterialTheme.typography.displaySmall,
                                color = ImaxColors.Primary
                            )
                            Text(
                                " Player",
                                style = MaterialTheme.typography.displaySmall,
                                color = ImaxColors.Secondary
                            )
                        }
                        Text(
                            text = if (playlists.isEmpty()) {
                                "TV için medya kaynaklarını ekle"
                            } else {
                                "TV liste merkezi"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = ImaxColors.TextPrimary
                        )
                        Text(
                            text = activePlaylist?.let { "Aktif kaynak: ${it.name}" }
                                ?: "Kaynak ekle, test et ve kumandayla devam et.",
                            style = MaterialTheme.typography.titleMedium,
                            color = ImaxColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    TvActionButton(
                        text = "Yeni liste",
                        icon = Icons.Filled.Add,
                        onClick = onAddPlaylist,
                        isSecondary = true,
                        modifier = addButtonModifier.width(198.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TvDashboardMetric(
                        value = playlists.size.toString(),
                        label = "Kaynak",
                        modifier = Modifier.weight(1f)
                    )
                    TvDashboardMetric(
                        value = totalChannels.toString(),
                        label = "Kanal",
                        modifier = Modifier.weight(1f)
                    )
                    TvDashboardMetric(
                        value = totalMovies.toString(),
                        label = "Film",
                        modifier = Modifier.weight(1f)
                    )
                    TvDashboardMetric(
                        value = totalSeries.toString(),
                        label = "Dizi",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TvDashboardMetric(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = ImaxColors.Background.copy(alpha = 0.42f),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = ImaxColors.CardBorder.copy(alpha = 0.6f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = ImaxColors.TextPrimary,
                maxLines = 1
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = ImaxColors.TextTertiary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TvPlaylistRow(
    playlist: Playlist,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TvFocusableCard(
            modifier = modifier.weight(1f),
            isSelected = playlist.isActive,
            onClick = onSelect
        ) { isFocused ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 26.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(ImaxColors.Primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = playlistTypeIcon(playlist.type),
                                contentDescription = null,
                                tint = ImaxColors.Primary,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(22.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = playlist.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = ImaxColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (playlist.isActive) {
                                    TvActivePill()
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = playlistTypeLabel(playlist.type),
                                style = MaterialTheme.typography.titleMedium,
                                color = ImaxColors.TextSecondary
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TvPlaylistStat(
                            value = playlist.channelCount,
                            label = "Kanal",
                            modifier = Modifier.weight(1f)
                        )
                        TvPlaylistStat(
                            value = playlist.movieCount,
                            label = "Film",
                            modifier = Modifier.weight(1f)
                        )
                        TvPlaylistStat(
                            value = playlist.seriesCount,
                            label = "Dizi",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (isFocused) {
                    Spacer(modifier = Modifier.width(16.dp))
                    TvInlineHint("OK ile aç", isHighlighted = true)
                }
            }
        }

        // Right Actions Area (outside the card)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (onEdit != null) {
                TvPlaylistMiniAction(
                    icon = Icons.Filled.Edit,
                    contentDescription = "Düzenle",
                    tint = ImaxColors.TextPrimary,
                    onClick = onEdit
                )
            }
            TvPlaylistMiniAction(
                icon = Icons.Filled.Delete,
                contentDescription = "Sil",
                tint = ImaxColors.Error.copy(alpha = 0.9f),
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun TvPlaylistMiniAction(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.08f else 1f,
        animationSpec = spring(stiffness = 320f),
        label = "tvPlaylistMiniActionScale"
    )

    Surface(
        modifier = Modifier
            .size(56.dp)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .graphicsLayer(scaleX = scale, scaleY = scale),
        shape = RoundedCornerShape(18.dp),
        color = if (isFocused) Color.White else ImaxColors.Background.copy(alpha = 0.5f),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = if (isFocused) Color.White else ImaxColors.CardBorder.copy(alpha = 0.55f)
        )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isFocused) Color.Black else tint,
            modifier = Modifier.padding(14.dp)
        )
    }
}

@Composable
private fun TvActivePill() {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = ImaxColors.Success.copy(alpha = 0.16f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = ImaxColors.Success,
                modifier = Modifier.size(16.dp)
            )
            Text(
                "Aktif",
                style = MaterialTheme.typography.labelLarge,
                color = ImaxColors.Success
            )
        }
    }
}

@Composable
private fun TvPlaylistStat(
    value: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = ImaxColors.Background.copy(alpha = 0.38f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                value.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = ImaxColors.TextPrimary,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = ImaxColors.TextTertiary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TvAddPlaylistCard(
    modifier: Modifier,
    onClick: () -> Unit
) {
    TvFocusableCard(
        modifier = modifier,
        onClick = onClick
    ) { isFocused ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 28.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(ImaxColors.Primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.PlaylistAdd,
                    contentDescription = null,
                    tint = ImaxColors.Primary,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(modifier = Modifier.width(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Yeni liste ekle",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ImaxColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "M3U URL, Xtream / Portal veya yerel dosya. Kumandada OK ile TV uyumlu kurulum akışına geç.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = ImaxColors.TextSecondary
                )
            }
            TvInlineHint("OK ile ekle", isHighlighted = isFocused)
        }
    }
}

@Composable
private fun AddPlaylistDialog(
    isTv: Boolean,
    onDismiss: () -> Unit,
    onAdd: (String, PlaylistType, String, String, String, String, String) -> Unit,
    onTest: (String, PlaylistType, String, String, String, String, (String) -> Unit) -> Unit,
    onQrClick: (() -> Unit)? = null
) {
    if (isTv) {
        TvAddPlaylistDialog(
            onDismiss = onDismiss,
            onAdd = onAdd,
            onTest = onTest,
            onQrClick = onQrClick
        )
    } else {
        MobileAddPlaylistDialog(
            onDismiss = onDismiss,
            onAdd = onAdd,
            onTest = onTest
        )
    }
}

@Composable
private fun EditPlaylistDialog(
    playlist: Playlist,
    onDismiss: () -> Unit,
    onSave: (String, PlaylistType, String, String, String, String, String) -> Unit,
    onTest: (String, PlaylistType, String, String, String, String, (String) -> Unit) -> Unit
) {
    TvAddPlaylistDialog(
        initialPlaylist = playlist,
        title = "Edit playlist",
        subtitle = "Update provider details, test the connection and save without leaving the TV playlist manager.",
        primaryActionText = "Save changes",
        onDismiss = onDismiss,
        onAdd = onSave,
        onTest = onTest
    )
}

@Composable
private fun MobileAddPlaylistDialog(
    initialPlaylist: Playlist? = null,
    title: String = "Add Playlist",
    primaryActionText: String = "Add",
    onDismiss: () -> Unit,
    onAdd: (String, PlaylistType, String, String, String, String, String) -> Unit,
    onTest: (String, PlaylistType, String, String, String, String, (String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var selectedType by remember(initialPlaylist?.id) {
        mutableStateOf(initialPlaylist?.type ?: PlaylistType.M3U_URL)
    }
    var name by remember(initialPlaylist?.id) {
        mutableStateOf(initialPlaylist?.name.orEmpty())
    }
    var url by remember(initialPlaylist?.id) {
        mutableStateOf(
            when (initialPlaylist?.type) {
                PlaylistType.M3U_FILE -> initialPlaylist.filePath
                else -> initialPlaylist?.url.orEmpty()
            }
        )
    }
    var server by remember(initialPlaylist?.id) {
        mutableStateOf(initialPlaylist?.serverUrl.orEmpty())
    }
    var username by remember(initialPlaylist?.id) {
        mutableStateOf(initialPlaylist?.username.orEmpty())
    }
    var password by remember(initialPlaylist?.id) {
        mutableStateOf(initialPlaylist?.password.orEmpty())
    }
    var epgUrl by remember(initialPlaylist?.id) {
        mutableStateOf(initialPlaylist?.epgUrl.orEmpty())
    }
    var isTesting by remember { mutableStateOf(false) }
    var testMessage by remember { mutableStateOf<String?>(null) }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            url = uri.toString()
            testMessage = null
        }
    }

    val canSave = remember(selectedType, name, url, server, username, password) {
        isDraftValid(
            name = name,
            type = selectedType,
            url = url,
            server = server,
            username = username,
            password = password
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ImaxColors.Surface,
        titleContentColor = ImaxColors.TextPrimary,
        textContentColor = ImaxColors.TextSecondary,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Playlist Type",
                    style = MaterialTheme.typography.labelLarge,
                    color = ImaxColors.TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlaylistType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = {
                                Text(
                                    playlistTypeLabel(type),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ImaxColors.Primary.copy(alpha = 0.2f),
                                selectedLabelColor = ImaxColors.Primary
                            )
                        )
                    }
                }

                DialogTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Playlist Name",
                    imeAction = ImeAction.Next
                )

                when (selectedType) {
                    PlaylistType.M3U_URL -> {
                        DialogTextField(
                            value = url,
                            onValueChange = { url = it },
                            label = "M3U URL",
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Next
                        )
                    }

                    PlaylistType.M3U_FILE -> {
                        OutlinedButton(
                            onClick = {
                                filePicker.launch(
                                    arrayOf(
                                        "application/vnd.apple.mpegurl",
                                        "audio/x-mpegurl",
                                        "text/plain",
                                        "application/octet-stream"
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (url.isBlank()) "Choose playlist file" else "Change playlist file")
                        }
                        if (url.isNotBlank()) {
                            Text(
                                text = "File selected",
                                style = MaterialTheme.typography.bodySmall,
                                color = ImaxColors.Success
                            )
                        }
                    }

                    PlaylistType.XTREAM_CODES -> {
                        DialogTextField(
                            value = server,
                            onValueChange = { server = it },
                            label = "Server URL",
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Next
                        )
                        DialogTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = "Username",
                            imeAction = ImeAction.Next
                        )
                        DialogTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = "Password",
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next,
                            visualTransformation = PasswordVisualTransformation()
                        )
                    }
                }

                DialogTextField(
                    value = epgUrl,
                    onValueChange = { epgUrl = it },
                    label = "EPG URL (Optional)",
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done
                )

                testMessage?.let { message ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isPositiveTestMessage(message)) {
                            ImaxColors.Success.copy(alpha = 0.12f)
                        } else {
                            ImaxColors.Error.copy(alpha = 0.12f)
                        }
                    ) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isPositiveTestMessage(message)) {
                                ImaxColors.Success
                            } else {
                                ImaxColors.Error
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    enabled = canSave && !isTesting,
                    onClick = {
                        isTesting = true
                        onTest(name, selectedType, url, server, username, password) { result ->
                            testMessage = result
                            isTesting = false
                        }
                    }
                ) {
                    Text(
                        text = if (isTesting) "Testing..." else "Test",
                        color = if (canSave) ImaxColors.Primary else ImaxColors.TextTertiary
                    )
                }
                GradientButton(
                    text = primaryActionText,
                    enabled = canSave,
                    onClick = {
                        if (canSave) {
                            onAdd(name, selectedType, url, server, username, password, epgUrl)
                        }
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = ImaxColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun MobileEditPlaylistDialog(
    playlist: Playlist,
    onDismiss: () -> Unit,
    onSave: (String, PlaylistType, String, String, String, String, String) -> Unit,
    onTest: (String, PlaylistType, String, String, String, String, (String) -> Unit) -> Unit
) {
    MobileAddPlaylistDialog(
        initialPlaylist = playlist,
        title = "Edit Playlist",
        primaryActionText = "Save",
        onDismiss = onDismiss,
        onAdd = onSave,
        onTest = onTest
    )
}

@Composable
private fun TvAddPlaylistDialog(
    initialPlaylist: Playlist? = null,
    title: String = "Add playlist on TV",
    subtitle: String = "Step 1: choose a provider type. Step 2: fill only the required fields. Step 3: test and save.",
    primaryActionText: String = "Save and Continue",
    onDismiss: () -> Unit,
    onAdd: (String, PlaylistType, String, String, String, String, String) -> Unit,
    onTest: (String, PlaylistType, String, String, String, String, (String) -> Unit) -> Unit,
    onQrClick: (() -> Unit)? = null
) {
    var selectedType by remember(initialPlaylist?.id) {
        mutableStateOf(initialPlaylist?.type ?: PlaylistType.M3U_URL)
    }
    var name by remember(initialPlaylist?.id) {
        mutableStateOf(initialPlaylist?.name.orEmpty())
    }
    var url by remember(initialPlaylist?.id) {
        mutableStateOf(
            when (initialPlaylist?.type) {
                PlaylistType.M3U_FILE -> initialPlaylist.filePath
                else -> initialPlaylist?.url.orEmpty()
            }
        )
    }
    var server by remember(initialPlaylist?.id) {
        mutableStateOf(initialPlaylist?.serverUrl.orEmpty())
    }
    var username by remember(initialPlaylist?.id) {
        mutableStateOf(initialPlaylist?.username.orEmpty())
    }
    var password by remember(initialPlaylist?.id) {
        mutableStateOf(initialPlaylist?.password.orEmpty())
    }
    var epgUrl by remember(initialPlaylist?.id) {
        mutableStateOf(initialPlaylist?.epgUrl.orEmpty())
    }
    var isTesting by remember { mutableStateOf(false) }
    var testMessage by remember { mutableStateOf<String?>(null) }
    var shouldMoveFocusToForm by remember { mutableStateOf(false) }

    val typeFocusRequester = remember { FocusRequester() }
    val nameFocusRequester = remember { FocusRequester() }

    val canSave = remember(selectedType, name, url, server, username, password) {
        isDraftValid(
            name = name,
            type = selectedType,
            url = url,
            server = server,
            username = username,
            password = password
        )
    }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        typeFocusRequester.requestFocusSafely("TV add playlist dialog provider type")
    }

    LaunchedEffect(selectedType, shouldMoveFocusToForm) {
        if (shouldMoveFocusToForm) {
            withFrameNanos { }
            nameFocusRequester.requestFocusSafely("TV add playlist dialog form")
            shouldMoveFocusToForm = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .widthIn(max = 1180.dp),
            shape = RoundedCornerShape(32.dp),
            color = ImaxColors.Surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 40.dp, vertical = 32.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            title,
                            style = MaterialTheme.typography.displaySmall,
                            color = ImaxColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = ImaxColors.TextSecondary
                        )
                    }
                    TvInlineHint("Dialog focus locked")
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Provider type",
                        style = MaterialTheme.typography.headlineSmall,
                        color = ImaxColors.TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        PlaylistType.entries.forEachIndexed { index, type ->
                            TvTypeCard(
                                modifier = if (index == 0) {
                                    Modifier
                                        .weight(1f)
                                        .focusRequester(typeFocusRequester)
                                } else {
                                    Modifier.weight(1f)
                                },
                                type = type,
                                isSelected = selectedType == type,
                                onClick = {
                                    selectedType = type
                                    shouldMoveFocusToForm = true
                                    testMessage = null
                                }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        "Playlist details",
                        style = MaterialTheme.typography.headlineSmall,
                        color = ImaxColors.TextPrimary
                    )
                    TvDialogTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            testMessage = null
                        },
                        label = "Playlist name",
                        placeholder = "Living room playlist",
                        focusRequester = nameFocusRequester
                    )

                    when (selectedType) {
                        PlaylistType.M3U_URL -> {
                            TvDialogTextField(
                                value = url,
                                onValueChange = {
                                    url = it
                                    testMessage = null
                                },
                                label = "M3U URL",
                                placeholder = "https://provider.example.com/playlist.m3u",
                                keyboardType = KeyboardType.Uri
                            )
                        }

                        PlaylistType.M3U_FILE -> {
                            TvDialogTextField(
                                value = url,
                                onValueChange = {
                                    url = it
                                    testMessage = null
                                },
                                label = "Local file path",
                                placeholder = "/storage/emulated/0/Download/playlist.m3u"
                            )
                        }

                        PlaylistType.XTREAM_CODES -> {
                            TvDialogTextField(
                                value = server,
                                onValueChange = {
                                    server = it
                                    testMessage = null
                                },
                                label = "Server URL",
                                placeholder = "https://portal.example.com",
                                keyboardType = KeyboardType.Uri
                            )
                            TvDialogTextField(
                                value = username,
                                onValueChange = {
                                    username = it
                                    testMessage = null
                                },
                                label = "Username",
                                placeholder = "Enter provider username"
                            )
                            TvDialogTextField(
                                value = password,
                                onValueChange = {
                                    password = it
                                    testMessage = null
                                },
                                label = "Password",
                                placeholder = "Enter provider password",
                                keyboardType = KeyboardType.Password,
                                visualTransformation = PasswordVisualTransformation()
                            )
                        }
                    }

                    TvDialogTextField(
                        value = epgUrl,
                        onValueChange = {
                            epgUrl = it
                            testMessage = null
                        },
                        label = "EPG URL (Optional)",
                        placeholder = "https://example.com/epg.xml",
                        keyboardType = KeyboardType.Uri
                    )
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ImaxColors.Background.copy(alpha = 0.42f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = providerHelperTitle(selectedType),
                            style = MaterialTheme.typography.titleLarge,
                            color = ImaxColors.TextPrimary
                        )
                        Text(
                            text = providerHelperText(selectedType),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ImaxColors.TextSecondary
                        )
                    }
                }

                if (testMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isPositiveTestMessage(testMessage)) {
                            ImaxColors.Success.copy(alpha = 0.12f)
                        } else {
                            ImaxColors.Error.copy(alpha = 0.12f)
                        }
                    ) {
                        Text(
                            text = testMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isPositiveTestMessage(testMessage)) {
                                ImaxColors.Success
                            } else {
                                ImaxColors.Error
                            },
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (onQrClick != null && initialPlaylist == null) {
                        TvActionButton(
                            text = "QR ile Uzaktan Ekle",
                            onClick = onQrClick,
                            modifier = Modifier.weight(1f),
                            isSecondary = true
                        )
                    }
                    TvActionButton(
                        text = if (isTesting) "Testing..." else "Test Connection",
                        onClick = {
                            isTesting = true
                            onTest(name, selectedType, url, server, username, password) { result ->
                                testMessage = result
                                isTesting = false
                            }
                        },
                        enabled = canSave,
                        modifier = Modifier.weight(1f)
                    )
                    TvActionButton(
                        text = primaryActionText,
                        onClick = {
                            onAdd(name, selectedType, url, server, username, password, epgUrl)
                        },
                        enabled = canSave,
                        modifier = Modifier.weight(1f)
                    )
                    TvActionButton(
                        text = "Cancel",
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        isSecondary = true
                    )
                }
            }
        }
    }
}

@Composable
private fun DialogTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        visualTransformation = visualTransformation,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ImaxColors.Primary,
            unfocusedBorderColor = ImaxColors.CardBorder,
            focusedLabelColor = ImaxColors.Primary,
            cursorColor = ImaxColors.Primary,
            focusedTextColor = ImaxColors.TextPrimary,
            unfocusedTextColor = ImaxColors.TextPrimary
        ),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction)
    )
}

@Composable
private fun TvDialogTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    focusRequester: FocusRequester? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.02f else 1f,
        animationSpec = spring(stiffness = 320f),
        label = "tvDialogFieldScale"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (isFocused) androidx.compose.ui.text.font.FontWeight.Bold else null,
            color = if (isFocused) ImaxColors.Primary else ImaxColors.TextSecondary,
            modifier = Modifier.padding(start = 4.dp)
        )

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isFocused) Color.DarkGray else ImaxColors.TextTertiary
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer(scaleX = scale, scaleY = scale)
                .shadow(
                    elevation = if (isFocused) 16.dp else 0.dp,
                    shape = RoundedCornerShape(22.dp),
                    ambientColor = Color.Black,
                    spotColor = Color.Black
                )
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                .onFocusChanged { isFocused = it.isFocused },
            singleLine = true,
            visualTransformation = visualTransformation,
            shape = RoundedCornerShape(22.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.Transparent,
                focusedContainerColor = Color.White.copy(alpha = 0.98f),
                unfocusedContainerColor = ImaxColors.SurfaceVariant.copy(alpha = 0.5f),
                cursorColor = ImaxColors.Primary,
                focusedTextColor = Color.Black,
                unfocusedTextColor = ImaxColors.TextPrimary
            ),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next),
            // EXPLICIT override so typography doesn't force white text
            textStyle = MaterialTheme.typography.titleLarge.copy(
                color = if (isFocused) Color.Black else ImaxColors.TextPrimary
            )
        )
    }
}

@Composable
private fun TvTypeCard(
    modifier: Modifier = Modifier,
    type: PlaylistType,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    var isFocused by remember { mutableStateOf(false) }

    val icon = playlistTypeIcon(type)
    val title = playlistTypeLabel(type)
    val subtitle = when (type) {
        PlaylistType.M3U_URL -> "One playlist URL"
        PlaylistType.XTREAM_CODES -> "Server, username, password"
        PlaylistType.M3U_FILE -> "Local file path"
    }

    val isFocusedAndSelected = isFocused && isSelected
    val scale by animateFloatAsState(if (isFocused) 1.05f else 1f)
    val borderWidth by animateDpAsState(if (isFocused) 2.dp else if (isSelected) 1.dp else 0.dp)
    
    val bgColor by animateColorAsState(
        targetValue = when {
            isFocusedAndSelected -> Color.White
            isFocused -> Color.White.copy(alpha = 0.96f)
            isSelected -> ImaxColors.Primary.copy(alpha = 0.15f)
            else -> ImaxColors.SurfaceVariant.copy(alpha = 0.4f)
        }
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isFocused -> Color.White
            isSelected -> ImaxColors.Primary.copy(alpha = 0.5f)
            else -> Color.Transparent
        }
    )
    val contentColor by animateColorAsState(
        targetValue = if (isFocused) Color.Black else ImaxColors.TextPrimary
    )
    val secondaryContentColor by animateColorAsState(
        targetValue = if (isFocused) Color.DarkGray else ImaxColors.TextSecondary
    )
    val iconBgColor by animateColorAsState(
        targetValue = when {
            isFocused -> ImaxColors.Primary.copy(alpha = 0.12f)
            isSelected -> ImaxColors.Primary.copy(alpha = 0.25f)
            else -> ImaxColors.Surface
        }
    )
    val iconColor by animateColorAsState(
        targetValue = if (isFocused) ImaxColors.Primary else if (isSelected) ImaxColors.Primary else ImaxColors.TextSecondary
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                shape = RoundedCornerShape(24.dp)
                clip = true
            }
            .shadow(
                elevation = if (isFocused) 16.dp else 0.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = Color.Black,
                spotColor = Color.Black
            )
            .background(bgColor)
            .border(borderWidth, borderColor, RoundedCornerShape(24.dp))
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(iconBgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(28.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = contentColor,
                    fontWeight = if (isFocused || isSelected) androidx.compose.ui.text.font.FontWeight.Bold else null
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondaryContentColor
                )
            }
        }
    }
}

@Composable
private fun TvFocusableCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    isSelected: Boolean = false,
    content: @Composable (isFocused: Boolean) -> Unit
) {
    var hasFocus by remember { mutableStateOf(false) }
    val isFocusedAndSelected = hasFocus && isSelected
    val scale by animateFloatAsState(
        targetValue = when {
            isFocusedAndSelected -> 1.055f
            hasFocus -> 1.045f
            isSelected -> 1.012f
            else -> 1f
        },
        animationSpec = spring(stiffness = 320f),
        label = "tvFocusScale"
    )
    val borderWidth by animateDpAsState(
        targetValue = when {
            isFocusedAndSelected -> 4.dp
            hasFocus -> 3.5.dp
            isSelected -> 2.dp
            else -> 1.dp
        },
        animationSpec = spring(stiffness = 320f),
        label = "tvFocusableCardBorderWidth"
    )
    val backgroundColor by animateColorAsState(
        targetValue = when {
            isFocusedAndSelected -> Color(0xFF2C161D)
            hasFocus -> Color(0xFF1E1A2E)
            isSelected -> ImaxColors.Surface.copy(alpha = 0.96f)
            else -> ImaxColors.Surface
        },
        label = "tvFocusableCardBackground"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isFocusedAndSelected -> ImaxColors.Primary
            hasFocus -> ImaxColors.FocusBorder
            isSelected -> ImaxColors.Primary.copy(alpha = 0.6f)
            else -> ImaxColors.CardBorder
        },
        label = "tvFocusableCardBorderColor"
    )
    val focusGlowColor by animateColorAsState(
        targetValue = when {
            isFocusedAndSelected -> ImaxColors.FocusGlow
            hasFocus -> ImaxColors.FocusGlow
            else -> Color.Transparent
        },
        label = "tvFocusableCardGlowColor"
    )
    val indicatorWidth by animateDpAsState(
        targetValue = when {
            isFocusedAndSelected -> 12.dp
            hasFocus -> 10.dp
            isSelected -> 6.dp
            else -> 0.dp
        },
        animationSpec = spring(stiffness = 320f),
        label = "tvFocusableCardIndicatorWidth"
    )
    val trailingFocusPillColor by animateColorAsState(
        targetValue = when {
            onClick == null -> Color.Transparent
            isFocusedAndSelected -> ImaxColors.Primary.copy(alpha = 0.35f)
            hasFocus -> ImaxColors.Primary.copy(alpha = 0.25f)
            isSelected -> ImaxColors.Primary.copy(alpha = 0.15f)
            else -> Color.Transparent
        },
        label = "tvFocusableCardTrailingPill"
    )

    Box(
        modifier = modifier
            .onFocusChanged { hasFocus = it.hasFocus }
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick)
                else Modifier
            )
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .shadow(
                elevation = if (hasFocus) 26.dp else 0.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = if (hasFocus) focusGlowColor else ImaxColors.FocusGlow,
                spotColor = if (hasFocus) focusGlowColor else ImaxColors.FocusGlow
            )
            .clip(RoundedCornerShape(28.dp))
            .background(backgroundColor)
            .border(
                width = borderWidth,
                color = borderColor,
                shape = RoundedCornerShape(28.dp)
            )
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (indicatorWidth > 0.dp) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(indicatorWidth)
                        .height(68.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            when {
                                isFocusedAndSelected -> ImaxColors.Primary
                                hasFocus -> ImaxColors.PrimaryVariant
                                else -> ImaxColors.Primary.copy(alpha = 0.6f)
                            }
                        )
                )
            }
            if (trailingFocusPillColor != Color.Transparent) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(28.dp)
                        .height(28.dp)
                        .clip(CircleShape)
                        .background(trailingFocusPillColor)
                )
            }
        }
        content(hasFocus)
    }
}

@Composable
private fun TvActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isSecondary: Boolean = false,
    isDestructive: Boolean = false
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.04f else 1f,
        animationSpec = spring(stiffness = 320f),
        label = "tvButtonScale"
    )

    val backgroundColor = when {
        !enabled -> ImaxColors.SurfaceVariant.copy(alpha = 0.5f)
        isDestructive -> ImaxColors.Error.copy(alpha = if (isFocused) 0.6f else 0.18f)
        isSecondary -> if (isFocused) ImaxColors.SurfaceElevated else ImaxColors.SurfaceVariant
        else -> if (isFocused) Color.White else ImaxColors.SurfaceVariant.copy(alpha = 0.5f)
    }
    val borderColor = when {
        !enabled -> ImaxColors.CardBorder
        isDestructive && isFocused -> ImaxColors.Error
        isSecondary -> if (isFocused) ImaxColors.FocusBorder else ImaxColors.CardBorder
        isFocused -> ImaxColors.FocusBorder
        else -> Color.Transparent
    }
    val textColor = when {
        !enabled -> ImaxColors.TextTertiary
        isFocused && !isDestructive && !isSecondary -> Color.Black
        isFocused && isSecondary -> ImaxColors.TextPrimary
        else -> ImaxColors.TextPrimary
    }

    Box(
        modifier = modifier
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .shadow(
                elevation = if (isFocused && enabled) 16.dp else 0.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = if (isFocused) ImaxColors.FocusGlow else Color.Black,
                spotColor = if (isFocused) ImaxColors.FocusGlow else Color.Black
            )
            .background(backgroundColor, RoundedCornerShape(20.dp))
            .border(if (isFocused) 2.5.dp else 1.dp, borderColor, RoundedCornerShape(20.dp))
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(
                enabled = enabled,
                onClick = onClick,
                interactionSource = interactionSource,
                indication = null
            )
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isFocused) androidx.compose.ui.text.font.FontWeight.Bold else null,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TvInlineHint(
    text: String,
    isHighlighted: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (isHighlighted) ImaxColors.Primary.copy(alpha = 0.24f) else ImaxColors.Secondary.copy(alpha = 0.15f),
        border = if (isHighlighted) androidx.compose.foundation.BorderStroke(1.dp, ImaxColors.Primary) else null
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (isHighlighted) ImaxColors.Primary else ImaxColors.Secondary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun TvSyncingOverlay(message: String) {
    val overlayFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        overlayFocusRequester.requestFocusSafely("TV playlist sync overlay")
    }

    // A real dialog places the blocking state in its own focus window. Keeping this as an
    // in-tree overlay allowed the drawer's preview handler to see Menu before the overlay,
    // which could open navigation behind an active playlist sync.
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .focusRequester(overlayFocusRequester)
                .focusable()
                // Sync has no actionable controls. Consume both key phases so no remote key
                // leaks to the obscured drawer/content while the source is being updated.
                .onPreviewKeyEvent { true },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = ImaxColors.Surface
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CircularProgressIndicator(color = ImaxColors.Primary)
                    Text(
                        text = "Preparing playlist",
                        style = MaterialTheme.typography.headlineSmall,
                        color = ImaxColors.TextPrimary
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = ImaxColors.TextSecondary
                    )
                }
            }
        }
    }
}

private fun playlistTypeIcon(type: PlaylistType): ImageVector {
    return when (type) {
        PlaylistType.M3U_URL -> Icons.Filled.Link
        PlaylistType.M3U_FILE -> Icons.AutoMirrored.Filled.InsertDriveFile
        PlaylistType.XTREAM_CODES -> Icons.Filled.Dns
    }
}

private fun playlistTypeLabel(type: PlaylistType): String {
    return when (type) {
        PlaylistType.M3U_URL -> "M3U URL"
        PlaylistType.M3U_FILE -> "Local File"
        PlaylistType.XTREAM_CODES -> "Xtream / Portal"
    }
}

private fun playlistStats(playlist: Playlist): String {
    val stats = buildList {
        if (playlist.channelCount > 0) add("${playlist.channelCount} channels")
        if (playlist.movieCount > 0) add("${playlist.movieCount} movies")
        if (playlist.seriesCount > 0) add("${playlist.seriesCount} series")
    }
    return stats.ifEmpty { listOf("No synced content yet") }.joinToString("  •  ")
}

private fun providerHelperTitle(type: PlaylistType): String {
    return when (type) {
        PlaylistType.M3U_URL -> "Use one direct playlist link"
        PlaylistType.XTREAM_CODES -> "Use portal credentials"
        PlaylistType.M3U_FILE -> "Use a local playlist file"
    }
}

private fun providerHelperText(type: PlaylistType): String {
    return when (type) {
        PlaylistType.M3U_URL -> "Paste a direct M3U address. This is the fastest setup flow for TV remotes."
        PlaylistType.XTREAM_CODES -> "Enter server URL, username and password. Only the required fields are shown."
        PlaylistType.M3U_FILE -> "Use this only if the TV already has a local playlist file path you can access."
    }
}

private fun isDraftValid(
    name: String,
    type: PlaylistType,
    url: String,
    server: String,
    username: String,
    password: String
): Boolean {
    if (name.isBlank()) return false

    return when (type) {
        PlaylistType.M3U_URL,
        PlaylistType.M3U_FILE -> url.isNotBlank()

        PlaylistType.XTREAM_CODES -> server.isNotBlank() && username.isNotBlank() && password.isNotBlank()
    }
}

private fun isPositiveTestMessage(message: String?): Boolean {
    if (message == null) return false
    val normalized = message.lowercase()
    return "successful" in normalized || "ready" in normalized || "active" in normalized
}

private fun FocusRequester.requestFocusSafely(reason: String) {
    runCatching { requestFocus() }
        .onFailure { error ->
            Timber.tag(TV_ONBOARDING_LOG_TAG).w(error, "Unable to request focus for %s", reason)
        }
}

@Composable
private fun TvQrPairingCard(
    modifier: Modifier,
    onClick: () -> Unit
) {
    TvFocusableCard(
        modifier = modifier,
        onClick = onClick
    ) { isFocused ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 28.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(ImaxColors.Primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Link,
                    contentDescription = null,
                    tint = ImaxColors.Primary,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(modifier = Modifier.width(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "QR Kod ile Uzaktan Ekle",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ImaxColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "QR kodu telefonunuzla taratarak listenizi saniyeler içinde yükleyin.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = ImaxColors.TextSecondary
                )
            }
            TvInlineHint("OK ile başlat", isHighlighted = isFocused)
        }
    }
}

@Composable
private fun TvQrPairingDialog(
    pairingCode: String,
    pairingUrl: String,
    pairingWebBaseUrl: String,
    pairingStatus: String,
    errorMessage: String?,
    onDismiss: () -> Unit
) {
    val qrCode = remember(pairingUrl) { createPairingQrCode(pairingUrl) }

    val closeFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        closeFocusRequester.requestFocusSafely("TV QR pairing dialog close button")
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .widthIn(max = 880.dp),
            shape = RoundedCornerShape(32.dp),
            color = ImaxColors.Surface,
            border = androidx.compose.foundation.BorderStroke(
                width = 1.dp,
                color = ImaxColors.CardBorder.copy(alpha = 0.75f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(40.dp),
                verticalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                // Header
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Connected iMAX",
                        style = MaterialTheme.typography.displaySmall,
                        color = ImaxColors.TextPrimary
                    )
                    Text(
                        text = "Kumandayla uzun liste bilgilerini yazmadan telefonunuzdan güvenli bir eşleştirme oturumu açın.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = ImaxColors.TextSecondary
                    )
                }

                // Row containing QR and code details
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(36.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: QR Code Box
                    Box(
                        modifier = Modifier
                            .size(220.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(ImaxColors.SurfaceVariant)
                            .border(1.dp, ImaxColors.CardBorder, RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        qrCode?.let { bitmap ->
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Connected iMAX eşleştirme QR kodu",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp)
                            )
                        }
                    }

                    // Right: Code displays and status
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column {
                            Text(
                                text = "TV Eşleştirme Kodu",
                                style = MaterialTheme.typography.titleMedium,
                                color = ImaxColors.TextTertiary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = pairingCode,
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 42.sp,
                                    letterSpacing = 4.sp,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold
                                ),
                                color = ImaxColors.Primary
                            )
                        }

                        Column {
                            Text(
                                text = "Adres",
                                style = MaterialTheme.typography.titleMedium,
                                color = ImaxColors.TextTertiary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = pairingWebBaseUrl,
                                style = MaterialTheme.typography.bodyLarge,
                                color = ImaxColors.TextSecondary
                            )
                        }

                        // Connection Status panel
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = when (pairingStatus) {
                                "completed" -> ImaxColors.Success.copy(alpha = 0.12f)
                                "error" -> ImaxColors.Error.copy(alpha = 0.12f)
                                else -> ImaxColors.Secondary.copy(alpha = 0.12f)
                            },
                            border = androidx.compose.foundation.BorderStroke(
                                width = 1.dp,
                                color = when (pairingStatus) {
                                    "completed" -> ImaxColors.Success.copy(alpha = 0.4f)
                                    "error" -> ImaxColors.Error.copy(alpha = 0.4f)
                                    else -> ImaxColors.Secondary.copy(alpha = 0.4f)
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (pairingStatus == "pending" || pairingStatus == "completed") {
                                    CircularProgressIndicator(
                                        color = if (pairingStatus == "completed") ImaxColors.Success else ImaxColors.Secondary,
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                                Text(
                                    text = when (pairingStatus) {
                                        "completed" -> "Eşleşme başarılı! Listeniz TV'ye aktarılıyor..."
                                        "error" -> errorMessage ?: "Eşleşme sırasında bir hata oluştu."
                                        else -> "Oturum açık. Connected iMAX formundan listeyi TV'ye gönderin."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = when (pairingStatus) {
                                        "completed" -> ImaxColors.Success
                                        "error" -> ImaxColors.Error
                                        else -> ImaxColors.TextPrimary
                                    }
                                )
                            }
                        }
                    }
                }

                // Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TvActionButton(
                        text = "İptal Et / Kapat",
                        onClick = onDismiss,
                        modifier = Modifier
                            .width(220.dp)
                            .focusRequester(closeFocusRequester),
                        isSecondary = true
                    )
                }
            }
        }
    }
}

private fun createPairingQrCode(content: String, size: Int = 400): Bitmap? = runCatching {
    val hints = mapOf(
        EncodeHintType.MARGIN to 1,
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M
    )
    val matrix = MultiFormatWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
    val pixels = IntArray(size * size)
    for (y in 0 until size) {
        for (x in 0 until size) {
            pixels[y * size + x] = if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        }
    }
    Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
        setPixels(pixels, 0, size, 0, 0, size, size)
    }
}.getOrNull()
