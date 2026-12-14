package com.ute.cinenow.ui.cineconnect

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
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

    private val memberData = listOf(
        "Trần Bảo Long",
        "Nguyễn Thảo Ly",
        "Đặng Tuấn Kiệt",
        "Lê Hoàng Minh"
    )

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
        setupMemberActions()

        val initialKw = arguments?.getString("search_keyword")
        if (!initialKw.isNullOrBlank()) {
            binding.etSearchPeople.setText(initialKw)
        }
    }

    private var sortByHighestMatch: Boolean = false

    override fun onResume() {
        super.onResume()
        refreshAllMemberCards()
        viewLifecycleOwner.lifecycleScope.launch {
            val ctx = context ?: return@launch
            if (CineConnectStateManager.syncFromApi(ctx) && isAdded && _binding != null) {
                refreshAllMemberCards()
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

    private fun refreshAllMemberCards() {
        val matchBadges = listOf(
            binding.tvMatchPercent1 to memberData[0],
            binding.tvMatchPercent2 to memberData[1],
            binding.tvMatchPercent3 to memberData[2],
            binding.tvMatchPercent4 to memberData[3]
        )
        for ((badge, name) in matchBadges) {
            val user = CineConnectStateManager.getUser(name)
            badge.text = "Khớp gu: ${user.matchPercent}%"
        }

        val addButtons = listOf(
            binding.btnAddFriend1 to memberData[0],
            binding.btnAddFriend2 to memberData[1],
            binding.btnAddFriend3 to memberData[2],
            binding.btnAddFriend4 to memberData[3]
        )
        for ((btn, name) in addButtons) {
            when {
                CineConnectStateManager.isFriend(name) -> {
                    btn.text = "Nhắn tin"
                    btn.setIconResource(R.drawable.ic_auth_mail_filled)
                    btn.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#10B981"))
                    btn.isEnabled = true
                    btn.alpha = 1f
                }
                CineConnectStateManager.isRequestReceived(name) -> {
                    btn.text = "Chấp nhận lời mời"
                    btn.icon = null
                    btn.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#0284C7"))
                    btn.isEnabled = true
                    btn.alpha = 1f
                }
                CineConnectStateManager.isRequestSent(name) -> {
                    btn.text = "Đã gửi lời mời"
                    btn.icon = null
                    btn.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#94A3B8"))
                    btn.isEnabled = false
                    btn.alpha = 0.9f
                }
                else -> {
                    btn.text = "Kết bạn"
                    btn.setIconResource(R.drawable.ic_home_people)
                    btn.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#5B3DF5"))
                    btn.isEnabled = true
                    btn.alpha = 1f
                }
            }
        }
    }

    private fun setupSearchAndFilter() {
        val memberCards: List<Pair<View, String>> = listOf(
            Pair(binding.cardMember1, "trần bảo long cinenow landmark 81 tp.hcm imax khoa học viễn tưởng 4dx"),
            Pair(binding.cardMember2, "nguyễn thảo ly cinenow hai bà trưng tp.hcm anime tâm lý ghibli"),
            Pair(binding.cardMember3, "đặng tuấn kiệt cinenow bitexco q1 tp.hcm hành động phiêu lưu marvel"),
            Pair(binding.cardMember4, "lê hoàng minh cinenow landmark 81 tp.hcm tâm lý giật gân nolan")
        )

        // Hiển thị ban đầu đúng số lượng người thực tế
        binding.tvFoundCount.text = "Tìm thấy ${memberCards.size} người"

        binding.etSearchPeople.doAfterTextChanged { editable ->
            val keyword = editable?.toString()?.trim()?.lowercase().orEmpty()
            var visibleCount = 0

            for (item in memberCards) {
                val card = item.first
                val searchContent = item.second
                val matched = keyword.isEmpty() || searchContent.contains(keyword)
                card.visibility = if (matched) View.VISIBLE else View.GONE
                if (matched) visibleCount++
            }

            // Đếm động chính xác theo số thẻ hiển thị
            binding.tvFoundCount.text = when {
                visibleCount == 0 -> "Không tìm thấy người phù hợp"
                else -> "Tìm thấy $visibleCount người"
            }
        }

        binding.tvSortBy.setOnClickListener {
            sortByHighestMatch = !sortByHighestMatch
            binding.tvSortBy.text = if (sortByHighestMatch) {
                "Sắp xếp: Khớp gu cao nhất"
            } else {
                "Sắp xếp: Mới nhất"
            }
            val parent = binding.cardMember1.parent as? ViewGroup ?: return@setOnClickListener
            val baseIndex = listOf(
                binding.cardMember1,
                binding.cardMember2,
                binding.cardMember3,
                binding.cardMember4
            ).minOf { parent.indexOfChild(it) }.coerceAtLeast(0)

            val cardsWithName = listOf(
                binding.cardMember1 to memberData[0],
                binding.cardMember2 to memberData[1],
                binding.cardMember3 to memberData[2],
                binding.cardMember4 to memberData[3]
            )
            val ordered = if (sortByHighestMatch) {
                cardsWithName.sortedByDescending { CineConnectStateManager.getUser(it.second).matchPercent }
            } else {
                cardsWithName
            }
            for ((card, _) in cardsWithName) {
                parent.removeView(card)
            }
            for ((offset, pair) in ordered.withIndex()) {
                parent.addView(pair.first, baseIndex + offset)
            }
        }

        binding.btnFilterPeople.setOnClickListener {
            showCineMessage("Bộ lọc", subtitle = "Đang lọc người có cùng sở thích tại khu vực TP.HCM")
        }

        // Đồng bộ màu nền và màu chữ cho Chip để luôn dễ đọc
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

    private fun setupMemberActions() {
        val profileButtons = listOf(
            binding.btnViewProfile1 to memberData[0],
            binding.btnViewProfile2 to memberData[1],
            binding.btnViewProfile3 to memberData[2],
            binding.btnViewProfile4 to memberData[3]
        )

        for ((btnProfile, memberName) in profileButtons) {
            btnProfile.setOnClickListener {
                val member = CineConnectStateManager.getUser(memberName)
                findNavController().navigate(
                    R.id.userProfileFragment,
                    bundleOf(
                        "user_name" to memberName,
                        "user_id" to member.apiUserId
                    )
                )
            }
        }

        val addButtons = listOf(
            binding.btnAddFriend1 to memberData[0],
            binding.btnAddFriend2 to memberData[1],
            binding.btnAddFriend3 to memberData[2],
            binding.btnAddFriend4 to memberData[3]
        )

        for ((btnAdd, memberName) in addButtons) {
            btnAdd.setOnClickListener {
                when {
                    CineConnectStateManager.isFriend(memberName) -> {
                        // Đã là bạn bè -> Mở cuộc trò chuyện
                        findNavController().navigate(
                            R.id.chatFragment,
                            bundleOf("friend_name" to memberName)
                        )
                    }
                    CineConnectStateManager.isRequestReceived(memberName) -> {
                        // Có lời mời từ đối phương -> Chấp nhận lời mời
                        viewLifecycleOwner.lifecycleScope.launch {
                            val ctx = context ?: return@launch
                            CineConnectStateManager.acceptFriendRequestSync(ctx, memberName)
                            if (isAdded && _binding != null) {
                                refreshAllMemberCards()
                                showCineMessage("Đã chấp nhận lời mời kết bạn từ $memberName")
                            }
                        }
                    }
                    CineConnectStateManager.isRequestSent(memberName) -> {
                        // Đã gửi lời mời -> Không cho gửi lặp lại
                        showCineMessage("Bạn đã gửi lời mời kết bạn tới $memberName")
                    }
                    else -> {
                        // Chưa kết bạn -> Gửi lời mời và khóa nút ngay để tránh gửi lặp
                        btnAdd.isEnabled = false
                        viewLifecycleOwner.lifecycleScope.launch {
                            val ctx = context ?: return@launch
                            CineConnectStateManager.sendFriendRequestSync(ctx, memberName)
                            if (isAdded && _binding != null) {
                                refreshAllMemberCards()
                                showCineMessage("Đã gửi lời mời kết bạn tới $memberName")
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}