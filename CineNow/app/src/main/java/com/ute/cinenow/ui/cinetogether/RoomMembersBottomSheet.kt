package com.ute.cinenow.ui.cinetogether

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.snackbar.Snackbar
import com.ute.cinenow.R
import com.ute.cinenow.databinding.BottomSheetRoomMembersBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.CineTogetherApiService
import com.ute.cinenow.network.RoomMembersResponseDto
import com.ute.cinenow.network.TokenManager
import com.ute.cinenow.ui.tickets.TicketDataRepository
import kotlinx.coroutines.launch

class RoomMembersBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetRoomMembersBinding? = null
    private val binding get() = _binding!!

    private var roomId: Int = -1
    private var currentPin: String = "889966"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetRoomMembersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        roomId = arguments?.getInt("room_id", -1) ?: -1
        currentPin = arguments?.getString("room_pin")?.takeIf { it.isNotBlank() } ?: "889966"
        updatePinTextOnCard(currentPin)

        setupListeners()
        loadMembersFromApi()
    }

    private fun updatePinTextOnCard(pin: String) {
        val pinCard = binding.root.getChildAt(2) ?: return
        TicketDataRepository.collectTextViews(pinCard).firstOrNull()?.text = "Mã PIN mời bạn: $pin"
    }

    private fun loadMembersFromApi() {
        if (roomId <= 0 || !TokenManager(requireContext()).isLoggedIn()) return

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<CineTogetherApiService>(requireContext())
                val response = service.getRoomMembers(roomId)
                val data = response.body()?.data
                if (_binding == null) return@launch

                if (response.isSuccessful && response.body()?.success == true && data != null) {
                    bindMembersData(data)
                }
            } catch (_: Exception) {
                // Giữ giao diện fallback nếu mất kết nối
            }
        }
    }

    private fun bindMembersData(data: RoomMembersResponseDto) {
        currentPin = data.maPinPhong
        updatePinTextOnCard(currentPin)

        val headerRow = binding.root.getChildAt(1)
        if (headerRow != null) {
            val headerTvs = TicketDataRepository.collectTextViews(headerRow)
            if (headerTvs.size >= 3) {
                headerTvs[0].text = "Thành viên nhóm (${data.soThanhVienHienTai}/${data.soThanhVienToiDa})"
                headerTvs[1].text = "Phòng: ${data.tenPhong}"
                headerTvs[2].text = if (data.trangThaiPhong == "DANG_BINH_CHON") "Đang hoạt động" else "Đã chốt phim"
            }
        }

        val memberSlots = listOf(
            binding.root.getChildAt(3) to binding.root.getChildAt(4),
            binding.root.getChildAt(5) to binding.root.getChildAt(6),
            binding.root.getChildAt(7) to binding.root.getChildAt(8)
        )

        memberSlots.forEachIndexed { index, (rowView, dividerView) ->
            val member = data.thanhVien.getOrNull(index)
            if (rowView == null) return@forEachIndexed

            if (member == null) {
                rowView.visibility = View.GONE
                dividerView?.visibility = View.GONE
                return@forEachIndexed
            }

            rowView.visibility = View.VISIBLE
            dividerView?.visibility = View.VISIBLE

            val rowTvs = TicketDataRepository.collectTextViews(rowView)
            if (rowTvs.size >= 4) {
                val initial = member.hoTen.trim().lastOrNull()?.uppercaseChar()?.toString() ?: "C"
                rowTvs[0].text = initial
                rowTvs[1].text = member.hoTen
                rowTvs[2].text = if (member.vaiTroTrongPhong.equals("TRUONG_PHONG", true)) {
                    "Chủ phòng"
                } else {
                    "Thành viên"
                }
                rowTvs[3].text = if (!member.tenPhimDaBau.isNullOrBlank()) {
                    "✓ Đã chọn: ${member.tenPhimDaBau}"
                } else {
                    "Chưa bình chọn phim"
                }
            }
        }

        val emptySlotRow = binding.root.getChildAt(9)
        if (emptySlotRow != null) {
            if (data.soChoConTrong > 0) {
                emptySlotRow.visibility = View.VISIBLE
                val emptyTvs = TicketDataRepository.collectTextViews(emptySlotRow)
                if (emptyTvs.size >= 2) {
                    emptyTvs[1].text = "Vị trí còn trống (${data.soChoConTrong}/${data.soThanhVienToiDa})"
                }
            } else {
                emptySlotRow.visibility = View.GONE
            }
        }
    }

    private fun setupListeners() {
        binding.btnCloseSheet.setOnClickListener {
            dismiss()
        }

        binding.btnCopyInvitePin.setOnClickListener {
            val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("CineTogether Invite PIN", currentPin)
            clipboard.setPrimaryClip(clip)
            showSheetMessage("Đã sao chép mã mời: $currentPin")
        }

        binding.btnInviteFriend.setOnClickListener {
            val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val inviteMessage = "Vào CineNow cùng xem phim với nhóm mình nhé! Mã phòng: $currentPin"
            val clip = ClipData.newPlainText("CineTogether Invite", inviteMessage)
            clipboard.setPrimaryClip(clip)
            showSheetMessage("Đã sao chép tin nhắn mời bạn bè vào Clipboard")
        }
    }

    private fun showSheetMessage(message: String) {
        val density = resources.displayMetrics.density
        val snackbar = Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT)
        snackbar.view.background = ContextCompat.getDrawable(requireContext(), R.drawable.bg_cine_snackbar)
        snackbar.setTextColor(ContextCompat.getColor(requireContext(), R.color.cinenow_white))

        val textView = snackbar.view.findViewById<TextView>(com.google.android.material.R.id.snackbar_text)
        val logoSize = (24 * density).toInt()
        val logo = ContextCompat.getDrawable(requireContext(), R.drawable.ic_cinenow_logo)?.mutate()
        logo?.setBounds(0, 0, logoSize, logoSize)
        textView?.setCompoundDrawablesRelative(logo, null, null, null)
        textView?.compoundDrawablePadding = (10 * density).toInt()

        snackbar.anchorView = binding.btnCloseSheet
        snackbar.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}