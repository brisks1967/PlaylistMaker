package com.practicum.playlistmaker.fragments

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.practicum.playlistmaker.databinding.FragmentSearchBinding
import com.practicum.playlistmaker.domain.models.Track
import com.practicum.playlistmaker.presentation.adapter_veiwholder.TrackAdapter
import com.practicum.playlistmaker.presentation.ui_const.AppConst
import com.practicum.playlistmaker.ui.ViewModel.SearchMode
import com.practicum.playlistmaker.ui.ViewModel.SearchViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.component.KoinComponent
import com.practicum.playlistmaker.R
import com.practicum.playlistmaker.domain.CurrentTrackRepository
import com.practicum.playlistmaker.ui.ViewModel.AudioPlayerViewModel
import org.koin.core.component.inject

class SearchFragment : Fragment(), KoinComponent {
    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!
    var processingClick = false
    var saveText: String = ""

    private val trackadapter = TrackAdapter { clickedTrack -> handleItemClick(clickedTrack) }

    private lateinit var searchDebouncer: SearchDebouncer
    private val viewModel: SearchViewModel by viewModel()  // ViewModel для поиска
    private val audioPlayerVM: AudioPlayerViewModel by viewModel() // ViewModel для плеера
        //  private val currentTrackRepo: CurrentTrackRepository by inject()


    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSearchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        searchDebouncer = SearchDebouncer()

        // Настройка recyclerView
        binding.recyclerView.layoutManager =
            LinearLayoutManager(requireContext(), LinearLayoutManager.VERTICAL, false)
        binding.recyclerView.adapter = trackadapter

        // Настройка наполнения UI
        binding.progressBar.visibility = View.GONE
        binding.historyBox.visibility = View.GONE
        binding.clearHistoryButton.visibility = View.GONE
        binding.noInternet.visibility = View.GONE
        binding.resetInternet.visibility = View.GONE

        //Настройка кнопки очистки Истории
        binding.clearHistoryButton.setOnClickListener {
            viewModel.clearHistory()
        }

// Подписка на изменения состояния
        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            binding.progressBar.visibility = if (state.isLoading) View.VISIBLE else View.GONE

