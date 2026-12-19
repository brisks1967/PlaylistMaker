package com.practicum.playlistmaker.di

import com.practicum.playlistmaker.data.network.MediaPlayerImpl
import com.practicum.playlistmaker.domain.api.InterfacePlayer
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
     // Общая ViewModel для SearchFragment и AudioFragment
    //viewModel { SharedViewModel() }


    //Регистрация реализации MediaPlayerImpl
    single<InterfacePlayer> { MediaPlayerImpl() }



    // Регистрация SettingsViewModel
    single { SettingsViewModel(get()) }

   // Регистрация Фрагментов
    viewModel { FavouritViewModel() }
    viewModel { PlaylistViewModel() }
}