package com.ute.cinenow.ui.cinetogether

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.imageview.ShapeableImageView
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentCineTogetherBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.CineTogetherApiService
import com.ute.cinenow.network.JoinRoomRequest
import com.ute.cinenow.network.RoomInvitationDto
import com.ute.cinenow.network.RoomOverviewItemDto
import com.ute.cinenow.network.TokenManager
import com.ute.cinenow.ui.tickets.TicketDataRepository
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch
import org.json.JSONObject

internal fun extractCineErrorMessage(rawJson: String?): String? {
    if (rawJson.isNullOrBlank()) return null
    return try {
        JSONObject(rawJson).optString("message").takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}

internal fun findFirstShapeableImage(root: View): ShapeableImageView? {
    if (root is ShapeableImageView) return root
    if (root is ViewGroup) {
        for (i in 0 until root.childCount) {
            val found = findFirstShapeableImage(root.getChildAt(i))
            if (found != null) return found
        }
    }
    return null
}

class CineTogetherFragment : Fragment() {

    private var _binding: FragmentCineTogetherBinding? = null
    private val binding get() = _binding!!

    private var allInvitations: List<RoomInvitationDto> = emptyList()
    private var roomHistory: List<RoomOverviewItemDto> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCineTogetherBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupNavigation()
        renderInvitations()
        renderRoomHistory()
        loadOverviewFromApi()
    }

    override fun onResume() {
        super.onResume()
        loadOverviewFromApi()
    }

    private fun setupNavigation() {
        binding.btnCreateRoom.setOnClickListener {
            it.animatePress {
                findNavController().navigate(R.id.createRoomFragment)
            }
        }

        binding.btnJoinRoom.setOnClickListener {
            it.animatePress {
                findNavController().navigate(R.id.joinRoomFragment)
            }
        }

        binding.btnViewAllInvitations.setOnClickListener {
            it.animatePress {
                showAllInvitationsDialog()
            }
        }
    }

    private fun loadOverviewFromApi() {
        val ctx = context ?: return
        val tokenManager = TokenManager(ctx)
        if (!tokenManager.isLoggedIn()) {
            allInvitations = emptyList()
            roomHistory = emptyList()
            renderInvitations()
            renderRoomHistory()
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<CineTogetherApiService>(ctx)
                val response = service.getRoomsOverview()
                val overview = response.body()?.data
                if (!isAdded || _binding == null) return@launch

                if (response.isSuccessful && response.body()?.success == true && overview != null) {
                    allInvitations = overview.loiMoiThamGia
                    roomHistory = if (overview.lichSuPhong.isNotEmpty()) {
                        overview.lichSuPhong
                    } else {
                        overview.phongDangBinhChon + overview.buoiXemGanDay
                    }
                    renderInvitations()
                    renderRoomHistory()
                }
            } catch (_: Exception) {
                // Giữ trạng thái hiện tại nếu lỗi mạng
            }
        }
    }

    private fun renderInvitations() {
        val container = binding.layoutInvitationsContainer
        container.removeAllViews()

        val pendingCount = allInvitations.count { it.trangThaiLoiMoi == "PENDING" }
        binding.tvInvitationsHeader.text = if (pendingCount > 0) {
            "LỜI MỜI THAM GIA ($pendingCount)"
        } else {
            "LỜI MỜI THAM GIA"
        }

        if (allInvitations.isEmpty()) {
            binding.cardEmptyInvitations.visibility = View.VISIBLE
            container.visibility = View.GONE
            return
        }

        binding.cardEmptyInvitations.visibility = View.GONE
        container.visibility = View.VISIBLE

        val previewList = allInvitations.take(2)
        previewList.forEachIndexed { index, inv ->
            container.addView(buildInvitationCard(inv, topMarginDp = if (index > 0) 10 else 0, parentDialog = null))
        }
    }

    private fun showAllInvitationsDialog() {
        if (allInvitations.isEmpty()) {
            showCineMessage("Bạn chưa có lời mời tham gia phòng nào")
            return
        }

        val ctx = requireContext()
        val scroll = ScrollView(ctx)
        val listLayout = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }
        scroll.addView(listLayout)

        val dialog = AlertDialog.Builder(ctx)
            .setTitle("Tất cả lời mời tham gia (${allInvitations.size})")
            .setView(scroll)
            .setNegativeButton("Đóng", null)
            .create()

        allInvitations.forEachIndexed { index, inv ->
            listLayout.addView(buildInvitationCard(inv, topMarginDp = if (index > 0) 10 else 0, parentDialog = dialog))
        }

        dialog.show()
    }

    private fun buildInvitationCard(
        inv: RoomInvitationDto,
        topMarginDp: Int,
        parentDialog: AlertDialog?
    ): MaterialCardView {
        val ctx = requireContext()
        val card = MaterialCardView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                if (topMarginDp > 0) topMargin = dp(topMarginDp)
            }
            setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.cinenow_white))
            radius = dp(16).toFloat()
            cardElevation = 0f
            strokeColor = ContextCompat.getColor(ctx, R.color.cinenow_outline)
            strokeWidth = dp(1)
        }

        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }

        // Hàng trên: Trạng thái + Mã phòng
        val topRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val (badgeBg, badgeFg) = when (inv.trangThaiLoiMoi) {
            "PENDING" -> Color.parseColor("#FEF3C7") to Color.parseColor("#B45309")
            "ACCEPTED" -> Color.parseColor("#DCFCE7") to Color.parseColor("#15803D")
            "DECLINED" -> Color.parseColor("#FEE2E2") to Color.parseColor("#B91C1C")
            else -> Color.parseColor("#E2E8F0") to Color.parseColor("#475569")
        }

        val statusBadge = TextView(ctx).apply {
            text = inv.trangThaiHienThi
            setBackgroundResource(R.drawable.bg_rounded_icon)
            backgroundTintList = ColorStateList.valueOf(badgeBg)
            setTextColor(badgeFg)
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }

        val spacer = View(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        }

        val codeTv = TextView(ctx).apply {
            text = if (inv.maPhong.isNotBlank()) "Mã phòng: ${inv.maPhong}" else ""
            setTextColor(ContextCompat.getColor(ctx, R.color.cinenow_primary))
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
        }

        topRow.addView(statusBadge)
        topRow.addView(spacer)
        topRow.addView(codeTv)

        val titleTv = TextView(ctx).apply {
            text = inv.tenPhong
            setTextColor(ContextCompat.getColor(ctx, R.color.cinenow_text_primary))
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(8), 0, 0)
        }

        val inviterTv = TextView(ctx).apply {
            text = "Người mời: ${inv.tenNguoiMoi} • ${inv.tenRap}"
            setTextColor(ContextCompat.getColor(ctx, R.color.cinenow_text_secondary))
            textSize = 12.5f
            setPadding(0, dp(3), 0, 0)
        }

        col.addView(topRow)
        col.addView(titleTv)
        col.addView(inviterTv)

        if (inv.trangThaiLoiMoi == "PENDING") {
            val actionsRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(12) }
            }

            val btnDecline = MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                layoutParams = LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginEnd = dp(8) }
                text = "Từ chối"
                isAllCaps = false
                textSize = 13f
                setTextColor(ContextCompat.getColor(ctx, R.color.cinenow_text_secondary))
                cornerRadius = dp(10)
                setOnClickListener {
                    declineInvitation(inv, parentDialog)
                }
            }

            val btnAccept = MaterialButton(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(0, dp(42), 1f)
                text = "Chấp nhận"
                isAllCaps = false
                textSize = 13f
                setTextColor(ContextCompat.getColor(ctx, R.color.cinenow_white))
                backgroundTintList = ContextCompat.getColorStateList(ctx, R.color.cinenow_primary)
                cornerRadius = dp(10)
                setOnClickListener {
                    acceptInvitation(inv, parentDialog)
                }
            }

            actionsRow.addView(btnDecline)
            actionsRow.addView(btnAccept)
            col.addView(actionsRow)
        }

        card.addView(col)
        return card
    }

    private fun acceptInvitation(inv: RoomInvitationDto, parentDialog: AlertDialog?) {
        val ctx = context ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<CineTogetherApiService>(ctx)
                val response = service.acceptInvitation(inv.maLoiMoi)
                if (!isAdded || _binding == null) return@launch

                val body = response.body()
                if (response.isSuccessful && body?.success == true && body.data != null) {
                    parentDialog?.dismiss()
                    showCineMessage(body.message.ifBlank { "Đã tham gia phòng ${inv.tenPhong}" })
                    findNavController().navigate(
                        R.id.votingRoomFragment,
                        bundleOf("room_id" to body.data.maPhongXemChung)
                    )
                } else {
                    val err = extractCineErrorMessage(response.errorBody()?.string())
                        ?: body?.message
                        ?: "Không thể chấp nhận lời mời"
                    showCineMessage(err)
                    loadOverviewFromApi()
                }
            } catch (ex: Exception) {
                if (isAdded) showCineMessage("Lỗi kết nối máy chủ: ${ex.localizedMessage ?: "Không rõ"}")
            }
        }
    }

    private fun declineInvitation(inv: RoomInvitationDto, parentDialog: AlertDialog?) {
        val ctx = context ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<CineTogetherApiService>(ctx)
                val response = service.declineInvitation(inv.maLoiMoi)
                if (!isAdded || _binding == null) return@launch

                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    parentDialog?.dismiss()
                    showCineMessage("Đã từ chối lời mời vào phòng ${inv.tenPhong}")
                    loadOverviewFromApi()
                } else {
                    val err = extractCineErrorMessage(response.errorBody()?.string())
                        ?: body?.message
                        ?: "Không thể từ chối lời mời"
                    showCineMessage(err)
                    loadOverviewFromApi()
                }
            } catch (ex: Exception) {
                if (isAdded) showCineMessage("Lỗi kết nối máy chủ: ${ex.localizedMessage ?: "Không rõ"}")
            }
        }
    }

    private fun renderRoomHistory() {
        val container = binding.layoutRoomHistoryContainer
        container.removeAllViews()

        if (roomHistory.isEmpty()) {
            binding.cardEmptyHistory.visibility = View.VISIBLE
            container.visibility = View.GONE
            return
        }

        binding.cardEmptyHistory.visibility = View.GONE
        container.visibility = View.VISIBLE

        roomHistory.forEachIndexed { index, room ->
            container.addView(buildHistoryRoomCard(room, topMarginDp = if (index > 0) 10 else 0))
        }
    }

    private fun buildHistoryRoomCard(room: RoomOverviewItemDto, topMarginDp: Int): MaterialCardView {
        val ctx = requireContext()
        val isActive = room.conHoatDong || room.trangThaiPhong == "DANG_BINH_CHON"

        val card = MaterialCardView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                if (topMarginDp > 0) topMargin = dp(topMarginDp)
            }
            setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.cinenow_white))
            radius = dp(16).toFloat()
            cardElevation = 0f
            strokeColor = ContextCompat.getColor(ctx, R.color.cinenow_outline)
            strokeWidth = dp(1)
            isClickable = true
            isFocusable = true
        }

        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }

        val poster = ImageView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(58))
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(
                TicketDataRepository.resolvePosterRes(
                    room.duongDanPoster,
                    room.phimDanDauHoacDaChot.orEmpty()
                )
            )
        }

        val infoCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(12)
            }
        }

        val roleLabel = if (room.laTruongPhong) "Trưởng nhóm" else "Thành viên"
        val statusLabel = if (isActive) "Đang hoạt động" else "Đã kết thúc"

        val titleTv = TextView(ctx).apply {
            text = "${room.tenPhong} (${room.maPinPhong})"
            setTextColor(ContextCompat.getColor(ctx, R.color.cinenow_text_primary))
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
        }

        val sub1Tv = TextView(ctx).apply {
            val movieNote = room.phimDanDauHoacDaChot?.takeIf { it.isNotBlank() } ?: "Chưa chốt phim"
            text = "$roleLabel • ${room.soThanhVienHienTai}/${room.soThanhVienToiDa} người • $movieNote"
            setTextColor(ContextCompat.getColor(ctx, R.color.cinenow_text_secondary))
            textSize = 12f
            setPadding(0, dp(2), 0, 0)
        }

        val sub2Tv = TextView(ctx).apply {
            text = "${TicketDataRepository.formatDate(room.thoiGianDuKien)} • $statusLabel"
            setTextColor(
                if (isActive) Color.parseColor("#16A34A")
                else ContextCompat.getColor(ctx, R.color.cinenow_text_tertiary)
            )
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(2), 0, 0)
        }

        infoCol.addView(titleTv)
        infoCol.addView(sub1Tv)
        infoCol.addView(sub2Tv)

        val chevron = ImageView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(dp(16), dp(16))
            setImageResource(R.drawable.ic_chevron_right)
            imageTintList = ContextCompat.getColorStateList(ctx, R.color.cinenow_text_tertiary)
        }

        row.addView(poster)
        row.addView(infoCol)
        row.addView(chevron)
        card.addView(row)

        card.setOnClickListener { view ->
            view.animatePress {
                openHistoryRoom(room, isActive)
            }
        }

        return card
    }

    private fun openHistoryRoom(room: RoomOverviewItemDto, isActive: Boolean) {
        if (!isActive) {
            findNavController().navigate(
                R.id.voteResultFragment,
                bundleOf(
                    "room_id" to room.maPhongXemChung,
                    "group_name" to room.tenPhong
                )
            )
            return
        }

        if (room.dangThamGia) {
            findNavController().navigate(
                R.id.votingRoomFragment,
                bundleOf("room_id" to room.maPhongXemChung)
            )
            return
        }

        // Nếu đã rời phòng trước đó nhưng phòng vẫn đang hoạt động -> kiểm tra điều kiện vào lại qua API join
        val ctx = context ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<CineTogetherApiService>(ctx)
                val response = service.joinRoom(JoinRoomRequest(maPinPhong = room.maPinPhong))
                if (!isAdded || _binding == null) return@launch
                val body = response.body()
                if (response.isSuccessful && body?.success == true && body.data != null) {
                    findNavController().navigate(
                        R.id.votingRoomFragment,
                        bundleOf("room_id" to body.data.maPhongXemChung)
                    )
                } else {
                    val err = extractCineErrorMessage(response.errorBody()?.string())
                        ?: body?.message
                        ?: "Không thể quay lại phòng này"
                    showCineMessage(err)
                }
            } catch (_: Exception) {
                if (isAdded) showCineMessage("Lỗi kết nối máy chủ")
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