package com.breno2840.radio

import android.app.Application
import android.content.ComponentName
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class RadioUiState(
    val currentStationId: String? = null,
    val isPlaying: Boolean = false,
)

class RadioViewModel(application: Application) : AndroidViewModel(application) {
    private var controller: MediaController? = null
    private val _uiState = MutableStateFlow(RadioUiState())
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
        val token = SessionToken(application, ComponentName(application, RadioPlaybackService::class.java))
        val future = MediaController.Builder(application, token).buildAsync()
        future.addListener(
            {
                val newController = future.get()
                newController.addListener(playerListener)
                controller = newController
                _uiState.update {
                    it.copy(
                        currentStationId = newController.currentMediaItem?.mediaId,
                        isPlaying = newController.isPlaying,
                    )
                }
            },
            ContextCompat.getMainExecutor(application),
        )
    }

    fun toggle(station: RadioStation) {
        val player = controller ?: return
        if (_uiState.value.currentStationId == station.id && player.isPlaying) {
            player.pause()
            return
        }
        val mediaItem = MediaItem.Builder()
            .setMediaId(station.id)
            .setUri(FAKE_STREAM_URI)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(station.name)
                    .setArtist(station.genre)
                    .build(),
            )
            .build()
        player.setMediaItem(mediaItem)
        player.prepare()
        player.play()
    }

    override fun onCleared() {
        controller?.release()
        controller = null
        super.onCleared()
    }

    private companion object {
        const val FAKE_STREAM_URI = "asset:///silence.wav"
    }
}
