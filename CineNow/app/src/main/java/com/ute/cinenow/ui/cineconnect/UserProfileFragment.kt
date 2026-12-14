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
import androidx.core.graphics.toColorInt
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentUserProfileBinding
import com.ute.cinenow.ui.movie.MovieDetailFragment
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch
import java.util.Locale

class UserProfileFragment : Fragment() {

    private data class FavoriteMovieMeta(
        val movieId: Int,
        val posterRes: Int,
        val ageRating: String,
        val communityRating: String
    )

    private var _binding: FragmentUserProfileBinding? = null
    private val binding get() = _binding!!

    private var currentUserId: Int = 0
    private var currentUserName: String = ""
    private var isActionRunning: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentUserProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        currentUserId = arguments?.getInt("user_id", 0)
            ?.takeIf { it > 0 }
            ?: (arguments?.getInt("api_user_id", 0) ?: 0)
        currentUserName = arguments?.getString("user_name")
            ?: arguments?.getString("friend_name")
            ?: ""

        setupHeader()
        renderProfile()
        setupActions()
    }

    override fun onResume() {
        super.onResume()
        renderProfile()
        viewLifecycleOwner.lifecycleScope.launch {
            val ctx = context ?: return@launch
            if (CineConnectStateManager.syncFromApi(ctx) && isAdded && _binding != null) {
                renderProfile()
            }
        }
    }

    private fun resolveViewedUser(): CineConnectStateManager.CineUser? {
        val found = CineConnectStateManager.getUserByIdOrName(currentUserId, currentUserName)
        if (found != null) {
            currentUserName = found.name
            if (found.apiUserId > 0) currentUserId = found.apiUserId
            return found
        }
        return if (currentUserName.isNotBlank()) {
            CineConnectStateManager.getUser(currentUserName)
        } else {
            null
        }
    }

    private fun setupHeader() {
        binding.header.title = "Hồ sơ người dùng"
        binding.header.onBackClick = {
            val popped = try { findNavController().popBackStack() } catch (_: Exception) { false }
            if (!popped) {
                requireActivity().onBackPressedDispatcher.onBackPressed()
            }
        }
    }

    private fun renderProfile() {
        val user = resolveViewedUser() ?: return

        // 1. Header cố định tiêu đề "Hồ sơ người dùng", không ghi đè nhãn nhỏ CineNow
        binding.header.title = "Hồ sơ người dùng"

        // 2. Thẻ thông tin cá nhân (chỉ hiển thị huy hiệu và số vé khi có dữ liệu thực tế)
        binding.tvUserName.text = user.name
        binding.tvUserHandle.text = if (user.handle.isNotBlank()) "@${user.handle.removePrefix("@")}" else ""
        binding.tvUserHandle.visibility = if (user.handle.isNotBlank()) View.VISIBLE else View.GONE
        binding.ivAvatar.setImageResource(user.avatarRes)
        binding.ivAvatar.imageTintList = null
        binding.ivAvatar.scaleType = ImageView.ScaleType.CENTER_CROP

        if (user.watchedTickets > 0) {
            binding.tvMemberBadge.text = "Thành viên thân thiết • ${user.watchedTickets} vé đã xem"
            binding.tvMemberBadge.visibility = View.VISIBLE
            binding.ivMemberBadgeIcon.visibility = View.VISIBLE
        } else {
            binding.tvMemberBadge.visibility = View.GONE
            binding.ivMemberBadgeIcon.visibility = View.GONE
        }

        // 3. Chỉ số tương thích điện ảnh (chỉ hiện % khi có dữ liệu thật, không tự tạo điểm giả)
        if (user.matchPercent > 0) {
            binding.cardCompatibility.visibility = View.VISIBLE
            binding.tvAlgorithmBadge.text = "Phân tích sở thích"
            binding.tvMatchPercentTotal.text = "${user.matchPercent}%"
            binding.tvMatchCaption.text = "Dựa trên sở thích phim và thói quen xem phim của hai bạn."

            val hasGenre = user.genreScore > 0
            val hasFormat = user.formatScore > 0
            val hasTime = user.timeScore > 0

            binding.boxGenreScore.visibility = if (hasGenre) View.VISIBLE else View.GONE
            if (hasGenre) {
                binding.tvGenreScore.text = "${user.genreScore}%"
                binding.pbGenreScore.progress = user.genreScore.coerceIn(0, 100)
            }

            binding.boxFormatScore.visibility = if (hasFormat) View.VISIBLE else View.GONE
            if (hasFormat) {
                binding.tvFormatScore.text = "${user.formatScore}%"
                binding.pbFormatScore.progress = user.formatScore.coerceIn(0, 100)
            }

            binding.boxTimeScore.visibility = if (hasTime) View.VISIBLE else View.GONE
            if (hasTime) {
                binding.tvTimeScore.text = "${user.timeScore}%"
                binding.pbTimeScore.progress = user.timeScore.coerceIn(0, 100)
            }

            binding.layoutScoreBreakdown.visibility =
                if (hasGenre || hasFormat || hasTime) View.VISIBLE else View.GONE
        } else {
            binding.cardCompatibility.visibility = View.GONE
        }

        // 4. Điểm chung của hai bạn (chỉ hiển thị các mục có dữ liệu thực tế)
        var commonCount = 0
        if (user.genres.isNotEmpty()) {
            commonCount++
            binding.cardCommonGenres.visibility = View.VISIBLE
            binding.tvCommonGenres.text = user.genres.joinToString(", ")
            renderGenreChips(user.genres)
        } else {
            binding.cardCommonGenres.visibility = View.GONE
        }

        if (user.favoriteCinema.isNotBlank()) {
            commonCount++
            binding.cardCommonCinema.visibility = View.VISIBLE
            binding.tvCommonCinema.text = user.favoriteCinema
        } else {
            binding.cardCommonCinema.visibility = View.GONE
        }

        if (user.shareFreeSchedule) {
            commonCount++
            binding.cardCommonTime.visibility = View.VISIBLE
        } else {
            binding.cardCommonTime.visibility = View.GONE
        }

        binding.layoutCommonHeader.visibility = if (commonCount > 0) View.VISIBLE else View.GONE
        binding.tvCommonCount.text = "$commonCount điểm chung"

        // 5. Top phim yêu thích (động theo hồ sơ người đang xem, nhấn poster mở đúng chi tiết phim)
        renderFavoriteMovies(user.favoriteMovies)

        // 6. Thông điệp cộng đồng (lấy đúng từ bio của người đang xem; ẩn nếu chưa thiết lập)
        val cleanBio = user.bio.trim()
        if (cleanBio.isNotEmpty()) {
            binding.cardCommunityMessage.visibility = View.VISIBLE
            binding.tvCommunityTitle.text = "Thông điệp cộng đồng"
            binding.tvCommunityMessage.text = cleanBio
        } else {
            binding.cardCommunityMessage.visibility = View.GONE
        }

        // 7. Nút hành động kết bạn và chú thích theo trạng thái
        updateFriendButtonUI(user)
    }

    private fun renderGenreChips(genres: List<String>) {
        val density = resources.displayMetrics.density
        val dp = { value: Int -> (value * density).toInt() }
        binding.layoutGenreChips.removeAllViews()
        for (genre in genres) {
            val chip = TextView(requireContext()).apply {
                text = genre
                textSize = 11f
                setTextColor("#475569".toColorInt())
                setBackgroundResource(R.drawable.bg_rounded_icon)
                backgroundTintList = ColorStateList.valueOf("#F1F5F9".toColorInt())
                setPadding(dp(8), dp(3), dp(8), dp(3))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(6) }
            }
            binding.layoutGenreChips.addView(chip)
        }
    }

    private fun renderFavoriteMovies(movies: List<String>) {
        val cleanMovies = movies.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(3)
        binding.layoutFavoriteMoviesRow.removeAllViews()

        if (cleanMovies.isEmpty()) {
            binding.layoutFavoriteMoviesHeader.visibility = View.GONE
            binding.layoutFavoriteMoviesRow.visibility = View.GONE
            return
        }

        binding.layoutFavoriteMoviesHeader.visibility = View.VISIBLE
        binding.layoutFavoriteMoviesRow.visibility = View.VISIBLE

        val density = resources.displayMetrics.density
        val dp = { value: Int -> (value * density).toInt() }

        for ((index, movieTitle) in cleanMovies.withIndex()) {
            val meta = resolveMovieMeta(movieTitle)
            val col = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = if (index == 0) 0 else dp(4)
                    marginEnd = if (index == cleanMovies.lastIndex) 0 else dp(4)
                }
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    openMovieDetail(meta.movieId, movieTitle)
                }
            }

            val posterCard = CardView(requireContext()).apply {
                radius = 12f * density
                cardElevation = 1f * density
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(146)
                )
            }
            val frame = FrameLayout(requireContext())
            val ivPoster = ImageView(requireContext()).apply {
                setImageResource(meta.posterRes)
                contentDescription = movieTitle
                scaleType = ImageView.ScaleType.CENTER_CROP
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            }
            val tvAge = TextView(requireContext()).apply {
                text = meta.ageRating
                textSize = 10f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setBackgroundResource(R.drawable.bg_rounded_icon)
                backgroundTintList = ColorStateList.valueOf("#CC0F172A".toColorInt())
                setPadding(dp(5), dp(2), dp(5), dp(2))
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(dp(6), dp(6), 0, 0) }
            }
            val tvScore = TextView(requireContext()).apply {
                text = "★ ${meta.communityRating}"
                textSize = 10f
                setTypeface(null, Typeface.BOLD)
                setTextColor("#FACC15".toColorInt())
                setBackgroundResource(R.drawable.bg_rounded_icon)
                backgroundTintList = ColorStateList.valueOf("#E60F172A".toColorInt())
                setPadding(dp(6), dp(2), dp(6), dp(2))
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    gravity = Gravity.BOTTOM or Gravity.END
                    setMargins(0, 0, dp(6), dp(6))
                }
            }
            frame.addView(ivPoster)
            frame.addView(tvAge)
            frame.addView(tvScore)
            posterCard.addView(frame)

            val tvTitle = TextView(requireContext()).apply {
                text = movieTitle
                textSize = 11.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor("#0F172A".toColorInt())
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(6) }
            }
            val tvRatingType = TextView(requireContext()).apply {
                text = "Điểm chung: ${meta.communityRating}/10"
                textSize = 10f
                setTextColor("#64748B".toColorInt())
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }

            col.addView(posterCard)
            col.addView(tvTitle)
            col.addView(tvRatingType)
            binding.layoutFavoriteMoviesRow.addView(col)
        }
    }

    private fun openMovieDetail(movieId: Int, movieTitle: String) {
        val args = bundleOf(
            MovieDetailFragment.ARG_MOVIE_TITLE to movieTitle,
            MovieDetailFragment.ARG_MOVIE_ID to movieId
        )
        try {
            findNavController().navigate(R.id.movieDetailFragment, args)
        } catch (_: Exception) {
            showCineMessage("Không thể mở chi tiết phim $movieTitle")
        }
    }

    private fun resolveMovieMeta(movieTitle: String): FavoriteMovieMeta {
        val lower = movieTitle.lowercase(Locale.ROOT)
        return when {
            lower.contains("hành tinh cát") || lower.contains("dune") ->
                FavoriteMovieMeta(1, R.drawable.poster_hanh_tinh_cat_2, "T13", "9.1")
            lower.contains("lật mặt") ->
                FavoriteMovieMeta(2, R.drawable.poster_lat_mat_8, "K", "8.4")
            lower.contains("deadpool") || lower.contains("wolverine") ->
                FavoriteMovieMeta(3, R.drawable.poster_deadpool_wolverine, "T18", "8.7")
            lower.contains("cảm xúc") || lower.contains("inside out") ->
                FavoriteMovieMeta(4, R.drawable.poster_nhung_manh_ghep_cam_xuc, "P", "8.9")
            lower.contains("avatar") ->
                FavoriteMovieMeta(5, R.drawable.poster_avatar_lua_va_tro_tan, "T13", "8.8")
            lower.contains("oppenheimer") ->
                FavoriteMovieMeta(0, R.drawable.poster_oppenheimer, "T18", "9.5")
            lower.contains("giấc mơ") || lower.contains("inception") ->
                FavoriteMovieMeta(0, R.drawable.poster_ke_trom_giac_mo, "T16", "9.3")
            lower.contains("linh hồn") || lower.contains("ghibli") ->
                FavoriteMovieMeta(0, R.drawable.poster_vung_dat_linh_hon, "P", "9.4")
            lower.contains("mai") ->
                FavoriteMovieMeta(0, R.drawable.poster_mai, "T18", "8.5")
            else ->
                FavoriteMovieMeta(0, R.drawable.poster_hanh_tinh_cat_2, "T13", "8.8")
        }
    }

    private fun updateFriendButtonUI(user: CineConnectStateManager.CineUser) {
        val btn = binding.btnSendFriendRequest
        val notice = binding.tvFriendActionNotice

        when (user.status) {
            CineConnectStateManager.ConnectionStatus.FRIEND -> {
                btn.text = "Nhắn tin"
                btn.setIconResource(R.drawable.ic_auth_mail_filled)
                btn.backgroundTintList = ColorStateList.valueOf("#10B981".toColorInt())
                btn.isEnabled = !isActionRunning
                btn.alpha = 1f
                notice.text = "Hai bạn đã là bạn bè trên CineConnect. Nhấn Nhắn tin để trò chuyện hoặc rủ xem phim."
            }
            CineConnectStateManager.ConnectionStatus.REQUEST_RECEIVED -> {
                btn.text = "Chấp nhận lời mời"
                btn.setIconResource(R.drawable.ic_home_people)
                btn.backgroundTintList = ColorStateList.valueOf("#0284C7".toColorInt())
                btn.isEnabled = !isActionRunning
                btn.alpha = 1f
                notice.text = "${user.name} đã gửi lời mời kết bạn cho bạn. Bấm chấp nhận để bắt đầu trò chuyện."
            }
            CineConnectStateManager.ConnectionStatus.REQUEST_SENT -> {
                btn.text = "Đã gửi lời mời"
                btn.icon = null
                btn.backgroundTintList = ColorStateList.valueOf("#94A3B8".toColorInt())
                btn.isEnabled = false
                btn.alpha = 0.9f
                notice.text = "Đã gửi lời mời kết bạn tới ${user.name}. Đang chờ đối phương phản hồi."
            }
            CineConnectStateManager.ConnectionStatus.NOT_CONNECTED -> {
                btn.text = "Kết bạn"
                btn.setIconResource(R.drawable.ic_home_people)
                btn.backgroundTintList = ColorStateList.valueOf("#5B3DF5".toColorInt())
                btn.isEnabled = !isActionRunning
                btn.alpha = 1f
                notice.text = "Chỉ có thể trò chuyện và rủ xem phim sau khi cả hai đồng ý kết bạn."
            }
        }
    }

    private fun setupActions() {
        binding.btnSendFriendRequest.setOnClickListener {
            if (isActionRunning) return@setOnClickListener
            val user = resolveViewedUser() ?: return@setOnClickListener

            when (user.status) {
                CineConnectStateManager.ConnectionStatus.FRIEND -> {
                    findNavController().navigate(
                        R.id.chatFragment,
                        bundleOf("friend_name" to user.name)
                    )
                }
                CineConnectStateManager.ConnectionStatus.REQUEST_RECEIVED -> {
                    isActionRunning = true
                    updateFriendButtonUI(user)
                    viewLifecycleOwner.lifecycleScope.launch {
                        context?.let { ctx ->
                            CineConnectStateManager.acceptFriendRequestSync(ctx, user.name)
                        }
                        if (isAdded && _binding != null) {
                            isActionRunning = false
                            renderProfile()
                            showCineMessage("Đã chấp nhận lời mời kết bạn từ ${user.name}")
                        }
                    }
                }
                CineConnectStateManager.ConnectionStatus.REQUEST_SENT -> {
                    // Đã gửi -> không cho gửi trùng lặp
                    showCineMessage("Bạn đã gửi lời mời kết bạn tới ${user.name}")
                }
                CineConnectStateManager.ConnectionStatus.NOT_CONNECTED -> {
                    isActionRunning = true
                    updateFriendButtonUI(user)
                    viewLifecycleOwner.lifecycleScope.launch {
                        context?.let { ctx ->
                            CineConnectStateManager.sendFriendRequestSync(ctx, user.name)
                        }
                        if (isAdded && _binding != null) {
                            isActionRunning = false
                            renderProfile()
                            showCineMessage("Đã gửi lời mời kết bạn tới ${user.name}")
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
