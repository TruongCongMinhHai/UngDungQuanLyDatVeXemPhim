package com.ute.cinenow.ui.movie

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.PopupMenu
import androidx.core.view.isVisible
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.chip.ChipGroup
import com.ute.cinenow.R
import com.ute.cinenow.adapter.ExploreMovieAdapter
import com.ute.cinenow.databinding.FragmentExploreBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.CatalogApiService
import com.ute.cinenow.network.HomeApiService
import com.ute.cinenow.network.TokenManager
import com.ute.cinenow.ui.home.resolveHomePosterRes
import com.ute.cinenow.utils.ReminderStore
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch
import java.text.Normalizer
import java.util.Locale
class ExploreFragment : Fragment() {

    private var _binding: FragmentExploreBinding? = null
    private val binding get() = _binding!!

    private val catalogApi by lazy { ApiClient.service<CatalogApiService>(requireContext()) }
    private val homeApi by lazy { ApiClient.service<HomeApiService>(requireContext()) }
    private val tokenManager by lazy { TokenManager(requireContext()) }

    private var allMovies: List<ExploreMovie> = sampleMovies()
    private lateinit var adapter: ExploreMovieAdapter

    // Trạng thái bộ lọc hiện tại
    private var statusFilter = "ALL"      // ALL | NOW | SOON | IMAX
    private var genreFilter = ""          // "" = tất cả
    private var minRating = 0.0           // 0 = tất cả
    private var formatFilter = ""         // "" = tất cả
    private var sortMode = SortMode.DEFAULT

