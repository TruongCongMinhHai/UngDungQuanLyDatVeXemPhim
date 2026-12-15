package com.ute.cinenow.ui.booking

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentBookingReviewBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.BookingApiErrorParser
import com.ute.cinenow.network.BookingApiService
import com.ute.cinenow.network.CreateBookingRequestDto
import com.ute.cinenow.network.MockPaymentRequestDto
import com.ute.cinenow.network.TokenManager
import com.ute.cinenow.ui.home.resolveHomePosterRes
import com.ute.cinenow.ui.movie.MovieDetailFragment
import com.ute.cinenow.ui.movie.MovieDetailSamples
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class BookingReviewFragment : Fragment() {

    private var _binding: FragmentBookingReviewBinding? = null
    private val binding get() = _binding!!

    private var movieTitle: String = "Hành Tinh Cát 2"
    private var voucherCode: String = ""
    private var voucherDiscount: Long = 0L
    private var paymentMethod: String = PaymentConfirmBottomSheet.METHOD_EWALLET
    private var baseSubtotal: Long = 330_000L
    private var memberDiscount: Long = 0L
    private var seatCodes: List<String> = emptyList()
    private var isSubmittingBooking: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBookingReviewBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val passedTitle = arguments?.getString(MovieDetailFragment.ARG_MOVIE_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: BookingDraft.movieTitle
        val movie = MovieDetailSamples.find(passedTitle)
        movieTitle = passedTitle.ifBlank { movie.title }
        BookingDraft.movieTitle = movieTitle

        // Đồng bộ đầy đủ thông tin suất chiếu, ghế, mã ghế API và phiên giữ ghế từ SeatSelectionFragment
        val passedShowtimeId = arguments?.getInt("arg_showtime_id", 0) ?: 0
        if (passedShowtimeId > 0) {
            BookingDraft.showtimeId = passedShowtimeId
            BookingDraft.isFromApi = true
        }
        arguments?.getString("showtime")?.takeIf { it.isNotBlank() }?.let { BookingDraft.showTime = it }
        arguments?.getString("cinema")?.takeIf { it.isNotBlank() }?.let { BookingDraft.cinemaShortName = it }
        arguments?.getString("cinemaFull")?.takeIf { it.isNotBlank() }?.let { BookingDraft.cinemaName = it }
        arguments?.getString("roomName")?.takeIf { it.isNotBlank() }?.let { BookingDraft.roomName = it }
        arguments?.getString("dateLabel")?.takeIf { it.isNotBlank() }?.let { BookingDraft.showDateLabel = it }
        arguments?.getString("format")?.takeIf { it.isNotBlank() }?.let { BookingDraft.format = it }

        val passedSeats = arguments?.getStringArrayList("arg_selected_seats")
        val passedSeatIds = arguments?.getIntegerArrayList("arg_selected_seat_ids")
        val passedHoldId = arguments?.getString("arg_hold_session_id")?.takeIf { it.isNotBlank() }
        val passedHoldExpires = arguments?.getString("arg_hold_expires_at")?.takeIf { it.isNotBlank() }
        val passedPrice = arguments?.getLong("arg_total_price", 0L) ?: 0L

        seatCodes = when {
            !passedSeats.isNullOrEmpty() -> passedSeats
            BookingDraft.selectedSeatCodes.isNotEmpty() -> BookingDraft.selectedSeatCodes
            else -> listOf("F5", "F6")
        }

        baseSubtotal = when {
            passedPrice > 0L -> passedPrice
            BookingDraft.seatTotalPrice > 0L -> BookingDraft.seatTotalPrice
            else -> 330_000L
        }

        if (!passedSeats.isNullOrEmpty()) {
            BookingDraft.selectedSeatCodes = passedSeats
        }
        if (!passedSeatIds.isNullOrEmpty()) {
            BookingDraft.selectedSeatIds = passedSeatIds
        }
        if (passedHoldId != null) {
            BookingDraft.holdSessionId = passedHoldId
        }
        if (passedHoldExpires != null) {
            BookingDraft.holdExpiresAt = passedHoldExpires
        }
        if (passedPrice > 0L) {
            BookingDraft.seatTotalPrice = passedPrice
        }

        // Mặc định giảm giá thành viên nhẹ (5%) khi xem trước; server sẽ tính lại chính xác theo HangThanhVien
        memberDiscount = if (BookingDraft.isFromApi) 0L else (baseSubtotal * 5L) / 100L

        val resolvedPoster = resolveHomePosterRes(movieTitle)
            .takeIf { it != R.drawable.bg_poster_placeholder } ?: movie.posterRes
        val resolvedSubtitle = if (movie.title.equals(movieTitle, ignoreCase = true)) {
            movie.originalTitle
        } else {
            ""
        }
        bindHeaderAndOrderDetails(resolvedPoster, resolvedSubtitle, movie.ageRating)
        observeVoucherResult()
        updatePaymentSummary()
        setupPaymentSelection()
        setupActions()
        observePaymentConfirm()
    }

    private fun bindHeaderAndOrderDetails(posterRes: Int, originalTitle: String, ageRating: String) {
        binding.imgMoviePoster.setImageResource(posterRes)
        binding.tvReviewAgeRating.text = ageRating
        binding.tvReviewFormat.text = BookingDraft.format.ifBlank { "IMAX 2D" }
        binding.tvReviewMovieTitle.text = movieTitle
        binding.tvReviewMovieSubtitle.text = if (originalTitle.isNotBlank()) {
            "$originalTitle (${BookingDraft.language})"
        } else {
            BookingDraft.language
        }
        binding.tvReviewCinemaRoom.text = "${BookingDraft.cinemaName} • ${BookingDraft.roomName}"
        binding.tvReviewShowtime.text = BookingDraft.showTime
        binding.tvReviewShowDate.text = BookingDraft.showDateLabel

        val seatCount = seatCodes.size
        val seatSummaryTag = BookingDraft.seatTypeSummary.ifBlank { "$seatCount Ghế" }
        binding.tvReviewSeatBadge.text = seatSummaryTag
        binding.tvReviewSeatLabel.text = "VỊ TRÍ GHẾ ($seatCount VÉ)"
        binding.tvTicketSeats.text = seatCodes.joinToString(", ")

        binding.tvTicketPriceLabel.text = "${seatCount}x Vé ${BookingDraft.format}"
        binding.tvTicketPriceValue.text = formatCurrencyVnd(baseSubtotal)
        binding.rowComboLine.visibility = View.GONE

        if (memberDiscount > 0L) {
            binding.tvMemberDiscountLabel.text = "Ưu đãi thành viên (-5%)"
            binding.tvMemberDiscountAmount.text = "-${formatCurrencyVnd(memberDiscount)}"
        } else {
            binding.tvMemberDiscountLabel.text = "Ưu đãi hạng thành viên (tính khi xác nhận)"
            binding.tvMemberDiscountAmount.text = "0 đ"
        }

        val tokenManager = TokenManager(requireContext())
        if (tokenManager.isLoggedIn()) {
            binding.tvCustomerName.text = tokenManager.getUserName().orEmpty().ifBlank { "Thành viên CineNow" }
            binding.tvCustomerContact.text = tokenManager.getUserEmail().orEmpty().ifBlank { "Đã đăng nhập hệ thống" }
        } else {
            binding.tvCustomerName.text = "Khách chưa đăng nhập (chế độ xem trước)"
            binding.tvCustomerContact.text = "Đăng nhập để lưu đơn thật lên CineNow API"
        }
    }

    private fun observeVoucherResult() {
        val savedStateHandle = findNavController().currentBackStackEntry?.savedStateHandle
        savedStateHandle?.getLiveData<String>("selected_voucher_code")
            ?.observe(viewLifecycleOwner) { code ->
                voucherCode = code.orEmpty()
                BookingDraft.voucherCode = voucherCode
                updatePaymentSummary()
            }
        savedStateHandle?.getLiveData<Long>("selected_voucher_discount")
            ?.observe(viewLifecycleOwner) { discount ->
                voucherDiscount = discount ?: 0L
                BookingDraft.voucherDiscount = voucherDiscount
                updatePaymentSummary()
            }

        parentFragmentManager.setFragmentResultListener("voucher_result", viewLifecycleOwner) { _, bundle ->
            voucherCode = bundle.getString("selected_voucher_code", "")
            voucherDiscount = bundle.getLong("selected_voucher_discount", 0L)
            BookingDraft.voucherCode = voucherCode
            BookingDraft.voucherDiscount = voucherDiscount
            updatePaymentSummary()
        }
    }

    private fun formatCurrencyVnd(amount: Long): String {
        val formatter = NumberFormat.getNumberInstance(Locale("vi", "VN"))
        return "${formatter.format(amount)} đ"
    }

    private fun updatePaymentSummary() {
        val total = currentTotal()
        val totalText = formatCurrencyVnd(total)
        val discountText = formatCurrencyVnd(voucherDiscount)

        binding.tvOriginalPrice.text = formatCurrencyVnd(baseSubtotal)
        binding.tvFinalTotalPrice.text = totalText
        binding.btnBookNow.text = if (isSubmittingBooking) {
            "Đang xử lý thanh toán..."
        } else {
            "Đặt vé ngay • $totalText"
        }

        if (voucherCode.isNotEmpty() && voucherDiscount > 0L) {
            binding.rowVoucherDiscount.visibility = View.VISIBLE
            binding.tvVoucherLineName.text = "Voucher $voucherCode"
            binding.tvVoucherLineAmount.text = "-$discountText"
            binding.tvSelectedVoucherCode.text = voucherCode
            binding.tvSelectedVoucherDesc.text = "Giảm $discountText cho đơn hàng"
            binding.tvSavedNote.text = "Tiết kiệm thêm $discountText cho đơn này"
            binding.tvPromoCountBadge.text = if (memberDiscount > 0L) "2 ưu đãi áp dụng" else "1 ưu đãi áp dụng"
        } else {
            binding.rowVoucherDiscount.visibility = View.GONE
            binding.tvSelectedVoucherCode.text = "Chưa chọn mã"
            binding.tvSelectedVoucherDesc.text = "Nhấn Đổi mã hoặc Xem tất cả ưu đãi (VD: CINENOW20)"
            binding.tvSavedNote.text = "Chưa áp dụng mã giảm giá thêm"
            binding.tvPromoCountBadge.text = if (memberDiscount > 0L) "1 ưu đãi áp dụng" else "Chưa chọn ưu đãi"
        }
    }

    private fun setupPaymentSelection() {
        applyPaymentStyle()

        binding.optEWallet.setOnClickListener {
            selectPayment(PaymentConfirmBottomSheet.METHOD_EWALLET)
        }
        binding.optBankCard.setOnClickListener {
            selectPayment(PaymentConfirmBottomSheet.METHOD_BANK_CARD)
        }
    }

    private fun selectPayment(method: String) {
        if (paymentMethod == method) return
        paymentMethod = method
        BookingDraft.paymentMethodLabel = method
        applyPaymentStyle()
        showCineMessage("Đã chọn phương thức thanh toán", subtitle = paymentMethod)
    }

    private fun applyPaymentStyle() {
        val isEWallet = paymentMethod == PaymentConfirmBottomSheet.METHOD_EWALLET
        styleOption(binding.optEWallet, binding.radioEWallet, binding.imgEWallet, isEWallet)
        styleOption(binding.optBankCard, binding.radioBankCard, binding.imgBankCard, !isEWallet)
    }

    private fun styleOption(option: View, radio: View, icon: ImageView, selected: Boolean) {
        option.isSelected = selected
        radio.backgroundTintList =
            ColorStateList.valueOf(Color.parseColor(if (selected) "#5850EC" else "#CBD5E1"))
        icon.imageTintList =
            ColorStateList.valueOf(Color.parseColor(if (selected) "#5850EC" else "#475569"))
    }

    private fun currentTotal(): Long =
        (baseSubtotal - memberDiscount - voucherDiscount).coerceAtLeast(0L)

    private fun showPaymentConfirm() {
        if (isSubmittingBooking) return
        if (childFragmentManager.findFragmentByTag(PaymentConfirmBottomSheet.TAG) != null) return
        PaymentConfirmBottomSheet.newInstance(paymentMethod, currentTotal())
            .show(childFragmentManager, PaymentConfirmBottomSheet.TAG)
    }

    private fun observePaymentConfirm() {
        childFragmentManager.setFragmentResultListener(
            PaymentConfirmBottomSheet.REQUEST_KEY, viewLifecycleOwner
        ) { _, bundle ->
            if (bundle.getBoolean(PaymentConfirmBottomSheet.RESULT_CONFIRMED, false)) {
                completeBooking()
            }
        }
    }

    private fun mapPaymentMethodForApi(): String {
        return if (paymentMethod == PaymentConfirmBottomSheet.METHOD_BANK_CARD) {
            "THE_NGAN_HANG"
        } else {
            "MOMO"
        }
    }

    private fun completeBooking() {
        if (isSubmittingBooking) return
        val ctx = context ?: return
        val tokenManager = TokenManager(ctx)

        val canCallLiveApi = tokenManager.isLoggedIn()
            && BookingDraft.showtimeId > 0
            && (BookingDraft.selectedSeatIds.isNotEmpty() || !BookingDraft.holdSessionId.isNullOrBlank())

        if (!canCallLiveApi) {
            completeBookingLocalMock()
            return
        }

        isSubmittingBooking = true
        binding.btnBookNow.isEnabled = false
        updatePaymentSummary()

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val bookingApi = ApiClient.service<BookingApiService>(ctx)

                val validApiVoucher = voucherCode.takeIf {
                    it.equals("CINENOW20", ignoreCase = true) || it.equals("STARBUCK30K", ignoreCase = true)
                }

                val createReq = CreateBookingRequestDto(
                    maSuatChieu = BookingDraft.showtimeId,
                    maPhienGiu = BookingDraft.holdSessionId,
                    maGheNgois = BookingDraft.selectedSeatIds.takeIf { it.isNotEmpty() },
                    maVoucher = validApiVoucher
                )

                val createResp = bookingApi.createBooking(createReq)
                if (!isAdded || _binding == null) return@launch

                if (!createResp.isSuccessful || createResp.body()?.data == null) {
                    val errMsg = BookingApiErrorParser.extractMessage(
                        createResp,
                        "Không thể tạo đơn đặt vé (HTTP ${createResp.code()})."
                    )
                    showCineMessage("Tạo đơn thất bại", subtitle = errMsg)
                    resetSubmitState()
                    return@launch
                }

                val created = createResp.body()!!.data!!

                // Gọi thanh toán mô phỏng nếu đơn còn ở trạng thái CHO_THANH_TOAN
                var finalQr = created.maQR.orEmpty()
                var pointsEarned = 0
                if (created.trangThaiVe == "CHO_THANH_TOAN") {
                    val payResp = bookingApi.processMockPayment(
                        bookingId = created.maDonDatVe,
                        request = MockPaymentRequestDto(
                            phuongThuc = mapPaymentMethodForApi(),
                            giaLapThanhCong = true
                        )
                    )
                    if (!isAdded || _binding == null) return@launch

                    if (!payResp.isSuccessful || payResp.body()?.data == null) {
                        val payErr = BookingApiErrorParser.extractMessage(
                            payResp,
                            "Thanh toán mô phỏng thất bại (HTTP ${payResp.code()})."
                        )
                        showCineMessage("Thanh toán thất bại", subtitle = payErr)
                        resetSubmitState()
                        return@launch
                    }

                    val payData = payResp.body()!!.data!!
                    finalQr = payData.maQR.orEmpty()
                    pointsEarned = payData.diemCinePointCongThem
                }

                BookingDraft.setCompletedBooking(
                    bookingId = created.maDonDatVe,
                    bookingCode = created.maVeCode,
                    qrCodeContent = finalQr.ifBlank { "CINENOW|${created.maVeCode}|${created.maDonDatVe}" },
                    finalTotalPrice = created.tongThanhToan.toLong(),
                    paymentMethodLabel = paymentMethod,
                    fromApi = true,
                    pointsEarned = pointsEarned
                )

                resetSubmitState()
                navigateToSuccess(created.maVeCode)
            } catch (e: Exception) {
                if (!isAdded || _binding == null) return@launch
                resetSubmitState()
                showCineMessage(
                    "Không kết nối được máy chủ API",
                    subtitle = "Vui lòng kiểm tra CineNow.WebAPI hoặc thử lại (${e.localizedMessage ?: "lỗi mạng"})."
                )
            }
        }
    }

    private fun completeBookingLocalMock() {
        val randomSuffix = (100000..999999).random()
        val mockCode = "CN-MOCK-$randomSuffix"
        BookingDraft.setCompletedBooking(
            bookingId = 0,
            bookingCode = mockCode,
            qrCodeContent = "CINENOW|$mockCode|LOCAL",
            finalTotalPrice = currentTotal(),
            paymentMethodLabel = paymentMethod,
            fromApi = false,
            pointsEarned = 0
        )
        showCineMessage("Đặt vé thành công (chế độ cục bộ)", subtitle = "$movieTitle • $mockCode")
        navigateToSuccess(mockCode)
    }

    private fun resetSubmitState() {
        isSubmittingBooking = false
        if (_binding != null) {
            binding.btnBookNow.isEnabled = true
            updatePaymentSummary()
        }
    }

    private fun navigateToSuccess(bookingCode: String) {
        findNavController().navigate(
            R.id.bookingSuccessFragment,
            bundleOf(
                MovieDetailFragment.ARG_MOVIE_TITLE to movieTitle,
                "arg_booking_code" to bookingCode
            )
        )
    }

    private fun releaseCurrentSeatHoldIfAny() {
        val holdId = BookingDraft.holdSessionId?.takeIf { it.isNotBlank() } ?: return
        val appContext = context?.applicationContext ?: return
        BookingDraft.holdSessionId = null
        BookingDraft.holdExpiresAt = null
        if (!TokenManager(appContext).isLoggedIn()) return

        // Dùng IO scope độc lập để lệnh nhả ghế không bị hủy khi Fragment popBackStack ngay lập tức
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ApiClient.service<BookingApiService>(appContext).releaseSeatHold(holdId)
            } catch (_: Exception) {
                // Nếu mạng gián đoạn, server sẽ tự giải phóng khi hết hạn hold
            }
        }
    }

    private fun handleBackToSeats() {
        releaseCurrentSeatHoldIfAny()
        val poppedNav = try { findNavController().popBackStack() } catch (_: Exception) { false }
        if (!poppedNav) {
            val poppedFrag = try {
                if (parentFragmentManager.backStackEntryCount > 0) {
                    parentFragmentManager.popBackStack()
                    true
                } else false
            } catch (_: Exception) { false }

            if (!poppedFrag) {
                try {
                    findNavController().navigate(R.id.seatSelectionFragment)
                } catch (_: Exception) {}
            }
        }
    }

    private fun setupActions() {
        binding.header.onBackClick = { handleBackToSeats() }

        val openVoucher = {
            val bundle = bundleOf(
                MovieDetailFragment.ARG_MOVIE_TITLE to movieTitle,
                "arg_subtotal" to baseSubtotal,
                "current_voucher_code" to voucherCode
            )
            findNavController().navigate(R.id.selectVoucherFragment, bundle)
        }

        binding.btnViewAllVouchers.setOnClickListener { openVoucher() }
        binding.btnChangeVoucher.setOnClickListener { openVoucher() }
        binding.btnBookNow.setOnClickListener { showPaymentConfirm() }
        binding.btnChangeSeats.setOnClickListener { handleBackToSeats() }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
