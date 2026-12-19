package com.practicum.playlistmaker.fragments

import android.content.Context
import java.text.SimpleDateFormat
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.practicum.playlistmaker.R
import com.practicum.playlistmaker.databinding.FragmentAudioBinding
import com.practicum.playlistmaker.domain.models.Track
import com.practicum.playlistmaker.ui.ViewModel.AudioPlayerViewModel
import com.practicum.playlistmaker.ui.ViewModel.PlayerState
import org.koin.core.component.KoinComponent
import java.util.Locale
import kotlin.getValue
import com.practicum.playlistmaker.ui.ViewModel.SearchViewModel
import com.practicum.playlistmaker.ui.ViewModel.SharedViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel


class AudioFragment : Fragment(), KoinComponent {
    private var _binding: FragmentAudioBinding? = null
    private val binding get() = _binding!!

        //  private val viewModel: AudioPlayerViewModel by lazy { getKoin().get() }
  //  private val searchViewModel: SearchViewModel by lazy { getKoin().get() }

    private val viewModel: AudioPlayerViewModel by viewModel()
    private val searchViewModel: SearchViewModel by viewModel()
    // Общая ViewModel для передачи данных
  //  private val sharedViewModel: SharedViewModel by activityViewModels()


    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        _binding = FragmentAudioBinding.inflate(inflater, container, false)
        return binding.root
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupClickListeners()


// Общая ViewModel для передачи данных - подписка
  //      sharedViewModel.selectedTrack.observe(viewLifecycleOwner)
        searchViewModel.selectedTrack.observe(viewLifecycleOwner)  { track ->
            Log.d("AudioFragment", "Observer triggered. Track received: ${track?.trackName ?: "null"}")
            if (track != null) {
                Log.d("AudioFragment", "Calling viewModel.setTrack with ID: ${track.trackId}")
                viewModel.setTrack(track)  // Передаем трек в логику плеера
                makeUI(track)              // Обновляем UI плеера
            } else {
                Log.w("Fragment", "Трек не установлен")
            }
        }

        viewModel.trackData.observe(viewLifecycleOwner) { trackModel ->
            if (trackModel != null) {
                makeUI(trackModel)
            }
        }

        viewModel.statePlayer.observe(viewLifecycleOwner) { state ->


            //Обработка ОШИБКИ
            if (state.playerState == PlayerState.STATE_ERROR) {
                Toast.makeText(requireContext(), "Ошибка воспроизведения", Toast.LENGTH_SHORT)
                    .show()
                binding.buttonPlayAP.isEnabled = false // Блокируем кнопку
                binding.buttonPlayAP.setImageResource(R.drawable.button_play_song)
                return@observe // Прерываем
            }

            //Обновляем кнопку Play/Pause
            val isPlaying = state.playerState == PlayerState.STATE_PLAYING
            if (isPlaying) {
                binding.buttonPlayAP.setImageResource(R.drawable.button_pause)
            } else {
                binding.buttonPlayAP.setImageResource(R.drawable.button_play_song)
            }

            // Блокируем кнопку, если плеер не готов (DEFAULT)
            binding.buttonPlayAP.isEnabled = state.playerState != PlayerState.STATE_DEFAULT

            //форматирование времени
            val safePosition = if (state.currentPositionMs < 0) 0 else state.currentPositionMs
            try {
                val timeString = SimpleDateFormat("mm:ss", Locale.getDefault()).format(safePosition)
                binding.timeAP.text = timeString
            } catch (e: Exception) {
                Log.e("Fragment", "Ошибка форматирования времени", e)
                binding.timeAP.text = "00:00"
            }

        }

    }


    private fun setupClickListeners() {
        binding.buttonBackAP.setOnClickListener {
            findNavController().popBackStack() // Закрыть этот экран
        }
        binding.buttonAddAP.setOnClickListener {
            Log.d("Player", "Нажата кнопка  - Добавить в плейлист!")
        }
        binding.buttonPlayAP.setOnClickListener {
            Log.d("Player", "Клик по кнопке Play — ДО вызова playbackControl()")
            viewModel.playbackControl()
            Log.d("Player", "Нажата кнопка Play!")
        }
        binding.buttonFavouritesAP.setOnClickListener {
            Log.d("Player", "Нажата кнопка Добавить в избранное!")
        }
    }

    private fun makeUI(track: Track) {

        binding.nameSongAP.text = track.trackName
        binding.nameGroupAP.text = track.artistName

        val durationMs = track.trackTimeMillis
        val minutes = durationMs / (1000 * 60)
        val seconds = (durationMs / 1000) % 60
        val formattedDuration = String.format("%02d:%02d", minutes, seconds)
        binding.durationTextAP.text = formattedDuration


        binding.genreTextAP.text = track.primaryGenreName
        binding.countryTextAP.text = track.country

        // обрабатываем Альбом
        binding.albumTextAP.text = ""
        binding.albumTextAP.visibility = View.GONE
        if (!track.collectionName.isNullOrBlank()) {
            binding.albumTextAP.text = track.collectionName
            binding.albumTextAP.visibility = View.VISIBLE
        }

        // обрабатываем Год релиза - нужен год, а не вся дата
        binding.yearTextAP.text = ""
        binding.yearTextAP.visibility = View.GONE
        val year = track.releaseDate?.substring(0, 4)
        if (!year.isNullOrBlank()) {
            binding.yearTextAP.text = year
            binding.yearTextAP.visibility = View.VISIBLE
        } else {
            binding.yearTextAP.text = ""
            binding.yearTextAP.visibility = View.GONE
        }

        //Обложка -   замена URL - картинки 100х100 на 512х512
        val coverUrl = track.artworkUrl100?.replaceAfterLast('/', "512x512bb.jpg")

        loadCoverImageGlideAP(binding.imageTrackAP, coverUrl)
    }

    // Логика расчета радиуса для AP вынесена сюда
    fun calculateRadiusPx(context: Context, radiusDp: Int): Int {
        val density = context.resources.displayMetrics.density
        return (radiusDp * density).toInt()
    }

    fun loadCoverImageGlideAP(imageView: ImageView, url: String?) {
        val radiusPx = calculateRadiusPx(requireContext(), 8)

        Glide.with(binding.root)
            .load(url)
            .placeholder(R.drawable.image_hint_ap) // Что показать, пока грузится
            .transform(RoundedCorners(radiusPx)) // скругления углов
            .into(imageView)    // Куда вставить картинку
    }

    override fun onPause() {
        super.onPause()

        viewModel.pauseOnScreenHide()
    }

    override fun onViewStateRestored(savedInstanceState: Bundle?) {
        super.onViewStateRestored(savedInstanceState)
        viewModel.statePlayer.value?.let { state ->
            binding.buttonPlayAP.isEnabled = state.playerState != PlayerState.STATE_DEFAULT
            binding.buttonPlayAP.setImageResource(
                if (state.playerState == PlayerState.STATE_PLAYING)
                    R.drawable.button_pause
                else
                    R.drawable.button_play_song
            )
        }
    }

    override fun onResume() {
        super.onResume()

        Log.d("AudioFragment", "onResume called — attempting to resume playback")


        val state = viewModel.statePlayer.value ?: return
        Log.d("AudioFragment", "Current state after resume: ${state.playerState}")
        binding.buttonPlayAP.isEnabled = state.playerState != PlayerState.STATE_DEFAULT
        binding.buttonPlayAP.setImageResource(
            if (state.playerState == PlayerState.STATE_PLAYING)
                R.drawable.button_pause
            else
                R.drawable.button_play_song
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}