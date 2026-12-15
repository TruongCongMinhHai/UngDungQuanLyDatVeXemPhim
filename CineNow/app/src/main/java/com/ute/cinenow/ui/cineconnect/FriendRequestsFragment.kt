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
import android.widget.ImageView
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
import com.ute.cinenow.databinding.FragmentFriendRequestsBinding
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch

class FriendRequestsFragment : Fragment() {

    private var _binding: FragmentFriendRequestsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFriendRequestsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupHeader()
        setupTabs()
        setupRequestActions()
        setupProfileShortcuts()
    }

    override fun onResume() {
        super.onResume()
        updateBadgesAndVisibility()
        renderDynamicSentRequests()
        viewLifecycleOwner.lifecycleScope.launch {
            val ctx = context ?: return@launch
            if (CineConnectStateManager.syncFromApi(ctx) && isAdded && _binding != null) {
                updateBadgesAndVisibility()
                renderDynamicSentRequests()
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

    private fun updateBadgesAndVisibility() {
        val remainingReceived = CineConnectStateManager.getReceivedRequests()
        binding.tvReceivedBadge.text = remainingReceived.size.toString()

        val useStaticMock = !CineConnectStateManager.isSyncedWithApi
        binding.cardRequest1.visibility = if (useStaticMock && remainingReceived.any { it.name == "Nguyễn Thảo Ly" }) View.VISIBLE else View.GONE
        binding.cardRequest2.visibility = if (useStaticMock && remainingReceived.any { it.name == "Đặng Tuấn Kiệt" }) View.VISIBLE else View.GONE

        renderDynamicIncomingRequests(remainingReceived, useStaticMock)

        val sentList = CineConnectStateManager.getSentRequests()
        binding.tvSentBadge.text = sentList.size.toString()
    }

    private fun buildEmptyCard(message: String, tagValue: String): View {
        val density = resources.displayMetrics.density
        val dp = { value: Int -> (value * density).toInt() }
        val card = CardView(requireContext()).apply {
            tag = tagValue
            radius = 20f * density
            cardElevation = 1f * density
            setCardBackgroundColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        }
        val tv = TextView(requireContext()).apply {
            text = message
            textSize = 12.5f
            setTextColor(Color.parseColor("#64748B"))
            gravity = Gravity.CENTER
            val p = dp(20)
            setPadding(p, p, p, p)
        }
        card.addView(tv)
        return card
    }

    private fun renderDynamicIncomingRequests(
        receivedList: List<CineConnectStateManager.CineUser>,
        useStaticMock: Boolean
    ) {
        val container = binding.layoutReceivedContainer
        val toRemove = mutableListOf<View>()
        for (i in 0 until container.childCount) {
            val child = container.getChildAt(i)
            if (child.tag == "dynamic_incoming_request") {
                toRemove.add(child)
            }
        }
        toRemove.forEach { container.removeView(it) }

        val dynamicUsers = if (useStaticMock) {
            receivedList.filter { it.name != "Nguyễn Thảo Ly" && it.name != "Đặng Tuấn Kiệt" }
        } else {
            receivedList
        }

        if (receivedList.isEmpty()) {
            container.addView(buildEmptyCard("Bạn chưa có lời mời kết bạn nào.", "dynamic_incoming_request"))
            return
        }

        val density = resources.displayMetrics.density
        val dp = { value: Int -> (value * density).toInt() }

        for (user in dynamicUsers) {
            val card = CardView(requireContext()).apply {
                tag = "dynamic_incoming_request"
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

            val topRow = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val avatarCard = CardView(requireContext()).apply {
                radius = 24f * density
                cardElevation = 0f
                setCardBackgroundColor(Color.parseColor("#E2E8F0"))
                layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
            }
            val avatarImg = ImageView(requireContext()).apply {
                setImageResource(user.avatarRes)
                imageTintList = null
                scaleType = ImageView.ScaleType.CENTER_CROP
            }
            avatarCard.addView(avatarImg)

            val infoCol = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(12)
                }
            }

            val tvName = TextView(requireContext()).apply {
                text = user.name
                textSize = 14.5f
                setTextColor(Color.parseColor("#0F172A"))
                setTypeface(null, Typeface.BOLD)
            }

            val metaParts = mutableListOf<String>()
            if (user.matchPercent > 0) metaParts.add("${user.matchPercent}% khớp gu")
            if (user.genres.isNotEmpty()) metaParts.add(user.genres.take(3).joinToString(", "))
            if (metaParts.isEmpty()) metaParts.add("@${user.handle}")

            val tvMeta = TextView(requireContext()).apply {
                text = metaParts.joinToString(" • ")
                textSize = 11.5f
                setTextColor(Color.parseColor("#64748B"))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(2) }
            }

            infoCol.addView(tvName)
            infoCol.addView(tvMeta)
            topRow.addView(avatarCard)
            topRow.addView(infoCol)

            val btnRow = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(12) }
            }

            val btnDecline = MaterialButton(requireContext()).apply {
                text = "Từ chối"
                isAllCaps = false
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                backgroundTintList = ColorStateList.valueOf(Color.parseColor("#F1F5F9"))
                setTextColor(Color.parseColor("#334155"))
                cornerRadius = dp(14)
                layoutParams = LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                    marginEnd = dp(8)
                }
            }

            val btnAccept = MaterialButton(requireContext()).apply {
                text = "Chấp nhận"
                isAllCaps = false
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                backgroundTintList = ColorStateList.valueOf(Color.parseColor("#5B3DF5"))
                setTextColor(Color.WHITE)
                cornerRadius = dp(14)
                layoutParams = LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                    marginStart = dp(8)
                }
            }

            btnAccept.setOnClickListener {
                btnAccept.isEnabled = false
                btnDecline.isEnabled = false
                viewLifecycleOwner.lifecycleScope.launch {
                    val ctx = context ?: return@launch
                    val ok = CineConnectStateManager.acceptFriendRequestSync(ctx, user.name)
                    if (isAdded && _binding != null) {
                        updateBadgesAndVisibility()
                        renderDynamicSentRequests()
                        if (ok) {
                            showCineMessage(
                                message = "Đã đồng ý kết bạn với ${user.name}",
                                subtitle = "${user.name} đã có trong Bạn bè của bạn!",
                                actionLabel = "XEM BẠN BÈ",
                                onAction = { findNavController().navigate(R.id.friendsFragment) }
                            )
                        } else {
                            showCineMessage("Không thể chấp nhận lời mời lúc này.")
                        }
                    }
                }
            }

            btnDecline.setOnClickListener {
                AlertDialog.Builder(requireContext())
                    .setTitle("Từ chối lời mời")
                    .setMessage("Bạn có chắc chắn muốn từ chối lời mời kết bạn của ${user.name}?")
                    .setPositiveButton("Từ chối") { _, _ ->
                        btnAccept.isEnabled = false
                        btnDecline.isEnabled = false
                        viewLifecycleOwner.lifecycleScope.launch {
                            val ctx = context ?: return@launch
                            val ok = CineConnectStateManager.declineFriendRequestSync(ctx, user.name)
                            if (isAdded && _binding != null) {
                                updateBadgesAndVisibility()
                                renderDynamicSentRequests()
                                showCineMessage(
                                    if (ok) "Đã từ chối lời mời của ${user.name}"
                                    else "Không thể từ chối lời mời lúc này."
                                )
                            }
                        }
                    }
                    .setNegativeButton("Hủy", null)
                    .show()
            }

            btnRow.addView(btnDecline)
            btnRow.addView(btnAccept)
            content.addView(topRow)
            content.addView(btnRow)
            card.addView(content)

            card.setOnClickListener {
                findNavController().navigate(
                    R.id.userProfileFragment,
                    bundleOf(
                        "user_name" to user.name,
                        "user_id" to user.apiUserId
                    )
                )
            }

            container.addView(card)
        }
    }

    private fun renderDynamicSentRequests() {
        val sentList = CineConnectStateManager.getSentRequests()
        val sentContainer = binding.layoutSentContainer
        binding.cardSentRequest1.visibility = View.GONE

        val viewsToRemove = mutableListOf<View>()
        for (i in 0 until sentContainer.childCount) {
            val child = sentContainer.getChildAt(i)
            if (child.id != R.id.cardSentRequest1) {
                viewsToRemove.add(child)
            }
        }
        viewsToRemove.forEach { sentContainer.removeView(it) }

        if (sentList.isEmpty()) {
            sentContainer.addView(buildEmptyCard("Bạn chưa gửi lời mời kết bạn nào đang chờ phản hồi.", "dynamic_sent_empty"))
            return
        }

        val density = resources.displayMetrics.density
        val dp = { value: Int -> (value * density).toInt() }

        for (user in sentList) {
            val card = CardView(requireContext()).apply {
                radius = 20f * density
                cardElevation = 1f * density
                setCardBackgroundColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(12) }
            }

            val cardContent = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                val p = dp(16)
                setPadding(p, p, p, p)
            }

            val topRow = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val avatarCard = CardView(requireContext()).apply {
                radius = 24f * density
                cardElevation = 0f
                setCardBackgroundColor(Color.parseColor("#E2E8F0"))
                layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
            }

            val avatarImg = ImageView(requireContext()).apply {
                setImageResource(user.avatarRes)
                imageTintList = null
                scaleType = ImageView.ScaleType.CENTER_CROP
            }
            avatarCard.addView(avatarImg)

            val infoCol = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(12)
                }
            }

            val tvName = TextView(requireContext()).apply {
                text = user.name
                textSize = 14.5f
                setTextColor(Color.parseColor("#0F172A"))
                setTypeface(null, Typeface.BOLD)
            }

            val subParts = mutableListOf("Đã gửi")
            if (user.matchPercent > 0) subParts.add("${user.matchPercent}% Khớp gu")
            if (user.favoriteCinema.isNotBlank()) subParts.add(user.favoriteCinema)

            val tvSub = TextView(requireContext()).apply {
                text = subParts.joinToString(" • ")
                textSize = 11.5f
                setTextColor(Color.parseColor("#64748B"))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(2) }
            }

            infoCol.addView(tvName)
            infoCol.addView(tvSub)

            topRow.addView(avatarCard)
            topRow.addView(infoCol)

            val btnCancel = MaterialButton(requireContext()).apply {
                text = "Hủy lời mời đã gửi"
                textSize = 12f
                isAllCaps = false
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#334155"))
                backgroundTintList = ColorStateList.valueOf(Color.parseColor("#F1F5F9"))
                cornerRadius = dp(14)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(42)
                ).apply { topMargin = dp(12) }

                setOnClickListener {
                    AlertDialog.Builder(requireContext())
                        .setTitle("Hủy lời mời")
                        .setMessage("Bạn có chắc chắn muốn hủy lời mời kết bạn gửi tới ${user.name}?")
                        .setPositiveButton("Hủy lời mời") { _, _ ->
                            isEnabled = false
                            viewLifecycleOwner.lifecycleScope.launch {
                                val ctx = context ?: return@launch
                                val ok = CineConnectStateManager.cancelFriendRequestSync(ctx, user.name)
                                if (isAdded && _binding != null) {
                                    updateBadgesAndVisibility()
                                    renderDynamicSentRequests()
                                    if (ok) {
                                        showCineMessage(
                                            message = "Đã hủy lời mời kết bạn gửi tới ${user.name}",
                                            actionLabel = "HOÀN TÁC",
                                            onAction = {
                                                viewLifecycleOwner.lifecycleScope.launch {
                                                    context?.let { c ->
                                                        CineConnectStateManager.sendFriendRequestSync(c, user.name)
                                                    }
                                                    if (isAdded && _binding != null) {
                                                        updateBadgesAndVisibility()
                                                        renderDynamicSentRequests()
                                                    }
                                                }
                                            }
                                        )
                                    } else {
                                        showCineMessage("Không thể hủy lời mời lúc này.")
                                    }
                                }
                            }
                        }
                        .setNegativeButton("Đóng", null)
                        .show()
                }
            }

            cardContent.addView(topRow)
            cardContent.addView(btnCancel)
            card.addView(cardContent)

            card.setOnClickListener {
                findNavController().navigate(
                    R.id.userProfileFragment,
                    bundleOf(
                        "user_name" to user.name,
                        "user_id" to user.apiUserId
                    )
                )
            }

            sentContainer.addView(card)
        }
    }

    private fun setupTabs() {
        val activeTabBg = "#FFFFFF".toColorInt()
        val transparentBg = "#00000000".toColorInt()
        val activeText = "#4F46E5".toColorInt()
        val inactiveText = "#475569".toColorInt()
        val activeBadgeBg = "#5B3DF5".toColorInt()
        val inactiveBadgeBg = "#E2E8F0".toColorInt()

        binding.tabReceived.setOnClickListener {
            binding.tabReceived.backgroundTintList = ColorStateList.valueOf(activeTabBg)
            binding.tvTabReceivedTitle.setTextColor(activeText)
            binding.tvReceivedBadge.backgroundTintList = ColorStateList.valueOf(activeBadgeBg)
            binding.tvReceivedBadge.setTextColor("#FFFFFF".toColorInt())

            binding.tabSent.backgroundTintList = ColorStateList.valueOf(transparentBg)
            binding.tvTabSentTitle.setTextColor(inactiveText)
            binding.tvSentBadge.backgroundTintList = ColorStateList.valueOf(inactiveBadgeBg)
            binding.tvSentBadge.setTextColor(inactiveText)

            binding.layoutReceivedContainer.visibility = View.VISIBLE
            binding.layoutSentContainer.visibility = View.GONE
        }

        binding.tabSent.setOnClickListener {
            binding.tabSent.backgroundTintList = ColorStateList.valueOf(activeTabBg)
            binding.tvTabSentTitle.setTextColor(activeText)
            binding.tvSentBadge.backgroundTintList = ColorStateList.valueOf(activeBadgeBg)
            binding.tvSentBadge.setTextColor("#FFFFFF".toColorInt())

            binding.tabReceived.backgroundTintList = ColorStateList.valueOf(transparentBg)
            binding.tvTabReceivedTitle.setTextColor(inactiveText)
            binding.tvReceivedBadge.backgroundTintList = ColorStateList.valueOf(inactiveBadgeBg)
            binding.tvReceivedBadge.setTextColor(inactiveText)

            binding.layoutReceivedContainer.visibility = View.GONE
            binding.layoutSentContainer.visibility = View.VISIBLE
            renderDynamicSentRequests()
        }
    }

    private fun setupProfileShortcuts() {
        binding.cardRequest1.setOnClickListener {
            findNavController().navigate(
                R.id.userProfileFragment,
                bundleOf("user_name" to "Nguyễn Thảo Ly")
            )
        }
        binding.cardRequest2.setOnClickListener {
            findNavController().navigate(
                R.id.userProfileFragment,
                bundleOf("user_name" to "Đặng Tuấn Kiệt")
            )
        }
    }

    private fun setupRequestActions() {
        val items = listOf(
            Triple(binding.cardRequest1, binding.btnAccept1, binding.btnDecline1) to "Nguyễn Thảo Ly",
            Triple(binding.cardRequest2, binding.btnAccept2, binding.btnDecline2) to "Đặng Tuấn Kiệt"
        )

        for ((controls, name) in items) {
            val (_, btnAccept, btnDecline) = controls

            btnAccept.setOnClickListener {
                viewLifecycleOwner.lifecycleScope.launch {
                    context?.let { CineConnectStateManager.acceptFriendRequestSync(it, name) }
                    if (isAdded && _binding != null) {
                        updateBadgesAndVisibility()
                        showCineMessage(
                            message = "Đã đồng ý kết bạn với $name",
                            subtitle = "$name đã có trong Bạn bè của bạn!",
                            actionLabel = "XEM BẠN BÈ",
                            onAction = { findNavController().navigate(R.id.friendsFragment) }
                        )
                    }
                }
            }

            btnDecline.setOnClickListener {
                AlertDialog.Builder(requireContext())
                    .setTitle("Từ chối lời mời")
                    .setMessage("Bạn có chắc chắn muốn từ chối lời mời kết bạn của $name?")
                    .setPositiveButton("Từ chối") { _, _ ->
                        viewLifecycleOwner.lifecycleScope.launch {
                            context?.let { CineConnectStateManager.declineFriendRequestSync(it, name) }
                            if (isAdded && _binding != null) {
                                updateBadgesAndVisibility()
                                showCineMessage("Đã từ chối lời mời kết bạn của $name")
                            }
                        }
                    }
                    .setNegativeButton("Hủy", null)
                    .show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}