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
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentChatBinding
import com.ute.cinenow.ui.movie.MovieDetailFragment
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChatFragment : Fragment() {

    private var _binding: FragmentChatBinding? = null
    private val binding get() = _binding!!

    private var friendUserId: Int = 0
    private var friendName: String = ""
    private var initialStaticChildCount: Int = 0
    private val dynamicMessageViews = mutableListOf<View>()
    private var lastRenderedCount: Int = -1
    private var pollingJob: Job? = null

    private var headerNameTv: TextView? = null
    private var headerStatusTv: TextView? = null
    private var matchBannerTv: TextView? = null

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

        friendUserId = arguments?.getInt("user_id", 0) ?: 0
        val passedFriend = arguments?.getString("friend_name") ?: arguments?.getString("user_name")
        friendName = passedFriend?.takeIf { it.isNotBlank() }
            ?: CineConnectStateManager.getUserByIdOrName(friendUserId, null)?.name
            ?: CineConnectStateManager.getFriends().firstOrNull()?.name
            ?: "Bạn bè"

        binding.header.title = "Trò chuyện"
        initialStaticChildCount = binding.layoutChatMessages.childCount
        cacheStaticHeaderViews()
        loadFriendProfile()
        setupHeader()
        setupTopInviteAndSuggestions()
        setupInviteCardActions()
        setupMessageSending()
        renderChatHistory(forceScroll = true)
    }

    override fun onResume() {
        super.onResume()
        renderChatHistory(forceScroll = false)
        syncLiveConversation(scrollIfNew = true)
        startPolling()
    }

    override fun onPause() {
        super.onPause()
        stopPolling()
    }

    private fun startPolling() {
        stopPolling()
        pollingJob = viewLifecycleOwner.lifecycleScope.launch {
            while (isActive) {
                delay(5000)
                val ctx = context ?: break
                if (!isAdded || _binding == null) break
                if (CineConnectStateManager.syncConversationFromApi(ctx, friendName) && isAdded && _binding != null) {
                    val msgs = CineConnectStateManager.getMessages(friendName)
                    val shouldScroll = msgs.size > lastRenderedCount
                    renderLiveApiMessages(msgs, shouldScroll)
                }
            }
        }
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    private fun cacheStaticHeaderViews() {
        headerNameTv = findTextViewByText(binding.topUserBar, "Thảo Vy")
        headerStatusTv = findTextViewByText(binding.topUserBar, "Đang hoạt động")

        val matchBanner = binding.layoutChatMessages.getChildAt(0)
        if (matchBanner is ViewGroup) {
            for (i in 0 until matchBanner.childCount) {
                val child = matchBanner.getChildAt(i)
                if (child is TextView && child.text.contains("Điểm tương thích")) {
                    matchBannerTv = child
                    break
                }
            }
        }
    }

    private fun syncLiveConversation(scrollIfNew: Boolean = true) {
        val ctx = context ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            var user = CineConnectStateManager.getUserByIdOrName(friendUserId, friendName)
            if (user == null || user.apiUserId <= 0) {
                CineConnectStateManager.syncFromApi(ctx)
                user = CineConnectStateManager.getUserByIdOrName(friendUserId, friendName)
            }
            if (user != null) {
                friendName = user.name
                if (user.apiUserId > 0) friendUserId = user.apiUserId
                if (isAdded && _binding != null) {
                    loadFriendProfile()
                }
            }
            if (CineConnectStateManager.syncConversationFromApi(ctx, friendName) && isAdded && _binding != null) {
                val msgs = CineConnectStateManager.getMessages(friendName)
                val shouldScroll = scrollIfNew || msgs.size > lastRenderedCount
                renderLiveApiMessages(msgs, shouldScroll)
            }
        }
    }

    private fun renderLiveApiMessages(
        messages: List<CineConnectStateManager.ChatMessage>,
        scrollToBottom: Boolean
    ) {
        for (i in 1 until initialStaticChildCount) {
            binding.layoutChatMessages.getChildAt(i)?.visibility = View.GONE
        }
        dynamicMessageViews.forEach { binding.layoutChatMessages.removeView(it) }
        dynamicMessageViews.clear()
        lastRenderedCount = messages.size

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

        if (scrollToBottom) {
            binding.scrollChatMessages.post {
                if (_binding != null) {
                    binding.scrollChatMessages.fullScroll(View.FOCUS_DOWN)
                }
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
            ).apply { topMargin = (14 * density).toInt() }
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
                    MovieDetailFragment.ARG_MOVIE_TITLE to (msg.movieTitle ?: "Hành Tinh Cát: Phần 2"),
                    MovieDetailFragment.ARG_MOVIE_ID to (msg.movieId ?: 0)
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
                btnAccept.isEnabled = false
                btnDecline.isEnabled = false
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
                    } else if (isAdded && _binding != null) {
                        btnAccept.isEnabled = true
                        btnDecline.isEnabled = true
                        showCineMessage("Không thể phản hồi lời mời lúc này.")
                    }
                }
            }
            btnDecline.setOnClickListener {
                AlertDialog.Builder(requireContext())
                    .setTitle("Từ chối lời mời")
                    .setMessage("Bạn có chắc chắn muốn từ chối lời mời xem phim ${msg.movieTitle ?: ""} từ $friendName?")
                    .setPositiveButton("Từ chối") { _, _ ->
                        btnAccept.isEnabled = false
                        btnDecline.isEnabled = false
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
                            } else if (isAdded && _binding != null) {
                                btnAccept.isEnabled = true
                                btnDecline.isEnabled = true
                                showCineMessage("Không thể phản hồi lời mời lúc này.")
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
        val user = CineConnectStateManager.getUserByIdOrName(friendUserId, friendName)
            ?: CineConnectStateManager.getUser(friendName)
        binding.ivChatUserAvatar.setImageResource(user.avatarRes)
        binding.ivChatUserAvatar.imageTintList = null
        binding.ivChatUserAvatar.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP

        headerNameTv?.text = user.name
        headerStatusTv?.text = if (user.matchPercent > 0) {
            "${user.onlineStatusText} • ${user.matchPercent}% khớp gu"
        } else {
            user.onlineStatusText
        }

        val bannerText = when {
            user.matchPercent > 0 && user.genres.isNotEmpty() ->
                "Điểm tương thích gu phim: ${user.matchPercent}% (${user.genres.joinToString(", ")})"
            user.matchPercent > 0 ->
                "Điểm tương thích gu phim: ${user.matchPercent}%"
            else ->
                "Kết nối bạn xem phim CineConnect"
        }
        matchBannerTv?.text = bannerText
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
                bundleOf(
                    "friend_name" to friendName,
                    "user_id" to friendUserId
                )
            )
        }

        binding.chipSuggestCombo.setOnClickListener {
            binding.etMessageInput.setText("Mình đặt combo bắp nước luôn nhé?")
        }

        binding.chipSuggestLobby.setOnClickListener {
            binding.etMessageInput.setText("Hẹn gặp ở sảnh rạp trước 15 phút!")
        }

        binding.btnAddMedia.setOnClickListener {
            findNavController().navigate(
                R.id.inviteMovieFragment,
                bundleOf(
                    "friend_name" to friendName,
                    "user_id" to friendUserId
                )
            )
        }

        binding.btnMovieShortcut.setOnClickListener {
            findNavController().navigate(
                R.id.inviteMovieFragment,
                bundleOf(
                    "friend_name" to friendName,
                    "user_id" to friendUserId
                )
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
                actionLabel = "ĐẶT VÉ NGAY",
                onAction = { findNavController().navigate(R.id.showtimeFragment) }
            )
        }

        binding.btnDeclineInvite.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Từ chối lời mời")
                .setMessage("Bạn có chắc chắn muốn từ chối lời mời xem phim từ $friendName?")
                .setPositiveButton("Từ chối") { _, _ ->
                    binding.cardMovieInviteInChat.visibility = View.GONE
                    showCineMessage("Đã từ chối lời mời xem phim từ $friendName")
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
            binding.etMessageInput.setText("")

            viewLifecycleOwner.lifecycleScope.launch {
                val ctx = context ?: return@launch
                val user = CineConnectStateManager.getUserByIdOrName(friendUserId, friendName)
                if (user != null && user.apiUserId > 0) {
                    val ok = CineConnectStateManager.sendTextMessageSync(ctx, user.name, content)
                    if (!isAdded || _binding == null) return@launch
                    if (ok) {
                        syncLiveConversation(scrollIfNew = true)
                    } else {
                        showCineMessage("Không thể gửi tin nhắn. Kiểm tra kết nối hoặc trạng thái bạn bè.")
                    }
                } else {
                    val msg = CineConnectStateManager.ChatMessage(
                        senderName = "Tôi",
                        message = content,
                        time = currentTime,
                        isMe = true
                    )
                    CineConnectStateManager.addMessage(friendName, msg)
                    renderLiveApiMessages(CineConnectStateManager.getMessages(friendName), scrollToBottom = true)
                }
            }
        }
    }

    private fun renderChatHistory(forceScroll: Boolean) {
        val messages = CineConnectStateManager.getMessages(friendName)
        renderLiveApiMessages(messages, scrollToBottom = forceScroll)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        stopPolling()
        _binding = null
    }
}