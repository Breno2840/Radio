package com.breno2840.radio

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class RadioUiState(
    val stations: List<RadioStation> = emptyList(),
    val currentStationId: String? = null,
    val isPlaying: Boolean = false,
    val connectionStatus: String? = null,
    val connectionAttempt: Int = 0,
    val isLoading: Boolean = true,
    val usingCache: Boolean = false,
    val error: String? = null,
    val theme: String = "dynamic",
    val accessibilityMode: Boolean = false,
    val batteryOptimizationIgnored: Boolean = false,
)

class RadioViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val repository = RadioCatalogRepository(application)
    private val preferences = application.getSharedPreferences("radio_preferences", 0)
    private var controller: MediaController? = null
    private var pendingStation: RadioStation? = null
    private var retryJob: Job? = null
    private val _uiState = MutableStateFlow(RadioUiState(theme = preferences.getString("theme", "dynamic") ?: "dynamic", accessibilityMode = preferences.getBoolean("accessibility_mode", false)))
    val uiState: StateFlow<RadioUiState> = _uiState.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.update {
                it.copy(
                    isPlaying = isPlaying,
                    connectionStatus = if (isPlaying) "online"
                        else if (it.connectionStatus == "online") null else it.connectionStatus,
                    connectionAttempt = if (isPlaying) 0 else it.connectionAttempt,
                )
            }
        }
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            retryJob?.cancel()
            _uiState.update {
                it.copy(
                    currentStationId = mediaItem?.mediaId,
                    connectionStatus = if (mediaItem != null) "connecting" else null,
                    connectionAttempt = 0,
                    isPlaying = false,
                )
            }
        }
        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_BUFFERING -> {
                    _uiState.update { it.copy(connectionStatus = "connecting", isPlaying = false) }
                }
                Player.STATE_READY -> {
                    retryJob?.cancel()
                    if (controller?.isPlaying == true) {
                        _uiState.update { it.copy(connectionStatus = "online", connectionAttempt = 0) }
                    }
                }
            }
        }
        override fun onPlayerError(error: PlaybackException) {
            retryJob?.cancel()
            retryJob = viewModelScope.launch {
                val attempt = _uiState.value.connectionAttempt.coerceAtLeast(1)
                if (attempt < 3) {
                    _uiState.update { it.copy(connectionStatus = "connecting") }
                    delay(1500)
                    val player = controller ?: return@launch
                    if (_uiState.value.currentStationId != null) {
                        _uiState.update { it.copy(connectionAttempt = attempt + 1) }
                        player.prepare()
                        player.play()
                    }
                } else {
                    val connectivity = app.getSystemService(ConnectivityManager::class.java)
                    val network = connectivity?.activeNetwork
                    val capabilities = connectivity?.getNetworkCapabilities(network)
                    val hasInternet = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
                        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                    _uiState.update {
                        it.copy(connectionStatus = if (hasInternet) "station_unavailable" else "no_internet")
                    }
                }
            }
        }
    }

    init {
        refresh()
        refreshBatteryOptimizationStatus()
        val token = SessionToken(application, ComponentName(application, RadioPlaybackService::class.java))
        val future = MediaController.Builder(application, token).buildAsync()
        future.addListener({
            runCatching { future.get() }.onSuccess { newController ->
                newController.addListener(playerListener)
                controller = newController
                _uiState.update {
                    it.copy(currentStationId = newController.currentMediaItem?.mediaId, isPlaying = newController.isPlaying)
                }
                pendingStation?.let { station ->
                    pendingStation = null
                    startStation(newController, station)
                }
            }
        }, ContextCompat.getMainExecutor(application))
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching { repository.load() }
                .onSuccess { list ->
                    val cached = app.getSharedPreferences("radio_catalog", 0).getString("catalog_json", null) != null
                    _uiState.update { it.copy(stations = list, isLoading = false, usingCache = cached) }
                }
                .onFailure { _uiState.update { it.copy(isLoading = false, error = "Não foi possível carregar as rádios. Verifique sua conexão.") } }
        }
    }

    fun toggle(station: RadioStation) {
        val player = controller
        if (player == null) {
            if (pendingStation?.id == station.id) {
                pendingStation = null
                _uiState.update {
                    it.copy(currentStationId = null, isPlaying = false, connectionStatus = null, connectionAttempt = 0)
                }
            } else {
                pendingStation = station
                _uiState.update {
                    it.copy(currentStationId = station.id, isPlaying = false, connectionStatus = "connecting", connectionAttempt = 1)
                }
            }
            return
        }

        retryJob?.cancel()
        if (_uiState.value.currentStationId == station.id) {
            val isConnecting = _uiState.value.connectionStatus == "connecting" ||
                player.playbackState == Player.STATE_BUFFERING
            if (player.isPlaying || isConnecting) {
                player.stop()
                player.clearMediaItems()
                _uiState.update {
                    it.copy(currentStationId = null, isPlaying = false, connectionStatus = null, connectionAttempt = 0)
                }
            } else if (player.currentMediaItem != null) {
                _uiState.update { it.copy(connectionStatus = "connecting", connectionAttempt = 1) }
                player.play()
            } else {
                startStation(player, station)
            }
            return
        }

        startStation(player, station)
    }

    private fun startStation(player: MediaController, station: RadioStation) {
        retryJob?.cancel()
        _uiState.update {
            it.copy(
                currentStationId = station.id,
                isPlaying = false,
                connectionStatus = "connecting",
                connectionAttempt = 1,
            )
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(station.name)
            .setArtist(station.description)
            .setArtworkUri(Uri.parse(station.coverUrl))
            .build()
        val item = MediaItem.Builder()
            .setMediaId(station.id)
            .setUri(station.streamUrl)
            .setMediaMetadata(metadata)
            .build()
        player.setMediaItem(item)
        player.prepare()
        player.play()
    }

    fun refreshBatteryOptimizationStatus() {
        val powerManager = app.getSystemService(PowerManager::class.java)
        val ignored = powerManager?.isIgnoringBatteryOptimizations(app.packageName) == true
        _uiState.update { it.copy(batteryOptimizationIgnored = ignored) }
    }

    fun setTheme(theme: String) {
        preferences.edit().putString("theme", theme).apply()
        _uiState.update { it.copy(theme = theme) }
    }

    fun setAccessibilityMode(enabled: Boolean) {
        preferences.edit().putBoolean("accessibility_mode", enabled).apply()
        _uiState.update { it.copy(accessibilityMode = enabled) }
    }

    override fun onCleared() {
        retryJob?.cancel()
        controller?.removeListener(playerListener)
        controller?.release()
        controller = null
        super.onCleared()
    }
}
