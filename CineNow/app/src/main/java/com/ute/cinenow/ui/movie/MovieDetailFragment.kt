package com.ute.cinenow.ui.movie

import android.content.res.ColorStateList
import android.graphics.Matrix
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.ute.cinenow.R
import com.ute.cinenow.adapter.CastAdapter
import com.ute.cinenow.adapter.ReviewAdapter
import com.ute.cinenow.databinding.FragmentMovieDetailBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.CatalogApiService
import com.ute.cinenow.network.MovieDetailDto
import com.ute.cinenow.ui.home.resolveHomePosterRes
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch
import java.util.Locale

class MovieDetailFragment : Fragment() {

    private var _binding: FragmentMovieDetailBinding? = null
    private val binding get() = _binding!!

    private val catalogApi by lazy { ApiClient.service<CatalogApiService>(requireContext()) }

    private var currentMovieId: Int = 0
    private lateinit var movie: MovieDetail
    private val castAdapter = CastAdapter()
    private val reviewAdapter = ReviewAdapter()

    // false: chỉ hiện vài bình luận đầu; true: hiện toàn bộ bình luận
    private var reviewsExpanded = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMovieDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val movieId = arguments?.getInt(ARG_MOVIE_ID, 0) ?: 0
        currentMovieId = movieId
        val movieTitle = arguments?.getString(ARG_MOVIE_TITLE)

