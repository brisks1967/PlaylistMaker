package com.practicum.playlistmaker.ui.ViewModel


import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.practicum.playlistmaker.data.network.MediaPlayerImpl
import com.practicum.playlistmaker.domain.api.InterfacePlayer
import com.practicum.playlistmaker.domain.models.Track
import kotlinx.coroutines.Job
import com.practicum.playlistmaker.domain.api.PlayerCallback
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay


class AudioPlayerViewModel() : ViewModel() {
    // организация подписки
    private val _state = MutableLiveData<PlayerUiState>(
        PlayerUiState(
            playerState = PlayerState.STATE_DEFAULT,
            currentPositionMs = 0L,
            track = null
        )
    )
    val statePlayer: LiveData<PlayerUiState> get() = _state


    private val _trackData = MutableLiveData<Track>()
    val trackData: LiveData<Track> = _trackData

    private var progressJob: Job? = null
    private var mediaPlayer: InterfacePlayer? = null

    fun setTrack(track: Track) {
        Log.d("AudioPlayerVM", "setTrack called for track: ${track.trackName}")
        // Если трек уже установлен и совпадает, ничего не делаем
        val currentState = _state.value ?: return
        if (currentState.track?.trackId == track.trackId) {
            // Трек тот же самый. Не сбрасываем позицию, не готовим заново.
            return
        }

        _state.value = _state.value?.copy(track = track)
        _trackData.value = track
        val url = track.previewUrl


        if (url.isNullOrBlank()) return

        mediaPlayer?.release()
        mediaPlayer = MediaPlayerImpl()

        mediaPlayer?.setPlayerCallback(object : PlayerCallback {

            override fun onPrepared() {
                _state.value = _state.value?.copy(
                    playerState = PlayerState.STATE_PREPARED,
                    currentPositionMs = 0L
                )
  //              mediaPlayer?.play()
    //            _state.value = _state.value?.copy(playerState = PlayerState.STATE_PLAYING)
                startProgressTimer()
            }

            override fun onCompleted() {
                stopProgressTimer()
                _state.value = _state.value?.copy(
                    playerState = PlayerState.STATE_PREPARED,
                    currentPositionMs = 0L
                )
            }

            override fun onError() {
                stopProgressTimer()
                _state.value = _state.value?.copy(
                    playerState = PlayerState.STATE_ERROR
                )
            }
        })
        mediaPlayer?.prepare(url)
    }

    fun playbackControl() {
        val currentState = _state.value?.playerState ?: PlayerState.STATE_DEFAULT
        Log.d("AudioPlayerVM", "playbackControl: current state = $currentState")
        when (currentState) {
            PlayerState.STATE_PLAYING -> {
                mediaPlayer?.pause()
                _state.value = _state.value?.copy(playerState = PlayerState.STATE_PAUSED)
                stopProgressTimer()
            }

            PlayerState.STATE_PREPARED, PlayerState.STATE_PAUSED -> {
                mediaPlayer?.play()
                _state.value = _state.value?.copy(playerState = PlayerState.STATE_PLAYING)
                startProgressTimer()
            }

            else -> {}
        }
    }

    private fun startProgressTimer() {
        progressJob = viewModelScope.launch {
            while (true) {
                val currentState =
                    _state.value ?: continue // Если состояние не загружено — пропускаем

                when (currentState.playerState) {
                    PlayerState.STATE_PLAYING -> {
                        val progress = mediaPlayer?.getProgress() ?: 0L
                        _state.value = _state.value?.copy(currentPositionMs = progress)
                        delay(1000)
                    }

                    else -> break // Выходим из цикла, если плеер не играет
                }
            }
        }
    }

    private fun stopProgressTimer() {
        progressJob?.cancel()
        progressJob = null
    }

    fun pauseOnScreenHide() {
        if (_state.value?.playerState == PlayerState.STATE_PLAYING) {
            mediaPlayer?.pause()
            _state.value = _state.value?.copy(playerState = PlayerState.STATE_PAUSED)
            stopProgressTimer()
        }
    }

    override fun onCleared() {
        Log.d("AudioPlayerVM", "onCleared called — cleaning up resources")
        progressJob?.cancel()    // Отменяем корутину таймера
        mediaPlayer?.release()  // Освобождаем плеер

    }

    fun resumePlayback() {
        val currentState = _state.value ?: return

        when (currentState.playerState) {
            PlayerState.STATE_PLAYING -> {
                // Плеер играл — пытаемся восстановить воспроизведение
                _state.value = currentState.copy(playerState = PlayerState.STATE_PLAYING)
                mediaPlayer?.play()
                startProgressTimer()
                Log.d("AudioPlayerVM", "Resuming playback from STATE_PLAYING")
            }

            PlayerState.STATE_PAUSED -> {
                // Плеер на паузе — оставляем как есть
                Log.d("AudioPlayerVM", "Player was paused — keeping state")
                // Ничего не делаем: состояние уже корректное
            }

            PlayerState.STATE_PREPARED -> {
                // Плеер готов, но не играет — запускаем
                _state.value = currentState.copy(playerState = PlayerState.STATE_PLAYING)

                startProgressTimer()
                Log.d("AudioPlayerVM", "Starting playback from STATE_PREPARED")
            }

            else -> {
                Log.d(
                    "AudioPlayerVM",
                    "Cannot resume playback: state = ${currentState.playerState}"
                )
            }
        }
    }
}



