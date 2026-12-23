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
    private val _currentTrack = MutableLiveData<Track?>()
    val currentTrack: LiveData<Track?> = _currentTrack

    private var progressJob: Job? = null
        // private var mediaPlayer: InterfacePlayer? = null

    fun setTrack(track: Track) {
        Log.d("AudioPlayerVM", ">>> setTrack вызван для трека: ${track.trackName}")
        clearCallbacks()

        _state.value = _state.value?.copy(track = track)
        _trackData.value = track
        val url = track.previewUrl

        if (url.isNullOrBlank()) {
            Log.e("AudioPlayerVM", "Нет URL для трека!")
            _state.value = _state.value?.copy(playerState = PlayerState.STATE_ERROR)
            return
        }

  //      mediaPlayer = MediaPlayerImpl()


        // Сбрасываем состояние перед новой подготовкой
        _state.value = _state.value?.copy(
            playerState = PlayerState.STATE_DEFAULT,
            currentPositionMs = 0L
        )
        Log.d("AudioPlayerVM", "Подготовка плеера для URL: $url")
        mediaPlayer.setPlayerCallback(object : PlayerCallback {

            override fun onPrepared() {
                Log.d("AudioPlayerVM", "Плеер готов! Ждем нажатия кнопки.")

                val currentTrack = _trackData.value
                if (currentTrack == null) {
                    Log.e("AudioPlayerVM", "Трек равен null! Не можем обновить состояние.")
                    return
                }
                Log.d(
                    "AudioPlayerVM",
                    "ДО обновления: playerState=${_state.value}, track!=null=${currentTrack  != null}"
                )
    //                 _state.value = _state.value?.copy(
     //               playerState = PlayerState.STATE_PREPARED,
     //               currentPositionMs = 0L,
     //               track = currentTrack
      //                )

                _state.postValue(PlayerUiState(
                    playerState = PlayerState.STATE_PREPARED,
                    currentPositionMs = 0L,
                    track = currentTrack))

                // Лог после обновления — проверяем, что состояние изменилось
                val newState = _state.value
                Log.d(
                    "AudioPlayerVM",
                    "ПОСЛЕ обновления: playerState=${newState?.playerState}, track!=null=${newState?.track != null}"
                )
            }

            override fun onCompleted() {
                Log.d("AudioPlayerVM", ">>> onCompleted СРАБОТАЛ!")
                stopProgressTimer()

         //       _state.value = _state.value?.copy(
         //           playerState = PlayerState.STATE_PREPARED,
          //          currentPositionMs = 0L
          //      )

                _state.postValue(PlayerUiState(
                    playerState = PlayerState.STATE_PREPARED,
                    currentPositionMs = 0L,
                    track = track))
            }

            override fun onError() {
                Log.e("AudioPlayerVM", ">>> onError СРАБОТАЛ! Ошибка плеера.")
                stopProgressTimer()

                _state.postValue(PlayerUiState(
                    playerState = PlayerState.STATE_ERROR,
                    currentPositionMs = 0L,
                    track = track))

            }
        })
        mediaPlayer.prepare(url)
        Log.d("AudioPlayerVM", "Вызван mediaPlayer.prepare($url)")
    }

    fun playbackControl() {
        val currentState = _state.value?.playerState ?: PlayerState.STATE_DEFAULT
        Log.d("AudioPlayerVM", "playbackControl вызван. Текущее состояние: $currentState")
        when (currentState) {

            PlayerState.STATE_PREPARED -> {
                Log.d("AudioPlayerVM", "PlayerState. Текущее состояние: $currentState")
                val trackToPlay = _currentTrack.value
                if (trackToPlay != null) {
                        _state.value = PlayerUiState(
                        playerState = PlayerState.STATE_PLAYING,
                        currentPositionMs = 0L,
                        track = trackToPlay
                    )
                }
            }


            PlayerState.STATE_PLAYING -> {
                Log.d("AudioPlayerVM", "PlayerState. Текущее состояние: $currentState")
                mediaPlayer.pause()
                _state.value = _state.value?.copy(playerState = PlayerState.STATE_PAUSED)
                stopProgressTimer()
            }

            PlayerState.STATE_PREPARED, PlayerState.STATE_PAUSED -> {
                Log.d("AudioPlayerVM", "Запуск воспроизведения по клику пользователя")
                Log.d("AudioPlayerVM", "PlayerState. Текущее состояние: $currentState")
                mediaPlayer.play()
                _state.value = _state.value?.copy(playerState = PlayerState.STATE_PLAYING)
                startProgressTimer()
            }

            PlayerState.STATE_DEFAULT -> {
                Log.d("AudioPlayerVM", "PlayerState. Текущее состояние: $currentState")
                    Log.w("AudioPlayerVM", "Cannot play: no track or URL")
                }
            else -> {}
        }
    }

    private fun startProgressTimer() {
        progressJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                val currentState =
                    _state.value ?: continue // Если состояние не загружено — пропускаем

                if (currentState.playerState == PlayerState.STATE_PLAYING) {
                    val progress = mediaPlayer.getProgress()
                    _state.value = _state.value?.copy(currentPositionMs = progress)
                } else {
                    break // Если не PLAYING — выходим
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
            mediaPlayer.pause()
            _state.value = _state.value?.copy(playerState = PlayerState.STATE_PAUSED)
            stopProgressTimer()
        }
    }

    override fun onCleared() {
        super.onCleared()
        progressJob?.cancel()    // Отменяем корутину таймера


    }
    private fun clearCallbacks() {
        Log.d("AudioPlayerVM", "clearCallbacks: Снимаем старые колбэки")
        mediaPlayer.setPlayerCallback(null) // Снимаем все колбэки
    }

    fun prepareTrack(track: Track) {
        _currentTrack.value = track
        _state.postValue( PlayerUiState(
            playerState = PlayerState.STATE_PREPARED,
            currentPositionMs = 0L,
            track = track
        ))
    }
}