            when (state.mode) {
                SearchMode.SEARCH -> {
                    // Режим поиска: показываем результаты поиска
                    trackadapter.submitList(state.tracks)

                    // Скрываем элементы истории
                    binding.historyBox.visibility = View.GONE
                    binding.clearHistoryButton.visibility = View.GONE

                    if (state.tracks.isEmpty()) {
                        // Пустые результаты поиска
                        binding.recyclerView.visibility = View.GONE
                        binding.emptyStateView.visibility = View.VISIBLE
                        binding.noInternet.visibility = View.GONE
                    } else {
                        // Есть результаты
                        binding.recyclerView.visibility = View.VISIBLE
                        binding.emptyStateView.visibility = View.GONE
                        binding.noInternet.visibility = View.GONE
                    }

                    // Обработка ошибок поиска
                    if (!state.error.isNullOrBlank()) {
                        binding.noInternet.visibility = View.VISIBLE
                        binding.resetInternet.visibility = View.VISIBLE
                        binding.recyclerView.visibility = View.GONE
                        binding.emptyStateView.visibility = View.GONE
                    } else {
                        binding.noInternet.visibility = View.GONE
                    }
                }

                SearchMode.HISTORY -> {
                    // Режим истории: показываем историю
                    trackadapter.submitList(state.history)

                    if (state.history.isEmpty()) {
                        // Пустая история
                        binding.historyBox.visibility = View.GONE
                        binding.clearHistoryButton.visibility = View.GONE
                        binding.recyclerView.visibility = View.GONE
                        binding.emptyStateView.visibility = View.VISIBLE
                        binding.noInternet.visibility = View.GONE
                    } else {
                        // Есть история
                        binding.historyBox.visibility = View.VISIBLE
                        binding.clearHistoryButton.visibility = View.VISIBLE
                        binding.recyclerView.visibility = View.VISIBLE
                        binding.emptyStateView.visibility = View.GONE
                        binding.noInternet.visibility = View.GONE
                    }
                }

                else -> {
                    Log.w("SearchFragment", "Unknown search mode: ${state.mode}")
                }
            }
        }

        viewModel.loadHistory()
        // устанавливаем слушателя нажатия на Трек
        binding.clearIcon.setOnClickListener {
            binding.inputEditText.setText("")

            // Скрываем клавиатуру
            val inputMethodManager =
                requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            inputMethodManager?.hideSoftInputFromWindow(binding.inputEditText.windowToken, 0)
            // обработка коллизии
            viewModel.clearSearchAndLoadHistory()
        }

        binding.resetInternet.visibility = View.GONE
        retryButton()


        val simpleTextWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                saveText = s.toString()
                binding.clearIcon.visibility = clearButtonVisibility(s)

                if (saveText.isEmpty()) {
                    searchDebouncer.cancel() // Отменяем отложенный поиск
                    viewModel.loadHistory()  // ViewModel показывает историю
                } else {
                    //задержка поиска пока пользователь печатает (чтобы не был поиск посимвольно)
                    searchDebouncer.triggerSearchWithDelay(AppConst.SEARCH_DEBOUNCE_DELAY)
                }
            }
        }
        // ввод пользователя посимвольно
        binding.inputEditText.addTextChangedListener(simpleTextWatcher)

        // вводит и подтверждает ввод кнопкой
        binding.inputEditText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                val query = binding.inputEditText.text.toString()
                viewModel.search(query)

                // скрываем клавиатуру, т.к польз сказал что готово
                val inputMethodManager =
                    requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                inputMethodManager?.hideSoftInputFromWindow(binding.inputEditText.windowToken, 0)

                true // сообщение системе
            } else {
                false  // Если это была не кнопка пуск, система разбирается
            }
        }
    }

    override fun onResume() {
        super.onResume()

        if (saveText.isNotEmpty()) {
            viewModel.search(saveText)
        } else {
            viewModel.refreshHistory()
        }

    }

    private fun clearButtonVisibility(s: CharSequence?): Int {
        return if (s.isNullOrEmpty()) {
            View.GONE
        } else {
            View.VISIBLE
        }
    }

    private fun retryButton() {
        binding.resetInternet.setOnClickListener {
            if (!viewModel.lastFailedQuery.isNullOrBlank()) {
                binding.resetInternet.visibility = View.GONE
                binding.noInternet.visibility = View.GONE
                binding.inputEditText.setText(viewModel.lastFailedQuery!!)
                viewModel.search(binding.inputEditText.text.toString())
                viewModel.lastFailedQuery = null
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("EDIT_TEXT_KEY", saveText)
    }


    private fun clearHistory() {
        viewModel.clearHistory()
    }

    private fun handleItemClick(track: Track) {

        if (processingClick) {
            // Клик проигнорирован: предыдущий еще обрабатывается
            return
        }
        processingClick = true

//  Сообщаем ViewModel о клике (чтобы сохранить трек в историю и передать в плеер)
//        currentTrackRepo.setCurrentTrack(track)  // Сохраняем Трек в  хранилище

        //  Запускаем подготовку плеера ДО перехода
        Log.d("SearchFragment", ">>> Вызов setTrack. ID ViewModel: ${System.identityHashCode(audioPlayerVM)}")

        audioPlayerVM.setTrack(track)
        //  Переходим в AudioFragment
        findNavController().navigate(R.id.action_search_to_audio)


        // Обработка задержки клика по треку
        Handler(Looper.getMainLooper()).postDelayed({
            processingClick = false
        }, AppConst.TRACK_CLICK_DEBOUNCE_DELAY)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onDestroy() {
        super.onDestroy()

    }

    inner class SearchDebouncer() {
        private val handler = Handler(Looper.getMainLooper())
        private val findRunnable = Runnable {
            if (view == null) {
                return@Runnable
            }
            viewModel.search(binding.inputEditText.text.toString())
        }

        fun triggerSearchWithDelay(delayMs: Long) {
            handler.removeCallbacks(findRunnable)
            handler.postDelayed(findRunnable, delayMs)
        }

        fun cancel() {
            handler.removeCallbacks(findRunnable)
        }
    }
}