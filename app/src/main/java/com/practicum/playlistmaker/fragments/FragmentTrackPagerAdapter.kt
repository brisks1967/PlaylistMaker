package com.practicum.playlistmaker.fragments

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.viewpager2.adapter.FragmentStateAdapter

class FragmentTrackPagerAdapter(
    fragmentManager: FragmentManager,
    lifecycle: Lifecycle
) : FragmentStateAdapter(fragmentManager, lifecycle) {

    override fun getItemCount() = 2

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> FavouritFragment()
            1 -> PlaylistFragment()
            // Явно указываем тип или убираем else, если позиций только 2
            else -> throw IllegalArgumentException("Invalid position: $position")
        }
    }
}