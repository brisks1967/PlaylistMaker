package com.practicum.playlistmaker.data.repository

import com.practicum.playlistmaker.domain.api.CurrentTrackRepository
import com.practicum.playlistmaker.domain.models.Track

class CurrentTrackRepositoryImpl : CurrentTrackRepository {
    private var _currentTrack: Track? = null


    override fun setCurrentTrack(track: Track) {
        _currentTrack = track
    }
    override fun getCurrentTrack(): Track? = _currentTrack

    override fun clearCurrentTrack() {
        _currentTrack = null
    }
}