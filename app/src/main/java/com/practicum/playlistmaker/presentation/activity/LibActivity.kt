package com.practicum.playlistmaker.presentation.activity

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.tabs.TabLayoutMediator
import com.practicum.playlistmaker.databinding.ActivityLibBinding
import com.practicum.playlistmaker.fragments.FragmentTrackPagerAdapter


class LibActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLibBinding
    private lateinit var tabMediator: TabLayoutMediator

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLibBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.viewPagerLib.adapter = FragmentTrackPagerAdapter(supportFragmentManager, lifecycle)

        tabMediator =
            TabLayoutMediator(binding.tabLayoutLib, binding.viewPagerLib) { tab, position ->
                when (position) {
                    0 -> tab.text = "Избранные треки"
                    1 -> tab.text = "Плейлисты"
                }
            }
        tabMediator.attach()

        // Обработка кнопки «Назад»
        binding.iconDir2.setOnClickListener {
            finish()
        }


    }

    override fun onDestroy() {
        super.onDestroy()
        tabMediator.detach()
    }
}