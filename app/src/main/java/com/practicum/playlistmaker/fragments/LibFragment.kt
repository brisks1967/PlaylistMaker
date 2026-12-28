package com.practicum.playlistmaker.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.google.android.material.tabs.TabLayoutMediator
import com.practicum.playlistmaker.databinding.FragmentLibBinding
import org.koin.core.component.KoinComponent

class LibFragment : Fragment(), KoinComponent {
    private var _binding: FragmentLibBinding? = null
    private val binding get() = _binding!!

    private var tabMediator: TabLayoutMediator? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLibBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.viewPagerLib.adapter = FragmentTrackPagerAdapter(childFragmentManager, lifecycle)

        tabMediator =
            TabLayoutMediator(binding.tabLayoutLib, binding.viewPagerLib) { tab, position ->
                when (position) {
                    0 -> tab.text = "Избранные треки"
                    1 -> tab.text = "Плейлисты"
                }
            }
        tabMediator?.attach()

    }

    override fun onDestroyView() {
        tabMediator?.detach()
        super.onDestroyView()
        _binding = null

    }

    override fun onDestroy() {
        super.onDestroy()

    }

}