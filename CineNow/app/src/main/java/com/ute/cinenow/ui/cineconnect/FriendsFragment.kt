package com.ute.cinenow.ui.cineconnect

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.button.MaterialButton
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentFriendsBinding
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch

class FriendsFragment : Fragment() {

    private var _binding: FragmentFriendsBinding? = null
    private val binding get() = _binding!!

    private val dynamicFriendCards = mutableListOf<Triple<View, String, CineConnectStateManager.CineUser>>()
    private var emptyView: View? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFriendsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupHeader()
        setupSearchAndChips()
        setupFriendCards()
        setupNearbyCinema()
    }

    override fun onResume() {
        super.onResume()
        renderAllFriends()
        viewLifecycleOwner.lifecycleScope.launch {
            val ctx = context ?: return@launch
            if (CineConnectStateManager.syncFromApi(ctx) && isAdded && _binding != null) {
                renderAllFriends()
            }
        }
    }

    private fun setupHeader() {
        binding.header.onBackClick = {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun setupNearbyCinema() {
        binding.btnNearbyConnect.text = "Xem người cùng rạp"
        binding.btnNearbyConnect.setOnClickListener {
            findNavController().navigate(R.id.matchedPeopleFragment)
        }
    }

    private fun renderAllFriends() {
        val friends = CineConnectStateManager.getFriends()
        val totalFriendsCount = friends.size
        val onlineCount = friends.count { it.isOnline }
        val requestCount = CineConnectStateManager.getReceivedRequests().size

        binding.header.title = "Danh sách bạn bè"
        binding.tvFriendRequestsTitle.text = "Lời mời kết bạn ($requestCount)"
        binding.tvChipAllCount.text = totalFriendsCount.toString()
        binding.tvChipOnlineCount.text = onlineCount.toString()

        val container = binding.cardFriend1.parent as? ViewGroup ?: return
        for (item in dynamicFriendCards) {
            container.removeView(item.first)
        }
        dynamicFriendCards.clear()
        emptyView?.let { container.removeView(it) }
        emptyView = null

        binding.cardFriend1.visibility = View.GONE
        binding.cardFriend2.visibility = View.GONE
        binding.cardFriend3.visibility = View.GONE
        binding.cardFriend4.visibility = View.GONE

        val density = resources.displayMetrics.density
        val dp = { value: Int -> (value * density).toInt() }
        val baseIndex = container.indexOfChild(binding.cardFriend1).coerceAtLeast(0)

        if (friends.isEmpty()) {
            val card = CardView(requireContext()).apply {
                radius = 20f * density
                cardElevation = 1f * density
                setCardBackgroundColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(12) }
            }
            val tv = TextView(requireContext()).apply {
                text = "Bạn chưa có bạn bè nào trên CineConnect. Hãy khám phá và kết bạn ngay!"
                textSize = 12.5f
                setTextColor(Color.parseColor("#64748B"))
                gravity = Gravity.CENTER
                val p = dp(20)
                setPadding(p, p, p, p)
            }
            card.addView(tv)
            emptyView = card
            container.addView(card, baseIndex)
            return
        }

        for ((idx, friend) in friends.withIndex()) {
            val card = createFriendCardView(friend, density)
            val searchKey = "${friend.name} ${friend.handle} ${friend.genres.joinToString(" ")} ${friend.favoriteCinema}".lowercase()
            dynamicFriendCards.add(Triple(card, searchKey, friend))
            container.addView(card, baseIndex + idx)
        }

        // Giữ nguyên từ khóa tìm kiếm nếu người dùng đang gõ
        val keyword = binding.etSearchFriends.text?.toString()?.trim()?.lowercase().orEmpty()
        if (keyword.isNotEmpty()) {
            for (item in dynamicFriendCards) {
                item.first.visibility = if (item.second.contains(keyword)) View.VISIBLE else View.GONE
            }
        }
    }

    private fun createFriendCardView(friend: CineConnectStateManager.CineUser, density: Float): View {
        val dp = { value: Int -> (value * density).toInt() }

        val card = CardView(requireContext()).apply {
            radius = 20f * density
            cardElevation = 1f * density
            setCardBackgroundColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        }

        val content = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            val p = dp(15)
            setPadding(p, p, p, p)
        }

        val topRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            isFocusable = true
            setOnClickListener {
                findNavController().navigate(
                    R.id.userProfileFragment,
                    bundleOf(
                        "user_name" to friend.name,
                        "user_id" to friend.apiUserId
                    )
                )
            }
        }

        val avatarFrame = FrameLayout(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(46))
        }
        val avatarCard = CardView(requireContext()).apply {
            radius = 23f * density
            cardElevation = 0f
            setCardBackgroundColor(Color.parseColor("#E2E8F0"))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        val avatarImg = ImageView(requireContext()).apply {
            setImageResource(friend.avatarRes)
            imageTintList = null
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        avatarCard.addView(avatarImg)
        avatarFrame.addView(avatarCard)

        if (friend.isOnline) {
            val dot = View(requireContext()).apply {
                background = ContextCompat.getDrawable(requireContext(), R.drawable.bg_camera_circle)
                backgroundTintList = ColorStateList.valueOf(Color.parseColor("#10B981"))
                layoutParams = FrameLayout.LayoutParams(dp(11), dp(11)).apply {
                    gravity = Gravity.BOTTOM or Gravity.END
                }
            }
            avatarFrame.addView(dot)
        }

        val nameCol = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(10)
            }
        }
        val tvName = TextView(requireContext()).apply {
            text = friend.name
            textSize = 14f
            setTextColor(Color.parseColor("#0F172A"))
            setTypeface(null, Typeface.BOLD)
        }
        val tvRole = TextView(requireContext()).apply {
            text = if (friend.favoriteCinema.isNotBlank()) "Rạp: ${friend.favoriteCinema}" else "@${friend.handle}"
            textSize = 11f
            setTextColor(Color.parseColor("#64748B"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(2) }
        }
        nameCol.addView(tvName)
        nameCol.addView(tvRole)

        val tvMatch = TextView(requireContext()).apply {
            text = "Khớp gu: ${friend.matchPercent}%"
            textSize = 10f
            setTextColor(Color.parseColor("#4F46E5"))
            setTypeface(null, Typeface.BOLD)
            setBackgroundResource(R.drawable.bg_rounded_icon)
            backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EEF2FF"))
            setPadding(dp(8), dp(3), dp(8), dp(3))
        }

        topRow.addView(avatarFrame)
        topRow.addView(nameCol)
        if (friend.matchPercent > 0) {
            topRow.addView(tvMatch)
        }

        val statusRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundResource(R.drawable.bg_rounded_icon)
            backgroundTintList = ColorStateList.valueOf(Color.parseColor("#F8FAFC"))
            setPadding(dp(10), dp(6), dp(10), dp(6))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        }
        val iconTicket = ImageView(requireContext()).apply {
            setImageResource(R.drawable.ic_ticket)
            imageTintList = ColorStateList.valueOf(Color.parseColor("#4F46E5"))
            layoutParams = LinearLayout.LayoutParams(dp(13), dp(13))
        }
        val tvStatus = TextView(requireContext()).apply {
            text = if (friend.genres.isNotEmpty()) {
                "Thích: ${friend.genres.joinToString(", ")}"
            } else {
                "Thành viên CineConnect"
            }
            textSize = 11f
            setTextColor(Color.parseColor("#0F172A"))
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(6) }
        }
        statusRow.addView(iconTicket)
        statusRow.addView(tvStatus)

        val actionRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        }

        val btnChat = ImageButton(requireContext()).apply {
            setImageResource(R.drawable.ic_auth_mail_filled)
            imageTintList = ColorStateList.valueOf(Color.parseColor("#475569"))
            setBackgroundResource(R.drawable.bg_rounded_icon)
            backgroundTintList = ColorStateList.valueOf(Color.parseColor("#F1F5F9"))
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(dp(10), dp(10), dp(10), dp(10))
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(40)).apply {
                marginEnd = dp(8)
            }
            setOnClickListener {
                findNavController().navigate(
                    R.id.chatFragment,
                    bundleOf(
                        "friend_name" to friend.name,
                        "user_id" to friend.apiUserId
                    )
                )
            }
        }

        val btnInvite = MaterialButton(requireContext()).apply {
            text = "Mời xem phim"
            isAllCaps = false
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            backgroundTintList = ColorStateList.valueOf(Color.parseColor("#5B3DF5"))
            cornerRadius = dp(12)
            layoutParams = LinearLayout.LayoutParams(0, dp(40), 1f)
            setOnClickListener {
                findNavController().navigate(
                    R.id.inviteMovieFragment,
                    bundleOf(
                        "friend_name" to friend.name,
                        "user_id" to friend.apiUserId
                    )
                )
            }
        }

        actionRow.addView(btnChat)
        actionRow.addView(btnInvite)

        content.addView(topRow)
        content.addView(statusRow)
        content.addView(actionRow)
        card.addView(content)

        return card
    }

    private fun setupSearchAndChips() {
        binding.etSearchFriends.doAfterTextChanged { editable ->
            val keyword = editable?.toString()?.trim()?.lowercase().orEmpty()
            for (item in dynamicFriendCards) {
                item.first.visibility = if (keyword.isEmpty() || item.second.contains(keyword)) View.VISIBLE else View.GONE
            }
        }

        fun updateChipUI(activeChip: View) {
            val chips = listOf(binding.chipAllFriends, binding.chipOnlineFriends, binding.chipSameTaste)
            for (c in chips) {
                val isSelected = (c == activeChip)
                c.backgroundTintList = ColorStateList.valueOf(
                    if (isSelected) Color.parseColor("#5B3DF5") else Color.WHITE
                )
                for (i in 0 until c.childCount) {
                    val child = c.getChildAt(i)
                    if (child is TextView) {
                        if (child.id == R.id.tvChipAllCount || child.id == R.id.tvChipOnlineCount) {
                            child.backgroundTintList = ColorStateList.valueOf(
                                if (isSelected) Color.parseColor("#7C63F7") else Color.parseColor("#F1F5F9")
                            )
                            child.setTextColor(if (isSelected) Color.WHITE else Color.parseColor("#475569"))
                        } else {
                            child.setTextColor(if (isSelected) Color.WHITE else Color.parseColor("#334155"))
                        }
                    } else if (child is ImageView) {
                        child.imageTintList = ColorStateList.valueOf(if (isSelected) Color.WHITE else Color.parseColor("#5B3DF5"))
                    }
                }
            }
        }

        binding.chipAllFriends.setOnClickListener {
            updateChipUI(binding.chipAllFriends)
            binding.etSearchFriends.setText("")
            for (item in dynamicFriendCards) item.first.visibility = View.VISIBLE
            showCineMessage("Hiển thị tất cả bạn bè")
        }

        binding.chipOnlineFriends.setOnClickListener {
            updateChipUI(binding.chipOnlineFriends)
            for (item in dynamicFriendCards) {
                item.first.visibility = if (item.third.isOnline) View.VISIBLE else View.GONE
            }
            showCineMessage("Đang lọc bạn bè đang online")
        }

        binding.chipSameTaste.setOnClickListener {
            updateChipUI(binding.chipSameTaste)
            for (item in dynamicFriendCards) {
                item.first.visibility = if (item.third.matchPercent >= 80) View.VISIBLE else View.GONE
            }
            showCineMessage("Đang lọc bạn bè có độ khớp gu cao (>= 80%)")
        }

        binding.btnFriendFilter.setOnClickListener {
            showCineMessage("Bộ lọc", subtitle = "Danh sách đã sắp xếp theo độ khớp gu cao nhất")
        }
    }

    private fun setupFriendCards() {
        val openFriendRequests: (View) -> Unit = {
            findNavController().navigate(R.id.friendRequestsFragment)
        }
        binding.btnFriendRequestsBar.setOnClickListener(openFriendRequests)
        binding.tvViewAllRequests.setOnClickListener(openFriendRequests)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}