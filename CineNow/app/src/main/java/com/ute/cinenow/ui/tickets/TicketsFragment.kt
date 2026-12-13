package com.ute.cinenow.ui.tickets

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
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
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch

class TicketsFragment : Fragment() {

    private var _binding: FragmentTicketsBinding? = null
    private val binding get() = _binding!!

    private var heroOrderId: Int? = null
    private var recentOrderId1: Int? = null
    private var recentOrderId2: Int? = null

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

    private fun loadTicketsFromApi() {
        val tokenManager = TokenManager(requireContext())
        if (!tokenManager.isLoggedIn()) return

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<TicketsApiService>(requireContext())
                val upcomingRes = service.getMyTickets(scope = "upcoming")
                val historyRes = service.getMyTickets(scope = "history")

                if (_binding == null) return@launch

                if (upcomingRes.isSuccessful && upcomingRes.body()?.success == true) {
                    val upcomingList = upcomingRes.body()?.data.orEmpty()
                    TicketDataRepository.collectTextViews(binding.btnTabUpcoming)
                        .firstOrNull()?.text = "Vé sắp xem (${upcomingList.size})"

                    val hero = upcomingList.firstOrNull()
                    if (hero != null) {
                        bindHeroTicket(hero)
                    } else {
                        binding.cardHeroTicket.visibility = View.GONE
                    }
                }

                if (historyRes.isSuccessful && historyRes.body()?.success == true) {
                    val historyList = historyRes.body()?.data.orEmpty()
                    bindRecentCard(
                        card = binding.cardRecentTicket1,
                        posterView = binding.imgRecentPoster1,
                        ticket = historyList.getOrNull(0),
                        onAssignId = { recentOrderId1 = it }
                    )
                    bindRecentCard(
                        card = binding.cardRecentTicket2,
                        posterView = binding.imgRecentPoster2,
                        ticket = historyList.getOrNull(1),
                        onAssignId = { recentOrderId2 = it }
                    )
                }
            } catch (_: Exception) {
                // Giữ giao diện mặc định nếu chưa bật WebAPI hoặc mất kết nối
            }
        }
    }

    private fun bindHeroTicket(hero: TicketListItemDto) {
        heroOrderId = hero.maDonDatVe
        binding.cardHeroTicket.visibility = View.VISIBLE
        binding.imgHeroBackdrop.setImageResource(
            TicketDataRepository.resolvePosterRes(hero.duongDanPoster, hero.tenPhim)
        )
        binding.tvHeroMovieTitle.text = hero.tenPhim
        binding.tvHeroTicketCode.text = "#${hero.maVeCode}"
        binding.tvHeroCinema.text = hero.tenRap
        binding.tvHeroHall.text = "${hero.tenPhong} (${hero.tenDinhDang})"
        binding.tvHeroTime.text = TicketDataRepository.formatTime(hero.gioBatDau)
        binding.tvHeroDate.text = TicketDataRepository.formatDate(hero.ngayChieu)
        binding.tvHeroSeats.text = hero.danhSachGhe.joinToString(", ")
    }

    private fun bindRecentCard(
        card: MaterialCardView,
        posterView: ImageView,
        ticket: TicketListItemDto?,
        onAssignId: (Int?) -> Unit
    ) {
        if (ticket == null) {
            onAssignId(null)
            card.visibility = View.GONE
            return
        }

        onAssignId(ticket.maDonDatVe)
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
            textViews[3].text = "${ticket.tenRap} • Ghế $seatsText"
        }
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
                val bundle = bundleOf(
                    "ticket_key" to "dune",
                    "order_id" to (heroOrderId ?: -1)
                )
                findNavController().navigate(R.id.ticketDetailFragment, bundle)
            }
        }
        binding.btnViewHeroTicket.setOnClickListener(openHeroTicketDetail)
        binding.cardHeroTicket.setOnClickListener(openHeroTicketDetail)

        binding.cardRecentTicket1.setOnClickListener {
            it.animatePress {
                val bundle = bundleOf(
                    "ticket_key" to "mai",
                    "order_id" to (recentOrderId1 ?: -1)
                )
                findNavController().navigate(R.id.ticketDetailFragment, bundle)
            }
        }

        binding.cardRecentTicket2.setOnClickListener {
            it.animatePress {
                val bundle = bundleOf(
                    "ticket_key" to "ngoai",
                    "order_id" to (recentOrderId2 ?: -1)
                )
                findNavController().navigate(R.id.ticketDetailFragment, bundle)
            }
        }
    }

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