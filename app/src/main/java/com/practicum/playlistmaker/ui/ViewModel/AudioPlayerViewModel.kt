package com.practicum.playlistmaker.ui.ViewModel


import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.practicum.playlistmaker.domain.api.InterfacePlayer
import com.practicum.playlistmaker.domain.models.Track
import kotlinx.coroutines.Job
import com.practicum.playlistmaker.domain.api.PlayerCallback
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay


class AudioPlayerViewModel( private val mediaPlayer: InterfacePlayer) : ViewModel() {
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
        // private var mediaPlayer: InterfacePlayer? = null

    fun setTrack(track: Track) {
        Log.d("AudioPlayerVM", "setTrack called for track: ${track.trackName}")
        Log.d("AudioPlayerVM", "Preview URL: ${track.previewUrl}")
        // Если трек уже установлен и совпадает, ничего не делаем
        val currentState = _state.value ?: return
        Log.d("AudioPlayerVM", "scurrentState: ${_state.value }")
        if (currentState.track?.trackId == track.trackId) {
            Log.d("AudioPlayerVM", "SKIP: Same track ID detected")
            // Трек тот же самый. Не сбрасываем позицию, не готовим заново.
            return
        }

        _state.value = _state.value?.copy(track = track)
        _trackData.value = track
        val url = track.previewUrl

        Log.d("SearchDebug", "Трек С ссылкой: ${track.trackName} -> $url")

        if (url.isNullOrBlank()) return
        Log.e("AudioPlayerVM", "No preview URL for track: ${track.trackName}")
        mediaPlayer.release()
  //      mediaPlayer = MediaPlayerImpl()

        mediaPlayer.setPlayerCallback(object : PlayerCallback {

            override fun onPrepared() {
                Log.d("AudioPlayerVM", "Player prepared for track: ${track.trackName}")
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
                Log.e("AudioPlayerVM", "Player error for track: ${track.trackName}")
                stopProgressTimer()
                _state.value = _state.value?.copy(
                    playerState = PlayerState.STATE_ERROR
                )

            }
        })
        mediaPlayer.prepare(url)
    }

    fun playbackControl() {
        val currentState = _state.value?.playerState ?: PlayerState.STATE_DEFAULT
        Log.d("AudioPlayerVM", "playbackControl: current state = $currentState")
        when (currentState) {
            PlayerState.STATE_PLAYING -> {
                mediaPlayer.pause()
                _state.value = _state.value?.copy(playerState = PlayerState.STATE_PAUSED)
                stopProgressTimer()
            }

            PlayerState.STATE_PREPARED, PlayerState.STATE_PAUSED -> {
                mediaPlayer.play()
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


       //     mediaPlayer?.play()
        //    startProgressTimer()

            mediaPlayer.pause()
            _state.value = _state.value?.copy(playerState = PlayerState.STATE_PAUSED)
            stopProgressTimer()
        }
    }

    override fun onCleared() {
        Log.d("AudioPlayerVM", "onCleared called — cleaning up resources")
        progressJob?.cancel()    // Отменяем корутину таймера
        mediaPlayer.release()  // Освобождаем плеер

    }

}



