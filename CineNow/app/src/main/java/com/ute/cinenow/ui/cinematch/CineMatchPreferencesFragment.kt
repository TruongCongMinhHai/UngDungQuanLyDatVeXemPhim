package com.ute.cinenow.ui.cinematch

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ute.cinenow.R
import com.ute.cinenow.adapter.CineMatchGenreAdapter
import com.ute.cinenow.adapter.CineMatchOptionAdapter
import com.ute.cinenow.databinding.FragmentCinematchPreferencesBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.CineMatchApiService
import com.ute.cinenow.network.SaveCineMatchPreferencesRequest
import com.ute.cinenow.network.TokenManager
import com.ute.cinenow.utils.CineMatchStore
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch

class CineMatchPreferencesFragment : Fragment() {

    private var _binding: FragmentCinematchPreferencesBinding? = null
    private val binding get() = _binding!!

    private val cineMatchApi by lazy { ApiClient.service<CineMatchApiService>(requireContext()) }
    private val tokenManager by lazy { TokenManager(requireContext()) }

    private lateinit var genreAdapter: CineMatchGenreAdapter
    private lateinit var moodAdapter: CineMatchOptionAdapter
    private lateinit var groupAdapter: CineMatchOptionAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCinematchPreferencesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupLists()
        setupActions()
        if (isEditingFromResult()) binding.btnDiscover.text = "Cập nhật gợi ý"
        if (!CineMatchStore.hasSaved && tokenManager.isLoggedIn()) {
            loadSavedPreferencesFromApi()
        }
    }

    private fun isEditingFromResult(): Boolean =
        findNavController().previousBackStackEntry?.destination?.id == R.id.cineMatchResultFragment

    private fun setupLists() {
        val saved = CineMatchStore.hasSaved
        val initialGenres = if (saved) CineMatchStore.genreIds else setOf("scifi", "action")
        val initialMood = if (saved) CineMatchStore.moodId else "excited"
        val initialGroup = if (saved) CineMatchStore.groupId else "friends"

        genreAdapter = CineMatchGenreAdapter(
            items = CineMatchOptions.genres,
            initialSelected = initialGenres,
            maxSelect = MAX_GENRES,
            onSelectionChanged = { updateGenreCount(it.size) },
            onLimitReached = { showCineMessage("Chỉ được chọn tối đa $MAX_GENRES thể loại") }
        )
        setupGrid(binding.rvGenres, genreAdapter)
        updateGenreCount(genreAdapter.selectedCount())

        moodAdapter = CineMatchOptionAdapter(
            CineMatchOptions.moods, initialSelectedId = initialMood, onSelected = { }
        )
        setupGrid(binding.rvMoods, moodAdapter)

        groupAdapter = CineMatchOptionAdapter(
            CineMatchOptions.groups, initialSelectedId = initialGroup, onSelected = { }
        )
        setupGrid(binding.rvGroups, groupAdapter)
    }

    private fun loadSavedPreferencesFromApi() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val resp = cineMatchApi.getPreferences()
                if (!isAdded || _binding == null) return@launch

                val data = resp.body()?.data
                if (resp.isSuccessful && resp.body()?.success == true && data != null && data.hasSaved) {
                    CineMatchStore.save(
                        genres = data.genreCodes.toSet(),
                        mood = data.moodCode,
                        group = data.groupCode
                    )
                    setupLists()
                }
            } catch (_: Exception) {
                // Giữ mặc định nếu API chưa chạy
            }
        }
    }

    private fun setupGrid(list: RecyclerView, listAdapter: RecyclerView.Adapter<*>) {
        list.layoutManager = GridLayoutManager(requireContext(), 2)
        list.adapter = listAdapter
        list.itemAnimator = null
    }

    private fun setupActions() {
        binding.btnDiscover.setOnClickListener { discover() }
        binding.btnReset.setOnClickListener { resetAll() }
    }

    private fun discover() {
        val genres = genreAdapter.selectedItems()
        val mood = moodAdapter.selectedItem()
        val group = groupAdapter.selectedItem()

        when {
            genres.isEmpty() -> showCineMessage("Hãy chọn ít nhất 1 thể loại yêu thích")
            mood == null -> showCineMessage("Hãy chọn tâm trạng hôm nay")
            group == null -> showCineMessage("Hãy chọn quy mô cùng đi")
            else -> {
                val genreIds = genres.map { it.id }
                CineMatchStore.save(
                    genres = genreIds.toSet(),
                    mood = mood.id,
                    group = group.id
                )

                if (!tokenManager.isLoggedIn()) {
                    navigateToResult()
                    return
                }

                binding.btnDiscover.isEnabled = false
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        cineMatchApi.savePreferences(
                            SaveCineMatchPreferencesRequest(
                                genreCodes = genreIds,
                                moodCode = mood.id,
                                groupCode = group.id
                            )
                        )
                    } catch (_: Exception) {
                        // Vẫn cho xem kết quả từ CineMatchStore nếu lỗi mạng
                    } finally {
                        if (isAdded && _binding != null) {
                            binding.btnDiscover.isEnabled = true
                            navigateToResult()
                        }
                    }
                }
            }
        }
    }

    private fun navigateToResult() {
        val nav = findNavController()
        if (isEditingFromResult()) {
            nav.popBackStack()
        } else {
            nav.navigate(
                R.id.cineMatchResultFragment,
                null,
                navOptions {
                    popUpTo(R.id.cineMatchPreferencesFragment) { inclusive = true }
                }
            )
        }
    }

    private fun resetAll() {
        genreAdapter.clear()
        moodAdapter.clear()
        groupAdapter.clear()
        updateGenreCount(0)
        showCineMessage("Đã đặt lại lựa chọn")
    }

    private fun updateGenreCount(count: Int) {
        binding.tvGenreCount.text = "Đã chọn $count/$MAX_GENRES"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val MAX_GENRES = 3
        const val ARG_GENRES = "cinematch_genres"
        const val ARG_MOOD = "cinematch_mood"
        const val ARG_GROUP = "cinematch_group"
    }
}