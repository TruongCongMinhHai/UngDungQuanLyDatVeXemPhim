package com.ute.cinenow.ui.booking

/**
 * Lưu trạng thái đơn đặt vé xuyên suốt luồng:
 * Showtime -> SmartSeatSetup -> SeatSelection -> BookingReview -> BookingSuccess.
 * Không lưu thông tin nhạy cảm; dùng làm nguồn đồng bộ giữa các màn hình đặt vé.
 */
object BookingDraft {

    var showtimeId: Int = 0
    var movieTitle: String = "Hành Tinh Cát 2"
    var cinemaName: String = "CineNow Landmark 81"
    var cinemaShortName: String = "Landmark 81"
    var roomName: String = "Phòng 03"
    var showDateLabel: String = "Hôm nay"
    var showTime: String = "16:45"
    var format: String = "IMAX Laser"
    var language: String = "Phụ đề tiếng Việt"

    // Ghế đã chọn & phiên giữ ghế tạm từ server (nếu đã gọi API)
    var selectedSeatCodes: List<String> = emptyList()
    var selectedSeatIds: List<Int> = emptyList()
    var seatTypeSummary: String = ""
    var holdSessionId: String? = null
    var holdExpiresAt: String? = null
    var seatTotalPrice: Long = 0L

    // Khuyến mãi & thanh toán
    var voucherCode: String = ""
    var voucherDiscount: Long = 0L
    var memberDiscount: Long = 0L
    var finalTotalPrice: Long = 0L
    var paymentMethodLabel: String = PaymentConfirmBottomSheet.METHOD_EWALLET

    // Kết quả sau khi tạo đơn & thanh toán
    var bookingId: Int = 0
    var bookingCode: String = ""
    var qrCodeContent: String = ""
    var isFromApi: Boolean = false
    var pointsEarned: Int = 0

    fun setShowtimeSelection(
        apiShowtimeId: Int,
        movieTitle: String,
        cinemaName: String,
        cinemaShortName: String,
        roomName: String,
        showDateLabel: String,
        showTime: String,
        format: String,
        language: String = "Phụ đề tiếng Việt",
        fromApi: Boolean = false
    ) {
        this.showtimeId = apiShowtimeId
        this.movieTitle = movieTitle
        this.cinemaName = cinemaName
        this.cinemaShortName = cinemaShortName
        this.roomName = roomName
        this.showDateLabel = showDateLabel
        this.showTime = showTime
        this.format = format
        this.language = language
        this.isFromApi = fromApi

        // Reset trạng thái ghế/hold/đơn cũ khi đổi suất chiếu
        this.selectedSeatCodes = emptyList()
        this.selectedSeatIds = emptyList()
        this.seatTypeSummary = ""
        this.holdSessionId = null
        this.holdExpiresAt = null
        this.seatTotalPrice = 0L
        this.bookingId = 0
        this.bookingCode = ""
        this.qrCodeContent = ""
        this.pointsEarned = 0
    }

    fun setSeatSelection(
        seatCodes: List<String>,
        seatIds: List<Int>,
        totalPrice: Long,
        seatTypeSummary: String = "",
        holdSessionId: String? = null,
        holdExpiresAt: String? = null
    ) {
        this.selectedSeatCodes = seatCodes
        this.selectedSeatIds = seatIds
        this.seatTotalPrice = totalPrice
        this.seatTypeSummary = seatTypeSummary
        this.holdSessionId = holdSessionId
        this.holdExpiresAt = holdExpiresAt
    }

    fun setCompletedBooking(
        bookingId: Int,
        bookingCode: String,
        qrCodeContent: String,
        finalTotalPrice: Long,
        paymentMethodLabel: String,
        fromApi: Boolean,
        pointsEarned: Int = 0
    ) {
        this.bookingId = bookingId
        this.bookingCode = bookingCode
        this.qrCodeContent = qrCodeContent
        this.finalTotalPrice = finalTotalPrice
        this.paymentMethodLabel = paymentMethodLabel
        this.isFromApi = fromApi
        this.pointsEarned = pointsEarned
    }
}
