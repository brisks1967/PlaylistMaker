package com.practicum.playlistmaker.ui.ViewModel


import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.practicum.playlistmaker.domain.api.CurrentTrackRepository
import com.practicum.playlistmaker.domain.api.InterfacePlayer
import com.practicum.playlistmaker.domain.models.Track
import kotlinx.coroutines.Job
import com.practicum.playlistmaker.domain.api.PlayerCallback
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay


class AudioPlayerViewModel(
    private val mediaPlayer: InterfacePlayer,
    private val currentTrackRepository: CurrentTrackRepository
) : ViewModel() {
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

        _trackData.value = track

        _state.value = _state.value?.copy(track = track)
        _trackData.value = track

        val currentPosInState = _state.value?.currentPositionMs ?: 0L

        val isPreviouslyPlayingOrPaused = _state.value?.playerState in listOf(
            PlayerState.STATE_PLAYING,
            PlayerState.STATE_PAUSED,
            PlayerState.STATE_PREPARED
        )
        // Не сбрасываем позицию, если плеер играл
        val newState = if (isPreviouslyPlayingOrPaused) {

            PlayerUiState(
                playerState = PlayerState.STATE_PREPARED,
                currentPositionMs = currentPosInState,
                track = track
            )
        } else {

            PlayerUiState(
                playerState = PlayerState.STATE_DEFAULT,
                currentPositionMs = 0L, // ← Явно сбрасываем в 0
                track = track
            )
        }
        _state.postValue(newState)

        val url = track.previewUrl

        if (url.isNullOrBlank()) {

            _state.value = _state.value?.copy(playerState = PlayerState.STATE_ERROR)
            return
        }


        mediaPlayer.setPlayerCallback(object : PlayerCallback {
            override fun onPrepared() {

                val currentTrackFresh = _state.value?.track
                if (currentTrackFresh == null) {
                    return
                }

                //Получаем позицию  из плеера
                val currentProgress = _state.value?.currentPositionMs ?: 0L

                _state.postValue(
                    PlayerUiState(
                        playerState = PlayerState.STATE_PREPARED,
                        currentPositionMs = currentProgress,
                        track = currentTrackFresh
                    )
                )
            }

            override fun onCompleted() {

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

                val savedPosition = _state.value?.currentPositionMs ?: 0L

                if (savedPosition > 0) {
                    mediaPlayer.seekTo(savedPosition)
                }

                mediaPlayer.play()
                _state.postValue(
                    PlayerUiState(
                        playerState = PlayerState.STATE_PLAYING,
                        currentPositionMs = savedPosition,
                        track = _state.value?.track
                    )
                )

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

        mediaPlayer.setPlayerCallback(null) // Снимаем все колбэки
    }

    fun onTrackSelected(track: Track) {
        currentTrackRepository.setCurrentTrack(track) // сохраняем в репозиторий
        setTrack(track) // запускаем логику воспроизведения
    }

    fun getCurrentTrack(): Track? {
        // Просто делегируем вызов репозиторию
        return currentTrackRepository.getCurrentTrack()
    }
}



