package com.ute.cinenow.ui.cinematch

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.ute.cinenow.R
import com.ute.cinenow.adapter.CineMatchResultAdapter
import com.ute.cinenow.databinding.FragmentCinematchResultBinding
import com.ute.cinenow.databinding.ItemCmReasonBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.CineMatchApiService
import com.ute.cinenow.network.CineMatchRecommendRequest
import com.ute.cinenow.network.CineMatchRecommendResponseDto
import com.ute.cinenow.ui.home.resolveHomePosterRes
import com.ute.cinenow.ui.movie.MovieDetailFragment
import com.ute.cinenow.utils.CineMatchStore
import kotlinx.coroutines.launch
import java.util.Locale

class CineMatchResultFragment : Fragment() {

    private var _binding: FragmentCinematchResultBinding? = null
    private val binding get() = _binding!!

    private val cineMatchApi by lazy { ApiClient.service<CineMatchApiService>(requireContext()) }
    private val apiMovieIds = mutableMapOf<String, Int>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCinematchResultBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val prefs = readPrefs()
        binding.btnEdit.setOnClickListener { goToPreferences() }

        // Hiển thị nhanh fallback cục bộ rồi cập nhật dữ liệu thật từ CineNow.WebAPI
        val fallbackResults = CineMatchEngine.recommend(prefs)
        binding.tvSummary.text = CineMatchEngine.summary(prefs)
        val fallbackNotice = CineMatchEngine.genreNotice(prefs)
        binding.tvGenreNotice.isVisible = fallbackNotice != null
        binding.tvGenreNotice.text = fallbackNotice
        if (fallbackResults.isNotEmpty()) {
            bindTop(fallbackResults.first())
            bindOthers(fallbackResults.drop(1).take(OTHER_COUNT))
        }

        loadRecommendationsFromApi(prefs)
    }

    private fun loadRecommendationsFromApi(prefs: CineMatchPrefs) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val resp = cineMatchApi.recommend(
                    CineMatchRecommendRequest(
                        genreCodes = prefs.genreIds.toList(),
                        moodCode = prefs.moodId,
                        groupCode = prefs.groupId
                    )
                )
                if (!isAdded || _binding == null) return@launch

                val data = resp.body()?.data
                if (resp.isSuccessful && resp.body()?.success == true && data != null && data.results.isNotEmpty()) {
                    applyApiResults(data)
                }
            } catch (_: Exception) {
                // Giữ kết quả từ CineMatchEngine nếu API chưa chạy
            }
        }
    }

    private fun applyApiResults(data: CineMatchRecommendResponseDto) {
        if (data.summary.isNotBlank()) {
            binding.tvSummary.text = data.summary
        }
        binding.tvGenreNotice.isVisible = !data.genreNotice.isNullOrBlank()
        binding.tvGenreNotice.text = data.genreNotice

        apiMovieIds.clear()
        val mapped = data.results.map { dto ->
            apiMovieIds[dto.tenPhim] = dto.maPhim
            MatchResult(
                movie = MatchMovie(
                    title = dto.tenPhim,
                    originalTitle = dto.tenGoc,
                    detailTitle = dto.tenPhim,
                    genreIds = emptySet(),
                    genreLabel = dto.theLoaiHienThi.ifBlank { "Đang cập nhật" },
                    moodIds = emptySet(),
                    groupIds = emptySet(),
                    rating = dto.diemDanhGiaTB,
                    durationMin = dto.thoiLuongPhut,
                    ageRating = dto.phanLoaiTuoi,
                    posterRes = resolveHomePosterRes(dto.tenPhim, dto.duongDanPoster),
                    tag = dto.tag,
                    genreNote = "",
                    moodNote = "",
                    groupNote = "",
                    ratingNote = ""
                ),
                percent = dto.percent,
                reasons = dto.reasons.map { MatchReason(it.title, it.detail) }
            )
        }

        bindTop(mapped.first())
        bindOthers(mapped.drop(1).take(OTHER_COUNT))
    }

    private fun readPrefs(): CineMatchPrefs =
        CineMatchStore.toPrefsOrNull() ?: CineMatchEngine.DEFAULT_PREFS

    private fun bindTop(result: MatchResult) {
        val movie = result.movie
        val ctx = requireContext()

        binding.ivTopPoster.setImageResource(movie.posterRes)
        binding.tvTopAge.text = movie.ageRating
        binding.tvTopAge.backgroundTintList = ColorStateList.valueOf(
            ContextCompat.getColor(ctx, ageBadgeColor(movie.ageRating))
        )
        binding.tvTopDuration.text = "${movie.durationMin} phút"
        binding.tvTopRating.text = String.format(Locale.US, "%.1f/10", movie.rating)
        binding.tvTopPercent.text = "${result.percent}%"
        binding.tvTopTitle.text = movie.title
        binding.tvTopSubtitle.text =
            listOfNotNull(movie.originalTitle, movie.genreLabel).joinToString(" • ")

        binding.layoutReasons.removeAllViews()
        result.reasons.forEach { reason ->
            val row = ItemCmReasonBinding.inflate(layoutInflater, binding.layoutReasons, false)
            row.tvReasonTitle.text = reason.title
            row.tvReasonDetail.text = reason.detail
            binding.layoutReasons.addView(row.root)
        }

        binding.btnTopDetail.setOnClickListener { openDetail(movie) }
        binding.btnTopBook.setOnClickListener { openShowtime(movie) }
        binding.btnTopVote.setOnClickListener { findNavController().navigate(R.id.createRoomFragment) }
    }

    private fun bindOthers(others: List<MatchResult>) {
        binding.rvOthers.layoutManager = LinearLayoutManager(requireContext())
        binding.rvOthers.adapter = CineMatchResultAdapter(
            items = others,
            onDetailClick = { openDetail(it.movie) },
            onBookClick = { openShowtime(it.movie) }
        )
    }

    private fun openShowtime(movie: MatchMovie) {
        val args = Bundle().apply {
            val movieId = apiMovieIds[movie.detailTitle] ?: 0
            if (movieId > 0) putInt(MovieDetailFragment.ARG_MOVIE_ID, movieId)
            putString(MovieDetailFragment.ARG_MOVIE_TITLE, movie.detailTitle)
        }
        findNavController().navigate(R.id.showtimeFragment, args)
    }

    private fun openDetail(movie: MatchMovie) {
        val args = Bundle().apply {
            val movieId = apiMovieIds[movie.detailTitle] ?: 0
            if (movieId > 0) putInt("movieId", movieId)
            putString(MovieDetailFragment.ARG_MOVIE_TITLE, movie.detailTitle)
        }
        findNavController().navigate(R.id.movieDetailFragment, args)
    }

    private fun goToPreferences() {
        findNavController().navigate(R.id.cineMatchPreferencesFragment)
    }

    private fun ageBadgeColor(age: String): Int = when (age) {
        "P" -> R.color.cinenow_success
        "T13" -> R.color.cinenow_info
        "T16" -> R.color.cinenow_warning
        else -> R.color.cinenow_error
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val OTHER_COUNT = 3
    }
}