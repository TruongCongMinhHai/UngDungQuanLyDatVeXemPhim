package com.ute.cinenow.ui.cinetogether

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.snackbar.Snackbar
import com.ute.cinenow.R
import com.ute.cinenow.databinding.BottomSheetRoomMembersBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.CineTogetherApiService
import com.ute.cinenow.network.RoomMemberItemDto
import com.ute.cinenow.network.RoomMembersResponseDto
import com.ute.cinenow.network.SendBatchRoomInvitationsRequest
import com.ute.cinenow.network.TokenManager
import kotlinx.coroutines.launch

class RoomMembersBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetRoomMembersBinding? = null
    private val binding get() = _binding!!

    private var roomId: Int = -1
    private var currentRoomCode: String = ""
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
        currentRoomCode = arguments?.getString("room_pin").orEmpty()
        isLeader = arguments?.getBoolean("is_leader", false) ?: false
        if (currentRoomCode.isNotBlank()) {
            binding.tvSheetRoomCode.text = "Mã phòng: $currentRoomCode"
        }

        setupListeners()
        loadMembersFromApi()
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
                if (isAdded) showSheetMessage("Không thể tải danh sách thành viên")
            }
        }
    }

    private fun bindMembersData(data: RoomMembersResponseDto) {
        currentRoomCode = data.maPinPhong
        isLeader = data.laTruongPhong
        isRoomActive = data.trangThaiPhong == "DANG_BINH_CHON"

        binding.tvSheetRoomCode.text = "Mã phòng: $currentRoomCode"
        binding.tvMembersSheetTitle.text = "Thành viên nhóm (${data.soThanhVienHienTai}/${data.soThanhVienToiDa})"
        binding.tvMembersSheetRoomName.text = "Phòng: ${data.tenPhong}"
        binding.tvMembersSheetStatus.text = if (isRoomActive) "Đang hoạt động" else "Đã kết thúc"

        // 1. Render thành viên thực tế đã tham gia
        val membersContainer = binding.layoutMembersContainer
        membersContainer.removeAllViews()
        data.thanhVien.forEachIndexed { index, member ->
            membersContainer.addView(buildMemberRow(member))
            if (index < data.thanhVien.lastIndex) {
                membersContainer.addView(View(requireContext()).apply {
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1))
                    setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.cinenow_outline))
                })
            }
        }

        // 2. Render lời mời đang chờ phản hồi (tách biệt hoàn toàn, không tính vào thành viên)
        val pendingContainer = binding.layoutPendingInvitesContainer
        pendingContainer.removeAllViews()
        if (data.loiMoiDangCho.isNotEmpty() && isRoomActive) {
            binding.layoutPendingInvitesSection.visibility = View.VISIBLE
            binding.tvPendingInvitesHeader.text = "Lời mời đang chờ phản hồi (${data.loiMoiDangCho.size})"
            data.loiMoiDangCho.forEach { pending ->
                val tv = TextView(requireContext()).apply {
                    text = "• ${pending.hoTen} (${pending.email}) — Đang chờ"
                    textSize = 12.5f
                    setTextColor(Color.parseColor("#B45309"))
                    setPadding(0, dp(3), 0, dp(3))
                }
                pendingContainer.addView(tv)
            }
        } else {
            binding.layoutPendingInvitesSection.visibility = View.GONE
        }

        // 3. Hàng vị trí còn trống & nút Mời ngay
        if (data.soChoConTrong > 0 && isRoomActive) {
            binding.layoutEmptySlotRow.visibility = View.VISIBLE
            binding.tvEmptySlotTitle.text = "Vị trí còn trống (${data.soChoConTrong}/${data.soThanhVienToiDa})"
            binding.btnInviteFriend.text = if (isLeader) "Mời bạn bè" else "Chia sẻ mã"
        } else {
            binding.layoutEmptySlotRow.visibility = View.GONE
        }
    }

    private fun buildMemberRow(member: RoomMemberItemDto): LinearLayout {
        val ctx = requireContext()
        val isHost = member.vaiTroTrongPhong.equals("TRUONG_PHONG", ignoreCase = true)

        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, dp(10))
        }

        val avatar = FrameLayout(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(42))
            setBackgroundResource(R.drawable.bg_rounded_icon)
            backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(ctx, if (isHost) R.color.cinenow_primary else R.color.cinenow_secondary)
            )
            addView(TextView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER
                )
                text = member.hoTen.trim().lastOrNull()?.uppercaseChar()?.toString() ?: "C"
                setTextColor(ContextCompat.getColor(ctx, R.color.cinenow_white))
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
            })
        }

        val infoCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(12)
            }
        }

        val nameRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val nameTv = TextView(ctx).apply {
            text = member.hoTen
            setTextColor(ContextCompat.getColor(ctx, R.color.cinenow_text_primary))
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
        }

        val roleBadge = TextView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(8) }
            text = if (isHost) "Trưởng nhóm" else "Thành viên"
            setBackgroundResource(R.drawable.bg_rounded_icon)
            backgroundTintList = ContextCompat.getColorStateList(
                ctx,
                if (isHost) R.color.cinenow_primary_container else R.color.cinenow_outline
            )
            setTextColor(
                ContextCompat.getColor(
                    ctx,
                    if (isHost) R.color.cinenow_primary else R.color.cinenow_text_secondary
                )
            )
            textSize = 10f
            setTypeface(null, Typeface.BOLD)
            setPadding(dp(6), dp(2), dp(6), dp(2))
        }

        nameRow.addView(nameTv)
        nameRow.addView(roleBadge)

        val hasVoted = !member.tenPhimDaBau.isNullOrBlank()
        val voteTv = TextView(ctx).apply {
            text = if (hasVoted) "✓ Đã bình chọn: ${member.tenPhimDaBau}" else "Chưa bình chọn"
            setTextColor(
                if (hasVoted) ContextCompat.getColor(ctx, R.color.cinenow_success)
                else ContextCompat.getColor(ctx, R.color.cinenow_text_tertiary)
            )
            textSize = 12f
            if (hasVoted) setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(2), 0, 0)
        }

        infoCol.addView(nameRow)
        infoCol.addView(voteTv)

        row.addView(avatar)
        row.addView(infoCol)
        return row
    }

    private fun setupListeners() {
        binding.btnCloseSheet.setOnClickListener { dismiss() }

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

                if (!response.isSuccessful || response.body()?.success != true) {
                    val err = extractCineErrorMessage(response.errorBody()?.string())
                        ?: "Không thể tải danh sách bạn bè CineConnect"
                    showSheetMessage(err)
                    return@launch
                }

                val friends = response.body()?.data.orEmpty()
                showMultiInviteFriendsDialog(
                    context = ctx,
                    roomCode = currentRoomCode,
                    friends = friends,
                    onSendInvites = { selectedIds -> sendBatchInvites(selectedIds) },
                    onShareCode = { shareRoomInviteMessage() }
                )
            } catch (_: Exception) {
                if (isAdded) showSheetMessage("Lỗi kết nối khi tải danh sách bạn bè")
            }
        }
    }

    private fun sendBatchInvites(selectedIds: List<Int>) {
        val ctx = context ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<CineTogetherApiService>(ctx)
                val response = service.sendBatchRoomInvitations(
                    roomId,
                    SendBatchRoomInvitationsRequest(maNguoiDungNhans = selectedIds)
                )
                if (!isAdded || _binding == null) return@launch

                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    showSheetMessage(body.message.ifBlank { "Đã gửi lời mời thành công!" })
                    loadMembersFromApi()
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

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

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