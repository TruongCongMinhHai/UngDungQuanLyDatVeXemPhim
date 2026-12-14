package com.ute.cinenow.ui.cineconnect

import android.app.AlertDialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.core.graphics.toColorInt
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentChatBinding
import com.ute.cinenow.utils.showCineMessage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChatFragment : Fragment() {

    private var _binding: FragmentChatBinding? = null
    private val binding get() = _binding!!

    private var friendName: String = "Thảo Vy"
    private var initialStaticChildCount: Int = 0
    private val dynamicMessageViews = mutableListOf<View>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val passedFriend = arguments?.getString("friend_name") ?: arguments?.getString("user_name")
        if (!passedFriend.isNullOrBlank()) {
            friendName = passedFriend
        }

        binding.header.title = "Trò chuyện"
        initialStaticChildCount = binding.layoutChatMessages.childCount
        loadFriendProfile()
        setupHeader()
        setupTopInviteAndSuggestions()
        setupInviteCardActions()
        setupMessageSending()
        renderChatHistory()
        syncLiveConversation()
    }

    override fun onResume() {
        super.onResume()
        renderChatHistory()
        syncLiveConversation()
    }

    private fun syncLiveConversation() {
        val ctx = context ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            if (CineConnectStateManager.syncConversationFromApi(ctx, friendName) && isAdded && _binding != null) {
                renderLiveApiMessages(CineConnectStateManager.getMessages(friendName))
            }
        }
    }

    private fun renderLiveApiMessages(messages: List<CineConnectStateManager.ChatMessage>) {
        for (i in 1 until initialStaticChildCount) {
            binding.layoutChatMessages.getChildAt(i)?.visibility = View.GONE
        }
        dynamicMessageViews.forEach { binding.layoutChatMessages.removeView(it) }
        dynamicMessageViews.clear()

        if (messages.isEmpty()) {
            val emptyTv = TextView(requireContext()).apply {
                text = "Chưa có tin nhắn nào với $friendName. Hãy gửi lời chào đầu tiên!"
                setTextColor("#64748B".toColorInt())
                textSize = 12f
                gravity = Gravity.CENTER
                setPadding(24, 36, 24, 24)
            }
            dynamicMessageViews.add(emptyTv)
            binding.layoutChatMessages.addView(emptyTv)
            return
        }

        for (msg in messages) {
            val view = if (msg.isMovieInvite) {
                buildDynamicInviteCard(msg)
            } else if (msg.isMe) {
                buildSentBubbleView(msg.message, msg.time)
            } else {
                buildReceivedBubbleView(msg.senderName, msg.message, msg.time)
            }
            dynamicMessageViews.add(view)
            binding.layoutChatMessages.addView(view)
        }

        binding.scrollChatMessages.post {
            if (_binding != null) {
                binding.scrollChatMessages.fullScroll(View.FOCUS_DOWN)
            }
        }
    }

    private fun buildSentBubbleView(text: String, time: String): View {
        return TextView(requireContext()).apply {
            this.text = "$text\n$time"
            setTextColor("#FFFFFF".toColorInt())
            textSize = 12f
            setBackgroundResource(R.drawable.bg_rounded_icon)
            backgroundTintList = ColorStateList.valueOf("#5B3DF5".toColorInt())
            setPadding(28, 20, 28, 20)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 14
                marginStart = 120
                gravity = Gravity.END
            }
        }
    }

    private fun buildReceivedBubbleView(senderName: String, text: String, time: String): View {
        return TextView(requireContext()).apply {
            this.text = "$senderName • $time\n$text"
            setTextColor("#0F172A".toColorInt())
            textSize = 12f
            setBackgroundResource(R.drawable.bg_rounded_icon)
            backgroundTintList = ColorStateList.valueOf(Color.WHITE)
            setPadding(28, 20, 28, 20)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 14
                marginEnd = 120
                gravity = Gravity.START
            }
        }
    }

    private fun buildDynamicInviteCard(msg: CineConnectStateManager.ChatMessage): View {
        val density = resources.displayMetrics.density
        val card = CardView(requireContext()).apply {
            radius = 16f * density
            cardElevation = 2f * density
            setCardBackgroundColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = (14 * density).toInt()
            }
        }

        val box = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (14 * density).toInt()
            setPadding(pad, pad, pad, pad)
        }

        val title = TextView(requireContext()).apply {
            text = "Lời mời xem phim: ${msg.movieTitle ?: "CineNow"}"
            setTextColor("#4F46E5".toColorInt())
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
        }
        val showtimeDetail = listOfNotNull(msg.movieShowtime, msg.movieCinema)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(" • ")
        val showtimeTv = if (showtimeDetail.isNotEmpty()) {
            TextView(requireContext()).apply {
                text = "Suất chiếu: $showtimeDetail"
                setTextColor("#0F172A".toColorInt())
                textSize = 11.5f
                setTypeface(null, Typeface.BOLD)
                setPadding(0, (4 * density).toInt(), 0, 0)
            }
        } else {
            null
        }
        val body = TextView(requireContext()).apply {
            text = "${msg.senderName} (${msg.time}): ${msg.message}"
            setTextColor("#334155".toColorInt())
            textSize = 12f
            setPadding(0, (4 * density).toInt(), 0, (6 * density).toInt())
        }
        val statusText = TextView(requireContext()).apply {
            text = when (msg.inviteStatus) {
                "DA_CHAP_NHAN" -> "Trạng thái: Đã chấp nhận"
                "DA_TU_CHOI" -> "Trạng thái: Đã từ chối"
                else -> "Trạng thái: Chờ phản hồi"
            }
            setTextColor(
                when (msg.inviteStatus) {
                    "DA_CHAP_NHAN" -> "#059669".toColorInt()
                    "DA_TU_CHOI" -> "#DC2626".toColorInt()
                    else -> "#B45309".toColorInt()
                }
            )
            textSize = 11.5f
            setTypeface(null, Typeface.BOLD)
        }

        box.addView(title)
        showtimeTv?.let { box.addView(it) }
        box.addView(body)
        box.addView(statusText)

        // Chỉ cho phép chuyển sang đặt vé sau khi lời mời đã được chấp nhận
        val btnProceedBooking = MaterialButton(requireContext()).apply {
            text = "Chọn suất & đặt vé"
            isAllCaps = false
            textSize = 11.5f
            backgroundTintList = ColorStateList.valueOf("#10B981".toColorInt())
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (8 * density).toInt() }
            visibility = if (msg.inviteStatus == "DA_CHAP_NHAN") View.VISIBLE else View.GONE
            setOnClickListener {
                val args = bundleOf(
                    "arg_movie_title" to (msg.movieTitle ?: "Hành Tinh Cát: Phần 2"),
                    "arg_movie_id" to (msg.movieId ?: 0)
                )
                findNavController().navigate(R.id.showtimeFragment, args)
            }
        }
        box.addView(btnProceedBooking)

        if (!msg.isMe && (msg.inviteStatus == null || msg.inviteStatus == "CHO_PHAN_HOI")) {
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = (10 * density).toInt() }
            }
            val btnAccept = MaterialButton(requireContext()).apply {
                text = "Chấp nhận"
                isAllCaps = false
                textSize = 11.5f
                backgroundTintList = ColorStateList.valueOf("#4F46E5".toColorInt())
                setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val btnDecline = MaterialButton(requireContext()).apply {
                text = "Từ chối"
                isAllCaps = false
                textSize = 11.5f
                backgroundTintList = ColorStateList.valueOf("#F1F5F9".toColorInt())
                setTextColor("#334155".toColorInt())
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = (8 * density).toInt()
                }
            }

            btnAccept.setOnClickListener {
                viewLifecycleOwner.lifecycleScope.launch {
                    val ok = if (msg.apiMessageId > 0L) {
                        context?.let { CineConnectStateManager.respondMovieInviteSync(it, msg.apiMessageId, true) } ?: false
                    } else {
                        true
                    }
                    if (ok && isAdded && _binding != null) {
                        msg.inviteStatus = "DA_CHAP_NHAN"
                        statusText.text = "Trạng thái: Đã chấp nhận"
                        statusText.setTextColor("#059669".toColorInt())
                        row.visibility = View.GONE
                        btnProceedBooking.visibility = View.VISIBLE
                        showCineMessage("Đã chấp nhận lời mời xem phim", subtitle = msg.movieTitle)
                    }
                }
            }
            btnDecline.setOnClickListener {
                AlertDialog.Builder(requireContext())
                    .setTitle("Từ chối lời mời")
                    .setMessage("Bạn có chắc chắn muốn từ chối lời mời xem phim ${msg.movieTitle ?: ""} từ $friendName?")
                    .setPositiveButton("Từ chối") { _, _ ->
                        viewLifecycleOwner.lifecycleScope.launch {
                            val ok = if (msg.apiMessageId > 0L) {
                                context?.let { CineConnectStateManager.respondMovieInviteSync(it, msg.apiMessageId, false) } ?: false
                            } else {
                                true
                            }
                            if (ok && isAdded && _binding != null) {
                                msg.inviteStatus = "DA_TU_CHOI"
                                statusText.text = "Trạng thái: Đã từ chối"
                                statusText.setTextColor("#DC2626".toColorInt())
                                row.visibility = View.GONE
                                btnProceedBooking.visibility = View.GONE
                                showCineMessage("Đã từ chối lời mời xem phim")
                            }
                        }
                    }
                    .setNegativeButton("Hủy", null)
                    .show()
            }

            row.addView(btnAccept)
            row.addView(btnDecline)
            box.addView(row)
        }

        card.addView(box)
        return card
    }

    private fun loadFriendProfile() {
        val user = CineConnectStateManager.getUser(friendName)
        // Đồng bộ avatar, tên, trạng thái, % khớp gu theo đúng friendName
        binding.ivChatUserAvatar.setImageResource(user.avatarRes)
        binding.ivChatUserAvatar.imageTintList = null
        binding.ivChatUserAvatar.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
        binding.topUserBar.findViewById<TextView>(R.id.header)?.text = "Trò chuyện"

        // Quét các text view trong topUserBar
        findTextViewByText(binding.topUserBar, "Thảo Vy")?.text = user.name
        findTextViewByText(binding.topUserBar, "Đang hoạt động")?.text =
            "${user.onlineStatusText} • ${user.matchPercent}% khớp gu"

        // Cập nhật avatar trong các tin nhắn nhận
        fun updateBubblesAvatar(view: View) {
            if (view is android.widget.ImageView && view.contentDescription == "Thảo Vy") {
                view.setImageResource(user.avatarRes)
                view.imageTintList = null
                view.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
            } else if (view is ViewGroup) {
                for (i in 0 until view.childCount) {
                    updateBubblesAvatar(view.getChildAt(i))
                }
            }
        }
        updateBubblesAvatar(binding.layoutChatMessages)

        // Điểm tương thích gu phim banner
        val matchBanner = binding.layoutChatMessages.getChildAt(0)
        if (matchBanner is ViewGroup) {
            for (i in 0 until matchBanner.childCount) {
                val child = matchBanner.getChildAt(i)
                if (child is TextView && child.text.contains("Điểm tương thích")) {
                    child.text = "Điểm tương thích gu phim: ${user.matchPercent}% (${user.genres.joinToString(", ")})"
                    break
                }
            }
        }
    }

    private fun findTextViewByText(parent: ViewGroup, partial: String): TextView? {
        for (i in 0 until parent.childCount) {
            val v = parent.getChildAt(i)
            if (v is TextView && v.text.contains(partial, ignoreCase = true)) {
                return v
            } else if (v is ViewGroup) {
                val found = findTextViewByText(v, partial)
                if (found != null) return found
            }
        }
        return null
    }

    private fun setupHeader() {
        binding.header.onBackClick = {
            val popped = try { findNavController().popBackStack() } catch (_: Exception) { false }
            if (!popped) {
                requireActivity().onBackPressedDispatcher.onBackPressed()
            }
        }
    }

    private fun setupTopInviteAndSuggestions() {
        binding.btnTopInviteMovie.setOnClickListener {
            findNavController().navigate(
                R.id.inviteMovieFragment,
                bundleOf("friend_name" to friendName)
            )
        }

        binding.chipSuggestCombo.setOnClickListener {
            binding.etMessageInput.setText("Mình đặt combo bắp nước luôn nhé?")
        }

        binding.chipSuggestLobby.setOnClickListener {
            binding.etMessageInput.setText("Hẹn gặp ở sảnh rạp trước 15 phút!")
        }

        binding.btnAddMedia.setOnClickListener {
            showCineMessage("Đính kèm lịch chiếu", subtitle = "Đang mở danh sách suất chiếu của bạn")
        }

        binding.btnMovieShortcut.setOnClickListener {
            findNavController().navigate(
                R.id.inviteMovieFragment,
                bundleOf("friend_name" to friendName)
            )
        }
    }

    private fun setupInviteCardActions() {
        binding.btnAcceptInvite.setOnClickListener {
            binding.btnAcceptInvite.text = "Đã chấp nhận"
            binding.btnAcceptInvite.isEnabled = false
            binding.btnDeclineInvite.visibility = View.GONE
            showCineMessage(
                message = "Đã đồng ý xem Hành Tinh Cát 2 cùng $friendName",
                subtitle = "Suất chiếu đã được đồng bộ vào lịch rảnh!",
                actionLabel = "ĐẶT VÉ NGAY",
                onAction = {
                    findNavController().navigate(R.id.showtimeFragment)
                }
            )
        }

        // Lỗi 14: Hiện hộp xác nhận ngắn trước khi từ chối
        binding.btnDeclineInvite.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Từ chối lời mời")
                .setMessage("Bạn có chắc chắn muốn từ chối lời mời xem phim từ $friendName?")
                .setPositiveButton("Từ chối") { _, _ ->
                    binding.cardMovieInviteInChat.visibility = View.GONE
                    showCineMessage(
                        message = "Đã từ chối lời mời xem phim từ $friendName",
                        actionLabel = "HOÀN TÁC",
                        onAction = {
                            binding.cardMovieInviteInChat.visibility = View.VISIBLE
                            showCineMessage("Đã khôi phục lời mời xem phim từ $friendName")
                        }
                    )
                }
                .setNegativeButton("Hủy", null)
                .show()
        }
    }

    private fun setupMessageSending() {
        binding.btnSendMessage.setOnClickListener {
            val content = binding.etMessageInput.text?.toString()?.trim().orEmpty()
            if (content.isEmpty()) {
                showCineMessage("Vui lòng nhập nội dung tin nhắn")
                return@setOnClickListener
            }

            val currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            val msg = CineConnectStateManager.ChatMessage(
                senderName = "Tôi",
                message = content,
                time = currentTime,
                isMe = true
            )
            CineConnectStateManager.addMessage(friendName, msg)
            viewLifecycleOwner.lifecycleScope.launch {
                context?.let { ctx ->
                    CineConnectStateManager.sendTextMessageSync(ctx, friendName, content)
                }
            }

            appendSentMessage(content, currentTime)
            binding.etMessageInput.setText("")
            binding.scrollChatMessages.post {
                binding.scrollChatMessages.fullScroll(View.FOCUS_DOWN)
            }
        }
    }

    private fun renderChatHistory() {
        val messages = CineConnectStateManager.getMessages(friendName)
        renderLiveApiMessages(messages)
    }

    private fun appendSentMessage(text: String, time: String) {
        val bubble = buildSentBubbleView(text, time)
        dynamicMessageViews.add(bubble)
        binding.layoutChatMessages.addView(bubble)
    }
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}