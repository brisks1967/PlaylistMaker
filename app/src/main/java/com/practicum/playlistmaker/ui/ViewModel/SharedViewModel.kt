package com.practicum.playlistmaker.ui.ViewModel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.practicum.playlistmaker.domain.models.Track

class SharedViewModel : ViewModel() {
    private val _selectedTrack = MutableLiveData<Track?>()
    val selectedTrack: LiveData<Track?> = _selectedTrack

    fun setSelectedTrack(track: Track?) {
        _selectedTrack.value = track
    }

    fun clearSelectedTrack() {
        _selectedTrack.value = null
    }
}