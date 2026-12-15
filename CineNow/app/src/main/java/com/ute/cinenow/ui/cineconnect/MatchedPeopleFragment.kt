package com.ute.cinenow.ui.cineconnect

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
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
import com.ute.cinenow.databinding.FragmentMatchedPeopleBinding
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch

class MatchedPeopleFragment : Fragment() {

    private var _binding: FragmentMatchedPeopleBinding? = null
    private val binding get() = _binding!!

    private var sortByHighestMatch: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMatchedPeopleBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupHeader()
        setupSearchAndFilter()

        val initialKw = arguments?.getString("search_keyword")
        if (!initialKw.isNullOrBlank()) {
            binding.etSearchPeople.setText(initialKw)
        }
    }

    override fun onResume() {
        super.onResume()
        renderMemberList()
        viewLifecycleOwner.lifecycleScope.launch {
            val ctx = context ?: return@launch
            if (CineConnectStateManager.syncFromApi(ctx) && isAdded && _binding != null) {
                renderMemberList()
            }
        }
    }

    private fun setupHeader() {
        binding.header.onBackClick = {
            val popped = try { findNavController().popBackStack() } catch (_: Exception) { false }
            if (!popped) {
                requireActivity().onBackPressedDispatcher.onBackPressed()
            }
        }
    }

    private fun setupSearchAndFilter() {
        binding.etSearchPeople.doAfterTextChanged {
            renderMemberList()
        }

        binding.tvSortBy.setOnClickListener {
            sortByHighestMatch = !sortByHighestMatch
            binding.tvSortBy.text = if (sortByHighestMatch) {
                "Sắp xếp: Khớp gu cao nhất"
            } else {
                "Sắp xếp: Mới nhất"
            }
            renderMemberList()
        }

        binding.btnFilterPeople.setOnClickListener {
            sortByHighestMatch = !sortByHighestMatch
            binding.tvSortBy.text = if (sortByHighestMatch) {
                "Sắp xếp: Khớp gu cao nhất"
            } else {
                "Sắp xếp: Mới nhất"
            }
            renderMemberList()
            showCineMessage("Bộ lọc", subtitle = binding.tvSortBy.text.toString())
        }

        val chips = listOf(binding.chipAll, binding.chipArea, binding.chipSciFi)
        fun highlightChip(target: View) {
            for (c in chips) {
                val isSelected = (c == target)
                c.backgroundTintList = ColorStateList.valueOf(
                    if (isSelected) Color.parseColor("#5B3DF5") else Color.WHITE
                )
                val textColor = if (isSelected) Color.WHITE else Color.parseColor("#334155")
                if (c is TextView) {
                    c.setTextColor(textColor)
                } else if (c is LinearLayout) {
                    val icon = c.getChildAt(0) as? ImageView
                    val tv = c.getChildAt(1) as? TextView
                    icon?.imageTintList = ColorStateList.valueOf(if (isSelected) Color.WHITE else Color.parseColor("#475569"))
                    tv?.setTextColor(textColor)
                }
            }
        }

        binding.chipAll.setOnClickListener {
            highlightChip(binding.chipAll)
            binding.etSearchPeople.setText("")
            showCineMessage("Hiển thị tất cả người phù hợp")
        }

        binding.chipArea.setOnClickListener {
            highlightChip(binding.chipArea)
            binding.etSearchPeople.setText("TP.HCM")
            showCineMessage("Khu vực hiện tại: TP.HCM")
        }

        binding.chipSciFi.setOnClickListener {
            highlightChip(binding.chipSciFi)
            binding.etSearchPeople.setText("Khoa học viễn tưởng")
        }
    }

    private fun renderMemberList() {
        val container = binding.cardMember1.parent as? LinearLayout ?: return
        binding.cardMember1.visibility = View.GONE
        binding.cardMember2.visibility = View.GONE
        binding.cardMember3.visibility = View.GONE
        binding.cardMember4.visibility = View.GONE

        val toRemove = mutableListOf<View>()
        for (i in 0 until container.childCount) {
            val child = container.getChildAt(i)
            if (child.tag == "dynamic_matched_item") {
                toRemove.add(child)
            }
        }
        toRemove.forEach { container.removeView(it) }

        val keyword = binding.etSearchPeople.text?.toString()?.trim()?.lowercase().orEmpty()
        var users = CineConnectStateManager.getAllUsers().filter { user ->
            if (keyword.isEmpty()) return@filter true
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
            searchable.contains(keyword)
        }

        if (sortByHighestMatch) {
            users = users.sortedByDescending { it.matchPercent }
        }

        binding.tvFoundCount.text = if (users.isEmpty()) {
            "Không tìm thấy người phù hợp"
        } else {
            "Tìm thấy ${users.size} người"
        }

        val density = resources.displayMetrics.density
        val dp = { value: Int -> (value * density).toInt() }

        if (users.isEmpty()) {
            val emptyCard = CardView(requireContext()).apply {
                tag = "dynamic_matched_item"
                radius = 20f * density
                cardElevation = 1f * density
                setCardBackgroundColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(12) }
            }
            val tvEmpty = TextView(requireContext()).apply {
                text = "Không có thành viên nào khớp từ khóa \"$keyword\"."
                textSize = 12.5f
                setTextColor(Color.parseColor("#64748B"))
                gravity = Gravity.CENTER
                val p = dp(20)
                setPadding(p, p, p, p)
            }
            emptyCard.addView(tvEmpty)
            container.addView(emptyCard)
            return
        }

        for (user in users) {
            container.addView(buildMemberCard(user, density))
        }
    }

    private fun buildMemberCard(user: CineConnectStateManager.CineUser, density: Float): View {
        val dp = { value: Int -> (value * density).toInt() }

        val card = CardView(requireContext()).apply {
            tag = "dynamic_matched_item"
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
            val p = dp(16)
            setPadding(p, p, p, p)
        }

        // Hàng đầu: Avatar + Tên + Badge khớp gu
        val topRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val avatarFrame = FrameLayout(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(dp(50), dp(50))
        }
        val avatarCard = CardView(requireContext()).apply {
            radius = 25f * density
            cardElevation = 0f
            setCardBackgroundColor(Color.parseColor("#E2E8F0"))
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
            val dotWrap = FrameLayout(requireContext()).apply {
                background = ContextCompat.getDrawable(requireContext(), R.drawable.bg_camera_circle)
                backgroundTintList = ColorStateList.valueOf(Color.WHITE)
                setPadding(dp(2), dp(2), dp(2), dp(2))
                layoutParams = FrameLayout.LayoutParams(dp(14), dp(14)).apply {
                    gravity = Gravity.BOTTOM or Gravity.END
                }
            }
            val dotInner = View(requireContext()).apply {
                background = ContextCompat.getDrawable(requireContext(), R.drawable.bg_camera_circle)
                backgroundTintList = ColorStateList.valueOf(Color.parseColor("#10B981"))
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            }
            dotWrap.addView(dotInner)
            avatarFrame.addView(dotWrap)
        }

        val infoCol = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(12)
                marginEnd = dp(8)
            }
        }

        val tvName = TextView(requireContext()).apply {
            text = if (user.age > 0) "${user.name} (${user.age})" else user.name
            textSize = 14.5f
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
            ).apply { topMargin = dp(3) }
        }
        val ivTicket = ImageView(requireContext()).apply {
            setImageResource(R.drawable.ic_ticket)
            imageTintList = ColorStateList.valueOf(Color.parseColor("#5B3DF5"))
            layoutParams = LinearLayout.LayoutParams(dp(12), dp(12))
        }
        val tvSub = TextView(requireContext()).apply {
            text = if (user.favoriteCinema.isNotBlank()) user.favoriteCinema else "@${user.handle}"
            textSize = 11.5f
            setTextColor(Color.parseColor("#64748B"))
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(4) }
        }
        subRow.addView(ivTicket)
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
                textSize = 11.5f
                setTextColor(Color.parseColor("#334155"))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(10) }
            }
            content.addView(tvBio)
        }

        if (user.genres.isNotEmpty()) {
            val tagRow = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(10) }
            }
            for (g in user.genres.take(3)) {
                val tvTag = TextView(requireContext()).apply {
                    text = g
                    textSize = 10.5f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.parseColor("#334155"))
                    setBackgroundResource(R.drawable.bg_rounded_icon)
                    backgroundTintList = ColorStateList.valueOf(Color.parseColor("#F1F5F9"))
                    setPadding(dp(9), dp(4), dp(9), dp(4))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { marginEnd = dp(6) }
                }
                tagRow.addView(tvTag)
            }
            content.addView(tagRow)
        }

        // 2 nút: Xem hồ sơ / Kết bạn (4 trạng thái)
        val btnRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        }

        val btnProfile = MaterialButton(requireContext()).apply {
            text = "Xem hồ sơ"
            isAllCaps = false
            textSize = 11.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#4F46E5"))
            backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EEF2FF"))
            setIconResource(R.drawable.ic_person)
            iconGravity = MaterialButton.ICON_GRAVITY_TEXT_START
            iconPadding = dp(5)
            iconSize = dp(15)
            iconTint = ColorStateList.valueOf(Color.parseColor("#4F46E5"))
            cornerRadius = dp(12)
            insetTop = 0
            insetBottom = 0
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginEnd = dp(8) }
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

        val btnAdd = MaterialButton(requireContext()).apply {
            isAllCaps = false
            textSize = 11.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            iconGravity = MaterialButton.ICON_GRAVITY_TEXT_START
            iconPadding = dp(5)
            iconSize = dp(15)
            iconTint = ColorStateList.valueOf(Color.WHITE)
            cornerRadius = dp(12)
            insetTop = 0
            insetBottom = 0
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginStart = dp(8) }
        }

        when (user.status) {
            CineConnectStateManager.ConnectionStatus.FRIEND -> {
                btnAdd.text = "Nhắn tin"
                btnAdd.setIconResource(R.drawable.ic_auth_mail_filled)
                btnAdd.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#10B981"))
                btnAdd.isEnabled = true
                btnAdd.alpha = 1f
            }
            CineConnectStateManager.ConnectionStatus.REQUEST_RECEIVED -> {
                btnAdd.text = "Chấp nhận"
                btnAdd.icon = null
                btnAdd.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#0284C7"))
                btnAdd.isEnabled = true
                btnAdd.alpha = 1f
            }
            CineConnectStateManager.ConnectionStatus.REQUEST_SENT -> {
                btnAdd.text = "Đã gửi lời mời"
                btnAdd.icon = null
                btnAdd.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#94A3B8"))
                btnAdd.isEnabled = false
                btnAdd.alpha = 0.9f
            }
            CineConnectStateManager.ConnectionStatus.NOT_CONNECTED -> {
                btnAdd.text = "Kết bạn"
                btnAdd.setIconResource(R.drawable.ic_home_people)
                btnAdd.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#5B3DF5"))
                btnAdd.isEnabled = true
                btnAdd.alpha = 1f
            }
        }

        btnAdd.setOnClickListener {
            when (user.status) {
                CineConnectStateManager.ConnectionStatus.FRIEND -> {
                    findNavController().navigate(
                        R.id.chatFragment,
                        bundleOf(
                            "friend_name" to user.name,
                            "user_id" to user.apiUserId
                        )
                    )
                }
                CineConnectStateManager.ConnectionStatus.REQUEST_RECEIVED -> {
                    btnAdd.isEnabled = false
                    viewLifecycleOwner.lifecycleScope.launch {
                        val ctx = context ?: return@launch
                        val ok = CineConnectStateManager.acceptFriendRequestSync(ctx, user.name)
                        if (isAdded && _binding != null) {
                            renderMemberList()
                            showCineMessage(
                                if (ok) "Đã chấp nhận lời mời kết bạn từ ${user.name}"
                                else "Không thể chấp nhận lời mời lúc này."
                            )
                        }
                    }
                }
                CineConnectStateManager.ConnectionStatus.REQUEST_SENT -> {
                    showCineMessage("Bạn đã gửi lời mời kết bạn tới ${user.name}")
                }
                CineConnectStateManager.ConnectionStatus.NOT_CONNECTED -> {
                    btnAdd.isEnabled = false
                    viewLifecycleOwner.lifecycleScope.launch {
                        val ctx = context ?: return@launch
                        val ok = CineConnectStateManager.sendFriendRequestSync(ctx, user.name)
                        if (isAdded && _binding != null) {
                            renderMemberList()
                            showCineMessage(
                                if (ok) "Đã gửi lời mời kết bạn tới ${user.name}"
                                else "Không thể gửi lời mời kết bạn lúc này."
                            )
                        }
                    }
                }
            }
        }

        btnRow.addView(btnProfile)
        btnRow.addView(btnAdd)
        content.addView(btnRow)
        card.addView(content)
        return card
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}