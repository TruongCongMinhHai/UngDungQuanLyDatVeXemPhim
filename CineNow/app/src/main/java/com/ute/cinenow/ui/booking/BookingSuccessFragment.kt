package com.ute.cinenow.ui.booking

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentBookingSuccessBinding
import com.ute.cinenow.ui.home.resolveHomePosterRes
import com.ute.cinenow.ui.movie.MovieDetailFragment
import com.ute.cinenow.ui.movie.MovieDetailSamples
import com.ute.cinenow.utils.showCineMessage
import java.util.Locale

class BookingSuccessFragment : Fragment() {

    private var _binding: FragmentBookingSuccessBinding? = null
    private val binding get() = _binding!!

    private var movieTitle: String = "Hành Tinh Cát 2"
    private var bookingCode: String = "CN-88921-UIT"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBookingSuccessBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val passedTitle = arguments?.getString(MovieDetailFragment.ARG_MOVIE_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: BookingDraft.movieTitle
        val movie = MovieDetailSamples.find(passedTitle)
        movieTitle = passedTitle.ifBlank { movie.title }

        bookingCode = arguments?.getString("arg_booking_code")
            ?.takeIf { it.isNotBlank() }
            ?: BookingDraft.bookingCode.ifBlank { "CN-88921-UIT" }

        val seatsText = BookingDraft.selectedSeatCodes
            .takeIf { it.isNotEmpty() }
            ?.joinToString(", ")
            ?: "F5, F6"
        val seatCount = BookingDraft.selectedSeatCodes.size.coerceAtLeast(1)

        val resolvedPoster = resolveHomePosterRes(movieTitle)
            .takeIf { it != R.drawable.bg_poster_placeholder } ?: movie.posterRes
        binding.imgSuccessPoster.setImageResource(resolvedPoster)
        binding.imgQrCode.setImageResource(R.drawable.ma_qr)
        binding.tvSuccessAgeRating.text = movie.ageRating
        binding.tvSuccessFormat.text = "${BookingDraft.format.uppercase(Locale.ROOT)} • ${BookingDraft.language.uppercase(Locale.ROOT)}"
        binding.tvSuccessMovieTitle.text = movieTitle
        binding.tvSuccessCinema.text = BookingDraft.cinemaName
        binding.tvSuccessDateTime.text = "${BookingDraft.showTime} • ${BookingDraft.showDateLabel}"
        binding.tvSuccessRoom.text = BookingDraft.roomName
        binding.tvSuccessSeats.text = seatsText
        binding.tvSuccessSeatCount.text = String.format(Locale.ROOT, "%02d Vé", seatCount)
        binding.tvSuccessSeatTypeNote.text = if (BookingDraft.isFromApi) {
            if (BookingDraft.pointsEarned > 0) "API thật • +${BookingDraft.pointsEarned} điểm" else "Đã lưu lên máy chủ"
        } else {
            "Chế độ xem trước cục bộ"
        }
        binding.tvSuccessBookingCode.text = "#$bookingCode"
        binding.tvSuccessSubtitle.text = if (BookingDraft.isFromApi) {
            "Đơn vé #$bookingCode đã được xác nhận trên hệ thống CineNow."
        } else {
            "Mã đặt vé cục bộ #$bookingCode (đăng nhập để đồng bộ máy chủ)."
        }
        binding.tvSuccessQrInstruction.text =
            "Vui lòng xuất trình mã QR này hoặc cung cấp mã #$bookingCode tại quầy vé CineNow để nhận vé hoặc vào cửa trực tiếp."

        setupButtons()
    }

    private fun resolveTicketKeyForChinh(): String {
        val lower = movieTitle.lowercase(Locale.ROOT)
        return when {
            lower.contains("mai") -> "mai"
            lower.contains("ngoại") -> "ngoai"
            else -> "dune"
        }
    }

    private fun setupButtons() {
        binding.btnViewETicket.setOnClickListener {
            showCineMessage("Mở chi tiết vé điện tử", subtitle = "$movieTitle • #$bookingCode")
            try {
                findNavController().navigate(
                    R.id.ticketDetailFragment,
                    bundleOf(
                        MovieDetailFragment.ARG_MOVIE_TITLE to movieTitle,
                        "ticket_key" to resolveTicketKeyForChinh(),
                        "booking_code" to bookingCode,
                        "booking_id" to BookingDraft.bookingId,
                        "order_id" to BookingDraft.bookingId
                    )
                )
            } catch (_: Exception) {
                try {
                    findNavController().navigate(R.id.ticketsFragment)
                } catch (_: Exception) {}
            }
        }

        binding.btnBackToHome.setOnClickListener {
            val popped = try {
                findNavController().popBackStack(R.id.homeFragment, false)
            } catch (_: Exception) {
                false
            }
            if (!popped) {
                try {
                    val navOptions = NavOptions.Builder()
                        .setPopUpTo(R.id.nav_graph, true)
                        .build()
                    findNavController().navigate(R.id.homeFragment, null, navOptions)
                } catch (_: Exception) {
                    try {
                        findNavController().navigate(R.id.homeFragment)
                    } catch (_: Exception) {
                        activity?.onBackPressedDispatcher?.onBackPressed()
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
