package com.practicum.playlistmaker.presentation.activity



import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment
import com.practicum.playlistmaker.R
import androidx.navigation.ui.setupWithNavController
import com.practicum.playlistmaker.databinding.ActivityMainBinding
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding


class MainActivity : AppCompatActivity() {

    private var _binding: ActivityMainBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

             updateStatusBarIcons()

        _binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)


        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(
                top = systemBars.top,
                bottom = systemBars.bottom
            )
            insets
        }

        val navHostFragment = supportFragmentManager.findFragmentById(R.id.container_view) as NavHostFragment
        val navController = navHostFragment.navController


       binding.bottomNavigationView.setupWithNavController(navController)

        binding.bottomNavigationView.setOnItemReselectedListener { item ->
            navController.popBackStack(item.itemId, false)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }

    // Метод для настройки цвета иконок статус-бара
    private fun updateStatusBarIcons() {
        val isDarkMode = AppCompatDelegate.getDefaultNightMode() == AppCompatDelegate.MODE_NIGHT_YES
        window.decorView.systemUiVisibility = when (isDarkMode) {
            true -> 0 // Только флаг для светлых иконок
            false -> 0 // Убираем все флаги, связанные с цветом иконок
        }
    }
}