    private enum class SortMode { DEFAULT, RATING, NAME, DURATION }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentExploreBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupList()
        setupFilters()
        setupActions()
        applyFilters()
        loadMoviesFromApi()
    }

    private fun setupList() {
        adapter = ExploreMovieAdapter(
            onDetailClick = { movie ->
                val args = Bundle().apply {
                    putInt(MovieDetailFragment.ARG_MOVIE_ID, movie.movieId)
                    putString(MovieDetailFragment.ARG_MOVIE_TITLE, movie.title)
                }
                findNavController().navigate(R.id.movieDetailFragment, args)
            },
            onBookClick = { movie ->
                val args = Bundle().apply {
                    if (movie.movieId > 0) putInt(MovieDetailFragment.ARG_MOVIE_ID, movie.movieId)
                    putString(MovieDetailFragment.ARG_MOVIE_TITLE, movie.title)
                }
                findNavController().navigate(R.id.showtimeFragment, args)
            },
            onReminderChanged = { movie, isOn ->
                syncReminderWithApi(movie.movieId, isOn)
                showCineMessage(
                    message = if (isOn) "Đã bật nhắc nhở" else "Đã tắt nhắc nhở",
                    subtitle = movie.title,
                    actionLabel = "HOÀN TÁC",
                    onAction = {
                        ReminderStore.set(movie.title, !isOn)
                        adapter.refresh(movie.title)
                        syncReminderWithApi(movie.movieId, !isOn)
                    }
                )
            }
        )
        binding.rvMovies.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvMovies.adapter = adapter
    }

    private fun loadMoviesFromApi() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = catalogApi.getMovies()
                if (!isAdded || _binding == null) return@launch

                val body = response.body()
                if (response.isSuccessful && body?.success == true && !body.data.isNullOrEmpty()) {
                    allMovies = body.data
                        .filter { it.trangThaiChieu != "NGUNG_CHIEU" }
                        .map { dto ->
                            if (dto.trangThaiChieu == "SAP_CHIEU") {
                                ReminderStore.set(dto.tenPhim, dto.daBatNhacNho)
                            }
                            ExploreMovie(
                                title = dto.tenPhim,
                                genres = dto.theLoais.ifEmpty { listOf("Đang cập nhật") },
                                durationMin = dto.thoiLuongPhut,
                                rating = dto.diemDanhGiaTB,
                                ageRating = dto.phanLoaiTuoi,
                                formats = dto.dinhDangs.ifEmpty { listOf("2D") },
                                status = if (dto.trangThaiChieu == "SAP_CHIEU") MovieStatus.SOON else MovieStatus.NOW,
                                posterRes = resolveHomePosterRes(dto.tenPhim, dto.duongDanPoster),
                                movieId = dto.maPhim,
                                originalTitle = dto.tenGoc.orEmpty()
                            )
                        }
                    applyFilters()
                }
            } catch (_: Exception) {
                // Giữ dữ liệu mẫu cục bộ nếu API chưa chạy
            }
        }
    }

    private fun syncReminderWithApi(movieId: Int, turnOn: Boolean) {
        if (movieId <= 0 || !tokenManager.isLoggedIn()) return

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                if (turnOn) homeApi.enableReminder(movieId) else homeApi.disableReminder(movieId)
            } catch (_: Exception) {
                // Giữ trạng thái trong ReminderStore nếu lỗi mạng
            }
        }
    }

    private fun setupFilters() {
        binding.chipGroupStatus.setOnCheckedStateChangeListener { group, _ ->
            statusFilter = group.selectedTag() ?: "ALL"
            applyFilters()
        }
        binding.chipGroupGenre.setOnCheckedStateChangeListener { group, _ ->
            genreFilter = group.selectedTag().orEmpty()
            applyFilters()
        }
        binding.chipGroupRating.setOnCheckedStateChangeListener { group, _ ->
            minRating = group.selectedTag()?.toDoubleOrNull() ?: 0.0
            applyFilters()
        }
        binding.chipGroupFormat.setOnCheckedStateChangeListener { group, _ ->
            formatFilter = group.selectedTag().orEmpty()
            applyFilters()
        }

        binding.etSearch.doOnTextChanged { text, _, _, _ ->
            binding.btnClearSearch.isVisible = !text.isNullOrEmpty()
            applyFilters()
        }
        binding.btnClearSearch.setOnClickListener {
            binding.etSearch.text?.clear()
            binding.etSearch.clearFocus()
        }
        binding.etSearch.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                v.clearFocus()
                true
            } else {
                false
            }
        }
    }

    private fun setupActions() {
        binding.btnFilterToggle.setOnClickListener {
            binding.cardFilter.visibility =
                if (binding.cardFilter.isVisible) View.GONE else View.VISIBLE
        }

        binding.btnCollapse.setOnClickListener {
            val expanded = binding.layoutFilterBody.isVisible
            binding.layoutFilterBody.visibility = if (expanded) View.GONE else View.VISIBLE
            binding.tvCollapse.text = if (expanded) "Mở rộng" else "Thu gọn"
        }

        binding.btnSort.setOnClickListener { showSortMenu() }

        binding.btnLayout.setOnClickListener {
            val manager = binding.rvMovies.layoutManager as GridLayoutManager
            manager.spanCount = if (manager.spanCount == 2) 1 else 2
        }
    }

    private fun showSortMenu() {
        val menu = PopupMenu(requireContext(), binding.btnSort)
        menu.menu.add(0, 0, 0, "Mặc định")
        menu.menu.add(0, 1, 1, "Điểm cao nhất")
        menu.menu.add(0, 2, 2, "Tên A - Z")
        menu.menu.add(0, 3, 3, "Thời lượng dài nhất")
        menu.setOnMenuItemClickListener {
            sortMode = SortMode.entries[it.itemId]
            applyFilters()
            true
        }
        menu.show()
    }

    private fun normalizeSearchText(input: String): String {
        val decomposed = Normalizer.normalize(input.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace('đ', 'd')
    }

    private fun matchesSearchByNameOrGenre(movie: ExploreMovie, rawQuery: String): Boolean {
        val normalizedQuery = normalizeSearchText(rawQuery)
        if (normalizedQuery.isEmpty()) return true

        val matchTitle = normalizeSearchText(movie.title).contains(normalizedQuery)
        val matchOriginalTitle = normalizeSearchText(movie.originalTitle).contains(normalizedQuery)
        val matchGenre = movie.genres.any { normalizeSearchText(it).contains(normalizedQuery) }
        return matchTitle || matchOriginalTitle || matchGenre
    }

    private fun applyFilters() {
        val rawQuery = binding.etSearch.text?.toString().orEmpty().trim()
        val normalizedGenreFilter = normalizeSearchText(genreFilter)

        var result = allMovies.filter { movie ->
            val statusOk = when (statusFilter) {
                "NOW" -> movie.status == MovieStatus.NOW
                "SOON" -> movie.status == MovieStatus.SOON
                "IMAX" -> movie.formats.any { it.contains("IMAX", ignoreCase = true) }
                else -> true
            }
            val genreOk = normalizedGenreFilter.isEmpty() ||
                    movie.genres.any { normalizeSearchText(it).contains(normalizedGenreFilter) }
            val ratingOk = movie.rating >= minRating
            val formatOk = formatFilter.isEmpty() ||
                    movie.formats.any { it.contains(formatFilter, ignoreCase = true) }
            val queryOk = matchesSearchByNameOrGenre(movie, rawQuery)

            statusOk && genreOk && ratingOk && formatOk && queryOk
        }

        result = when (sortMode) {
            SortMode.DEFAULT -> result
            SortMode.RATING -> result.sortedByDescending { it.rating }
            SortMode.NAME -> result.sortedBy { it.title }
            SortMode.DURATION -> result.sortedByDescending { it.durationMin }
        }

        adapter.submitList(result)

        binding.tvResultTitle.text = if (rawQuery.isNotEmpty()) {
            "Kết quả cho \"$rawQuery\""
        } else {
            when (statusFilter) {
                "NOW" -> "Phim đang chiếu"
                "SOON" -> "Phim sắp chiếu"
                "IMAX" -> "Phim IMAX"
                else -> "Tất cả phim"
            }
        }
        binding.tvResultCount.text = "(${result.size} phim)"
        binding.tvFooter.text =
            if (result.isEmpty()) "Không tìm thấy phim phù hợp"
            else "Đã hiển thị tất cả phim phù hợp"
    }

    private fun ChipGroup.selectedTag(): String? {
        val id = checkedChipId
        return if (id == View.NO_ID) null else findViewById<View>(id)?.tag as? String
    }

    // ---------- Dữ liệu giả lập (fallback khi chưa có API) ----------
    private fun sampleMovies() = listOf(
        ExploreMovie(
            "Dune: Hành Tinh Cát", listOf("Khoa học viễn tưởng", "Phiêu lưu"),
            166, 8.8, "T16", listOf("2D", "3D", "IMAX"), MovieStatus.NOW,
            R.drawable.poster_hanh_tinh_cat_2
        ),
        ExploreMovie(
            "Oppenheimer", listOf("Tiểu sử", "Lịch sử", "Kịch tính"),
            180, 9.0, "T18", listOf("2D", "IMAX"), MovieStatus.NOW,
            R.drawable.poster_oppenheimer
        ),
        ExploreMovie(
            "Mai", listOf("Tâm lý", "Tình cảm"),
            131, 8.2, "T18", listOf("2D"), MovieStatus.NOW,
            R.drawable.poster_mai
        ),
        ExploreMovie(
            "Kẻ Trộm Giấc Mơ", listOf("Hành động", "Giật gân"),
            148, 8.9, "T16", listOf("2D", "IMAX"), MovieStatus.NOW,
            R.drawable.poster_ke_trom_giac_mo
        ),
        ExploreMovie(
            "Vùng Đất Linh Hồn", listOf("Hoạt hình", "Kỳ ảo"),
            125, 8.7, "P", listOf("2D", "3D"), MovieStatus.NOW,
            R.drawable.poster_vung_dat_linh_hon
        ),
        ExploreMovie(
            "Thám Hiểm Vũ Trụ", listOf("Khoa học viễn tưởng", "Hành động"),
            120, 8.4, "T13", listOf("2D", "3D", "IMAX"), MovieStatus.NOW,
            R.drawable.poster_tham_hiem_vu_tru
        ),
        ExploreMovie(
            "Deadpool & Wolverine", listOf("Hành động", "Hài"),
            128, 8.0, "T18", listOf("2D", "IMAX"), MovieStatus.SOON,
            R.drawable.poster_deadpool_wolverine
        ),
        ExploreMovie(
            "Những Mảnh Ghép Cảm Xúc", listOf("Hoạt hình", "Hài"),
            96, 8.3, "P", listOf("2D", "3D"), MovieStatus.SOON,
            R.drawable.poster_nhung_manh_ghep_cam_xuc
        )
    )

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}