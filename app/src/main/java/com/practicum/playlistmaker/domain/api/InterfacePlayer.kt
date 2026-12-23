package com.practicum.playlistmaker.domain.api

import com.practicum.playlistmaker.data.network.MediaPlayerImpl

interface InterfacePlayer {
    fun prepare(url: String)
    fun play()
    fun stop()
    fun pause()
    fun getProgress(): Long // Текущее время в мс
    fun release()
    fun setPlayerCallback(callback: PlayerCallback?) // Для уведомлений
}

interface PlayerCallback {
    fun onPrepared()
    fun onCompleted()
    fun onError()
}

