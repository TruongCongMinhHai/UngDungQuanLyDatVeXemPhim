package com.ute.cinenow.ui.tickets

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.card.MaterialCardView
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentTicketHistoryBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.TicketListItemDto
import com.ute.cinenow.network.TicketsApiService
import com.ute.cinenow.network.TokenManager
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch

class TicketHistoryFragment : Fragment() {

    private var _binding: FragmentTicketHistoryBinding? = null
    private val binding get() = _binding!!

    private enum class FilterStatus { ALL, USED, CANCELED }
    private var currentFilter = FilterStatus.ALL

    private var apiLoaded = false
    private var allHistoryTickets: List<TicketListItemDto> = emptyList()
    private val displayedOrderIds = mutableMapOf<Int, Int?>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTicketHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val passedUpcomingCount = arguments?.getInt("upcoming_count", -1) ?: -1
        if (passedUpcomingCount >= 0) {
            TicketDataRepository.collectTextViews(binding.btnTabUpcoming)
                .firstOrNull()?.text = "Vé sắp xem ($passedUpcomingCount)"
        }

        setupTabNavigation()
        setupFilterChips()
        setupLiveSearch()
        setupDetailNavigation()
        loadHistoryFromApi()
    }

    override fun onResume() {
        super.onResume()
        loadHistoryFromApi()
    }

    private fun loadHistoryFromApi() {
        val tokenManager = TokenManager(requireContext())
        if (!tokenManager.isLoggedIn()) return

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<TicketsApiService>(requireContext())
                val upcomingResp = service.getMyTickets(scope = "upcoming")
                val response = service.getMyTickets(scope = "history")
                if (!isAdded || _binding == null) return@launch

                if (upcomingResp.isSuccessful && upcomingResp.body()?.success == true) {
                    val count = upcomingResp.body()?.data?.size ?: 0
                    TicketDataRepository.collectTextViews(binding.btnTabUpcoming)
                        .firstOrNull()?.text = "Vé sắp xem ($count)"
                }

                if (response.isSuccessful && response.body()?.success == true) {
                    apiLoaded = true
                    allHistoryTickets = response.body()?.data.orEmpty()

                    val usedCount = allHistoryTickets.count {
                        it.trangThaiVe.equals("DA_SU_DUNG", true) || it.trangThaiVe.equals("DA_DUNG", true)
                    }
                    val canceledCount = allHistoryTickets.count { it.trangThaiVe.equals("DA_HUY", true) }
                    binding.chipFilterAll.text = "Tất cả (${allHistoryTickets.size})"
                    binding.chipFilterUsed.text = "Đã sử dụng ($usedCount)"
                    binding.chipFilterCanceled.text = "Đã hủy ($canceledCount)"

                    applyFilterAndSearch()
                }
            } catch (_: Exception) {
                // Giữ dữ liệu mẫu nếu chưa bật WebAPI hoặc mất kết nối
            }
        }
    }

    private fun setupTabNavigation() {
        binding.header.onBackClick = {
            if (!findNavController().popBackStack()) {
                findNavController().navigate(R.id.ticketsFragment)
            }
        }

        binding.btnTabUpcoming.setOnClickListener {
            it.animatePress {
                if (!findNavController().popBackStack(R.id.ticketsFragment, false)) {
                    findNavController().navigate(R.id.ticketsFragment)
                }
            }
        }

        binding.btnTabHistory.setOnClickListener {
            it.animatePress {
                showCineMessage("Bạn đang ở màn hình Lịch sử vé")
            }
        }
    }

    private fun setupFilterChips() {
        binding.chipFilterAll.setOnClickListener {
            it.animatePress {
                currentFilter = FilterStatus.ALL
                updateFilterUI()
                applyFilterAndSearch()
            }
        }

        binding.chipFilterUsed.setOnClickListener {
            it.animatePress {
                currentFilter = FilterStatus.USED
                updateFilterUI()
                applyFilterAndSearch()
            }
        }

        binding.chipFilterCanceled.setOnClickListener {
            it.animatePress {
                currentFilter = FilterStatus.CANCELED
                updateFilterUI()
                applyFilterAndSearch()
            }
        }
    }

    private fun updateFilterUI() {
        val chips = listOf(
            binding.chipFilterAll to FilterStatus.ALL,
            binding.chipFilterUsed to FilterStatus.USED,
            binding.chipFilterCanceled to FilterStatus.CANCELED
        )

        for ((chip, status) in chips) {
            val isSelected = (status == currentFilter)
            if (isSelected) {
                chip.setBackgroundResource(R.drawable.bg_rounded_icon)
                chip.backgroundTintList = ContextCompat.getColorStateList(requireContext(), R.color.cinenow_primary)
                chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.cinenow_white))
            } else {
                chip.setBackgroundResource(R.drawable.bg_rounded_icon)
                chip.backgroundTintList = ContextCompat.getColorStateList(requireContext(), R.color.cinenow_white)
                chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.cinenow_text_secondary))
            }
        }
    }

    private fun setupLiveSearch() {
        binding.etSearchTicket.doOnTextChanged { _, _, _, _ ->
            applyFilterAndSearch()
        }
    }

    private fun applyFilterAndSearch() {
        val query = binding.etSearchTicket.text?.toString()?.trim()?.lowercase().orEmpty()

        if (apiLoaded) {
            val filtered = allHistoryTickets.filter { ticket ->
                val matchesStatus = when (currentFilter) {
                    FilterStatus.ALL -> true
                    FilterStatus.USED -> ticket.trangThaiVe.equals("DA_SU_DUNG", ignoreCase = true) || ticket.trangThaiVe.equals("DA_DUNG", ignoreCase = true)
                    FilterStatus.CANCELED -> ticket.trangThaiVe.equals("DA_HUY", ignoreCase = true)
                }
                val matchesQuery = query.isEmpty() ||
                        ticket.tenPhim.lowercase().contains(query) ||
                        ticket.maVeCode.lowercase().contains(query)
                matchesStatus && matchesQuery
            }

            val slots = listOf(
                Triple(0, binding.cardHistoryTicket1, binding.imgPoster1),
                Triple(1, binding.cardHistoryTicket2, binding.imgPoster2),
                Triple(2, binding.cardHistoryTicket3, binding.imgPoster3)
            )

            slots.forEach { (index, card, posterView) ->
                bindHistorySlot(index, card, posterView, filtered.getOrNull(index))
            }
            return
        }

        // Fallback dữ liệu mẫu khi chưa đăng nhập JWT
        val matchFilter1 = (currentFilter == FilterStatus.ALL || currentFilter == FilterStatus.USED)
        val matchQuery1 = query.isEmpty() || "mai".contains(query) || "cn-773192".contains(query)
        binding.cardHistoryTicket1.visibility = if (matchFilter1 && matchQuery1) View.VISIBLE else View.GONE

        val matchFilter2 = (currentFilter == FilterStatus.ALL || currentFilter == FilterStatus.USED)
        val matchQuery2 = query.isEmpty() || "gia tài".contains(query) || "ngoại".contains(query) || "cn-551048".contains(query)
        binding.cardHistoryTicket2.visibility = if (matchFilter2 && matchQuery2) View.VISIBLE else View.GONE

        val matchFilter3 = (currentFilter == FilterStatus.ALL || currentFilter == FilterStatus.CANCELED)
        val matchQuery3 = query.isEmpty() || "hành tinh cát".contains(query) || "dune".contains(query) || "cn-894215".contains(query)
        binding.cardHistoryTicket3.visibility = if (matchFilter3 && matchQuery3) View.VISIBLE else View.GONE
    }

    private fun bindHistorySlot(
        slotIndex: Int,
        card: MaterialCardView,
        posterView: ImageView,
        ticket: TicketListItemDto?
    ) {
        if (ticket == null) {
            displayedOrderIds[slotIndex] = null
            card.visibility = View.GONE
            return
        }

        displayedOrderIds[slotIndex] = ticket.maDonDatVe
        card.visibility = View.VISIBLE
        posterView.setImageResource(
            TicketDataRepository.resolvePosterRes(ticket.duongDanPoster, ticket.tenPhim)
        )

        val textViews = TicketDataRepository.collectTextViews(card)
        if (textViews.size >= 8) {
            val isCanceled = ticket.trangThaiVe.equals("DA_HUY", ignoreCase = true)

            textViews[0].text = TicketDataRepository.statusLabel(ticket.trangThaiVe, ticket.coHoanTien)
            textViews[0].backgroundTintList = ColorStateList.valueOf(
                Color.parseColor(if (isCanceled) "#FEE2E2" else "#DCFCE7")
            )
            textViews[0].setTextColor(
                Color.parseColor(if (isCanceled) "#DC2626" else "#16A34A")
            )

            textViews[1].text = if (isCanceled && !ticket.ngayHuy.isNullOrBlank()) {
                "Hủy ngày ${TicketDataRepository.formatDate(ticket.ngayHuy)}"
            } else {
                "Đặt ngày ${TicketDataRepository.formatDate(ticket.ngayDat)}"
            }

            textViews[2].text = "#${ticket.maVeCode}"
            textViews[3].text = ticket.tenPhim
            textViews[4].text = "${ticket.tenRap} - ${ticket.tenPhong}"
            val dow = TicketDataRepository.formatDayOfWeek(ticket.ngayChieu)
            val dateStr = TicketDataRepository.formatDate(ticket.ngayChieu)
            textViews[5].text = "🕒 ${TicketDataRepository.formatTime(ticket.gioBatDau)} • ${if (dow.isNotBlank()) "$dow, " else ""}$dateStr"
            textViews[6].text = "Ghế: ${ticket.danhSachGhe.joinToString(", ")} (${ticket.danhSachGhe.size} vé)"
            val paymentMethod = ticket.phuongThucThanhToan ?: "Ví điện tử"
            textViews[7].text = if (isCanceled && ticket.coHoanTien) {
                "Hoàn tiền: +${TicketDataRepository.formatVnd(ticket.tongThanhToan)} ($paymentMethod)"
            } else {
                "Tổng thanh toán: ${TicketDataRepository.formatVnd(ticket.tongThanhToan)} ($paymentMethod)"
            }
        }
    }

    private fun setupDetailNavigation() {
        val openSlot0: (View) -> Unit = { view ->
            view.animatePress {
                val bundle = bundleOf(
                    "ticket_key" to "mai",
                    "order_id" to (displayedOrderIds[0] ?: -1)
                )
                findNavController().navigate(R.id.ticketDetailFragment, bundle)
            }
        }
        binding.btnViewDetail1.setOnClickListener(openSlot0)
        binding.cardHistoryTicket1.setOnClickListener(openSlot0)

        val openSlot1: (View) -> Unit = { view ->
            view.animatePress {
                val bundle = bundleOf(
                    "ticket_key" to "ngoai",
                    "order_id" to (displayedOrderIds[1] ?: -1)
                )
                findNavController().navigate(R.id.ticketDetailFragment, bundle)
            }
        }
        binding.btnViewDetail2.setOnClickListener(openSlot1)
        binding.cardHistoryTicket2.setOnClickListener(openSlot1)

        val openSlot2: (View) -> Unit = { view ->
            view.animatePress {
                val bundle = bundleOf(
                    "ticket_key" to "dune",
                    "order_id" to (displayedOrderIds[2] ?: -1)
                )
                findNavController().navigate(R.id.ticketDetailFragment, bundle)
            }
        }
        binding.btnViewDetail3.setOnClickListener(openSlot2)
        binding.cardHistoryTicket3.setOnClickListener(openSlot2)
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