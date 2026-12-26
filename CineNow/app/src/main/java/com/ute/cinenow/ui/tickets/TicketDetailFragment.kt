package com.ute.cinenow.ui.tickets

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentTicketDetailBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.TicketDetailDto
import com.ute.cinenow.network.TicketsApiService
import com.ute.cinenow.network.TokenManager
import com.ute.cinenow.ui.movie.MovieDetailFragment
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch

class TicketDetailFragment : Fragment() {

    private var _binding: FragmentTicketDetailBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTicketDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        bindFallbackTicketData()
        loadTicketDetailFromApi()
        setupClickListeners()
    }

    private fun bindFallbackTicketData() {
        val ticketKey = arguments?.getString("ticket_key") ?: "dune"
        val ticket = TicketDataRepository.getTicket(ticketKey)
        val passedTitle = arguments?.getString(MovieDetailFragment.ARG_MOVIE_TITLE)?.takeIf { it.isNotBlank() }

        binding.tvCinemaName.text = ticket.cinemaName
        binding.tvFormatBadge.text = ticket.formatTag
        renderTicketStatus(ticket.ticketStatus)
        binding.tvAgeRating.text = ticket.ageRating
        binding.tvMovieTitle.text = (passedTitle ?: ticket.movieTitle).uppercase()
        binding.tvMovieSubtitle.text = ticket.movieSubtitle
        val initialPoster = if (passedTitle != null) {
            TicketDataRepository.resolvePosterRes(null, passedTitle)
        } else {
            ticket.posterResId
        }
        binding.imgDetailPoster.setImageResource(initialPoster)
        binding.imgLargeQrCode.imageTintList = null
        binding.imgLargeQrCode.setImageResource(R.drawable.ma_qr)

        binding.tvShowTime.text = ticket.showTime
        binding.tvShowDate.text = ticket.showDate
        binding.tvShowDayOfWeek.text = ticket.showDayOfWeek
        binding.tvRoomName.text = ticket.roomName
        binding.tvRoomFloor.text = ticket.roomFloor

        binding.tvSeatsCountHeader.text = ticket.seatCountHeader
        binding.tvSeatsDetail.text = ticket.seatsDetail
        binding.tvSeatsBadge.text = ticket.seatsBadge

        binding.tvBookingCode.text = ticket.bookingCode

        binding.tvTicketPriceLabel.text = ticket.ticketPriceLabel
        binding.tvTicketPriceValue.text = ticket.ticketPriceValue

        if (ticket.comboLabel != null && ticket.comboValue != null) {
            binding.layoutComboRow.visibility = View.VISIBLE
            binding.tvComboLabel.text = ticket.comboLabel
            binding.tvComboValue.text = ticket.comboValue
        } else {
            binding.layoutComboRow.visibility = View.GONE
        }

        if (ticket.discountLabel != null && ticket.discountValue != null) {
            binding.layoutDiscountRow.visibility = View.VISIBLE
            binding.tvDiscountLabel.text = ticket.discountLabel
            binding.tvDiscountValue.text = ticket.discountValue
        } else {
            binding.layoutDiscountRow.visibility = View.GONE
        }

        binding.tvTotalPrice.text = ticket.totalPrice
        binding.tvPaymentMethod.text = ticket.paymentMethod

        binding.cardGroupInfo.visibility = if (ticket.isGroupTicket) View.VISIBLE else View.GONE
        if (ticket.isGroupTicket && ticket.groupName != null) {
            binding.tvGroupName.text = ticket.groupName
        }
    }

    private fun loadTicketDetailFromApi() {
        val orderId = (arguments?.getInt("order_id", -1) ?: -1).takeIf { it > 0 }
            ?: (arguments?.getInt("booking_id", -1) ?: -1)
        if (orderId <= 0 || !TokenManager(requireContext()).isLoggedIn()) return

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<TicketsApiService>(requireContext())
                val response = service.getTicketDetail(orderId)
                val detail = response.body()?.data
                if (_binding == null) return@launch

                if (response.isSuccessful && response.body()?.success == true && detail != null) {
                    bindApiTicketDetail(detail)
                }
            } catch (_: Exception) {
                // Giữ dữ liệu fallback nếu mất kết nối
            }
        }
    }

    private fun bindApiTicketDetail(detail: TicketDetailDto) {
        binding.tvCinemaName.text = detail.tenRap
        binding.tvFormatBadge.text = detail.tenDinhDang
        binding.tvAgeRating.text = detail.phanLoaiTuoi
        binding.tvMovieTitle.text = detail.tenPhim.uppercase()
        val engTitle = detail.tenGoc?.takeIf { it.isNotBlank() } ?: detail.tenPhim
        binding.tvMovieSubtitle.text = "$engTitle • ${detail.thoiLuongPhut} phút • ${detail.ngonNguChieu}"
        binding.imgDetailPoster.setImageResource(
            TicketDataRepository.resolvePosterRes(detail.duongDanPoster, detail.tenPhim)
        )
        binding.imgLargeQrCode.imageTintList = null
        binding.imgLargeQrCode.setImageResource(R.drawable.ma_qr)

        binding.tvShowTime.text = TicketDataRepository.formatTime(detail.gioBatDau)
        binding.tvShowDate.text = TicketDataRepository.formatDate(detail.ngayChieu)
        binding.tvShowDayOfWeek.text = TicketDataRepository.formatDayOfWeek(detail.ngayChieu)
        binding.tvRoomName.text = detail.tenPhong
        binding.tvRoomFloor.text = detail.tang?.takeIf { it.isNotBlank() } ?: "Tầng 1"

        val seatCount = detail.danhSachGhe.size
        val seatsJoined = detail.danhSachGhe.joinToString(", ") { it.kyHieuGhe }
        val seatTypes = detail.danhSachGhe.map { it.tenLoaiGhe }.distinct().joinToString(", ")
        binding.tvSeatsCountHeader.text = "GHẾ ĐÃ CHỌN (${seatCount.toString().padStart(2, '0')} VÉ)"
        binding.tvSeatsDetail.text = if (seatTypes.isNotBlank()) "Ghế: $seatsJoined ($seatTypes)" else "Ghế: $seatsJoined"
        binding.tvSeatsBadge.text = seatsJoined

        binding.tvBookingCode.text = detail.maVeCode

        val seatTotal = detail.danhSachGhe.sumOf { it.giaVeApDung }
        binding.tvTicketPriceLabel.text = "Giá vé ${detail.tenDinhDang} ($seatCount vé)"
        binding.tvTicketPriceValue.text = TicketDataRepository.formatVnd(seatTotal)

        if (detail.danhSachCombo.isNotEmpty()) {
            binding.layoutComboRow.visibility = View.VISIBLE
            binding.tvComboLabel.text = detail.danhSachCombo.joinToString(", ") { "${it.tenCombo} x${it.soLuong}" }
            val comboTotal = detail.danhSachCombo.sumOf { it.donGiaApDung * it.soLuong }
            binding.tvComboValue.text = TicketDataRepository.formatVnd(comboTotal)
        } else {
            binding.layoutComboRow.visibility = View.GONE
        }

        val totalDiscount = detail.tienGiamHang + detail.tienGiamVoucher
        if (totalDiscount > 0) {
            binding.layoutDiscountRow.visibility = View.VISIBLE
            binding.tvDiscountLabel.text = if (!detail.maVoucher.isNullOrBlank()) {
                "Ưu đãi & Voucher (${detail.maVoucher})"
            } else {
                "Ưu đãi hạng thành viên"
            }
            binding.tvDiscountValue.text = "-${TicketDataRepository.formatVnd(totalDiscount)}"
        } else {
            binding.layoutDiscountRow.visibility = View.GONE
        }

        binding.tvTotalPrice.text = TicketDataRepository.formatVnd(detail.tongThanhToan)
        val lastPayment = detail.lichSuThanhToan.lastOrNull()
        binding.tvPaymentMethod.text = if (lastPayment != null) {
            "Thanh toán qua ${lastPayment.phuongThuc}"
        } else {
            "Trạng thái: ${TicketDataRepository.statusLabel(detail.trangThaiVe)}"
        }

        binding.cardGroupInfo.visibility = if (detail.isGroupTicket) View.VISIBLE else View.GONE
        if (detail.isGroupTicket) {
            binding.tvGroupName.text = "Nhóm xem cùng: ${detail.tenPhongXemChung ?: detail.maPinPhong ?: "CineTogether"}"
        }
    }

    private fun setupClickListeners() {
        binding.header.onBackClick = {
            if (!findNavController().popBackStack()) {
                findNavController().navigate(R.id.ticketsFragment)
            }
        }

        val ticketKey = arguments?.getString("ticket_key") ?: "dune"
        binding.tvFormatBadge.setOnClickListener {
            val current = TicketDataRepository.getTicket(ticketKey).ticketStatus
            val nextStatus = when (current) {
                "Đã đặt" -> "Đã sử dụng"
                "Đã sử dụng" -> "Đã hủy"
                else -> "Đã đặt"
            }
            TicketDataRepository.updateTicketStatus(ticketKey, nextStatus)
            renderTicketStatus(nextStatus)
            showCineMessage("Đã cập nhật trạng thái vé", subtitle = nextStatus)
        }

        binding.btnCopyBookingCode.setOnClickListener {
            it.animatePress {
                val bookingCode = binding.tvBookingCode.text.toString().trim()
                val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("BookingCode", bookingCode)
                clipboard.setPrimaryClip(clip)
                showCineMessage("Đã sao chép mã đặt chỗ: $bookingCode")
            }
        }

        binding.cardGroupInfo.setOnClickListener {
            it.animatePress {
                findNavController().navigate(R.id.cineTogetherFragment)
            }
        }

        binding.btnSaveTicketImage.setOnClickListener {
            it.animatePress {
                showCineMessage("Đã lưu vé điện tử vào thư viện ảnh")
            }
        }

        val qrBarcodeAction: (View) -> Unit = { view ->
            view.animatePress {
                showCineMessage("Mã vé đã sẵn sàng để quét tại quầy soát vé")
            }
        }
        binding.imgLargeQrCode.setOnClickListener(qrBarcodeAction)
        binding.imgBarcode.setOnClickListener(qrBarcodeAction)
    }

    private fun View.animatePress(action: () -> Unit) {
        animate().scaleX(0.97f).scaleY(0.97f).setDuration(80).withEndAction {
            animate().scaleX(1.0f).scaleY(1.0f).setDuration(80).withEndAction {
                action()
            }.start()
        }.start()
    }
    private fun renderTicketStatus(status: String) {
        binding.tvFormatBadge.text = status
        val bgColor = when (status) {
            "Đã sử dụng" -> android.graphics.Color.parseColor("#059669")
            "Đã hủy" -> android.graphics.Color.parseColor("#DC2626")
            else -> android.graphics.Color.parseColor("#4F46E5")
        }
        binding.tvFormatBadge.backgroundTintList = android.content.res.ColorStateList.valueOf(bgColor)
        binding.tvFormatBadge.setTextColor(android.graphics.Color.WHITE)
    }
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}