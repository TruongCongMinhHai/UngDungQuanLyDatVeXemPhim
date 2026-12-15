package com.ute.cinenow.ui.tickets

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.card.MaterialCardView
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentTicketsBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.TicketListItemDto
import com.ute.cinenow.network.TicketsApiService
import com.ute.cinenow.network.TokenManager
import com.ute.cinenow.ui.movie.MovieDetailFragment
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch

class TicketsFragment : Fragment() {

    private var _binding: FragmentTicketsBinding? = null
    private val binding get() = _binding!!

    private var upcomingCount: Int = -1
    private var heroOrderId: Int? = null
    private var heroMovieTitle: String? = null
    private var recentOrderId1: Int? = null
    private var recentMovieTitle1: String? = null
    private var recentOrderId2: Int? = null
    private var recentMovieTitle2: String? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTicketsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupClickListeners()
        loadTicketsFromApi()
    }

    override fun onResume() {
        super.onResume()
        loadTicketsFromApi()
    }

    private fun loadTicketsFromApi() {
        val ctx = context ?: return
        val tokenManager = TokenManager(ctx)
        if (!tokenManager.isLoggedIn()) return

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<TicketsApiService>(ctx)
                val upcomingRes = service.getMyTickets(scope = "upcoming")
                val historyRes = service.getMyTickets(scope = "history")

                if (!isAdded || _binding == null) return@launch

                if (upcomingRes.isSuccessful && upcomingRes.body()?.success == true) {
                    val upcomingList = upcomingRes.body()?.data.orEmpty()
                    upcomingCount = upcomingList.size
                    TicketDataRepository.collectTextViews(binding.btnTabUpcoming)
                        .firstOrNull()?.text = "Vé sắp xem (${upcomingList.size})"

                    val hero = upcomingList.firstOrNull()
                    if (hero != null) {
                        bindHeroTicket(hero)
                    } else {
                        heroOrderId = null
                        heroMovieTitle = null
                        binding.cardHeroTicket.visibility = View.GONE
                    }

                    bindExtraUpcomingTickets(upcomingList.drop(1))
                }

                if (historyRes.isSuccessful && historyRes.body()?.success == true) {
                    val historyList = historyRes.body()?.data.orEmpty()
                    bindRecentCard(
                        card = binding.cardRecentTicket1,
                        posterView = binding.imgRecentPoster1,
                        ticket = historyList.getOrNull(0),
                        onAssign = { id, title ->
                            recentOrderId1 = id
                            recentMovieTitle1 = title
                        }
                    )
                    bindRecentCard(
                        card = binding.cardRecentTicket2,
                        posterView = binding.imgRecentPoster2,
                        ticket = historyList.getOrNull(1),
                        onAssign = { id, title ->
                            recentOrderId2 = id
                            recentMovieTitle2 = title
                        }
                    )
                }
            } catch (_: Exception) {
                // Giữ giao diện mặc định nếu chưa bật WebAPI hoặc mất kết nối
            }
        }
    }

    private fun bindHeroTicket(hero: TicketListItemDto) {
        heroOrderId = hero.maDonDatVe
        heroMovieTitle = hero.tenPhim
        binding.cardHeroTicket.visibility = View.VISIBLE
        binding.imgHeroBackdrop.setImageResource(
            TicketDataRepository.resolvePosterRes(hero.duongDanPoster, hero.tenPhim)
        )
        val dateText = TicketDataRepository.formatDate(hero.ngayChieu)
        val timeText = TicketDataRepository.formatTime(hero.gioBatDau)
        binding.tvHeroCountdown.text = if (hero.isGroupTicket) {
            "Vé nhóm • $timeText $dateText"
        } else {
            "Vé sắp chiếu • $timeText $dateText"
        }
        binding.tvHeroFormatBadge.text = hero.tenDinhDang
        binding.tvHeroAgeRating.text = hero.phanLoaiTuoi
        binding.tvHeroMovieMeta.text = "${hero.tenDinhDang} • ${hero.danhSachGhe.size} ghế"
        binding.tvHeroMovieTitle.text = hero.tenPhim
        binding.tvHeroTicketCode.text = "#${hero.maVeCode}"
        binding.tvHeroCinema.text = hero.tenRap
        binding.tvHeroHall.text = "${hero.tenPhong} (${hero.tenDinhDang})"
        binding.tvHeroTime.text = timeText
        binding.tvHeroDate.text = dateText
        binding.tvHeroSeats.text = hero.danhSachGhe.joinToString(", ")
    }

    private fun bindExtraUpcomingTickets(extraTickets: List<TicketListItemDto>) {
        val container = binding.layoutExtraUpcomingTickets
        container.removeAllViews()
        if (extraTickets.isEmpty()) {
            container.visibility = View.GONE
            return
        }

        container.visibility = View.VISIBLE
        val ctx = requireContext()

        extraTickets.forEachIndexed { index, ticket ->
            val card = MaterialCardView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    if (index > 0) topMargin = dp(10)
                }
                setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.cinenow_white))
                radius = dp(14).toFloat()
                cardElevation = dp(1).toFloat()
                strokeColor = ContextCompat.getColor(ctx, R.color.cinenow_outline)
                strokeWidth = dp(1)
            }

            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(12), dp(12), dp(12))
            }

            val poster = ImageView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(dp(54), dp(72))
                scaleType = ImageView.ScaleType.CENTER_CROP
                setImageResource(TicketDataRepository.resolvePosterRes(ticket.duongDanPoster, ticket.tenPhim))
            }

            val infoCol = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(12)
                }
            }

            val metaLine = TextView(ctx).apply {
                text = "${TicketDataRepository.formatTime(ticket.gioBatDau)} • ${TicketDataRepository.formatDate(ticket.ngayChieu)}  •  ${ticket.tenDinhDang}"
                setTextColor(ContextCompat.getColor(ctx, R.color.cinenow_primary))
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
            }

            val titleTv = TextView(ctx).apply {
                text = ticket.tenPhim
                setTextColor(ContextCompat.getColor(ctx, R.color.cinenow_text_primary))
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
                setPadding(0, dp(2), 0, 0)
            }

            val seatsText = ticket.danhSachGhe.joinToString(", ")
            val subTv = TextView(ctx).apply {
                text = "${ticket.tenRap} • ${ticket.tenPhong} • Ghế $seatsText"
                setTextColor(ContextCompat.getColor(ctx, R.color.cinenow_text_secondary))
                textSize = 12f
                setPadding(0, dp(2), 0, 0)
            }

            infoCol.addView(metaLine)
            infoCol.addView(titleTv)
            infoCol.addView(subTv)

            val chevron = ImageView(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(dp(34), dp(34))
                setBackgroundResource(R.drawable.bg_rounded_icon)
                backgroundTintList = ContextCompat.getColorStateList(ctx, R.color.cinenow_secondary_container)
                setPadding(dp(8), dp(8), dp(8), dp(8))
                setImageResource(R.drawable.ic_chevron_right)
                imageTintList = ContextCompat.getColorStateList(ctx, R.color.cinenow_primary)
            }

            row.addView(poster)
            row.addView(infoCol)
            row.addView(chevron)
            card.addView(row)

            card.setOnClickListener { view ->
                view.animatePress {
                    openTicketDetail(ticket.maDonDatVe, ticket.tenPhim, "dune")
                }
            }

            container.addView(card)
        }
    }

    private fun bindRecentCard(
        card: MaterialCardView,
        posterView: ImageView,
        ticket: TicketListItemDto?,
        onAssign: (Int?, String?) -> Unit
    ) {
        if (ticket == null) {
            onAssign(null, null)
            card.visibility = View.GONE
            return
        }

        onAssign(ticket.maDonDatVe, ticket.tenPhim)
        card.visibility = View.VISIBLE
        posterView.setImageResource(
            TicketDataRepository.resolvePosterRes(ticket.duongDanPoster, ticket.tenPhim)
        )

        val textViews = TicketDataRepository.collectTextViews(card)
        if (textViews.size >= 4) {
            textViews[0].text = "${TicketDataRepository.formatDate(ticket.ngayChieu)}  •  "
            val isCanceled = ticket.trangThaiVe.equals("DA_HUY", ignoreCase = true)
            textViews[1].text = if (isCanceled) "Đã hủy" else "Hoàn thành"
            textViews[1].setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    if (isCanceled) R.color.cinenow_primary else android.R.color.holo_green_dark
                )
            )
            textViews[2].text = ticket.tenPhim
            val seatsText = ticket.danhSachGhe.joinToString(", ")
            textViews[3].text = "${ticket.tenRap} • ${ticket.tenDinhDang} • Ghế $seatsText"
        }
    }

    private fun openTicketDetail(orderId: Int?, movieTitle: String?, fallbackKey: String) {
        val bundle = bundleOf(
            "ticket_key" to fallbackKey,
            "order_id" to (orderId ?: -1),
            "booking_id" to (orderId ?: -1)
        )
        if (!movieTitle.isNullOrBlank()) {
            bundle.putString(MovieDetailFragment.ARG_MOVIE_TITLE, movieTitle)
        }
        findNavController().navigate(R.id.ticketDetailFragment, bundle)
    }

    private fun setupClickListeners() {
        binding.btnTabUpcoming.setOnClickListener {
            it.animatePress {
                showCineMessage("Bạn đang xem danh sách vé sắp chiếu")
            }
        }

        binding.btnTabHistory.setOnClickListener {
            it.animatePress {
                findNavController().navigate(R.id.ticketHistoryFragment)
            }
        }

        binding.tvViewAllHistory.setOnClickListener {
            it.animatePress {
                findNavController().navigate(R.id.ticketHistoryFragment)
            }
        }

        val openHeroTicketDetail: (View) -> Unit = { view ->
            view.animatePress {
                openTicketDetail(heroOrderId, heroMovieTitle, "dune")
            }
        }
        binding.btnViewHeroTicket.setOnClickListener(openHeroTicketDetail)
        binding.cardHeroTicket.setOnClickListener(openHeroTicketDetail)

        binding.cardRecentTicket1.setOnClickListener {
            it.animatePress {
                openTicketDetail(recentOrderId1, recentMovieTitle1, "mai")
            }
        }

        binding.cardRecentTicket2.setOnClickListener {
            it.animatePress {
                openTicketDetail(recentOrderId2, recentMovieTitle2, "ngoai")
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun View.animatePress(action: () -> Unit) {
        animate().scaleX(0.97f).scaleY(0.97f).setDuration(80).withEndAction {
            animate().scaleX(1.0f).scaleY(1.0f).setDuration(80).withEndAction {
                action()
            }.start()
        }.start()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}