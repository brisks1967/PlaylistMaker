package com.practicum.playlistmaker.fragments

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.practicum.playlistmaker.R
import com.practicum.playlistmaker.databinding.FragmentSettingsBinding
import com.practicum.playlistmaker.presentation.app.App
import com.practicum.playlistmaker.ui.ViewModel.SettingsViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.component.KoinComponent


class SettingsFragment: Fragment(), KoinComponent  {
    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SettingsViewModel by viewModel()


    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val themeSwitcher = binding.themeSwitch

        // получаем состояние темы
        viewModel.themeState.observe(viewLifecycleOwner) { isDark ->
            if (themeSwitcher.isChecked != isDark) {
                themeSwitcher.isChecked = isDark
            }
        }
        // грузим текущее состояние темы из viewModel .......
        viewModel.loadTheme()


        // Обработка кнопки «Темная тема»
        themeSwitcher.setOnCheckedChangeListener { _, checked ->
            viewModel.setTheme(checked)
            (requireContext().applicationContext as App).switchTheme(checked)
        }

        binding.btnSend.setOnClickListener { shareApp() } // Обработка кнопки «Поделиться приложением»
        binding.btnLetter.setOnClickListener { writeLetter() } // Обработка кнопки «Написать в поддержку»
        binding.btnAccept.setOnClickListener { readAcceptText() } // Обработка кнопки «Пользовательское соглашение»

    }

    private fun shareApp() {
        val letterIntent = Intent().apply {
            action = Intent.ACTION_SEND
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, getString(R.string.sendLink))
        }
        startActivity(Intent.createChooser(letterIntent, getString(R.string.sendAcross)))
    }


    private fun writeLetter() {
        val writeSupportIntent = Intent(Intent.ACTION_SEND).apply {
            type = "message/rfc822" // тип для email
            putExtra(Intent.EXTRA_EMAIL, arrayOf(getString(R.string.email))) // адрес e mail
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.writeSupport)) // тема письма
            putExtra(Intent.EXTRA_TEXT, getString(R.string.writeSupport2)) // тело письма
        }
        try {
            startActivity(Intent.createChooser(writeSupportIntent , getString(R.string.send_email)))
        } catch (_: Exception) {
            Toast.makeText(requireContext(), getString(R.string.errorLetter), Toast.LENGTH_LONG).show()
        }
    }
    private fun readAcceptText() {
        val url = getString(R.string.agreement)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        startActivity(intent)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onDestroy() {
        super.onDestroy()
      }
}