package com.ute.cinenow.ui.cineconnect

import android.app.AlertDialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.button.MaterialButton
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentCineConnectBinding
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch

class CineConnectFragment : Fragment() {

    private var _binding: FragmentCineConnectBinding? = null
    private val binding get() = _binding!!

    private var activeChipKeyword: String = ""
    private var activeSearchKeyword: String = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCineConnectBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupHeader()
        setupTopActions()
        setupSearchAndFilter()
    }

    override fun onResume() {
        super.onResume()
        refreshAllSections()
        viewLifecycleOwner.lifecycleScope.launch {
            val ctx = context ?: return@launch
            if (CineConnectStateManager.syncFromApi(ctx) && isAdded && _binding != null) {
                refreshAllSections()
            }
        }
    }

    private fun refreshAllSections() {
        updateRequestsBadgeText()
        renderOnlineFriendsRow()
        renderDiscoveredUserCards()
    }

    private fun setupHeader() {
        binding.header.onBackClick = {
            val popped = try { findNavController().popBackStack() } catch (_: Exception) { false }
            if (!popped) {
                requireActivity().onBackPressedDispatcher.onBackPressed()
            }
        }
    }

    private fun setupTopActions() {
        binding.tvViewAllRequests.setOnClickListener {
            findNavController().navigate(R.id.friendRequestsFragment)
        }
        (binding.tvViewAllRequests.parent as? View)?.setOnClickListener {
            findNavController().navigate(R.id.friendRequestsFragment)
        }
        binding.tvViewAllFriends.setOnClickListener {
            findNavController().navigate(R.id.friendsFragment)
        }
        (binding.tvViewAllFriends.parent as? View)?.setOnClickListener {
            findNavController().navigate(R.id.friendsFragment)
        }
        binding.tvViewAllExplore.setOnClickListener {
            findNavController().navigate(R.id.matchedPeopleFragment)
        }
        (binding.tvViewAllExplore.parent as? View)?.setOnClickListener {
            findNavController().navigate(R.id.matchedPeopleFragment)
        }
    }

    private fun updateRequestsBadgeText() {
        val count = CineConnectStateManager.getReceivedRequests().size
        binding.tvFriendRequestsTitle.text = "Lời mời kết bạn ($count)"
    }

    private fun renderOnlineFriendsRow() {
        val friendsCard = binding.tvViewAllFriends.parent?.parent as? LinearLayout ?: return
        val friendsRow = friendsCard.getChildAt(1) as? LinearLayout ?: return
        val density = resources.displayMetrics.density
        val dp = { value: Int -> (value * density).toInt() }

        friendsRow.removeAllViews()
        val friends = CineConnectStateManager.getFriends().take(3)

        if (friends.isEmpty()) {
            val tvEmpty = TextView(requireContext()).apply {
                text = "Chưa có bạn bè. Bấm Thêm để kết nối!"
                textSize = 12f
                setTextColor(Color.parseColor("#64748B"))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 3f)
            }
            friendsRow.addView(tvEmpty)
        } else {
            for (friend in friends) {
                val col = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    isClickable = true
                    isFocusable = true
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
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

                val avatarFrame = FrameLayout(requireContext()).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
                }
                val avatarCard = CardView(requireContext()).apply {
                    radius = 24f * density
                    cardElevation = 0f
                    setCardBackgroundColor(Color.parseColor("#E2E8F0"))
                    layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                }
                val ivAvatar = ImageView(requireContext()).apply {
                    setImageResource(friend.avatarRes)
                    imageTintList = null
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    contentDescription = friend.name
                    layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                }
                avatarCard.addView(ivAvatar)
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

                val tvName = TextView(requireContext()).apply {
                    text = friend.name
                    textSize = 11.5f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#0F172A"))
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        topMargin = dp(4)
                        marginStart = dp(2)
                        marginEnd = dp(2)
                    }
                }

                val tvStatus = TextView(requireContext()).apply {
                    text = if (friend.isOnline) "Online" else friend.onlineStatusText
                    textSize = 10f
                    setTextColor(Color.parseColor(if (friend.isOnline) "#10B981" else "#64748B"))
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                }

                col.addView(avatarFrame)
                col.addView(tvName)
                col.addView(tvStatus)
                friendsRow.addView(col)
            }
        }

        // Nút "+ Thêm" giữ đúng giao diện ban đầu
        val addCol = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener {
                findNavController().navigate(R.id.matchedPeopleFragment)
            }
        }
        val ivAdd = ImageView(requireContext()).apply {
            setImageResource(R.drawable.ic_cm_add_circle)
            imageTintList = ColorStateList.valueOf(Color.parseColor("#5850EC"))
            setBackgroundResource(R.drawable.bg_camera_circle)
            backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EDE9FE"))
            val p = dp(12)
            setPadding(p, p, p, p)
            contentDescription = "Thêm bạn bè"
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
        }
        val tvAdd = TextView(requireContext()).apply {
            text = "Thêm"
            textSize = 11.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#5850EC"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(4) }
        }
        addCol.addView(ivAdd)
        addCol.addView(tvAdd)
        friendsRow.addView(addCol)
    }

    private fun setupSearchAndFilter() {
        fun scanChips(v: View) {
            if (v is HorizontalScrollView) {
                val chipContainer = v.getChildAt(0) as? LinearLayout
                if (chipContainer != null) {
                    val chips = mutableListOf<TextView>()
                    for (c in 0 until chipContainer.childCount) {
                        val chip = chipContainer.getChildAt(c) as? TextView ?: continue
                        chips.add(chip)
                    }
                    for (chip in chips) {
                        chip.isClickable = true
                        chip.setOnClickListener {
                            val text = chip.text.toString().trim()
                            for (other in chips) {
                                val isCur = (other == chip)
                                other.backgroundTintList = ColorStateList.valueOf(
                                    if (isCur) Color.parseColor("#5850EC") else Color.WHITE
                                )
                                other.setTextColor(if (isCur) Color.WHITE else Color.parseColor("#475569"))
                            }
                            activeChipKeyword = if (text.equals("Tất cả", ignoreCase = true)) "" else text
                            renderDiscoveredUserCards()
                            showCineMessage("Bộ lọc", subtitle = "Đang xem: $text")
                        }
                    }
                }
                return
            }
            if (v is ViewGroup) {
                for (i in 0 until v.childCount) {
                    scanChips(v.getChildAt(i))
                }
            }
        }
        scanChips(binding.root)

        binding.etSearchUser.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                activeSearchKeyword = s?.toString()?.trim().orEmpty()
                renderDiscoveredUserCards()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.btnFilter.setOnClickListener {
            val kw = binding.etSearchUser.text.toString().trim()
            findNavController().navigate(
                R.id.matchedPeopleFragment,
                bundleOf("search_keyword" to kw)
            )
        }
    }

    private fun matchesExploreFilter(user: CineConnectStateManager.CineUser): Boolean {
        val searchable = buildString {
            append(user.name).append(' ')
            append(user.handle).append(' ')
            append(user.bio).append(' ')
            append(user.favoriteCinema).append(' ')
            append(user.genres.joinToString(" ")).append(' ')
            append(user.favoriteMovies.joinToString(" "))
            if (user.favoriteCinema.isBlank()) {
                append(" tp.hcm")
            }
        }.lowercase()

        val chipKw = activeChipKeyword.lowercase().trim()
        val searchKw = activeSearchKeyword.lowercase().trim()

        val matchChip = chipKw.isEmpty() || searchable.contains(chipKw)
        val matchSearch = searchKw.isEmpty() || searchable.contains(searchKw)
        return matchChip && matchSearch
    }

    private fun renderDiscoveredUserCards() {
        val container = binding.cardExploreUser1.parent as? LinearLayout ?: return
        binding.cardExploreUser1.visibility = View.GONE
        binding.cardExploreUser2.visibility = View.GONE

        val toRemove = mutableListOf<View>()
        for (i in 0 until container.childCount) {
            val child = container.getChildAt(i)
            if (child.tag == "dynamic_explore_item") {
                toRemove.add(child)
            }
        }
        toRemove.forEach { container.removeView(it) }

        val candidates = CineConnectStateManager.getAllUsers()
            .filter { it.status != CineConnectStateManager.ConnectionStatus.FRIEND }
            .filter { matchesExploreFilter(it) }

        val density = resources.displayMetrics.density
        val dp = { value: Int -> (value * density).toInt() }

        if (candidates.isEmpty()) {
            val emptyCard = CardView(requireContext()).apply {
                tag = "dynamic_explore_item"
                radius = 14f * density
                cardElevation = 1f * density
                setCardBackgroundColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(12) }
            }
            val tvEmpty = TextView(requireContext()).apply {
                text = if (activeSearchKeyword.isNotEmpty() || activeChipKeyword.isNotEmpty()) {
                    "Không tìm thấy người dùng phù hợp với bộ lọc hiện tại."
                } else {
                    "Bạn đã kết nối với tất cả thành viên hiện có trên CineConnect."
                }
                textSize = 12.5f
                setTextColor(Color.parseColor("#64748B"))
                gravity = Gravity.CENTER
                val p = dp(18)
                setPadding(p, p, p, p)
            }
            emptyCard.addView(tvEmpty)
            container.addView(emptyCard)
            return
        }

        for (user in candidates.take(6)) {
            container.addView(buildExploreUserCard(user, density))
        }
    }

    private fun buildExploreUserCard(user: CineConnectStateManager.CineUser, density: Float): View {
        val dp = { value: Int -> (value * density).toInt() }

        val card = CardView(requireContext()).apply {
            tag = "dynamic_explore_item"
            radius = 14f * density
            cardElevation = 1f * density
            setCardBackgroundColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        }

        val content = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            val p = dp(14)
            setPadding(p, p, p, p)
        }

        // Hàng đầu: Avatar + Tên + Rạp/Handle + Khớp gu
        val topRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val avatarFrame = FrameLayout(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
        }
        val avatarCard = CardView(requireContext()).apply {
            radius = 22f * density
            cardElevation = 0f
            setCardBackgroundColor(Color.parseColor("#CBD5E1"))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        val ivAvatar = ImageView(requireContext()).apply {
            setImageResource(user.avatarRes)
            imageTintList = null
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        avatarCard.addView(ivAvatar)
        avatarFrame.addView(avatarCard)

        if (user.isOnline) {
            val dot = View(requireContext()).apply {
                background = ContextCompat.getDrawable(requireContext(), R.drawable.bg_camera_circle)
                backgroundTintList = ColorStateList.valueOf(Color.parseColor("#10B981"))
                layoutParams = FrameLayout.LayoutParams(dp(11), dp(11)).apply {
                    gravity = Gravity.BOTTOM or Gravity.END
                }
            }
            avatarFrame.addView(dot)
        }

        val infoCol = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(10)
            }
        }

        val nameText = if (user.age > 0) "${user.name}  •  ${user.age} tuổi" else user.name
        val tvName = TextView(requireContext()).apply {
            text = nameText
            textSize = 13.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0F172A"))
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        val subRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(2) }
        }
        val ivPlace = ImageView(requireContext()).apply {
            setImageResource(R.drawable.ic_home_place)
            imageTintList = ColorStateList.valueOf(Color.parseColor("#5850EC"))
            layoutParams = LinearLayout.LayoutParams(dp(13), dp(13))
        }
        val tvSub = TextView(requireContext()).apply {
            text = if (user.favoriteCinema.isNotBlank()) user.favoriteCinema else "@${user.handle}"
            textSize = 11.5f
            setTextColor(Color.parseColor("#5850EC"))
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(4) }
        }
        subRow.addView(ivPlace)
        subRow.addView(tvSub)

        infoCol.addView(tvName)
        infoCol.addView(subRow)

        val tvMatch = TextView(requireContext()).apply {
            text = "Khớp gu: ${user.matchPercent}%"
            textSize = 10f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#4F46E5"))
            setBackgroundResource(R.drawable.bg_rounded_icon)
            backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EEF2FF"))
            setPadding(dp(8), dp(3), dp(8), dp(3))
        }

        topRow.addView(avatarFrame)
        topRow.addView(infoCol)
        if (user.matchPercent > 0) {
            topRow.addView(tvMatch)
        }
        content.addView(topRow)

        if (user.bio.isNotBlank()) {
            val tvBio = TextView(requireContext()).apply {
                text = user.bio
                textSize = 12f
                setTextColor(Color.parseColor("#334155"))
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8) }
            }
            content.addView(tvBio)
        }

        if (user.genres.isNotEmpty()) {
            val tagRow = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8) }
            }
            for (g in user.genres.take(3)) {
                val tagTv = TextView(requireContext()).apply {
                    text = g
                    textSize = 10f
                    setTextColor(Color.parseColor("#475569"))
                    setBackgroundResource(R.drawable.bg_rounded_icon)
                    backgroundTintList = ColorStateList.valueOf(Color.parseColor("#F1F5F9"))
                    setPadding(dp(8), dp(3), dp(8), dp(3))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { marginEnd = dp(6) }
                }
                tagRow.addView(tagTv)
            }
            content.addView(tagRow)
        }

        val divider = View(requireContext()).apply {
            setBackgroundColor(Color.parseColor("#F1F5F9"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1)
            ).apply {
                topMargin = dp(12)
                bottomMargin = dp(12)
            }
        }
        content.addView(divider)

        val btnRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val btnProfile = MaterialButton(requireContext()).apply {
            text = "Xem hồ sơ"
            isAllCaps = false
            textSize = 11.5f
            setTextColor(Color.parseColor("#475569"))
            backgroundTintList = ColorStateList.valueOf(Color.parseColor("#F8FAFC"))
            strokeColor = ColorStateList.valueOf(Color.parseColor("#E2E8F0"))
            strokeWidth = dp(1)
            cornerRadius = dp(10)
            insetTop = 0
            insetBottom = 0
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f).apply {
                marginEnd = dp(6)
            }
            setOnClickListener {
                findNavController().navigate(
                    R.id.userProfileFragment,
                    bundleOf(
                        "user_name" to user.name,
                        "user_id" to user.apiUserId
                    )
                )
            }
        }

        val btnAction = MaterialButton(requireContext()).apply {
            isAllCaps = false
            textSize = 11.5f
            setTextColor(Color.WHITE)
            cornerRadius = dp(10)
            insetTop = 0
            insetBottom = 0
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f).apply {
                marginStart = dp(6)
            }
        }

        fun bindActionButton() {
            val latest = CineConnectStateManager.getUserByIdOrName(user.apiUserId, user.name) ?: user
            when (latest.status) {
                CineConnectStateManager.ConnectionStatus.FRIEND -> {
                    btnAction.text = "Nhắn tin"
                    btnAction.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#10B981"))
                    btnAction.isEnabled = true
                }
                CineConnectStateManager.ConnectionStatus.REQUEST_RECEIVED -> {
                    btnAction.text = "Chấp nhận"
                    btnAction.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#0284C7"))
                    btnAction.isEnabled = true
                }
                CineConnectStateManager.ConnectionStatus.REQUEST_SENT -> {
                    btnAction.text = "Đã gửi lời mời"
                    btnAction.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#94A3B8"))
                    btnAction.isEnabled = true
                }
                CineConnectStateManager.ConnectionStatus.NOT_CONNECTED -> {
                    btnAction.text = "Kết bạn"
                    btnAction.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#5850EC"))
                    btnAction.isEnabled = true
                }
            }
        }
        bindActionButton()

        btnAction.setOnClickListener {
            val latest = CineConnectStateManager.getUserByIdOrName(user.apiUserId, user.name) ?: user
            when (latest.status) {
                CineConnectStateManager.ConnectionStatus.FRIEND -> {
                    findNavController().navigate(
                        R.id.chatFragment,
                        bundleOf(
                            "friend_name" to latest.name,
                            "user_id" to latest.apiUserId
                        )
                    )
                }
                CineConnectStateManager.ConnectionStatus.REQUEST_RECEIVED -> {
                    btnAction.isEnabled = false
                    viewLifecycleOwner.lifecycleScope.launch {
                        val ctx = context ?: return@launch
                        val ok = CineConnectStateManager.acceptFriendRequestSync(ctx, latest.name)
                        if (isAdded && _binding != null) {
                            refreshAllSections()
                            showCineMessage(
                                if (ok) "Đã đồng ý kết bạn với ${latest.name}"
                                else "Không thể chấp nhận lời mời lúc này."
                            )
                        }
                    }
                }
                CineConnectStateManager.ConnectionStatus.REQUEST_SENT -> {
                    AlertDialog.Builder(requireContext())
                        .setTitle("Hủy lời mời")
                        .setMessage("Bạn có chắc chắn muốn hủy lời mời kết bạn đã gửi tới ${latest.name}?")
                        .setPositiveButton("Hủy lời mời") { _, _ ->
                            btnAction.isEnabled = false
                            viewLifecycleOwner.lifecycleScope.launch {
                                val ctx = context ?: return@launch
                                val ok = CineConnectStateManager.cancelFriendRequestSync(ctx, latest.name)
                                if (isAdded && _binding != null) {
                                    refreshAllSections()
                                    showCineMessage(
                                        if (ok) "Đã hủy lời mời kết bạn tới ${latest.name}"
                                        else "Không thể hủy lời mời lúc này."
                                    )
                                }
                            }
                        }
                        .setNegativeButton("Đóng", null)
                        .show()
                }
                CineConnectStateManager.ConnectionStatus.NOT_CONNECTED -> {
                    btnAction.isEnabled = false
                    viewLifecycleOwner.lifecycleScope.launch {
                        val ctx = context ?: return@launch
                        val ok = CineConnectStateManager.sendFriendRequestSync(ctx, latest.name)
                        if (isAdded && _binding != null) {
                            refreshAllSections()
                            showCineMessage(
                                if (ok) "Đã gửi lời mời kết bạn tới ${latest.name}"
                                else "Không thể gửi lời mời kết bạn lúc này."
                            )
                        }
                    }
                }
            }
        }

        btnRow.addView(btnProfile)
        btnRow.addView(btnAction)
        content.addView(btnRow)
        card.addView(content)
        return card
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}