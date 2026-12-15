package com.ute.cinenow.ui.notifications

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
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.card.MaterialCardView
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentNotificationsBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.CineTogetherApiService
import com.ute.cinenow.network.NotificationApiService
import com.ute.cinenow.network.NotificationItemDto
import com.ute.cinenow.network.TokenManager
import com.ute.cinenow.ui.cinetogether.extractCineErrorMessage
import com.ute.cinenow.ui.movie.MovieDetailFragment
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class NotificationsFragment : Fragment() {

    private var _binding: FragmentNotificationsBinding? = null
    private val binding get() = _binding!!

    private var notifications: MutableList<NotificationItemDto> = mutableListOf()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNotificationsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupHeaderActions()
    }

    override fun onResume() {
        super.onResume()
        loadNotifications()
    }

    private fun setupHeaderActions() {
        binding.btnBack.setOnClickListener {
            val popped = try { findNavController().popBackStack() } catch (_: Exception) { false }
            if (!popped) {
                requireActivity().onBackPressedDispatcher.onBackPressed()
            }
        }

        binding.btnMarkAllRead.setOnClickListener {
            markAllAsRead()
        }
    }

    private fun loadNotifications() {
        val ctx = context ?: return
        if (!TokenManager(ctx).isLoggedIn()) {
            notifications.clear()
            renderNotifications()
            return
        }

        binding.progressLoading.visibility = if (notifications.isEmpty()) View.VISIBLE else View.GONE
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val api = ApiClient.service<NotificationApiService>(ctx)
                val response = api.getMyNotifications(unreadOnly = false)
                if (!isAdded || _binding == null) return@launch
                binding.progressLoading.visibility = View.GONE

                val data = response.body()?.data
                if (response.isSuccessful && response.body()?.success == true && data != null) {
                    notifications = data.danhSach.toMutableList()
                    renderNotifications()
                } else {
                    renderNotifications()
                }
            } catch (_: Exception) {
                if (isAdded && _binding != null) {
                    binding.progressLoading.visibility = View.GONE
                    renderNotifications()
                    showCineMessage("Không thể tải danh sách thông báo")
                }
            }
        }
    }

    private fun markAllAsRead() {
        val ctx = context ?: return
        if (notifications.none { !it.daDoc }) {
            showCineMessage("Tất cả thông báo đã được đọc")
            return
        }

        binding.btnMarkAllRead.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val api = ApiClient.service<NotificationApiService>(ctx)
                val response = api.markAllAsRead()
                if (!isAdded || _binding == null) return@launch
                binding.btnMarkAllRead.isEnabled = true

                if (response.isSuccessful && response.body()?.success == true) {
                    notifications = notifications.map { it.copy(daDoc = true) }.toMutableList()
                    renderNotifications()
                    showCineMessage("Đã đánh dấu tất cả thông báo là đã đọc")
                } else {
                    showCineMessage("Không thể cập nhật trạng thái thông báo")
                }
            } catch (_: Exception) {
                if (isAdded && _binding != null) {
                    binding.btnMarkAllRead.isEnabled = true
                    showCineMessage("Lỗi kết nối máy chủ")
                }
            }
        }
    }

    private fun renderNotifications() {
        val container = binding.layoutNotificationsContainer
        container.removeAllViews()

        val unreadCount = notifications.count { !it.daDoc }
        binding.btnMarkAllRead.isEnabled = unreadCount > 0
        binding.btnMarkAllRead.alpha = if (unreadCount > 0) 1f else 0.45f

        if (notifications.isEmpty()) {
            binding.scrollNotifications.visibility = View.GONE
            binding.layoutEmptyNotifications.visibility = View.VISIBLE
            return
        }

        binding.scrollNotifications.visibility = View.VISIBLE
        binding.layoutEmptyNotifications.visibility = View.GONE

        // Phân nhóm theo "Hôm nay", "Hôm qua" và ngày trước đó (giữ đúng thứ tự mới nhất trước)
        var lastGroupLabel: String? = null
        for (item in notifications) {
            val groupLabel = resolveDateGroupLabel(item.ngayTao)
            if (groupLabel != lastGroupLabel) {
                container.addView(buildSectionHeader(groupLabel, isFirst = lastGroupLabel == null))
                lastGroupLabel = groupLabel
            }
            container.addView(buildNotificationCard(item))
        }
    }

    private fun buildSectionHeader(label: String, isFirst: Boolean): TextView {
        return TextView(requireContext()).apply {
            text = label
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(requireContext(), R.color.cinenow_text_secondary))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = if (isFirst) dp(4) else dp(16)
                bottomMargin = dp(8)
            }
        }
    }

    private fun buildNotificationCard(item: NotificationItemDto): MaterialCardView {
        val ctx = requireContext()
        val isUnread = !item.daDoc

        val card = MaterialCardView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }
            radius = dp(14).toFloat()
            cardElevation = 0f
            setCardBackgroundColor(
                if (isUnread) Color.parseColor("#F5F3FF")
                else ContextCompat.getColor(ctx, R.color.cinenow_white)
            )
            strokeColor = if (isUnread) Color.parseColor("#DDD6FE")
            else ContextCompat.getColor(ctx, R.color.cinenow_outline)
            strokeWidth = dp(1)
            isClickable = true
            isFocusable = true
            setOnClickListener { onNotificationClicked(item) }
        }

        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            val p = dp(14)
            setPadding(p, p, p, p)
        }

        val (iconRes, iconTintColor, iconBgColor) = resolveIconStyle(item.loaiThongBao)
        val ivIcon = ImageView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
            setBackgroundResource(R.drawable.bg_auth_oval)
            backgroundTintList = ColorStateList.valueOf(iconBgColor)
            setImageResource(iconRes)
            imageTintList = ColorStateList.valueOf(iconTintColor)
            val pad = dp(9)
            setPadding(pad, pad, pad, pad)
        }

        val contentCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(12)
            }
        }

        val titleRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val tvTitle = TextView(ctx).apply {
            text = item.tieuDe
            textSize = 14f
            setTypeface(null, if (isUnread) Typeface.BOLD else Typeface.NORMAL)
            setTextColor(ContextCompat.getColor(ctx, R.color.cinenow_text_primary))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleRow.addView(tvTitle)

        if (isUnread) {
            val dot = View(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(dp(9), dp(9)).apply {
                    marginStart = dp(8)
                }
                setBackgroundResource(R.drawable.bg_auth_oval)
                backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.cinenow_primary))
            }
            titleRow.addView(dot)
        }

        val tvBody = TextView(ctx).apply {
            text = item.noiDung
            textSize = 13f
            setTextColor(ContextCompat.getColor(ctx, R.color.cinenow_text_secondary))
            setLineSpacing(dp(2).toFloat(), 1f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(4) }
        }

        val tvTime = TextView(ctx).apply {
            text = formatRelativeTime(item.ngayTao)
            textSize = 11.5f
            setTextColor(ContextCompat.getColor(ctx, R.color.cinenow_text_tertiary))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        }

        contentCol.addView(titleRow)
        contentCol.addView(tvBody)
        contentCol.addView(tvTime)

        row.addView(ivIcon)
        row.addView(contentCol)
        card.addView(row)
        return card
    }

    private fun onNotificationClicked(item: NotificationItemDto) {
        val ctx = context ?: return

        viewLifecycleOwner.lifecycleScope.launch {
            // 1. Đánh dấu chỉ thông báo này là đã đọc trên server
            if (!item.daDoc) {
                try {
                    val api = ApiClient.service<NotificationApiService>(ctx)
                    api.markAsRead(item.maThongBao)
                } catch (_: Exception) {
                    // Tiếp tục điều hướng ngay cả khi mạng chập chờn
                }
                val idx = notifications.indexOfFirst { it.maThongBao == item.maThongBao }
                if (idx >= 0) {
                    notifications[idx] = notifications[idx].copy(daDoc = true)
                    if (isAdded && _binding != null) {
                        renderNotifications()
                    }
                }
            }

            if (!isAdded || _binding == null) return@launch
            // 2. Điều hướng đúng màn hình tương ứng
            navigateForNotification(item)
        }
    }

    private fun navigateForNotification(item: NotificationItemDto) {
        val link = item.duLieuLienKet?.trim().orEmpty()
        when (item.loaiThongBao.uppercase(Locale.ROOT)) {
            "KET_BAN" -> {
                if (link.contains("/requests", ignoreCase = true)) {
                    findNavController().navigate(R.id.friendRequestsFragment)
                } else {
                    findNavController().navigate(R.id.friendsFragment)
                }
            }

            "CINE_TOGETHER" -> {
                handleCineTogetherNavigation(item, link)
            }

            "VE_PHIM" -> {
                val bookingId = extractBookingId(link)
                if (bookingId > 0) {
                    findNavController().navigate(
                        R.id.ticketDetailFragment,
                        bundleOf("order_id" to bookingId, "booking_id" to bookingId)
                    )
                } else {
                    findNavController().navigate(R.id.ticketsFragment)
                }
            }

            "PHIM_SAP_CHIEU" -> {
                val bookingId = extractBookingId(link)
                if (bookingId > 0) {
                    findNavController().navigate(
                        R.id.ticketDetailFragment,
                        bundleOf("order_id" to bookingId, "booking_id" to bookingId)
                    )
                } else {
                    val movieId = extractMovieId(link)
                    if (movieId > 0) {
                        findNavController().navigate(
                            R.id.movieDetailFragment,
                            bundleOf(MovieDetailFragment.ARG_MOVIE_ID to movieId)
                        )
                    } else {
                        findNavController().navigate(R.id.ticketsFragment)
                    }
                }
            }

            else -> {
                showCineMessage(item.tieuDe, subtitle = item.noiDung)
            }
        }
    }

    private fun handleCineTogetherNavigation(item: NotificationItemDto, link: String) {
        if (link.startsWith("ROOM_RESULT|", ignoreCase = true)) {
            val roomId = extractKeyInt(link, "roomId")
            if (roomId > 0) {
                findNavController().navigate(R.id.voteResultFragment, bundleOf("room_id" to roomId))
                return
            }
        }

        if (link.startsWith("ROOM_INVITE|", ignoreCase = true)) {
            val roomId = extractKeyInt(link, "roomId")
            val status = extractKeyString(link, "status").uppercase(Locale.ROOT)
            when (status) {
                "ACCEPTED" -> {
                    if (roomId > 0) {
                        findNavController().navigate(R.id.votingRoomFragment, bundleOf("room_id" to roomId))
                        return
                    }
                }
                "PENDING" -> {
                    AlertDialog.Builder(requireContext())
                        .setTitle(item.tieuDe)
                        .setMessage("${item.noiDung}\n\nBạn có muốn chấp nhận lời mời và vào phòng bình chọn ngay không?")
                        .setPositiveButton("Vào phòng ngay") { _, _ ->
                            acceptRoomInviteAndOpen(item.maThongBao, roomId)
                        }
                        .setNeutralButton("Xem trong CineTogether") { _, _ ->
                            findNavController().navigate(R.id.cineTogetherFragment)
                        }
                        .setNegativeButton("Đóng", null)
                        .show()
                    return
                }
                "EXPIRED" -> {
                    showCineMessage("Lời mời đã hết hạn vì phòng đã kết thúc")
                    findNavController().navigate(R.id.cineTogetherFragment)
                    return
                }
                "DECLINED" -> {
                    showCineMessage("Bạn đã từ chối lời mời tham gia phòng này")
                    findNavController().navigate(R.id.cineTogetherFragment)
                    return
                }
            }
        }

        findNavController().navigate(R.id.cineTogetherFragment)
    }

    private fun acceptRoomInviteAndOpen(inviteId: Long, fallbackRoomId: Int) {
        val ctx = context ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<CineTogetherApiService>(ctx)
                val response = service.acceptInvitation(inviteId)
                if (!isAdded || _binding == null) return@launch

                val body = response.body()
                if (response.isSuccessful && body?.success == true && body.data != null) {
                    val roomId = body.data.maPhongXemChung
                    findNavController().navigate(R.id.votingRoomFragment, bundleOf("room_id" to roomId))
                } else {
                    val err = extractCineErrorMessage(response.errorBody()?.string())
                        ?: body?.message
                        ?: "Không thể tham gia phòng lúc này"
                    showCineMessage(err)
                    if (fallbackRoomId > 0 && err.contains("đã là thành viên", ignoreCase = true)) {
                        findNavController().navigate(R.id.votingRoomFragment, bundleOf("room_id" to fallbackRoomId))
                    } else {
                        findNavController().navigate(R.id.cineTogetherFragment)
                    }
                }
            } catch (_: Exception) {
                if (isAdded) {
                    showCineMessage("Lỗi kết nối khi tham gia phòng")
                }
            }
        }
    }

    private fun resolveIconStyle(loai: String): Triple<Int, Int, Int> {
        val ctx = requireContext()
        return when (loai.uppercase(Locale.ROOT)) {
            "KET_BAN" -> Triple(
                R.drawable.ic_home_people,
                ContextCompat.getColor(ctx, R.color.cinenow_info),
                ContextCompat.getColor(ctx, R.color.cinenow_info_container)
            )
            "CINE_TOGETHER" -> Triple(
                R.drawable.ic_group,
                ContextCompat.getColor(ctx, R.color.cinenow_primary),
                ContextCompat.getColor(ctx, R.color.cinenow_primary_container)
            )
            "VE_PHIM" -> Triple(
                R.drawable.ic_ticket,
                ContextCompat.getColor(ctx, R.color.cinenow_success),
                ContextCompat.getColor(ctx, R.color.cinenow_success_container)
            )
            "PHIM_SAP_CHIEU" -> Triple(
                R.drawable.ic_md_clock,
                ContextCompat.getColor(ctx, R.color.cinenow_warning),
                ContextCompat.getColor(ctx, R.color.cinenow_warning_container)
            )
            else -> Triple(
                R.drawable.ic_home_notifications,
                ContextCompat.getColor(ctx, R.color.cinenow_primary),
                ContextCompat.getColor(ctx, R.color.cinenow_secondary_container)
            )
        }
    }

    private fun extractBookingId(link: String): Int {
        if (link.startsWith("REMINDER_BOOKING|", ignoreCase = true)) {
            return link.substringAfter("|").trim().toIntOrNull() ?: 0
        }
        val match = Regex("/bookings/(\\d+)", RegexOption.IGNORE_CASE).find(link)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
    }

    private fun extractMovieId(link: String): Int {
        val match = Regex("/movies/(\\d+)", RegexOption.IGNORE_CASE).find(link)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
    }

    private fun extractKeyInt(link: String, key: String): Int {
        return extractKeyString(link, key).toIntOrNull() ?: 0
    }

    private fun extractKeyString(link: String, key: String): String {
        val parts = link.split("|")
        for (p in parts) {
            if (p.startsWith("$key=", ignoreCase = true)) {
                return p.substringAfter("=").trim()
            }
        }
        return ""
    }

    private fun parseIsoDate(raw: String): Date? {
        if (raw.length < 19) return null
        return try {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).parse(raw.substring(0, 19))
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveDateGroupLabel(raw: String): String {
        val date = parseIsoDate(raw) ?: return "Gần đây"
        val nowCal = Calendar.getInstance()
        val itemCal = Calendar.getInstance().apply { time = date }

        val sameYear = nowCal.get(Calendar.YEAR) == itemCal.get(Calendar.YEAR)
        val dayDiff = nowCal.get(Calendar.DAY_OF_YEAR) - itemCal.get(Calendar.DAY_OF_YEAR)
        return when {
            sameYear && dayDiff == 0 -> "Hôm nay"
            sameYear && dayDiff == 1 -> "Hôm qua"
            else -> SimpleDateFormat("dd/MM/yyyy", Locale("vi", "VN")).format(date)
        }
    }

    private fun formatRelativeTime(raw: String): String {
        val date = parseIsoDate(raw) ?: return raw
        val diffMs = System.currentTimeMillis() - date.time
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diffMs)
        val hours = TimeUnit.MILLISECONDS.toHours(diffMs)
        return when {
            minutes < 1 -> "Vừa xong"
            minutes < 60 -> "$minutes phút trước"
            hours < 24 -> "$hours giờ trước"
            else -> SimpleDateFormat("HH:mm • dd/MM/yyyy", Locale("vi", "VN")).format(date)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}