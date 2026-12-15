package com.ute.cinenow.ui.cinetogether

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.snackbar.Snackbar
import com.ute.cinenow.R
import com.ute.cinenow.databinding.BottomSheetRoomMembersBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.CineTogetherApiService
import com.ute.cinenow.network.InvitableFriendDto
import com.ute.cinenow.network.RoomMembersResponseDto
import com.ute.cinenow.network.SendRoomInvitationRequest
import com.ute.cinenow.network.TokenManager
import com.ute.cinenow.ui.tickets.TicketDataRepository
import kotlinx.coroutines.launch

class RoomMembersBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetRoomMembersBinding? = null
    private val binding get() = _binding!!

    private var roomId: Int = -1
    private var currentRoomCode: String = "CT-8821"
    private var isLeader: Boolean = false
    private var isRoomActive: Boolean = true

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
        currentRoomCode = arguments?.getString("room_pin")?.takeIf { it.isNotBlank() } ?: "CT-8821"
        isLeader = arguments?.getBoolean("is_leader", false) ?: false
        updateRoomCodeTextOnCard(currentRoomCode)

        setupListeners()
        loadMembersFromApi()
    }

    private fun updateRoomCodeTextOnCard(roomCode: String) {
        val codeCard = binding.root.getChildAt(2) ?: return
        TicketDataRepository.collectTextViews(codeCard).firstOrNull()?.text = "Mã phòng: $roomCode"
    }

    private fun loadMembersFromApi() {
        val ctx = context ?: return
        if (roomId <= 0 || !TokenManager(ctx).isLoggedIn()) return

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<CineTogetherApiService>(ctx)
                val response = service.getRoomMembers(roomId)
                val data = response.body()?.data
                if (!isAdded || _binding == null) return@launch

                if (response.isSuccessful && response.body()?.success == true && data != null) {
                    bindMembersData(data)
                }
            } catch (_: Exception) {
                // Giữ giao diện mặc định nếu lỗi mạng
            }
        }
    }

    private fun bindMembersData(data: RoomMembersResponseDto) {
        currentRoomCode = data.maPinPhong
        isRoomActive = data.trangThaiPhong == "DANG_BINH_CHON"
        updateRoomCodeTextOnCard(currentRoomCode)

        val headerRow = binding.root.getChildAt(1)
        if (headerRow != null) {
            val headerTvs = TicketDataRepository.collectTextViews(headerRow)
            if (headerTvs.size >= 3) {
                headerTvs[0].text = "Thành viên nhóm (${data.soThanhVienHienTai}/${data.soThanhVienToiDa})"
                headerTvs[1].text = "Phòng: ${data.tenPhong}"
                headerTvs[2].text = if (isRoomActive) "Đang hoạt động" else "Đã kết thúc"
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
                    "Trưởng nhóm"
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
            if (data.soChoConTrong > 0 && isRoomActive) {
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
            copyRoomCodeToClipboard()
        }

        binding.btnInviteFriend.setOnClickListener {
            if (!isRoomActive) {
                showSheetMessage("Phòng đã kết thúc, không thể mời thêm bạn bè")
                return@setOnClickListener
            }
            if (isLeader && roomId > 0 && TokenManager(requireContext()).isLoggedIn()) {
                openInviteFriendDialog()
            } else {
                shareRoomInviteMessage()
            }
        }
    }

    private fun openInviteFriendDialog() {
        val ctx = context ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<CineTogetherApiService>(ctx)
                val response = service.getInvitableFriends(roomId)
                if (!isAdded || _binding == null) return@launch

                val friends = response.body()?.data.orEmpty()
                if (!response.isSuccessful || response.body()?.success != true) {
                    val err = extractCineErrorMessage(response.errorBody()?.string())
                        ?: "Không thể tải danh sách bạn bè CineConnect"
                    showSheetMessage(err)
                    return@launch
                }

                if (friends.isEmpty()) {
                    AlertDialog.Builder(ctx)
                        .setTitle("Mời bạn bè CineConnect")
                        .setMessage("Bạn chưa có bạn bè nào trên CineConnect. Bạn có thể chia sẻ mã phòng $currentRoomCode để bạn bè nhập trực tiếp.")
                        .setPositiveButton("Sao chép mã phòng") { _, _ -> shareRoomInviteMessage() }
                        .setNegativeButton("Đóng", null)
                        .show()
                    return@launch
                }

                val labels = friends.map { f ->
                    when {
                        f.daLaThanhVien -> "${f.hoTen} (Đã trong phòng)"
                        f.daGuiLoiMoiDangCho -> "${f.hoTen} (Đã gửi lời mời - Đang chờ)"
                        else -> "${f.hoTen} (${f.email})"
                    }
                }.toTypedArray()

                AlertDialog.Builder(ctx)
                    .setTitle("Chọn bạn bè CineConnect để mời")
                    .setItems(labels) { _, which ->
                        val target = friends[which]
                        when {
                            target.daLaThanhVien -> showSheetMessage("${target.hoTen} đã là thành viên trong phòng")
                            target.daGuiLoiMoiDangCho -> showSheetMessage("Đã gửi lời mời cho ${target.hoTen} và đang chờ phản hồi")
                            else -> sendDirectInvite(target)
                        }
                    }
                    .setNeutralButton("Chia sẻ mã phòng") { _, _ -> shareRoomInviteMessage() }
                    .setNegativeButton("Đóng", null)
                    .show()
            } catch (_: Exception) {
                if (isAdded) showSheetMessage("Lỗi kết nối khi tải danh sách bạn bè")
            }
        }
    }

    private fun sendDirectInvite(friend: InvitableFriendDto) {
        val ctx = context ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<CineTogetherApiService>(ctx)
                val response = service.sendRoomInvitation(
                    roomId,
                    SendRoomInvitationRequest(maNguoiDungNhan = friend.maNguoiDung)
                )
                if (!isAdded || _binding == null) return@launch

                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    showSheetMessage("Đã gửi lời mời vào phòng cho ${friend.hoTen}")
                } else {
                    val err = extractCineErrorMessage(response.errorBody()?.string())
                        ?: body?.message
                        ?: "Không thể gửi lời mời"
                    showSheetMessage(err)
                }
            } catch (_: Exception) {
                if (isAdded) showSheetMessage("Lỗi kết nối khi gửi lời mời")
            }
        }
    }

    private fun copyRoomCodeToClipboard() {
        val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("CineTogether Room Code", currentRoomCode)
        clipboard.setPrimaryClip(clip)
        showSheetMessage("Đã sao chép mã phòng: $currentRoomCode")
    }

    private fun shareRoomInviteMessage() {
        val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val inviteMessage = "Vào CineNow cùng xem phim với nhóm mình nhé! Mã phòng: $currentRoomCode"
        val clip = ClipData.newPlainText("CineTogether Invite", inviteMessage)
        clipboard.setPrimaryClip(clip)
        showSheetMessage("Đã sao chép lời mời kèm mã phòng $currentRoomCode")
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