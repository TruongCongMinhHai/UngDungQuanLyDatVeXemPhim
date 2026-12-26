package com.ute.cinenow.ui.seat

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.graphics.toColorInt
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentSeatSelectionBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.CatalogApiService
import com.ute.cinenow.network.TokenManager
import com.ute.cinenow.ui.movie.MovieDetailFragment
import com.ute.cinenow.ui.movie.MovieDetailSamples
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class SeatSelectionFragment : Fragment() {

    private data class SeatViewHolder(
        val container: FrameLayout,
        val label: TextView,
        val star: ImageView
    )

    private var _binding: FragmentSeatSelectionBinding? = null
    private val binding get() = _binding!!

    // Bản đồ ghế hiện tại (mặc định MockSeatRepository, sẽ cập nhật bằng API thật khi có arg_showtime_id > 0)
    private var allSeatsMap: MutableMap<String, Seat> =
        MockSeatRepository.getSeats().associateBy { it.seatId }.toMutableMap()
    private var usingLiveApi: Boolean = false
    private var isHoldingSeats: Boolean = false

    // Thông tin suất chiếu nhận từ ShowtimeFragment -> SmartSeatSetupFragment
    private var showtimeId: Int = 0
    private var movieTitle: String = "Hành Tinh Cát: Phần 2"
    private var showTimeText: String = "16:45"
    private var cinemaShortText: String = "Landmark 81"
    private var cinemaFullText: String = "CineNow Landmark 81"
    private var roomNameText: String = "Phòng 03"
    private var dateLabelText: String = "Hôm nay"
    private var formatText: String = "IMAX 2D"

    // Nhóm ghế ban đầu do SmartSeat gợi ý (chỉ gợi ý cục bộ, không giả lập giữ ghế server)
    private var initialSuggestedSeats: List<Seat> = emptyList()
    // Danh sách ghế đang được người dùng chọn
    private val selectedSeats = mutableListOf<Seat>()

    private var useSmartSuggestion: Boolean = false
    private var userManuallyEditedSeats: Boolean = false
    private var seatPreference: SeatPreference = SeatPreference()
    private var seatSuggestion: SeatSuggestion? = null
    private var peopleCount: Int = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val args = arguments
        useSmartSuggestion = args?.getBoolean(ARG_USE_SMART_SUGGESTION, false) ?: false

        @Suppress("DEPRECATION")
        val passedPref = args?.getSerializable(ARG_SEAT_PREFERENCE) as? SeatPreference
        @Suppress("DEPRECATION")
        val passedSuggestion = args?.getSerializable(ARG_SEAT_SUGGESTION) as? SeatSuggestion

        peopleCount = passedPref?.numberOfPeople ?: (args?.getInt(ARG_PEOPLE_COUNT, 1) ?: 1).coerceIn(1, 6)
        seatPreference = passedPref ?: SeatPreference(numberOfPeople = peopleCount)
        seatSuggestion = passedSuggestion

        showtimeId = args?.getInt("arg_showtime_id", 0) ?: 0
        val passedTitle = args?.getString(MovieDetailFragment.ARG_MOVIE_TITLE)
        val movieDetail = MovieDetailSamples.find(passedTitle)
        movieTitle = passedTitle?.takeIf { it.isNotBlank() } ?: movieDetail.title.ifBlank { "Hành Tinh Cát: Phần 2" }
        showTimeText = args?.getString("showtime")?.takeIf { it.isNotBlank() } ?: "16:45"
        cinemaShortText = args?.getString("cinema")?.takeIf { it.isNotBlank() } ?: "Landmark 81"
        cinemaFullText = args?.getString("cinemaFull")?.takeIf { it.isNotBlank() } ?: cinemaShortText
        roomNameText = args?.getString("roomName")?.takeIf { it.isNotBlank() } ?: "Phòng 03"
        dateLabelText = args?.getString("dateLabel")?.takeIf { it.isNotBlank() } ?: "Hôm nay"
        formatText = args?.getString("format")?.takeIf { it.isNotBlank() } ?: "IMAX 2D"

        if (useSmartSuggestion) {
            if (passedSuggestion != null && passedSuggestion.isSuccess) {
                initialSuggestedSeats = passedSuggestion.seats
            } else {
                val suggestion = SmartSeatAlgorithm.findBestSeats(seatPreference, allSeatsMap.values.toList())
                seatSuggestion = suggestion
                initialSuggestedSeats = suggestion.seats
            }
            selectedSeats.clear()
            selectedSeats.addAll(initialSuggestedSeats)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSeatSelectionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupMovieInfo()
        setupSuggestionModeUI()
        setupSeatClickListeners()
        setupActions()
        refreshSeatUI()
        loadLiveSeatMapFromApi()
    }

    private fun setupMovieInfo() {
        binding.cineHeader.onBackClick = {
            try {
                findNavController().popBackStack()
            } catch (_: Exception) {
                parentFragmentManager.popBackStack()
            }
        }
        binding.tvRoomTitle.text = "• Sơ đồ $roomNameText"
        binding.tvShowtimeInfo.text = "$showTimeText • $movieTitle • $formatText • $cinemaShortText"
    }

    private fun loadLiveSeatMapFromApi(clearCurrentSelection: Boolean = false) {
        val ctx = context ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // Nếu màn trước chưa truyền arg_showtime_id, tự dò suất MO_BAN đầu tiên qua GET /api/showtimes
                if (showtimeId <= 0) {
                    val catalogApi = ApiClient.service<CatalogApiService>(ctx)
                    val stResp = catalogApi.getShowtimes()
                    val openList = stResp.body()?.data.orEmpty().filter {
                        it.trangThai.equals("MO_BAN", ignoreCase = true)
                    }
                    val picked = openList.firstOrNull {
                        it.tenPhim.contains(movieTitle, ignoreCase = true) ||
                            movieTitle.contains(it.tenPhim, ignoreCase = true)
                    } ?: openList.firstOrNull()
                    if (picked != null) {
                        showtimeId = picked.maSuatChieu
                    }
                }
                if (showtimeId <= 0) return@launch

                val seatApi = ApiClient.service<SeatApiService>(ctx)
                val response = seatApi.getShowtimeSeats(showtimeId)
                if (!isAdded || _binding == null) return@launch

                val data = response.body()?.data
                if (!response.isSuccessful || data == null || data.seats.isEmpty()) {
                    return@launch
                }

                usingLiveApi = true
                movieTitle = data.tenPhim.ifBlank { movieTitle }
                roomNameText = data.tenPhong.ifBlank { roomNameText }
                formatText = data.tenDinhDang.ifBlank { formatText }
                cinemaFullText = data.tenRap.ifBlank { cinemaFullText }
                cinemaShortText = data.tenNgan.ifBlank { cinemaShortText }
                showTimeText = data.gioBatDau.take(5).ifBlank { showTimeText }
                binding.tvRoomTitle.text = "• Sơ đồ $roomNameText (${data.soGheTrong}/${data.tongSoGhe} ghế trống)"
                binding.tvShowtimeInfo.text = "$showTimeText • $movieTitle • $formatText • $cinemaShortText"

                val domainSeats = SeatApiMapper.toDomainSeats(data)
                allSeatsMap = domainSeats.associateBy { it.seatId }.toMutableMap()

                if (clearCurrentSelection) {
                    selectedSeats.clear()
                } else {
                    // Đồng bộ lại các ghế đang chọn với dữ liệu thật; bỏ những ghế không còn AVAILABLE
                    val refreshedSelection = selectedSeats.mapNotNull { old ->
                        val updated = allSeatsMap[old.seatId]
                        if (updated != null && updated.status == SeatStatus.AVAILABLE) updated else null
                    }
                    selectedSeats.clear()
                    selectedSeats.addAll(refreshedSelection)
                }

                // Nếu bật SmartSeat: chạy lại gợi ý trên sơ đồ ghế thật từ server và áp dụng ngay nếu người dùng chưa tự đổi ghế
                if (useSmartSuggestion) {
                    val liveSuggestion = SmartSeatAlgorithm.findBestSeats(seatPreference, domainSeats)
                    seatSuggestion = liveSuggestion
                    initialSuggestedSeats = if (liveSuggestion.isSuccess) liveSuggestion.seats else emptyList()
                    if (!userManuallyEditedSeats) {
                        selectedSeats.clear()
                        if (initialSuggestedSeats.isNotEmpty()) {
                            selectedSeats.addAll(initialSuggestedSeats)
                        } else if (liveSuggestion.reason.isNotBlank()) {
                            showCineMessage(liveSuggestion.reason)
                        }
                    }
                    setupSuggestionModeUI()
                }

                refreshSeatUI()
            } catch (_: Exception) {
                // Giữ nguyên dữ liệu MockSeatRepository khi server chưa chạy / offline
                usingLiveApi = false
            }
        }
    }

    private fun setupSuggestionModeUI() {
        if (useSmartSuggestion && initialSuggestedSeats.isNotEmpty() && seatSuggestion != null) {
            val suggestion = seatSuggestion!!
            binding.cardSmartSuggestion.visibility = View.VISIBLE
            binding.btnResetSeats.visibility = View.VISIBLE

            val seatNames = initialSuggestedSeats.joinToString(", ") { it.seatId }
            binding.tvSmartBannerTitle.text = "Gợi ý SmartSeat: $seatNames"
            binding.tvSmartMatchBadge.text = "${suggestion.matchPercentage}% Tương thích"
            binding.tvSmartBannerSubtitle.text = suggestion.reason
        } else {
            binding.cardSmartSuggestion.visibility = View.GONE
            binding.btnResetSeats.visibility = View.GONE
        }
    }

    private fun setupActions() {
        binding.btnResetSeats.setOnClickListener {
            if (initialSuggestedSeats.isEmpty()) {
                showCineMessage("Không có ghế gợi ý để khôi phục")
                return@setOnClickListener
            }
            selectedSeats.clear()
            selectedSeats.addAll(initialSuggestedSeats)
            refreshSeatUI()
            showCineMessage("Đã khôi phục nhóm ghế SmartSeat ban đầu")
        }

        binding.btnContinueCheckout.setOnClickListener {
            if (isHoldingSeats) return@setOnClickListener

            if (selectedSeats.isEmpty()) {
                showCineMessage("Vui lòng chọn ghế trước khi tiếp tục")
                return@setOnClickListener
            }

            if(selectedSeats.size != peopleCount)
            {
                showCineMessage(
                    "Bạn phải chọn đúng $peopleCount ghế. Hiện tại đang chọn ${selectedSeats.size} ghế."
                )
                return@setOnClickListener
            }

            if(selectedSeats.map { it.seatId }.distinct().size != selectedSeats.size){
                showCineMessage("Danh sách ghế có ghế bị trùng. Vui lòng chọn lại.")
                return@setOnClickListener
            }

            val sortedSeats = selectedSeats.sortedWith(compareBy<Seat> { it.positionY }.thenBy { it.positionX })
            val ctx = context ?: return@setOnClickListener
            val tokenManager = TokenManager(ctx)
            val apiSeatIds = sortedSeats.map { it.apiSeatId }.filter { it > 0 }

            val canHoldOnServer = usingLiveApi
                && showtimeId > 0
                && tokenManager.isLoggedIn()
                && apiSeatIds.size == sortedSeats.size

            if (!canHoldOnServer) {
                navigateToBookingReview(sortedSeats, holdSessionId = null, holdExpiresAt = null)
                return@setOnClickListener
            }

            // Gọi POST /api/seat-holds để khóa ghế thật trên server trước khi sang BookingReview
            isHoldingSeats = true
            binding.btnContinueCheckout.isEnabled = false

            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val seatApi = ApiClient.service<SeatApiService>(ctx)
                    val resp = seatApi.createSeatHold(
                        SeatHoldRequestDto(
                            maSuatChieu = showtimeId,
                            maGheNgois = apiSeatIds,
                            holdMinutes = 10
                        )
                    )
                    if (!isAdded || _binding == null) return@launch

                    isHoldingSeats = false
                    binding.btnContinueCheckout.isEnabled = true

                    if (resp.isSuccessful && resp.body()?.data != null) {
                        val holdData = resp.body()!!.data!!
                        showCineMessage("Đã giữ ghế tạm trong 10 phút", subtitle = sortedSeats.joinToString(", ") { it.seatId })
                        navigateToBookingReview(
                            sortedSeats = sortedSeats,
                            holdSessionId = holdData.maPhienGiu,
                            holdExpiresAt = holdData.thoiGianHetHan
                        )
                    } else if (resp.code() == 409) {
                        val conflictMsg = SeatApiMapper.extractErrorMessage(
                            resp,
                            "Ghế vừa có người khác giữ hoặc đặt trước. Đang tải lại sơ đồ ghế."
                        )
                        showCineMessage("Ghế không còn trống", subtitle = conflictMsg)
                        loadLiveSeatMapFromApi(clearCurrentSelection = true)
                    } else {
                        val errMsg = SeatApiMapper.extractErrorMessage(
                            resp,
                            "Không thể giữ ghế (HTTP ${resp.code()})."
                        )
                        showCineMessage("Giữ ghế thất bại", subtitle = errMsg)
                    }
                } catch (_: Exception) {
                    if (!isAdded || _binding == null) return@launch
                    isHoldingSeats = false
                    binding.btnContinueCheckout.isEnabled = true
                    showCineMessage("Mất kết nối API", subtitle = "Chuyển tiếp ở chế độ cục bộ")
                    navigateToBookingReview(sortedSeats, holdSessionId = null, holdExpiresAt = null)
                }
            }
        }
    }

    private fun navigateToBookingReview(
        sortedSeats: List<Seat>,
        holdSessionId: String?,
        holdExpiresAt: String?
    ) {
        val seatCodes = ArrayList(sortedSeats.map { it.seatId })
        val seatApiIds = ArrayList(sortedSeats.map { it.apiSeatId }.filter { it > 0 })
        val totalPrice = sortedSeats.sumOf { it.price }

        val reviewArgs = bundleOf(
            MovieDetailFragment.ARG_MOVIE_TITLE to movieTitle,
            "showtime" to showTimeText,
            "cinema" to cinemaShortText,
            "cinemaFull" to cinemaFullText,
            "roomName" to roomNameText,
            "dateLabel" to dateLabelText,
            "format" to formatText,
            "arg_showtime_id" to showtimeId,
            "arg_showtime_info" to "$showTimeText • $formatText",
            "arg_selected_seats" to seatCodes,
            "arg_selected_seat_ids" to seatApiIds,
            "arg_total_price" to totalPrice,
            "arg_hold_session_id" to holdSessionId,
            "arg_hold_expires_at" to holdExpiresAt
        )

        try {
            findNavController().navigate(R.id.bookingReviewFragment, reviewArgs)
        } catch (_: Exception) {
            showCineMessage("Chuyển sang màn hình kiểm tra đặt vé")
        }
    }

    private fun setupSeatClickListeners() {
        val seatMap = buildSeatViewMap()

        for ((seatId, holder) in seatMap) {
            holder.container.setOnClickListener {
                val seatData = allSeatsMap[seatId]
                if (seatData == null) {
                    showCineMessage("Ghế $seatId không thuộc phòng chiếu này")
                    return@setOnClickListener
                }

                when (seatData.status) {
                    SeatStatus.BOOKED -> {
                        showCineMessage("Ghế $seatId đã được đặt trước")
                        return@setOnClickListener
                    }
                    SeatStatus.HELD -> {
                        showCineMessage("Ghế $seatId đang được người khác giữ tạm")
                        return@setOnClickListener
                    }
                    SeatStatus.BLOCKED -> {
                        showCineMessage("Ghế $seatId đang bảo trì / tạm khóa")
                        return@setOnClickListener
                    }
                    SeatStatus.AVAILABLE -> {
                        userManuallyEditedSeats = true
                        val isAlreadySelected = selectedSeats.any { it.seatId == seatId }

                        if (isAlreadySelected) {
                            selectedSeats.removeAll { it.seatId == seatId }
                        } else {
                            if (selectedSeats.size >= peopleCount) {
                                showCineMessage("Tối đa $peopleCount ghế theo số người bạn đã chọn")
                                return@setOnClickListener
                            }
                            selectedSeats.add(seatData)
                        }
                        refreshSeatUI()
                    }
                }
            }
        }
    }

    private fun refreshSeatUI() {
        val bookedBgColor = "#CBD5E1".toColorInt()
        val bookedTextColor = "#94A3B8".toColorInt()
        val heldBgColor = "#FEF3C7".toColorInt()
        val heldTextColor = "#B45309".toColorInt()
        val selectedBgColor = "#5850EC".toColorInt()
        val selectedTextColor = "#FFFFFF".toColorInt()
        val vipBgColor = "#EDE9FE".toColorInt()
        val vipTextColor = "#312E81".toColorInt()
        val standardBgColor = "#F1F5F9".toColorInt()
        val standardTextColor = "#0F172A".toColorInt()

        val seatMap = buildSeatViewMap()

        // Ẩn hẳn các hàng (VD: G, H) không có ghế trong sơ đồ phòng từ API để tránh dư nhãn hàng trống
        for (rowChar in 'A'..'H') {
            val rowHasSeats = !usingLiveApi || allSeatsMap.keys.any {
                it.length >= 2 && it[0].equals(rowChar, ignoreCase = true)
            }
            val rowContainer = seatMap["${rowChar}1"]?.container?.parent as? View
            rowContainer?.visibility = if (rowHasSeats) View.VISIBLE else View.GONE
        }

        for ((seatId, holder) in seatMap) {
            val seat = allSeatsMap[seatId]
            if (seat == null) {
                // Phòng chiếu API (VD: 48 ghế A-F x 1-8) không có cột 9-10 -> dùng GONE để các ghế còn lại tự căn giữa gọn gàng
                holder.container.visibility = if (usingLiveApi) View.GONE else View.VISIBLE
                holder.container.isEnabled = !usingLiveApi
                continue
            }

            holder.container.visibility = View.VISIBLE
            holder.container.isEnabled = true

            val colNumber = seat.number.toString()
            val isSelected = selectedSeats.any { it.seatId == seatId }
            val isVip = seat.seatType == SeatType.VIP

            when {
                seat.status == SeatStatus.BOOKED || seat.status == SeatStatus.BLOCKED -> {
                    holder.label.text = "×"
                    holder.container.backgroundTintList = ColorStateList.valueOf(bookedBgColor)
                    holder.label.setTextColor(bookedTextColor)
                    holder.star.visibility = View.GONE
                }
                seat.status == SeatStatus.HELD -> {
                    holder.label.text = "⏳"
                    holder.container.backgroundTintList = ColorStateList.valueOf(heldBgColor)
                    holder.label.setTextColor(heldTextColor)
                    holder.star.visibility = View.GONE
                }
                isSelected -> {
                    holder.label.text = colNumber
                    holder.container.backgroundTintList = ColorStateList.valueOf(selectedBgColor)
                    holder.label.setTextColor(selectedTextColor)
                    holder.star.visibility = if (isVip) View.VISIBLE else View.GONE
                }
                isVip -> {
                    holder.label.text = colNumber
                    holder.container.backgroundTintList = ColorStateList.valueOf(vipBgColor)
                    holder.label.setTextColor(vipTextColor)
                    holder.star.visibility = View.VISIBLE
                }
                else -> {
                    holder.label.text = colNumber
                    holder.container.backgroundTintList = ColorStateList.valueOf(standardBgColor)
                    holder.label.setTextColor(standardTextColor)
                    holder.star.visibility = View.GONE
                }
            }
        }
        updateCheckoutSummary()
    }

    private fun updateCheckoutSummary() {
        if (selectedSeats.isEmpty()) {
            binding.tvSelectedSeatSummary.text = "Chưa chọn ghế nào"
            binding.tvSmartSeatReason.text = if (useSmartSuggestion && initialSuggestedSeats.isNotEmpty()) {
                "Gợi ý SmartSeat: ${initialSuggestedSeats.joinToString { it.seatId }} (${seatPreference.preferredZone.displayName})."
            } else {
                "Vui lòng chọn đủ $peopleCount ghế trên sơ đồ phòng chiếu."
            }
            binding.tvTotalPrice.text = formatVnd(0L)
            return
        }

        val sorted = selectedSeats.sortedWith(compareBy<Seat> { it.positionY }.thenBy { it.positionX })
        val seatNames = sorted.joinToString(", ") { it.seatId }
        val vipCount = sorted.count { it.seatType == SeatType.VIP }
        val stdCount = sorted.count { it.seatType == SeatType.STANDARD }

        val typeSummary = when {
            vipCount > 0 && stdCount > 0 -> "VIP: $vipCount, Thường: $stdCount"
            vipCount > 0 -> "Ghế VIP ($vipCount)"
            else -> "Ghế thường ($stdCount)"
        }

        binding.tvSelectedSeatSummary.text = "• Đang chọn: $seatNames • $typeSummary"

        binding.tvSmartSeatReason.text = if (sorted.size < peopleCount) {
            "⚠️ Còn thiếu ${peopleCount - sorted.size} ghế theo yêu cầu (Cần chọn đủ $peopleCount ghế)."
        } else {
            val modeLabel = if (usingLiveApi) "dữ liệu API thật" else "chế độ cục bộ"
            "✓ Đã chọn đủ ${sorted.size} ghế tại $roomNameText ($formatText • $modeLabel)."
        }

        val totalAmount = sorted.sumOf { it.price }
        binding.tvTotalPrice.text = formatVnd(totalAmount)
    }

    private fun formatVnd(amount: Long): String {
        val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"))
        return "${formatter.format(amount)}đ"
    }

    private fun buildSeatViewMap(): Map<String, SeatViewHolder> = mapOf(
        "A1" to SeatViewHolder(binding.seatA1, binding.tvSeatA1, binding.ivStarA1),
        "A2" to SeatViewHolder(binding.seatA2, binding.tvSeatA2, binding.ivStarA2),
        "A3" to SeatViewHolder(binding.seatA3, binding.tvSeatA3, binding.ivStarA3),
        "A4" to SeatViewHolder(binding.seatA4, binding.tvSeatA4, binding.ivStarA4),
        "A5" to SeatViewHolder(binding.seatA5, binding.tvSeatA5, binding.ivStarA5),
        "A6" to SeatViewHolder(binding.seatA6, binding.tvSeatA6, binding.ivStarA6),
        "A7" to SeatViewHolder(binding.seatA7, binding.tvSeatA7, binding.ivStarA7),
        "A8" to SeatViewHolder(binding.seatA8, binding.tvSeatA8, binding.ivStarA8),
        "A9" to SeatViewHolder(binding.seatA9, binding.tvSeatA9, binding.ivStarA9),
        "A10" to SeatViewHolder(binding.seatA10, binding.tvSeatA10, binding.ivStarA10),

        "B1" to SeatViewHolder(binding.seatB1, binding.tvSeatB1, binding.ivStarB1),
        "B2" to SeatViewHolder(binding.seatB2, binding.tvSeatB2, binding.ivStarB2),
        "B3" to SeatViewHolder(binding.seatB3, binding.tvSeatB3, binding.ivStarB3),
        "B4" to SeatViewHolder(binding.seatB4, binding.tvSeatB4, binding.ivStarB4),
        "B5" to SeatViewHolder(binding.seatB5, binding.tvSeatB5, binding.ivStarB5),
        "B6" to SeatViewHolder(binding.seatB6, binding.tvSeatB6, binding.ivStarB6),
        "B7" to SeatViewHolder(binding.seatB7, binding.tvSeatB7, binding.ivStarB7),
        "B8" to SeatViewHolder(binding.seatB8, binding.tvSeatB8, binding.ivStarB8),
        "B9" to SeatViewHolder(binding.seatB9, binding.tvSeatB9, binding.ivStarB9),
        "B10" to SeatViewHolder(binding.seatB10, binding.tvSeatB10, binding.ivStarB10),

        "C1" to SeatViewHolder(binding.seatC1, binding.tvSeatC1, binding.ivStarC1),
        "C2" to SeatViewHolder(binding.seatC2, binding.tvSeatC2, binding.ivStarC2),
        "C3" to SeatViewHolder(binding.seatC3, binding.tvSeatC3, binding.ivStarC3),
        "C4" to SeatViewHolder(binding.seatC4, binding.tvSeatC4, binding.ivStarC4),
        "C5" to SeatViewHolder(binding.seatC5, binding.tvSeatC5, binding.ivStarC5),
        "C6" to SeatViewHolder(binding.seatC6, binding.tvSeatC6, binding.ivStarC6),
        "C7" to SeatViewHolder(binding.seatC7, binding.tvSeatC7, binding.ivStarC7),
        "C8" to SeatViewHolder(binding.seatC8, binding.tvSeatC8, binding.ivStarC8),
        "C9" to SeatViewHolder(binding.seatC9, binding.tvSeatC9, binding.ivStarC9),
        "C10" to SeatViewHolder(binding.seatC10, binding.tvSeatC10, binding.ivStarC10),

        "D1" to SeatViewHolder(binding.seatD1, binding.tvSeatD1, binding.ivStarD1),
        "D2" to SeatViewHolder(binding.seatD2, binding.tvSeatD2, binding.ivStarD2),
        "D3" to SeatViewHolder(binding.seatD3, binding.tvSeatD3, binding.ivStarD3),
        "D4" to SeatViewHolder(binding.seatD4, binding.tvSeatD4, binding.ivStarD4),
        "D5" to SeatViewHolder(binding.seatD5, binding.tvSeatD5, binding.ivStarD5),
        "D6" to SeatViewHolder(binding.seatD6, binding.tvSeatD6, binding.ivStarD6),
        "D7" to SeatViewHolder(binding.seatD7, binding.tvSeatD7, binding.ivStarD7),
        "D8" to SeatViewHolder(binding.seatD8, binding.tvSeatD8, binding.ivStarD8),
        "D9" to SeatViewHolder(binding.seatD9, binding.tvSeatD9, binding.ivStarD9),
        "D10" to SeatViewHolder(binding.seatD10, binding.tvSeatD10, binding.ivStarD10),

        "E1" to SeatViewHolder(binding.seatE1, binding.tvSeatE1, binding.ivStarE1),
        "E2" to SeatViewHolder(binding.seatE2, binding.tvSeatE2, binding.ivStarE2),
        "E3" to SeatViewHolder(binding.seatE3, binding.tvSeatE3, binding.ivStarE3),
        "E4" to SeatViewHolder(binding.seatE4, binding.tvSeatE4, binding.ivStarE4),
        "E5" to SeatViewHolder(binding.seatE5, binding.tvSeatE5, binding.ivStarE5),
        "E6" to SeatViewHolder(binding.seatE6, binding.tvSeatE6, binding.ivStarE6),
        "E7" to SeatViewHolder(binding.seatE7, binding.tvSeatE7, binding.ivStarE7),
        "E8" to SeatViewHolder(binding.seatE8, binding.tvSeatE8, binding.ivStarE8),
        "E9" to SeatViewHolder(binding.seatE9, binding.tvSeatE9, binding.ivStarE9),
        "E10" to SeatViewHolder(binding.seatE10, binding.tvSeatE10, binding.ivStarE10),

        "F1" to SeatViewHolder(binding.seatF1, binding.tvSeatF1, binding.ivStarF1),
        "F2" to SeatViewHolder(binding.seatF2, binding.tvSeatF2, binding.ivStarF2),
        "F3" to SeatViewHolder(binding.seatF3, binding.tvSeatF3, binding.ivStarF3),
        "F4" to SeatViewHolder(binding.seatF4, binding.tvSeatF4, binding.ivStarF4),
        "F5" to SeatViewHolder(binding.seatF5, binding.tvSeatF5, binding.ivStarF5),
        "F6" to SeatViewHolder(binding.seatF6, binding.tvSeatF6, binding.ivStarF6),
        "F7" to SeatViewHolder(binding.seatF7, binding.tvSeatF7, binding.ivStarF7),
        "F8" to SeatViewHolder(binding.seatF8, binding.tvSeatF8, binding.ivStarF8),
        "F9" to SeatViewHolder(binding.seatF9, binding.tvSeatF9, binding.ivStarF9),
        "F10" to SeatViewHolder(binding.seatF10, binding.tvSeatF10, binding.ivStarF10),

        "G1" to SeatViewHolder(binding.seatG1, binding.tvSeatG1, binding.ivStarG1),
        "G2" to SeatViewHolder(binding.seatG2, binding.tvSeatG2, binding.ivStarG2),
        "G3" to SeatViewHolder(binding.seatG3, binding.tvSeatG3, binding.ivStarG3),
        "G4" to SeatViewHolder(binding.seatG4, binding.tvSeatG4, binding.ivStarG4),
        "G5" to SeatViewHolder(binding.seatG5, binding.tvSeatG5, binding.ivStarG5),
        "G6" to SeatViewHolder(binding.seatG6, binding.tvSeatG6, binding.ivStarG6),
        "G7" to SeatViewHolder(binding.seatG7, binding.tvSeatG7, binding.ivStarG7),
        "G8" to SeatViewHolder(binding.seatG8, binding.tvSeatG8, binding.ivStarG8),
        "G9" to SeatViewHolder(binding.seatG9, binding.tvSeatG9, binding.ivStarG9),
        "G10" to SeatViewHolder(binding.seatG10, binding.tvSeatG10, binding.ivStarG10),

        "H1" to SeatViewHolder(binding.seatH1, binding.tvSeatH1, binding.ivStarH1),
        "H2" to SeatViewHolder(binding.seatH2, binding.tvSeatH2, binding.ivStarH2),
        "H3" to SeatViewHolder(binding.seatH3, binding.tvSeatH3, binding.ivStarH3),
        "H4" to SeatViewHolder(binding.seatH4, binding.tvSeatH4, binding.ivStarH4),
        "H5" to SeatViewHolder(binding.seatH5, binding.tvSeatH5, binding.ivStarH5),
        "H6" to SeatViewHolder(binding.seatH6, binding.tvSeatH6, binding.ivStarH6),
        "H7" to SeatViewHolder(binding.seatH7, binding.tvSeatH7, binding.ivStarH7),
        "H8" to SeatViewHolder(binding.seatH8, binding.tvSeatH8, binding.ivStarH8),
        "H9" to SeatViewHolder(binding.seatH9, binding.tvSeatH9, binding.ivStarH9),
        "H10" to SeatViewHolder(binding.seatH10, binding.tvSeatH10, binding.ivStarH10)
    )

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val ARG_USE_SMART_SUGGESTION = "arg_use_smart_suggestion"
        const val ARG_SEAT_PREFERENCE = "arg_seat_preference"
        const val ARG_SEAT_SUGGESTION = "arg_seat_suggestion"
        const val ARG_PEOPLE_COUNT = "arg_people_count"
        const val ARG_SELECTED_ZONE = "arg_selected_zone"
    }
}
