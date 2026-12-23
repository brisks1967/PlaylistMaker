package com.practicum.playlistmaker.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import com.practicum.playlistmaker.databinding.FragmentFavouritBinding
import com.practicum.playlistmaker.ui.ViewModel.FavouritViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel


class FavouritFragment : Fragment() {

    companion object {
        fun newInstance() = FavouritFragment().apply {
            arguments = Bundle().apply {

            }
        }
    }

    private var _binding: FragmentFavouritBinding? = null
    private val binding get() = _binding!!

    private val viewModel: FavouritViewModel by viewModel()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFavouritBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}