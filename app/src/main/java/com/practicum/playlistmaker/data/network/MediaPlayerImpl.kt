package com.practicum.playlistmaker.data.network

import android.media.MediaPlayer
import android.util.Log
import com.practicum.playlistmaker.domain.api.InterfacePlayer
import com.practicum.playlistmaker.domain.api.PlayerCallback

class MediaPlayerImpl  : InterfacePlayer {
    private val mediaPlayer = MediaPlayer()
    private var callback: PlayerCallback? = null

    override fun setPlayerCallback(callback: PlayerCallback?) {
        this.callback = callback
    }

    override fun prepare(url: String) {
        Log.d("MediaPlayerImpl", ">>> prepare вызван для URL: $url")
        try {
            mediaPlayer.reset()
            Log.d("MediaPlayerImpl", "reset() выполнен")
            mediaPlayer.setDataSource(url)
            Log.d("MediaPlayerImpl", "setDataSource выполнен")
            mediaPlayer.setOnPreparedListener {
                Log.d("MediaPlayerImpl", "setOnPreparedListener сработал! Вызываем callback.onPrepared()")
                callback?.onPrepared() }

            mediaPlayer.setOnCompletionListener { callback?.onCompleted() }

            mediaPlayer.setOnErrorListener { _, what, extra ->
                Log.e("MediaPlayer", "MediaPlayer error: what=$what, extra=$extra")
                callback?.onError()
                false
            }
            Log.d("MediaPlayerImpl", "Вызываем prepareAsync()")
            mediaPlayer.prepareAsync()
        } catch (e: Exception) {
            callback?.onError()
        }
    }

    override fun play() {
        if (!mediaPlayer.isPlaying) mediaPlayer.start()
    }

    override fun pause() {
        if (mediaPlayer.isPlaying) mediaPlayer.pause()
    }

    override fun release() {
        mediaPlayer.release()
    }

    override fun stop() {
        mediaPlayer.stop()
    }

    override fun getProgress(): Long {
        return mediaPlayer.currentPosition.toLong()
    }

}