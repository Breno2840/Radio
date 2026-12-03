package com.breno2840.radio

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RadioUiState(
    val stations: List<RadioStation> = emptyList(),
    val currentStationId: String? = null,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = true,
    val usingCache: Boolean = false,
    val error: String? = null,
    val theme: String = "dynamic",
    val batteryOptimizationIgnored: Boolean = false,
)

class RadioViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val repository = RadioCatalogRepository(application)
    private val preferences = application.getSharedPreferences("radio_preferences", 0)
    private var controller: MediaController? = null
    private val _uiState = MutableStateFlow(RadioUiState(theme = preferences.getString("theme", "dynamic") ?: "dynamic"))
    val uiState: StateFlow<RadioUiState> = _uiState.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.update { it.copy(isPlaying = isPlaying) }
        }
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            _uiState.update { it.copy(currentStationId = mediaItem?.mediaId) }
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
        val player = controller ?: return
        if (_uiState.value.currentStationId == station.id && player.isPlaying) {
            player.pause()
            return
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

    override fun onCleared() {
        controller?.removeListener(playerListener)
        controller?.release()
        controller = null
        super.onCleared()
    }
}
