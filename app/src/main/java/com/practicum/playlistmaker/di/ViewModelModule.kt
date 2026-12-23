package com.practicum.playlistmaker.di

import com.practicum.playlistmaker.data.network.MediaPlayerImpl
import com.practicum.playlistmaker.data.network.TrackRepositoryImpl
import com.practicum.playlistmaker.domain.CurrentTrackRepository
import com.practicum.playlistmaker.domain.CurrentTrackRepositoryImpl
import com.practicum.playlistmaker.domain.api.InterfacePlayer
import com.practicum.playlistmaker.domain.api.TrackRepository
import com.practicum.playlistmaker.ui.ViewModel.AudioPlayerViewModel
import com.practicum.playlistmaker.ui.ViewModel.FavouritViewModel
import com.practicum.playlistmaker.ui.ViewModel.PlaylistViewModel
import com.practicum.playlistmaker.ui.ViewModel.SearchViewModel
import com.practicum.playlistmaker.ui.ViewModel.SettingsViewModel
import com.practicum.playlistmaker.ui.ViewModel.SharedViewModel
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val viewModelModule = module {
    // Регистрация SearchViewModel
    viewModel { SearchViewModel(get(), get()) }
    // Регистрация AudioPlayerViewModel
    viewModel { AudioPlayerViewModel(get<InterfacePlayer>()) }


    // Репозиторий для текущего трека (один экземпляр на все приложение)
    single<CurrentTrackRepository> { CurrentTrackRepositoryImpl() }
    single<TrackRepository> { TrackRepositoryImpl(get(), get(), get()) }


    //Регистрация реализации MediaPlayerImpl
    single<InterfacePlayer> { MediaPlayerImpl() }


    // Регистрация SettingsViewModel
    single { SettingsViewModel(get()) }

   // Регистрация Фрагментов
    viewModel { FavouritViewModel() }
    viewModel { PlaylistViewModel() }
}