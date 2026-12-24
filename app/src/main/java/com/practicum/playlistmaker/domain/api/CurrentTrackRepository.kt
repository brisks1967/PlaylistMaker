package com.practicum.playlistmaker.domain.api

import com.practicum.playlistmaker.domain.models.Track

interface CurrentTrackRepository{
    fun setCurrentTrack(track: Track)
    fun getCurrentTrack(): Track?
    fun clearCurrentTrack()
}