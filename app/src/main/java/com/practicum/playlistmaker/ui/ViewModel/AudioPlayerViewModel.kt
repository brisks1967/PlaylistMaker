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

        clearCallbacks()

        _state.value = _state.value?.copy(track = track)
        _trackData.value = track
        val url = track.previewUrl

        if (url.isNullOrBlank()) {

            return
        }

  //      mediaPlayer = MediaPlayerImpl()


        // Сбрасываем состояние перед новой подготовкой
        _state.value = _state.value?.copy(
            playerState = PlayerState.STATE_DEFAULT,
            currentPositionMs = 0L
        )

        mediaPlayer.setPlayerCallback(object : PlayerCallback {

            override fun onPrepared() {

                mediaPlayer.play()
                _state.value = _state.value?.copy(
                    playerState = PlayerState.STATE_PLAYING,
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
        mediaPlayer.prepare(url)
    }

    fun playbackControl() {
        val currentState = _state.value?.playerState ?: PlayerState.STATE_DEFAULT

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

            PlayerState.STATE_DEFAULT -> {
                // Если трек установлен, готовим и запускаем
                val track = _trackData.value
                if (track != null && track.previewUrl != null) {
                    // Проверяем, не подготовлен ли уже плеер
                    if (_state.value?.playerState != PlayerState.STATE_PREPARED) {
                        mediaPlayer.prepare(track.previewUrl)
                        mediaPlayer.play()
                        _state.value = _state.value?.copy(
                            playerState = PlayerState.STATE_PLAYING,
                            currentPositionMs = 0L
                        )
                        startProgressTimer()
                    } else {
                        // Если уже подготовлен — просто запускаем
                        mediaPlayer.play()
                        _state.value = _state.value?.copy(playerState = PlayerState.STATE_PLAYING)
                    }
                } else {
                    Log.w("AudioPlayerVM", "Cannot play: no track or URL")
                }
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

        progressJob?.cancel()    // Отменяем корутину таймера


    }
    private fun clearCallbacks() {
        mediaPlayer.setPlayerCallback(null) // Снимаем все колбэки
    }
}