        movie = MovieDetailSamples.find(movieTitle)
        setupLists()
        bindMovie()
        setupActions()
        loadMovieDetailFromApi(movieId, movieTitle)
    }

    private fun setupLists() {
        binding.rvCast.layoutManager =
            LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.rvCast.adapter = castAdapter

        binding.rvReviews.layoutManager = LinearLayoutManager(requireContext())
        binding.rvReviews.adapter = reviewAdapter
    }

    private fun loadMovieDetailFromApi(movieId: Int, movieTitle: String?) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                var targetId = movieId
                if (targetId <= 0 && !movieTitle.isNullOrBlank()) {
                    val searchResp = catalogApi.getMovies(search = movieTitle)
                    val matched = searchResp.body()?.data?.firstOrNull {
                        it.tenPhim.equals(movieTitle, ignoreCase = true)
                    } ?: searchResp.body()?.data?.firstOrNull()
                    targetId = matched?.maPhim ?: 0
                }
                if (targetId <= 0) return@launch

                val response = catalogApi.getMovieById(targetId)
                if (!isAdded || _binding == null) return@launch

                val dto = response.body()?.data
                if (response.isSuccessful && response.body()?.success == true && dto != null) {
                    currentMovieId = dto.maPhim
                    movie = mapDtoToMovieDetail(dto)
                    bindMovie()
                }
            } catch (_: Exception) {
                // Giữ dữ liệu mẫu fallback nếu API chưa chạy
            }
        }
    }

    private fun mapDtoToMovieDetail(dto: MovieDetailDto): MovieDetail {
        val formatsLabel = dto.dinhDangs.joinToString(" / ").ifBlank { "2D" }
        val statusText = when (dto.trangThaiChieu) {
            "SAP_CHIEU" -> "Sắp khởi chiếu"
            "NGUNG_CHIEU" -> "Ngừng chiếu"
            else -> "Chiếu rạp toàn quốc"
        }
        val castList = if (dto.ngheSis.isNotEmpty()) {
            dto.ngheSis.map { CastMember(name = it.hoTen, role = it.vaiTro) }
        } else {
            listOf(CastMember("Đang cập nhật", "Ê-kíp phim"))
        }
        val reviewList = dto.danhGias.map { r ->
            MovieReview(
                id = r.maDanhGia,
                userName = r.tenNguoiDung,
                timeAgo = formatDateShort(r.ngayDanhGia),
                cinema = r.tenRap,
                score = r.diemSo,
                content = r.noiDung
            )
        }

        return MovieDetail(
            title = dto.tenPhim,
            originalTitle = dto.tenGoc ?: dto.tenPhim,
            ageRating = dto.phanLoaiTuoi,
            banner = "$statusText • $formatsLabel",
            posterRes = resolveHomePosterRes(dto.tenPhim, dto.duongDanPoster),
            rating = dto.diemDanhGiaTB,
            ratingCount = dto.tongLuotDanhGia,
            recommendPercent = dto.tyLeKhuyenNghi,
            durationMin = dto.thoiLuongPhut,
            language = dto.ngonNguChinh,
            format = formatsLabel,
            cast = castList,
            reviewCountLabel = if (dto.tongLuotDanhGia > 0) "${dto.tongLuotDanhGia}" else "0",
            reviews = reviewList,
            minPrice = dto.giaThapNhat?.toInt() ?: 85000
        )
    }

    private fun formatDateShort(raw: String): String {
        val datePart = raw.substringBefore("T")
        val parts = datePart.split("-")
        return if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else datePart
    }

    private fun bindMovie() = with(binding) {
        ivPoster.setImageResource(movie.posterRes)
        ivPoster.cropWithFocus(POSTER_FOCUS_Y)
        tvAge.text = movie.ageRating
        tvAge.backgroundTintList = ColorStateList.valueOf(
            ContextCompat.getColor(requireContext(), ageBadgeColor(movie.ageRating))
        )
        tvBanner.text = movie.banner
        tvTitle.text = movie.title
        tvOriginalTitle.text = movie.originalTitle

        tvScore.text = String.format(Locale.US, "%.1f", movie.rating)
        tvRatingCount.text = "${movie.ratingCount.formatVi()} lượt đánh giá xác thực"
        tvRecommend.text = "${movie.recommendPercent}% đề xuất"

        tvDuration.text = "${movie.durationMin} phút"
        tvLanguage.text = movie.language
        tvFormat.text = movie.format

        tvCastCount.text = "${movie.cast.size} nhân vật chính"
        castAdapter.submitList(movie.cast)

        tvReviewCount.text = movie.reviewCountLabel
        renderReviews()

        tvPrice.text = "${movie.minPrice.formatVi()}đ"
    }

    private fun setupActions() = with(binding) {
        btnBook.setOnClickListener {
            val args = Bundle().apply {
                if (currentMovieId > 0) putInt(ARG_MOVIE_ID, currentMovieId)
                putString(ARG_MOVIE_TITLE, movie.title)
            }
            findNavController().navigate(R.id.showtimeFragment, args)
        }

        btnPlay.setOnClickListener {
            showCineMessage("Trailer sắp ra mắt", subtitle = movie.title)
        }

        btnSeeAll.setOnClickListener {
            reviewsExpanded = !reviewsExpanded
            renderReviews()
        }
    }

    private fun renderReviews() = with(binding) {
        val all = movie.reviews
        val hasReviews = all.isNotEmpty()
        val canExpand = all.size > PREVIEW_REVIEW_COUNT

        layoutReviewHeader.isVisible = hasReviews
        rvReviews.isVisible = hasReviews
        btnSeeAll.isVisible = canExpand
        btnSeeAll.text = if (reviewsExpanded) "Thu gọn" else "Xem tất cả"

        reviewAdapter.submitList(
            if (reviewsExpanded || !canExpand) all else all.take(PREVIEW_REVIEW_COUNT)
        )
    }

    private fun ImageView.cropWithFocus(focusY: Float) {
        doOnLayout {
            val d = drawable ?: return@doOnLayout
            val dw = d.intrinsicWidth.toFloat()
            val dh = d.intrinsicHeight.toFloat()
            if (dw <= 0f || dh <= 0f) return@doOnLayout

            val vw = (width - paddingLeft - paddingRight).toFloat()
            val vh = (height - paddingTop - paddingBottom).toFloat()
            val scale = maxOf(vw / dw, vh / dh)
            val dx = (vw - dw * scale) * 0.5f
            val dy = (vh - dh * scale) * focusY

            imageMatrix = Matrix().apply {
                setScale(scale, scale)
                postTranslate(dx + paddingLeft, dy + paddingTop)
            }
        }
    }

    private fun Int.formatVi(): String = String.format(Locale("vi", "VN"), "%,d", this)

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
        const val ARG_MOVIE_ID = "movieId"
        const val ARG_MOVIE_TITLE = "movieTitle"
        private const val PREVIEW_REVIEW_COUNT = 3
        private const val POSTER_FOCUS_Y = 0.2f
    }
}