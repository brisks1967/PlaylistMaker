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
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.practicum.playlistmaker.R
import com.practicum.playlistmaker.databinding.FragmentAudioBinding
import com.practicum.playlistmaker.domain.CurrentTrackRepository
import com.practicum.playlistmaker.domain.models.Track
import com.practicum.playlistmaker.ui.ViewModel.AudioPlayerViewModel
import com.practicum.playlistmaker.ui.ViewModel.PlayerState
import org.koin.core.component.KoinComponent
import java.util.Locale
import kotlin.getValue
import com.practicum.playlistmaker.ui.ViewModel.SearchViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.component.inject


class AudioFragment : Fragment(), KoinComponent {
    private var _binding: FragmentAudioBinding? = null
    private val binding get() = _binding!!

    //  private val viewModel: AudioPlayerViewModel by lazy { getKoin().get() }
    //  private val searchViewModel: SearchViewModel by lazy { getKoin().get() }

    private val audioPlayerVM: AudioPlayerViewModel by viewModel() // ViewModel для плеера

 //   private val currentTrackRepo: CurrentTrackRepository by inject()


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

        Log.d("AudioFragment", ">>> AudioFragment создан. Начинаем наблюдение за trackData")
        Log.d("AudioFragment", ">>> Fragment создан. ID ViewModel: ${System.identityHashCode(audioPlayerVM)}")

// Наблюдаем за треком — он уже обновляется в audioPlayerVM

        audioPlayerVM.trackData.observe(viewLifecycleOwner) { trackModel ->
            Log.d("AudioFragment", ">>> Получен трек: ${trackModel?.trackName}")
            if (trackModel != null) {
                Log.d("AudioFragment", ">>> Получен трек: ${trackModel.trackName}. Вызываем makeUI")
                makeUI(trackModel)
                Log.d("AudioFragment", ">>> Вызываем viewModel.setTrack(...)")
                    //  audioPlayerVM.prepareTrack(trackModel)
                audioPlayerVM.setTrack(trackModel)
            }
        }

        // Наблюдаем за состоянием плеера
        audioPlayerVM.statePlayer.observe(viewLifecycleOwner) { state ->
            // Обновляем UI на основе состояния плеера
            Log.d("AudioFragment", ">>> Состояние плеера изменилось: ${state.playerState}")
            // Кнопка активна, если состояние НЕ DEFAULT (т.е. PREPARED или PLAYING)
            binding.buttonPlayAP.isEnabled = state.playerState != PlayerState.STATE_DEFAULT

            Log.d("AudioFragment", "Кнопка Play: ${if (state.playerState != PlayerState.STATE_DEFAULT) "ACTIVE" else "INACTIVE"}")
            binding.buttonPlayAP.setImageResource(
                if (state.playerState == PlayerState.STATE_PLAYING)
                    R.drawable.button_pause
                else
                    R.drawable.button_play_song
            )

            //Обработка ОШИБКИ
            if (state.playerState == PlayerState.STATE_ERROR) {
                Toast.makeText(requireContext(), "Ошибка воспроизведения", Toast.LENGTH_SHORT)
                    .show()
                binding.buttonPlayAP.isEnabled = false // Блокируем кнопку
                binding.buttonPlayAP.setImageResource(R.drawable.button_play_song)
                return@observe // Прерываем
            }

  //          //Обновляем кнопку Play/Pause
    //        val isPlaying = state.playerState == PlayerState.STATE_PLAYING
  //          if (isPlaying) {
  //              binding.buttonPlayAP.setImageResource(R.drawable.button_pause)
   //         } else {
   //             binding.buttonPlayAP.setImageResource(R.drawable.button_play_song)
   //         }
//
   //         // Блокируем кнопку, если плеер не готов (DEFAULT)
  //          binding.buttonPlayAP.isEnabled = state.playerState != PlayerState.STATE_DEFAULT

            //форматирование времени
            val safePosition = if (state.currentPositionMs < 0) 0 else state.currentPositionMs
            try {
                val timeString = SimpleDateFormat("mm:ss", Locale.getDefault()).format(safePosition)
                binding.timeAP.text = timeString
            } catch (e: Exception) {
                binding.timeAP.text = "00:00"
            }

        }
        setupClickListeners()
    }


    private fun setupClickListeners() {
        binding.buttonBackAP.setOnClickListener {
            findNavController().popBackStack() // Закрыть этот экран
        }
        binding.buttonAddAP.setOnClickListener {
            Log.d("AudioFragment", "Нажата кнопка  - Добавить в плейлист!")
        }
        binding.buttonPlayAP.setOnClickListener {
            Log.d("AudioFragment", "Клик по кнопке Play — ДО вызова playbackControl()")
            audioPlayerVM.playbackControl()
            Log.d("AudioFragment", "Нажата кнопка Play!")
        }
        binding.buttonFavouritesAP.setOnClickListener {
            Log.d("AudioFragment", "Нажата кнопка Добавить в избранное!")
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
        Log.d("AudioFragment", "Обложка......")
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

        audioPlayerVM.pauseOnScreenHide()
    }

    override fun onViewStateRestored(savedInstanceState: Bundle?) {
        super.onViewStateRestored(savedInstanceState)
            //    audioPlayerVM.statePlayer.value?.let { state ->
        //    binding.buttonPlayAP.isEnabled = state.playerState != PlayerState.STATE_DEFAULT
        //    binding.buttonPlayAP.setImageResource(
         //       if (state.playerState == PlayerState.STATE_PLAYING)
         //           R.drawable.button_pause
         //       else
        //            R.drawable.button_play_song
         //   )
       // }
    }

    override fun onResume() {
        super.onResume()

  //      val state = audioPlayerVM.statePlayer.value ?: return
//
  //      binding.buttonPlayAP.isEnabled = state.playerState != PlayerState.STATE_DEFAULT
  //      binding.buttonPlayAP.setImageResource(
  //          if (state.playerState == PlayerState.STATE_PLAYING)
  //              R.drawable.button_pause
  //          else
  //              R.drawable.button_play_song
  //      )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}