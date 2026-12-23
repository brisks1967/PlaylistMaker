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


class AudioPlayerViewModel(private val mediaPlayer: InterfacePlayer) : ViewModel() {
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

    fun setTrack(track: Track) {
        Log.d("AudioPlayerVM", ">>> setTrack вызван для трека: ${track.trackName}")
        clearCallbacks()

        _trackData.value = track

        val currentPos = mediaPlayer.getProgress() // Получаем текущую позицию из плеера


        val isPreviouslyPlayingOrPaused = _state.value?.playerState in listOf(
            PlayerState.STATE_PLAYING,
            PlayerState.STATE_PAUSED
        )
        // Не сбрасываем позицию, если плеер играл
        val newState = if (isPreviouslyPlayingOrPaused ) {
            PlayerUiState(
                playerState = PlayerState.STATE_PREPARED,
                currentPositionMs = currentPos,
                track = track
            )
        } else {
            PlayerUiState(
                playerState = PlayerState.STATE_DEFAULT,
                currentPositionMs = currentPos,
                track = track
            )
        }
        _state.postValue(newState)
        val url = track.previewUrl

        if (url.isNullOrBlank()) {
            Log.e("AudioPlayerVM", "Нет URL для трека!")
            _state.value = _state.value?.copy(playerState = PlayerState.STATE_ERROR)
            return
        }

        Log.d("AudioPlayerVM", "Подготовка плеера для URL: $url")
        mediaPlayer.setPlayerCallback(object : PlayerCallback {

            override fun onPrepared() {
                Log.d("AudioPlayerVM", "Плеер готов! Ждем нажатия кнопки.")

                val currentTrackFresh = _state.value?.track
                if (currentTrackFresh == null) {
                    Log.e("AudioPlayerVM", "Трек равен null! Не можем обновить состояние.")
                    return
                }
                Log.d(
                    "AudioPlayerVM",
                    "ДО обновления: playerState=${_state.value}, track!=null=${currentTrackFresh != null}"
                )
                //Получаем позицию  из плеера
                val currentProgress = mediaPlayer.getProgress()
                Log.d("AudioPlayerVM", ">>> onPrepared: Позиция плеера прямо сейчас: $currentProgress мс")

                _state.postValue(
                    PlayerUiState(
                        playerState = PlayerState.STATE_PREPARED,
                        currentPositionMs = currentPos, // <--- СОХРАНЯЕМ ПОЗИЦИЮ
                        track = currentTrackFresh
                    )
                )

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
                _state.postValue(
                    PlayerUiState(
                        playerState = PlayerState.STATE_PREPARED,
                        currentPositionMs = 0L,
                        track = _state.value?.track
                    )
                )
            }

            override fun onError() {
                Log.e("AudioPlayerVM", ">>> onError СРАБОТАЛ! Ошибка плеера.")
                stopProgressTimer()

                _state.postValue(
                    PlayerUiState(
                        playerState = PlayerState.STATE_ERROR,
                        currentPositionMs = _state.value?.currentPositionMs ?: 0L,
                        track = _state.value?.track
                    )
                )

            }
        })
        mediaPlayer.prepare(url)
        Log.d("AudioPlayerVM", "Вызван mediaPlayer.prepare($url)")
    }

    fun playbackControl() {
        val currentState = _state.value?.playerState ?: PlayerState.STATE_DEFAULT
        Log.d("AudioPlayerVM", "playbackControl вызван. Текущее состояние: $currentState")
        when (currentState) {

            PlayerState.STATE_PLAYING -> {
                Log.d("AudioPlayerVM", "PlayerState. Текущее состояние: $currentState")
                mediaPlayer.pause()
                val currentPositiontest = _state.value?.currentPositionMs
                Log.d("AudioPlayerVM", ">>> ПАУЗА: сохраняем позицию ${currentPositiontest} мс")
                _state.value = _state.value?.copy(playerState = PlayerState.STATE_PAUSED)
                stopProgressTimer()
            }

            PlayerState.STATE_PREPARED, PlayerState.STATE_PAUSED -> {
                Log.d("AudioPlayerVM", "Запуск воспроизведения по клику пользователя")
                Log.d("AudioPlayerVM", "PlayerState. Текущее состояние: $currentState")
                mediaPlayer.play()

                val savedPosition = _state.value?.currentPositionMs ?: 0L
                Log.d("AudioPlayerVM", ">>> Восстанавливаем позицию из памяти: $savedPosition мс")
                _state.postValue(
                    PlayerUiState(
                        playerState = PlayerState.STATE_PLAYING,
                        currentPositionMs = savedPosition,
                        track = _state.value?.track
                    ))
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
        val currentState = _state.value
        if (currentState?.playerState == PlayerState.STATE_PLAYING) {
            mediaPlayer.pause()
            Log.d(
                "AudioPlayerVM",
                ">>> Пауза при скрытии экрана. Позиция: ${currentState.currentPositionMs}"
            )

            // Сохраняем состояние PAUSED с ТЕКУЩЕЙ позицией
            _state.postValue(
                PlayerUiState(
                    playerState = PlayerState.STATE_PAUSED,
                    currentPositionMs = currentState.currentPositionMs, // <--- НЕ СБРАСЫВАЕМ В 0
                    track = currentState.track
                )
            )
            stopProgressTimer()
        }
    }

    override fun onCleared() {
        super.onCleared()
        progressJob?.cancel()    // Отменяем корутину таймера
        clearCallbacks()
    }

    private fun clearCallbacks() {
        Log.d("AudioPlayerVM", "clearCallbacks: Снимаем старые колбэки")
        mediaPlayer.setPlayerCallback(null) // Снимаем все колбэки
    }
}



