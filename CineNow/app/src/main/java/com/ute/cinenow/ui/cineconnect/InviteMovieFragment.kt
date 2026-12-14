package com.ute.cinenow.ui.cineconnect

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.core.graphics.toColorInt
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentInviteMovieBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.CatalogApiService
import com.ute.cinenow.network.MovieListItemDto
import com.ute.cinenow.network.ShowtimeDto
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class InviteMovieFragment : Fragment() {

    private data class InviteShowtimeItem(
        val showtimeId: Int,
        val movieId: Int,
        val dateRaw: String,
        val dateDisplay: String,
        val timeText: String,
        val cinemaName: String,
        val roomName: String,
        val formatName: String
    )

    private data class InviteMovieItem(
        val movieId: Int,
        val title: String,
        val genresText: String,
        val durationMin: Int,
        val ageRating: String,
        val rating: Double,
        val matchPercent: Int?,
        val posterRes: Int,
        val isSharedFavorite: Boolean,
        val showtimes: List<InviteShowtimeItem>
    )

    private enum class InviteTab {
        NOW_SHOWING,
        SHARED_FAVORITES
    }

    private var _binding: FragmentInviteMovieBinding? = null
    private val binding get() = _binding!!

    private var targetFriend: String = ""
    private var currentTab: InviteTab = InviteTab.NOW_SHOWING
    private var allMovies: List<InviteMovieItem> = emptyList()

    // Trạng thái chọn duy nhất — đảm bảo luôn gắn chính xác với phim đang chọn
    private var selectedMovieId: Int? = null
    private var selectedDateRaw: String? = null
    private var selectedShowtime: InviteShowtimeItem? = null
    private var isSubmitting: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentInviteMovieBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val passedFriend = arguments?.getString("friend_name") ?: arguments?.getString("user_name")
        targetFriend = passedFriend?.takeIf { it.isNotBlank() }
            ?: CineConnectStateManager.getFriends().firstOrNull()?.name
            ?: "Bạn bè"

        setupRecipientInfo()
        setupHeader()
        setupTabsAndFreeMatch()
        setupSubmitButton()

        // Nạp dữ liệu cục bộ ban đầu, sau đó ưu tiên đồng bộ dữ liệu thật từ API
        allMovies = buildFallbackMovies()
        refreshTabCounts()
        renderMovieList()
        updateSubmitFooter()
        loadMoviesAndShowtimesFromApi()
    }

    private fun setupRecipientInfo() {
        val user = CineConnectStateManager.getUser(targetFriend)
        binding.header.title = "Chọn phim mời xem"
        binding.tvInviteTargetTitle.text = "Đang mời: $targetFriend"
        binding.tvInviteTargetSubtitle.text = "Chọn phim và suất chiếu phù hợp cho cả hai."
        binding.ivInviteTargetAvatar.setImageResource(user.avatarRes)
        binding.ivInviteTargetAvatar.imageTintList = null
        binding.ivInviteTargetAvatar.scaleType = ImageView.ScaleType.CENTER_CROP
        binding.viewInviteTargetOnline.visibility = if (user.isOnline) View.VISIBLE else View.GONE
        binding.tvInviteFooterNotice.text =
            "Gửi lời mời chỉ tạo lời mời trong cuộc trò chuyện với $targetFriend (chưa đặt vé hay thanh toán). Chỉ tiến hành đặt vé sau khi lời mời được chấp nhận."
    }

    private fun setupHeader() {
        binding.header.onBackClick = {
            val popped = try { findNavController().popBackStack() } catch (_: Exception) { false }
            if (!popped) {
                requireActivity().onBackPressedDispatcher.onBackPressed()
            }
        }
    }

    private fun setupTabsAndFreeMatch() {
        binding.tabNowShowing.setOnClickListener {
            if (currentTab != InviteTab.NOW_SHOWING) {
                currentTab = InviteTab.NOW_SHOWING
                updateTabVisuals()
                renderMovieList()
                updateSubmitFooter()
            }
        }

        binding.tabSharedList.setOnClickListener {
            if (currentTab != InviteTab.SHARED_FAVORITES) {
                currentTab = InviteTab.SHARED_FAVORITES
                updateTabVisuals()
                // Nếu phim đang chọn không thuộc tab Phim cả hai yêu thích thì xóa chọn để tránh gửi nhầm
                if (visibleMovies().none { it.movieId == selectedMovieId }) {
                    clearSelection()
                }
                renderMovieList()
                updateSubmitFooter()
            }
        }

        // Ghép rảnh: chỉ gợi ý khung giờ buổi tối phù hợp cho cả hai, KHÔNG tự ý đặt/gửi thay người dùng
        binding.btnFreeMatch.setOnClickListener {
            val activeMovie = getSelectedMovie()
            if (activeMovie == null) {
                showCineMessage(
                    "Ghép lịch rảnh với $targetFriend",
                    subtitle = "Khung giờ gợi ý phù hợp cho cả hai: 18:00 - 21:30. Hãy chọn một phim để xem các suất giờ đẹp."
                )
                return@setOnClickListener
            }

            val eveningSlot = activeMovie.showtimes.firstOrNull { slot ->
                val hour = slot.timeText.substringBefore(":").toIntOrNull() ?: 0
                hour in 18..22
            } ?: activeMovie.showtimes.firstOrNull()

            if (eveningSlot == null) {
                showCineMessage(
                    "Chưa có suất chiếu khả dụng",
                    subtitle = "Phim ${activeMovie.title} hiện chưa có suất chiếu phù hợp để ghép lịch."
                )
            } else {
                // Chỉ mở sẵn ngày phù hợp để người dùng tự xem & xác nhận chọn suất, không tự đặt suất thay người dùng
                selectedDateRaw = eveningSlot.dateRaw
                renderMovieList()
                showCineMessage(
                    "Gợi ý giờ rảnh cùng $targetFriend",
                    subtitle = "Gợi ý suất ${eveningSlot.timeText} (${eveningSlot.dateDisplay}) tại ${eveningSlot.cinemaName}. Chạm suất chiếu để chọn."
                )
            }
        }

        updateTabVisuals()
    }

    private fun updateTabVisuals() {
        val isNowShowing = currentTab == InviteTab.NOW_SHOWING
        binding.tabNowShowing.backgroundTintList = ColorStateList.valueOf(
            if (isNowShowing) Color.WHITE else Color.TRANSPARENT
        )
        binding.tabSharedList.backgroundTintList = ColorStateList.valueOf(
            if (!isNowShowing) Color.WHITE else Color.TRANSPARENT
        )
        binding.tvTabNowShowingLabel.setTextColor(
            if (isNowShowing) "#0F172A".toColorInt() else "#475569".toColorInt()
        )
        binding.tvTabNowShowingLabel.setTypeface(null, if (isNowShowing) Typeface.BOLD else Typeface.NORMAL)
        binding.ivTabNowShowing.imageTintList = ColorStateList.valueOf(
            if (isNowShowing) "#4F46E5".toColorInt() else "#64748B".toColorInt()
        )

        binding.tvTabSharedListLabel.setTextColor(
            if (!isNowShowing) "#0F172A".toColorInt() else "#475569".toColorInt()
        )
        binding.tvTabSharedListLabel.setTypeface(null, if (!isNowShowing) Typeface.BOLD else Typeface.NORMAL)
        binding.ivTabSharedList.imageTintList = ColorStateList.valueOf(
            if (!isNowShowing) "#4F46E5".toColorInt() else "#64748B".toColorInt()
        )
    }

    private fun loadMoviesAndShowtimesFromApi() {
        val ctx = context ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val catalogApi = ApiClient.service<CatalogApiService>(ctx)
                val moviesResp = catalogApi.getMovies(status = "DANG_CHIEU")
                val showtimesResp = catalogApi.getShowtimes()
                if (!isAdded || _binding == null) return@launch

                val apiMovies = moviesResp.body()?.data.orEmpty()
                if (!moviesResp.isSuccessful || apiMovies.isEmpty()) return@launch

                val openShowtimes = showtimesResp.body()?.data.orEmpty().filter {
                    it.trangThai.equals("MO_BAN", ignoreCase = true)
                }
                val showtimesByMovie = openShowtimes.groupBy { it.maPhim }
                val targetUser = CineConnectStateManager.getUser(targetFriend)

                allMovies = apiMovies.map { dto ->
                    val movieSlots = showtimesByMovie[dto.maPhim].orEmpty()
                        .sortedWith(compareBy<ShowtimeDto> { it.ngayChieu }.thenBy { it.gioBatDau })
                        .map { st ->
                            val rawDate = st.ngayChieu.take(10)
                            InviteShowtimeItem(
                                showtimeId = st.maSuatChieu,
                                movieId = st.maPhim,
                                dateRaw = rawDate,
                                dateDisplay = formatDateLabel(rawDate),
                                timeText = st.gioBatDau.take(5),
                                cinemaName = st.tenRap.ifBlank { "CineNow" },
                                roomName = st.tenPhong,
                                formatName = st.tenDinhDang.ifBlank { "2D" }
                            )
                        }

                    val inTargetFavorites = targetUser.favoriteMovies.any { fav ->
                        fav.equals(dto.tenPhim, ignoreCase = true) ||
                            dto.tenPhim.contains(fav, ignoreCase = true) ||
                            fav.contains(dto.tenPhim, ignoreCase = true)
                    }
                    // Chỉ đánh dấu "Phim cả hai yêu thích" khi cả người dùng hiện tại (daBatNhacNho) và bạn bè đều thực sự có phim này
                    val isTrulyShared = dto.daBatNhacNho && inTargetFavorites

                    val computedMatch = computeRealMatchPercent(dto, targetUser)

                    InviteMovieItem(
                        movieId = dto.maPhim,
                        title = dto.tenPhim,
                        genresText = dto.theLoais.joinToString(", ").ifBlank { "Điện ảnh" },
                        durationMin = dto.thoiLuongPhut,
                        ageRating = dto.phanLoaiTuoi.ifBlank { "P" },
                        rating = dto.diemDanhGiaTB,
                        matchPercent = computedMatch,
                        posterRes = resolvePosterDrawable(dto.tenPhim),
                        isSharedFavorite = isTrulyShared,
                        showtimes = movieSlots
                    )
                }

                // Kiểm tra lại lựa chọn hiện tại sau khi dữ liệu thật về
                if (allMovies.none { it.movieId == selectedMovieId }) {
                    clearSelection()
                }
                refreshTabCounts()
                renderMovieList()
                updateSubmitFooter()
            } catch (_: Exception) {
                // Giữ dữ liệu cục bộ nếu server chưa chạy / offline
            }
        }
    }

    private fun computeRealMatchPercent(
        movie: MovieListItemDto,
        targetUser: CineConnectStateManager.CineUser
    ): Int? {
        if (movie.theLoais.isEmpty() || targetUser.genres.isEmpty()) return null
        val matchedGenres = movie.theLoais.count { movieGenre ->
            targetUser.genres.any { userGenre ->
                userGenre.equals(movieGenre, ignoreCase = true) ||
                    userGenre.contains(movieGenre, ignoreCase = true) ||
                    movieGenre.contains(userGenre, ignoreCase = true)
            }
        }
        if (matchedGenres == 0) {
            return movie.tyLeKhuyenNghi.takeIf { it > 0 }
        }
        val base = targetUser.matchPercent.coerceIn(70, 99)
        return (base + matchedGenres * 2).coerceAtMost(99)
    }

    private fun visibleMovies(): List<InviteMovieItem> {
        return when (currentTab) {
            InviteTab.NOW_SHOWING -> allMovies
            InviteTab.SHARED_FAVORITES -> allMovies.filter { it.isSharedFavorite }
        }
    }

    private fun getSelectedMovie(): InviteMovieItem? {
        val id = selectedMovieId ?: return null
        return visibleMovies().firstOrNull { it.movieId == id }
    }

    private fun selectMovie(movie: InviteMovieItem) {
        if (selectedMovieId == movie.movieId) return
        // Đổi sang phim mới -> xóa hoàn toàn ngày và suất chiếu của phim cũ để tránh gửi nhầm
        selectedMovieId = movie.movieId
        selectedShowtime = null
        selectedDateRaw = movie.showtimes.firstOrNull()?.dateRaw
        renderMovieList()
        updateSubmitFooter()
    }

    private fun clearSelection() {
        selectedMovieId = null
        selectedDateRaw = null
        selectedShowtime = null
    }

    private fun refreshTabCounts() {
        binding.tvNowShowingCount.text = allMovies.size.toString()
        binding.tvSharedListCount.text = allMovies.count { it.isSharedFavorite }.toString()
    }

    private fun renderMovieList() {
        val container = binding.layoutMoviesContainer
        container.removeAllViews()

        val list = visibleMovies()
        if (list.isEmpty()) {
            binding.layoutEmptyState.visibility = View.VISIBLE
            if (currentTab == InviteTab.SHARED_FAVORITES) {
                binding.tvEmptyTitle.text = "Chưa có phim nào cả hai cùng yêu thích"
                binding.tvEmptySubtitle.text =
                    "Danh sách yêu thích của bạn và $targetFriend hiện chưa có phim trùng nhau. Bạn có thể chuyển sang tab \"Phim đang chiếu\" để chọn phim."
            } else {
                binding.tvEmptyTitle.text = "Hiện chưa có phim đang chiếu"
                binding.tvEmptySubtitle.text = "Vui lòng quay lại sau khi rạp cập nhật lịch chiếu mới."
            }
            return
        }

        binding.layoutEmptyState.visibility = View.GONE
        val density = resources.displayMetrics.density
        for (movie in list) {
            container.addView(createMovieCardView(movie, density))
        }
    }

    private fun createMovieCardView(movie: InviteMovieItem, density: Float): View {
        val dp = { value: Int -> (value * density).toInt() }
        val isSelected = selectedMovieId == movie.movieId

        val card = CardView(requireContext()).apply {
            radius = 16f * density
            cardElevation = if (isSelected) 3f * density else 1f * density
            setCardBackgroundColor(if (isSelected) "#F8F7FF".toColorInt() else Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
            setOnClickListener { selectMovie(movie) }
        }

        val root = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            val pad = dp(14)
            setPadding(pad, pad, pad, pad)
        }

        // Hàng đầu: Tương thích (chỉ hiện khi có dữ liệu thật, không lặp nhãn) + trạng thái chọn
        val topRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        if (movie.matchPercent != null && movie.matchPercent > 0) {
            val tvMatch = TextView(requireContext()).apply {
                text = "Khớp gu: ${movie.matchPercent}%"
                textSize = 10.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor("#4F46E5".toColorInt())
                setBackgroundResource(R.drawable.bg_rounded_icon)
                backgroundTintList = ColorStateList.valueOf("#EEF2FF".toColorInt())
                setPadding(dp(8), dp(3), dp(8), dp(3))
            }
            topRow.addView(tvMatch)
        }

        val spacer = View(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        }
        topRow.addView(spacer)

        val tvSelectBadge = TextView(requireContext()).apply {
            text = if (isSelected) "Đang chọn" else "Chọn phim"
            textSize = 10.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(if (isSelected) Color.WHITE else "#4F46E5".toColorInt())
            setBackgroundResource(R.drawable.bg_rounded_icon)
            backgroundTintList = ColorStateList.valueOf(
                if (isSelected) "#5B3DF5".toColorInt() else "#EEF2FF".toColorInt()
            )
            setPadding(dp(9), dp(3), dp(9), dp(3))
        }
        topRow.addView(tvSelectBadge)
        root.addView(topRow)

        // Hàng thông tin phim: Poster + tên, thể loại, thời lượng, độ tuổi, điểm đánh giá, số rạp/suất
        val infoRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        }

        val posterCard = CardView(requireContext()).apply {
            radius = 10f * density
            cardElevation = 0f
            layoutParams = LinearLayout.LayoutParams(dp(80), dp(114))
        }
        val posterFrame = FrameLayout(requireContext())
        val ivPoster = ImageView(requireContext()).apply {
            setImageResource(movie.posterRes)
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        val tvAge = TextView(requireContext()).apply {
            text = movie.ageRating
            textSize = 9f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setBackgroundResource(R.drawable.bg_rounded_icon)
            backgroundTintList = ColorStateList.valueOf("#CC0F172A".toColorInt())
            setPadding(dp(5), dp(2), dp(5), dp(2))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(dp(5), dp(5), 0, 0) }
        }
        posterFrame.addView(ivPoster)
        posterFrame.addView(tvAge)
        posterCard.addView(posterFrame)

        val detailsCol = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(12)
            }
        }
        val tvTitle = TextView(requireContext()).apply {
            text = movie.title
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor("#0F172A".toColorInt())
        }
        val tvMeta = TextView(requireContext()).apply {
            text = "${movie.genresText} • ${movie.durationMin} phút • ${movie.ageRating}"
            textSize = 11.5f
            setTextColor("#64748B".toColorInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(3) }
        }
        detailsCol.addView(tvTitle)
        detailsCol.addView(tvMeta)

        if (movie.rating > 0.0) {
            val ratingRow = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(5) }
            }
            val starIv = ImageView(requireContext()).apply {
                setImageResource(R.drawable.ic_md_star)
                imageTintList = ColorStateList.valueOf("#F59E0B".toColorInt())
                layoutParams = LinearLayout.LayoutParams(dp(13), dp(13))
            }
            val tvRating = TextView(requireContext()).apply {
                text = String.format(Locale.US, "%.1f/10", movie.rating)
                textSize = 11.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor("#0F172A".toColorInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = dp(4) }
            }
            ratingRow.addView(starIv)
            ratingRow.addView(tvRating)
            detailsCol.addView(ratingRow)
        }

        val cinemaNames = movie.showtimes.map { it.cinemaName }.distinct()
        val availabilityText = if (movie.showtimes.isEmpty()) {
            "Hiện chưa có suất chiếu mở bán"
        } else {
            "${movie.showtimes.size} suất chiếu tại ${cinemaNames.joinToString(", ")}"
        }
        val tvAvailability = TextView(requireContext()).apply {
            text = availabilityText
            textSize = 11f
            setTextColor(if (movie.showtimes.isEmpty()) "#94A3B8".toColorInt() else "#4F46E5".toColorInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        }
        detailsCol.addView(tvAvailability)

        infoRow.addView(posterCard)
        infoRow.addView(detailsCol)
        root.addView(infoRow)

        // Khi phim đang được chọn: hiển thị ngày chiếu & suất chiếu gắn đúng với phim này
        if (isSelected) {
            val divider = View(requireContext()).apply {
                setBackgroundColor("#E2E8F0".toColorInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(1)
                ).apply { topMargin = dp(12) }
            }
            root.addView(divider)

            val availableDates = movie.showtimes
                .map { it.dateRaw to it.dateDisplay }
                .distinctBy { it.first }

            if (availableDates.isEmpty()) {
                val tvNoSlots = TextView(requireContext()).apply {
                    text = "Phim này chưa có suất chiếu khả dụng. Vui lòng chọn phim khác."
                    textSize = 11.5f
                    setTextColor("#DC2626".toColorInt())
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = dp(10) }
                }
                root.addView(tvNoSlots)
            } else {
                val activeDate = selectedDateRaw?.takeIf { raw -> availableDates.any { it.first == raw } }
                    ?: availableDates.first().first
                selectedDateRaw = activeDate

                val tvDateHeader = TextView(requireContext()).apply {
                    text = "Chọn ngày chiếu:"
                    textSize = 11.5f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor("#334155".toColorInt())
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = dp(10) }
                }
                root.addView(tvDateHeader)

                val dateScroll = HorizontalScrollView(requireContext()).apply {
                    isHorizontalScrollBarEnabled = false
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = dp(6) }
                }
                val dateRow = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.HORIZONTAL
                }
                for ((rawDate, label) in availableDates) {
                    val isDateActive = rawDate == activeDate
                    val chip = TextView(requireContext()).apply {
                        text = label
                        textSize = 11f
                        setTypeface(null, if (isDateActive) Typeface.BOLD else Typeface.NORMAL)
                        setTextColor(if (isDateActive) Color.WHITE else "#334155".toColorInt())
                        setBackgroundResource(R.drawable.bg_rounded_icon)
                        backgroundTintList = ColorStateList.valueOf(
                            if (isDateActive) "#5B3DF5".toColorInt() else "#F1F5F9".toColorInt()
                        )
                        setPadding(dp(12), dp(7), dp(12), dp(7))
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply { marginEnd = dp(8) }
                        setOnClickListener {
                            if (selectedDateRaw != rawDate) {
                                selectedDateRaw = rawDate
                                // Đổi ngày -> xóa suất cũ nếu suất cũ không thuộc ngày mới
                                if (selectedShowtime?.dateRaw != rawDate) {
                                    selectedShowtime = null
                                }
                                renderMovieList()
                                updateSubmitFooter()
                            }
                        }
                    }
                    dateRow.addView(chip)
                }
                dateScroll.addView(dateRow)
                root.addView(dateScroll)

                val tvSlotHeader = TextView(requireContext()).apply {
                    text = "Chọn rạp và suất chiếu:"
                    textSize = 11.5f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor("#334155".toColorInt())
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = dp(10) }
                }
                root.addView(tvSlotHeader)

                val slotsForDate = movie.showtimes.filter { it.dateRaw == activeDate }
                for (slot in slotsForDate) {
                    val isSlotSelected = selectedShowtime?.showtimeId == slot.showtimeId &&
                        selectedShowtime?.movieId == movie.movieId
                    val slotRow = LinearLayout(requireContext()).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setBackgroundResource(R.drawable.bg_rounded_icon)
                        backgroundTintList = ColorStateList.valueOf(
                            if (isSlotSelected) "#EEF2FF".toColorInt() else "#F8FAFC".toColorInt()
                        )
                        setPadding(dp(12), dp(9), dp(12), dp(9))
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply { topMargin = dp(6) }
                        setOnClickListener {
                            selectedMovieId = movie.movieId
                            selectedDateRaw = slot.dateRaw
                            selectedShowtime = slot
                            renderMovieList()
                            updateSubmitFooter()
                        }
                    }

                    val tvTime = TextView(requireContext()).apply {
                        text = slot.timeText
                        textSize = 13f
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(if (isSlotSelected) "#4F46E5".toColorInt() else "#0F172A".toColorInt())
                        setBackgroundResource(R.drawable.bg_rounded_icon)
                        backgroundTintList = ColorStateList.valueOf(
                            if (isSlotSelected) "#FFFFFF".toColorInt() else "#E2E8F0".toColorInt()
                        )
                        setPadding(dp(10), dp(4), dp(10), dp(4))
                    }

                    val slotInfoCol = LinearLayout(requireContext()).apply {
                        orientation = LinearLayout.VERTICAL
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                            marginStart = dp(10)
                        }
                    }
                    val tvCinema = TextView(requireContext()).apply {
                        text = slot.cinemaName
                        textSize = 12f
                        setTypeface(null, Typeface.BOLD)
                        setTextColor("#0F172A".toColorInt())
                    }
                    val roomSuffix = if (slot.roomName.isNotBlank()) " • ${slot.roomName}" else ""
                    val tvFormat = TextView(requireContext()).apply {
                        text = "${slot.formatName}$roomSuffix"
                        textSize = 10.5f
                        setTextColor("#64748B".toColorInt())
                    }
                    slotInfoCol.addView(tvCinema)
                    slotInfoCol.addView(tvFormat)

                    val tvPicked = TextView(requireContext()).apply {
                        text = if (isSlotSelected) "✓ Đã chọn" else "Chọn"
                        textSize = 11f
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(if (isSlotSelected) "#4F46E5".toColorInt() else "#64748B".toColorInt())
                    }

                    slotRow.addView(tvTime)
                    slotRow.addView(slotInfoCol)
                    slotRow.addView(tvPicked)
                    root.addView(slotRow)
                }
            }
        }

        card.addView(root)
        return card
    }

    private fun updateSubmitFooter() {
        val movie = getSelectedMovie()
        val slot = selectedShowtime?.takeIf { movie != null && it.movieId == movie.movieId }
        val btn = binding.btnSubmitMovieInvite

        when {
            isSubmitting -> {
                btn.text = "Đang gửi lời mời..."
                btn.isEnabled = false
                btn.backgroundTintList = ColorStateList.valueOf("#94A3B8".toColorInt())
                btn.setTextColor(Color.WHITE)
                btn.iconTint = ColorStateList.valueOf(Color.WHITE)
            }
            movie != null && slot != null -> {
                binding.tvSelectionSummary.text =
                    "Đang chọn: ${movie.title} • ${slot.timeText} (${slot.dateDisplay}) • ${slot.cinemaName}"
                btn.text = "Gửi lời mời xem phim"
                btn.isEnabled = true
                btn.backgroundTintList = ColorStateList.valueOf("#5B3DF5".toColorInt())
                btn.setTextColor(Color.WHITE)
                btn.iconTint = ColorStateList.valueOf(Color.WHITE)
            }
            movie != null -> {
                binding.tvSelectionSummary.text =
                    "Đã chọn \"${movie.title}\" — vui lòng chọn một suất chiếu bên trên để gửi lời mời."
                btn.text = "Chọn suất chiếu để tiếp tục"
                btn.isEnabled = true
                btn.backgroundTintList = ColorStateList.valueOf("#CBD5E1".toColorInt())
                btn.setTextColor("#475569".toColorInt())
                btn.iconTint = ColorStateList.valueOf("#475569".toColorInt())
            }
            else -> {
                binding.tvSelectionSummary.text =
                    "Vui lòng chọn một phim và suất chiếu phù hợp để gửi lời mời cho $targetFriend."
                btn.text = "Chọn phim và suất chiếu"
                btn.isEnabled = true
                btn.backgroundTintList = ColorStateList.valueOf("#CBD5E1".toColorInt())
                btn.setTextColor("#475569".toColorInt())
                btn.iconTint = ColorStateList.valueOf("#475569".toColorInt())
            }
        }
    }

    private fun setupSubmitButton() {
        binding.btnSubmitMovieInvite.setOnClickListener {
            if (isSubmitting) return@setOnClickListener

            val movie = getSelectedMovie()
            if (movie == null) {
                showCineMessage("Chưa chọn phim", subtitle = "Vui lòng chọn một phim trong danh sách trước khi gửi lời mời.")
                return@setOnClickListener
            }

            val slot = selectedShowtime?.takeIf { it.movieId == movie.movieId }
            if (slot == null) {
                showCineMessage(
                    "Chưa chọn suất chiếu",
                    subtitle = "Vui lòng chọn ngày và suất chiếu cụ thể cho phim \"${movie.title}\"."
                )
                return@setOnClickListener
            }

            isSubmitting = true
            updateSubmitFooter()

            val showtimeDisplay = "${slot.timeText} • ${slot.dateDisplay}"
            val cinemaDisplay = if (slot.roomName.isNotBlank()) {
                "${slot.cinemaName} (${slot.formatName})"
            } else {
                slot.cinemaName
            }
            val isoShowtime = "${slot.dateRaw}T${slot.timeText}:00"
            val inviteBody = "Mình mời bạn đi xem phim ${movie.title} lúc $showtimeDisplay tại $cinemaDisplay nhé!"
            val sentAt = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

            viewLifecycleOwner.lifecycleScope.launch {
                val ctx = context
                if (ctx != null) {
                    CineConnectStateManager.sendMovieInviteSync(
                        context = ctx,
                        userName = targetFriend,
                        movieId = movie.movieId,
                        noiDung = inviteBody,
                        thoiGianMoiChieu = isoShowtime
                    )
                }

                // Luôn gắn chính xác phim, ID phim, rạp và suất chiếu vào đúng cuộc trò chuyện với targetFriend
                CineConnectStateManager.addMessage(
                    userName = targetFriend,
                    message = CineConnectStateManager.ChatMessage(
                        senderName = "Tôi",
                        message = inviteBody,
                        time = sentAt,
                        isMe = true,
                        isMovieInvite = true,
                        movieId = movie.movieId,
                        movieTitle = movie.title,
                        movieShowtime = showtimeDisplay,
                        movieCinema = cinemaDisplay,
                        inviteStatus = "CHO_PHAN_HOI"
                    )
                )

                if (!isAdded || _binding == null) return@launch
                isSubmitting = false
                updateSubmitFooter()
                showCineMessage(
                    "Đã gửi lời mời",
                    subtitle = "${movie.title} • $showtimeDisplay • ${slot.cinemaName}"
                )

                // Mở hoặc quay lại đúng cuộc trò chuyện với người nhận để thấy ngay lời mời vừa gửi
                try {
                    val nav = findNavController()
                    if (nav.previousBackStackEntry?.destination?.id == R.id.chatFragment) {
                        nav.popBackStack()
                    } else {
                        nav.navigate(
                            R.id.chatFragment,
                            bundleOf("friend_name" to targetFriend)
                        )
                    }
                } catch (_: Exception) {
                    parentFragmentManager.popBackStack()
                }
            }
        }
    }

    private fun formatDateLabel(rawDate: String): String {
        val parts = rawDate.split("-")
        if (parts.size == 3) {
            val todayRaw = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val ddMm = "${parts[2]}/${parts[1]}"
            return if (rawDate == todayRaw) "Hôm nay ($ddMm)" else ddMm
        }
        return rawDate
    }

    private fun resolvePosterDrawable(movieTitle: String): Int {
        val lower = movieTitle.lowercase(Locale.ROOT)
        return when {
            lower.contains("hành tinh cát") || lower.contains("dune") -> R.drawable.poster_hanh_tinh_cat_2
            lower.contains("lật mặt") -> R.drawable.poster_lat_mat_8
            lower.contains("deadpool") || lower.contains("wolverine") -> R.drawable.poster_deadpool_wolverine
            lower.contains("cảm xúc") || lower.contains("inside out") -> R.drawable.poster_nhung_manh_ghep_cam_xuc
            lower.contains("avatar") -> R.drawable.poster_avatar_lua_va_tro_tan
            lower.contains("oppenheimer") -> R.drawable.poster_oppenheimer
            lower.contains("mai") -> R.drawable.poster_mai
            lower.contains("giấc mơ") -> R.drawable.poster_ke_trom_giac_mo
            else -> R.drawable.poster_hanh_tinh_cat_2
        }
    }

    private fun buildFallbackMovies(): List<InviteMovieItem> {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val tomorrow = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            .format(Date(System.currentTimeMillis() + 86_400_000L))
        val todayLabel = formatDateLabel(today)
        val tomorrowLabel = formatDateLabel(tomorrow)
        val targetUser = CineConnectStateManager.getUser(targetFriend)

        return listOf(
            InviteMovieItem(
                movieId = 1,
                title = "Dune: Hành Tinh Cát - Phần Hai",
                genresText = "Khoa học viễn tưởng, Hành động",
                durationMin = 166,
                ageRating = "T13",
                rating = 9.1,
                matchPercent = targetUser.matchPercent.takeIf { it > 0 },
                posterRes = R.drawable.poster_hanh_tinh_cat_2,
                isSharedFavorite = false,
                showtimes = listOf(
                    InviteShowtimeItem(101, 1, today, todayLabel, "19:00", "CineNow Landmark 81", "Phòng IMAX 01", "IMAX Laser"),
                    InviteShowtimeItem(102, 1, today, todayLabel, "21:15", "CineNow Landmark 81", "Phòng IMAX 01", "IMAX Laser"),
                    InviteShowtimeItem(103, 1, tomorrow, tomorrowLabel, "19:30", "CineNow Bitexco Q1", "Phòng 02", "2D")
                )
            ),
            InviteMovieItem(
                movieId = 2,
                title = "Lật Mặt 8: Vòng Tay Nắng",
                genresText = "Gia đình, Tâm lý",
                durationMin = 132,
                ageRating = "K",
                rating = 8.4,
                matchPercent = (targetUser.matchPercent - 4).takeIf { it > 60 },
                posterRes = R.drawable.poster_lat_mat_8,
                isSharedFavorite = false,
                showtimes = listOf(
                    InviteShowtimeItem(201, 2, today, todayLabel, "18:30", "CineNow Hai Bà Trưng", "Phòng 02", "2D"),
                    InviteShowtimeItem(202, 2, tomorrow, tomorrowLabel, "20:00", "CineNow Landmark 81", "Phòng 03", "2D")
                )
            ),
            InviteMovieItem(
                movieId = 3,
                title = "Deadpool & Wolverine",
                genresText = "Hành động, Hài hước",
                durationMin = 128,
                ageRating = "T18",
                rating = 8.7,
                matchPercent = (targetUser.matchPercent - 2).takeIf { it > 60 },
                posterRes = R.drawable.poster_deadpool_wolverine,
                isSharedFavorite = false,
                showtimes = listOf(
                    InviteShowtimeItem(301, 3, today, todayLabel, "20:15", "CineNow Bitexco Q1", "Phòng 01", "IMAX 2D"),
                    InviteShowtimeItem(302, 3, tomorrow, tomorrowLabel, "19:45", "CineNow Hai Bà Trưng", "Phòng 01", "2D")
                )
            )
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
