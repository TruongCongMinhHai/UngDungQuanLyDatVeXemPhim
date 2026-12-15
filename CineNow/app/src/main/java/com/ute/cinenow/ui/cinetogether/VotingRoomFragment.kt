package com.ute.cinenow.ui.cinetogether

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentVotingRoomBinding
import com.ute.cinenow.network.AddRoomMovieRequest
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.CatalogApiService
import com.ute.cinenow.network.CineTogetherApiService
import com.ute.cinenow.network.NominatedMovieVoteDto
import com.ute.cinenow.network.RoomDetailDto
import com.ute.cinenow.network.SendBatchRoomInvitationsRequest
import com.ute.cinenow.network.TokenManager
import com.ute.cinenow.network.VoteMovieRequest
import com.ute.cinenow.ui.tickets.TicketDataRepository
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class VotingRoomFragment : Fragment() {

    private var _binding: FragmentVotingRoomBinding? = null
    private val binding get() = _binding!!

    private var roomId: Int = -1
    private var currentRoomDetail: RoomDetailDto? = null
    private var pollingJob: Job? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVotingRoomBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        roomId = arguments?.getInt("room_id", -1) ?: -1
        setupHeader()
        setupListeners()
        loadRoomDetailFromApi()
    }

    override fun onResume() {
        super.onResume()
        loadRoomDetailFromApi()
        startAutoRefresh()
    }

    override fun onPause() {
        super.onPause()
        pollingJob?.cancel()
        pollingJob = null
    }

    private fun startAutoRefresh() {
        pollingJob?.cancel()
        if (roomId <= 0 || !TokenManager(requireContext()).isLoggedIn()) return
        pollingJob = viewLifecycleOwner.lifecycleScope.launch {
            while (isActive) {
                delay(5000)
                if (isAdded && _binding != null) {
                    loadRoomDetailFromApi(silent = true)
                }
            }
        }
    }

    private fun setupHeader() {
        binding.header.onBackClick = {
            findNavController().navigateUp()
        }
    }

    private fun loadRoomDetailFromApi(silent: Boolean = false) {
        val ctx = context ?: return
        if (roomId <= 0 || !TokenManager(ctx).isLoggedIn()) {
            if (!silent) showCineMessage("Vui lòng đăng nhập và mở phòng hợp lệ")
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<CineTogetherApiService>(ctx)
                val response = service.getRoomDetail(roomId)
                val detail = response.body()?.data
                if (!isAdded || _binding == null) return@launch

                if (response.isSuccessful && response.body()?.success == true && detail != null) {
                    bindApiRoomDetail(detail)
                } else if (!silent && (response.code() == 403 || response.code() == 404)) {
                    val err = extractCineErrorMessage(response.errorBody()?.string())
                        ?: "Chỉ thành viên của phòng mới được xem nội dung bình chọn."
                    showCineMessage(err)
                    findNavController().navigateUp()
                }
            } catch (_: Exception) {
                if (!silent && isAdded) {
                    showCineMessage("Không thể tải thông tin phòng bình chọn")
                }
            }
        }
    }

    private fun bindApiRoomDetail(detail: RoomDetailDto) {
        currentRoomDetail = detail
        val isVotingOpen = detail.trangThaiPhong == "DANG_BINH_CHON"

        binding.tvRoomName.text = detail.tenPhong
        binding.tvRoomPin.text = "Mã phòng: ${detail.maPinPhong}"

        val cinemaLine = if (!detail.diaChiRap.isNullOrBlank()) {
            "${detail.tenRap} • ${detail.diaChiRap}"
        } else {
            detail.tenRap
        }
        binding.tvRoomCinema.text = cinemaLine

        val datePart = TicketDataRepository.formatDate(detail.thoiGianDuKien)
        val timePart = if (detail.thoiGianDuKien.length >= 16) detail.thoiGianDuKien.substring(11, 16) else ""
        val statusText = if (isVotingOpen) "Đang hoạt động" else "Đã kết thúc"
        binding.tvCountdown.text = if (timePart.isNotBlank()) {
            "$statusText • Dự kiến $timePart $datePart"
        } else {
            "$statusText • Dự kiến $datePart"
        }

        val memberLine = StringBuilder("${detail.soThanhVienHienTai}/${detail.soThanhVienToiDa} thành viên đã vào phòng")
        if (detail.soLoiMoiDangCho > 0 && isVotingOpen) {
            memberLine.append(" • ${detail.soLoiMoiDangCho} lời mời đang chờ")
        }
        binding.tvMemberStatus.text = memberLine.toString()

        binding.btnInviteFromRoom.visibility = if (detail.laTruongPhong && isVotingOpen) View.VISIBLE else View.GONE

        binding.tvVoteRuleBanner.text = when {
            !isVotingOpen -> "Phòng đã chốt phim thành công. Toàn bộ thao tác bình chọn đã được khóa."
            detail.dangHoaPhieu -> "Đang hòa phiếu giữa ${detail.cacPhimHoaPhieuIds.size} phim dẫn đầu! Trưởng nhóm có thể nhấn \"Chốt phim\" để chọn phim cuối cùng."
            else -> "Mỗi thành viên có 1 phiếu hợp lệ (có thể đổi phim trước khi chốt). Nếu hòa phiếu, trưởng nhóm sẽ chọn phim cuối cùng."
        }

        // Render danh sách phim đề cử động (tối đa 5 phim, cả trưởng nhóm & thành viên đều đề xuất được)
        val maxNominated = 5
        val movies = detail.danhSachPhimDeCu
        binding.tvNominatedHeader.text = "Danh sách phim đề cử (${movies.size}/$maxNominated)"

        if (isVotingOpen) {
            binding.btnProposeMovie.visibility = View.VISIBLE
            if (movies.size >= maxNominated) {
                binding.btnProposeMovie.text = "Đã đủ $maxNominated/$maxNominated phim"
                binding.btnProposeMovie.alpha = 0.65f
            } else {
                binding.btnProposeMovie.text = "+ Đề xuất phim"
                binding.btnProposeMovie.alpha = 1f
            }
        } else {
            binding.btnProposeMovie.visibility = View.GONE
        }

        val container = binding.layoutNominatedMoviesContainer
        container.removeAllViews()

        if (movies.isEmpty()) {
            container.visibility = View.GONE
            binding.cardEmptyNominatedMovies.visibility = View.VISIBLE
            binding.btnAddNominatedMovie.visibility = if (isVotingOpen) View.VISIBLE else View.GONE
        } else {
            container.visibility = View.VISIBLE
            binding.cardEmptyNominatedMovies.visibility = View.GONE
            movies.forEach { movie ->
                container.addView(buildNominatedMovieCard(detail, movie, isVotingOpen))
            }
        }

        // Tiến độ bình chọn thực tế ở cuối màn hình
        binding.tvVotingProgress.text = when {
            !isVotingOpen -> "Đã chốt kết quả (${detail.tongSoPhieuDaBau}/${detail.soThanhVienHienTai} thành viên đã bình chọn)"
            detail.tongSoPhieuDaBau >= detail.soThanhVienHienTai && detail.soThanhVienHienTai > 0 ->
                "Tất cả ${detail.tongSoPhieuDaBau}/${detail.soThanhVienHienTai} thành viên đã bình chọn ✓"
            else ->
                "${detail.tongSoPhieuDaBau}/${detail.soThanhVienHienTai} thành viên đã bình chọn"
        }

        // Nút Chốt phim theo vai trò & trạng thái thực tế
        binding.btnConfirmVote.text = when {
            !isVotingOpen -> "Xem kết quả chốt phim"
            !detail.laTruongPhong -> "Chờ trưởng nhóm chốt phim"
            detail.tongSoPhieuDaBau == 0 -> "Chốt phim (chưa có phiếu)"
            detail.dangHoaPhieu -> "Chốt phim (Chọn phim hòa phiếu)"
            else -> "Chốt phim"
        }
        binding.btnConfirmVote.alpha = when {
            !isVotingOpen -> 1f
            detail.laTruongPhong && detail.tongSoPhieuDaBau > 0 -> 1f
            else -> 0.6f
        }
    }

    private fun buildNominatedMovieCard(
        detail: RoomDetailDto,
        movie: NominatedMovieVoteDto,
        isVotingOpen: Boolean
    ): MaterialCardView {
        val ctx = requireContext()
        val primaryColor = ContextCompat.getColor(ctx, R.color.cinenow_primary)
        val outlineColor = ContextCompat.getColor(ctx, R.color.cinenow_outline)
        val whiteColor = ContextCompat.getColor(ctx, R.color.cinenow_white)

        val isMine = movie.toiDaChon || (detail.maPhimToiDaBau == movie.maPhim)
        val isWinningClosed = !isVotingOpen && detail.maPhimChot == movie.maPhim
        val isTiedCandidate = isVotingOpen && detail.dangHoaPhieu && detail.cacPhimHoaPhieuIds.contains(movie.maPhim)

        val card = MaterialCardView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(12) }
            setCardBackgroundColor(whiteColor)
            radius = dp(14).toFloat()
            cardElevation = 0f
            strokeColor = if (isMine || isWinningClosed) primaryColor else outlineColor
            strokeWidth = if (isMine || isWinningClosed) dp(2) else dp(1)
        }

        val rootCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }

        val topRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val poster = ImageView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(dp(70), dp(100))
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(TicketDataRepository.resolvePosterRes(movie.duongDanPoster, movie.tenPhim))
        }

        val infoCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(12)
            }
        }

        val titleRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val titleTv = TextView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            text = movie.tenPhim
            setTextColor(ContextCompat.getColor(ctx, R.color.cinenow_text_primary))
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
        }
        titleRow.addView(titleTv)

        val badgeText = when {
            isWinningClosed -> "Đã chốt"
            isTiedCandidate -> "Hòa phiếu"
            movie.laPhimDanDau && movie.soPhieu > 0 -> "Dẫn đầu"
            else -> null
        }
        if (badgeText != null) {
            val badgeTv = TextView(ctx).apply {
                text = badgeText
                setBackgroundResource(R.drawable.bg_rounded_icon)
                backgroundTintList = ColorStateList.valueOf(
                    if (isTiedCandidate) Color.parseColor("#FEF3C7")
                    else ContextCompat.getColor(ctx, R.color.cinenow_success_container)
                )
                setTextColor(
                    if (isTiedCandidate) Color.parseColor("#B45309")
                    else ContextCompat.getColor(ctx, R.color.cinenow_on_success_container)
                )
                textSize = 11f
                setTypeface(null, Typeface.BOLD)
                setPadding(dp(7), dp(2), dp(7), dp(2))
            }
            titleRow.addView(badgeTv)
        }

        val metaTv = TextView(ctx).apply {
            text = "${movie.phanLoaiTuoi} • ${movie.thoiLuongPhut} phút"
            setTextColor(ContextCompat.getColor(ctx, R.color.cinenow_text_secondary))
            textSize = 12f
            setPadding(0, dp(3), 0, 0)
        }

        val ratingTv = TextView(ctx).apply {
            text = "★ ${movie.diemDanhGiaTB}  |  ${detail.tenRap}"
            setTextColor(ContextCompat.getColor(ctx, R.color.cinenow_text_secondary))
            textSize = 12f
            setPadding(0, dp(3), 0, 0)
        }

        val btnVote = if (isMine) {
            MaterialButton(ctx).apply {
                text = "Đã bình chọn ✓"
                setTextColor(whiteColor)
                backgroundTintList = ColorStateList.valueOf(primaryColor)
            }
        } else {
            MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                text = if (isVotingOpen) "Bình chọn" else "Đã khóa"
                setTextColor(primaryColor)
                strokeColor = ColorStateList.valueOf(primaryColor)
            }
        }.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
            minHeight = dp(34)
            setPadding(dp(14), 0, dp(14), 0)
            isAllCaps = false
            textSize = 12f
            cornerRadius = dp(8)
            isEnabled = isVotingOpen
            setOnClickListener {
                if (isVotingOpen && !isMine) {
                    castVoteForMovie(movie)
                }
            }
        }

        infoCol.addView(titleRow)
        infoCol.addView(metaTv)
        infoCol.addView(ratingTv)
        infoCol.addView(btnVote)

        topRow.addView(poster)
        topRow.addView(infoCol)

        val progress = LinearProgressIndicator(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
            setIndicatorColor(primaryColor)
            trackColor = outlineColor
            trackCornerRadius = dp(4)
            trackThickness = dp(6)
            setProgress(movie.tyLePhanTram)
        }

        val votesTv = TextView(ctx).apply {
            text = if (movie.nguoiDaChon.isNotEmpty()) {
                "${movie.soPhieu} phiếu (${movie.tyLePhanTram}%) • ${movie.nguoiDaChon.joinToString(", ")}"
            } else {
                "${movie.soPhieu} phiếu (${movie.tyLePhanTram}%)"
            }
            setTextColor(
                if (movie.soPhieu > 0) primaryColor
                else ContextCompat.getColor(ctx, R.color.cinenow_text_tertiary)
            )
            textSize = 11.5f
            if (movie.soPhieu > 0) setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(4), 0, 0)
        }

        rootCol.addView(topRow)
        rootCol.addView(progress)
        rootCol.addView(votesTv)
        card.addView(rootCol)
        return card
    }

    private fun setupListeners() {
        binding.btnCopyPin.setOnClickListener {
            val code = currentRoomDetail?.maPinPhong ?: return@setOnClickListener
            copyRoomCode(code)
        }

        binding.btnViewMembers.setOnClickListener {
            val detail = currentRoomDetail
            val bundle = bundleOf(
                "room_id" to roomId,
                "room_pin" to (detail?.maPinPhong ?: ""),
                "is_leader" to (detail?.laTruongPhong ?: false)
            )
            findNavController().navigate(R.id.roomMembersBottomSheet, bundle)
        }

        binding.btnInviteFromRoom.setOnClickListener {
            openInviteFriendsPicker()
        }

        binding.btnAddNominatedMovie.setOnClickListener {
            openAddMoviePicker()
        }

        binding.btnProposeMovie.setOnClickListener {
            openAddMoviePicker()
        }

        binding.btnConfirmVote.setOnClickListener {
            handleConfirmVoteClick()
        }
    }

    private fun handleConfirmVoteClick() {
        val detail = currentRoomDetail ?: return

        if (detail.trangThaiPhong != "DANG_BINH_CHON") {
            findNavController().navigate(
                R.id.voteResultFragment,
                bundleOf("room_id" to roomId, "group_name" to detail.tenPhong)
            )
            return
        }

        if (!detail.laTruongPhong) {
            showCineMessage("Chỉ trưởng nhóm mới có quyền chốt phim")
            return
        }

        if (detail.tongSoPhieuDaBau <= 0) {
            showCineMessage("Chưa có phiếu bình chọn hợp lệ nào. Cần ít nhất 1 phiếu trước khi chốt phim.")
            return
        }

        // Nếu hòa phiếu: cho trưởng nhóm chọn 1 phim trong nhóm hòa phiếu trước khi mở xác nhận chốt
        if (detail.dangHoaPhieu && detail.cacPhimHoaPhieuIds.size > 1) {
            val tiedMovies = detail.danhSachPhimDeCu.filter { detail.cacPhimHoaPhieuIds.contains(it.maPhim) }
            val labels = tiedMovies.map { "${it.tenPhim} (${it.soPhieu} phiếu)" }.toTypedArray()

            AlertDialog.Builder(requireContext())
                .setTitle("Hòa phiếu – Trưởng nhóm chọn phim chốt")
                .setItems(labels) { _, which ->
                    openConfirmSheetForMovie(detail, tiedMovies[which], isTieBreak = true)
                }
                .setNegativeButton("Hủy", null)
                .show()
            return
        }

        val winner = detail.danhSachPhimDeCu.maxByOrNull { it.soPhieu } ?: return
        openConfirmSheetForMovie(detail, winner, isTieBreak = false)
    }

    private fun openConfirmSheetForMovie(
        detail: RoomDetailDto,
        winner: NominatedMovieVoteDto,
        isTieBreak: Boolean
    ) {
        val voteStats = if (isTieBreak) {
            "✓ Hòa phiếu (${winner.soPhieu}/${detail.tongSoPhieuDaBau}) • Trưởng nhóm chốt phim này"
        } else {
            "✓ ${winner.soPhieu}/${detail.tongSoPhieuDaBau} phiếu bình chọn (${winner.tyLePhanTram}%)"
        }

        val bundle = bundleOf(
            "room_id" to roomId,
            "selected_movie_id" to winner.maPhim,
            "group_name" to detail.tenPhong,
            "cinema_name" to detail.tenRap,
            "movie_title" to winner.tenPhim,
            "movie_subtitle" to "${winner.phanLoaiTuoi} • ${winner.thoiLuongPhut} phút",
            "poster_path" to (winner.duongDanPoster ?: ""),
            "vote_stats" to voteStats
        )
        findNavController().navigate(R.id.confirmVoteBottomSheet, bundle)
    }

    private fun castVoteForMovie(movie: NominatedMovieVoteDto) {
        val ctx = context ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<CineTogetherApiService>(ctx)
                val response = service.voteMovie(roomId, VoteMovieRequest(maPhim = movie.maPhim))
                val body = response.body()
                if (!isAdded || _binding == null) return@launch

                if (response.isSuccessful && body?.success == true && body.data != null) {
                    bindApiRoomDetail(body.data)
                    showCineMessage("Đã bình chọn phim: ${movie.tenPhim}")
                } else {
                    val err = extractCineErrorMessage(response.errorBody()?.string())
                        ?: body?.message
                        ?: "Không thể bình chọn (${response.code()})"
                    showCineMessage(err)
                }
            } catch (ex: Exception) {
                if (isAdded) showCineMessage("Lỗi kết nối máy chủ: ${ex.localizedMessage ?: "Không rõ"}")
            }
        }
    }

    private fun openInviteFriendsPicker() {
        val ctx = context ?: return
        val detail = currentRoomDetail ?: return
        if (!detail.laTruongPhong || detail.trangThaiPhong != "DANG_BINH_CHON") return

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<CineTogetherApiService>(ctx)
                val response = service.getInvitableFriends(roomId)
                if (!isAdded || _binding == null) return@launch

                if (!response.isSuccessful || response.body()?.success != true) {
                    val err = extractCineErrorMessage(response.errorBody()?.string())
                        ?: "Không thể tải danh sách bạn bè CineConnect"
                    showCineMessage(err)
                    return@launch
                }

                val friends = response.body()?.data.orEmpty()
                showMultiInviteFriendsDialog(
                    context = ctx,
                    roomCode = detail.maPinPhong,
                    friends = friends,
                    onSendInvites = { selectedIds -> sendBatchInvites(selectedIds) },
                    onShareCode = { copyRoomCode(detail.maPinPhong) }
                )
            } catch (_: Exception) {
                if (isAdded) showCineMessage("Lỗi kết nối khi tải danh sách bạn bè")
            }
        }
    }

    private fun sendBatchInvites(selectedIds: List<Int>) {
        val ctx = context ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<CineTogetherApiService>(ctx)
                val response = service.sendBatchRoomInvitations(
                    roomId,
                    SendBatchRoomInvitationsRequest(maNguoiDungNhans = selectedIds)
                )
                if (!isAdded || _binding == null) return@launch

                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    showCineMessage(body.message.ifBlank { "Đã gửi lời mời thành công!" })
                    loadRoomDetailFromApi(silent = true)
                } else {
                    val err = extractCineErrorMessage(response.errorBody()?.string())
                        ?: body?.message
                        ?: "Không thể gửi lời mời"
                    showCineMessage(err)
                }
            } catch (_: Exception) {
                if (isAdded) showCineMessage("Lỗi kết nối khi gửi lời mời")
            }
        }
    }

    private fun openAddMoviePicker() {
        val ctx = context ?: return
        val detail = currentRoomDetail ?: return
        if (detail.trangThaiPhong != "DANG_BINH_CHON") {
            showCineMessage("Phòng đã kết thúc, không thể đề xuất thêm phim")
            return
        }
        val existingIds = detail.danhSachPhimDeCu.map { it.maPhim }.toSet()
        if (existingIds.size >= 5) {
            showCineMessage("Mỗi phòng chỉ được tối đa 5 phim đề cử")
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val catalogApi = ApiClient.service<CatalogApiService>(ctx)
                val response = catalogApi.getMovies(status = "DANG_CHIEU")
                if (!isAdded || _binding == null) return@launch

                val movies = response.body()?.data.orEmpty().filter { !existingIds.contains(it.maPhim) }
                if (movies.isEmpty()) {
                    showCineMessage("Tất cả phim đang chiếu đã có trong danh sách đề cử của phòng")
                    return@launch
                }

                val labels = movies.map { "${it.tenPhim} (${it.phanLoaiTuoi} • ${it.thoiLuongPhut}p • ★ ${it.diemDanhGiaTB})" }.toTypedArray()
                AlertDialog.Builder(ctx)
                    .setTitle("Đề xuất phim vào phòng (${existingIds.size}/5)")
                    .setItems(labels) { _, which ->
                        addNominatedMovie(movies[which].maPhim)
                    }
                    .setNegativeButton("Đóng", null)
                    .show()
            } catch (_: Exception) {
                if (isAdded) showCineMessage("Lỗi tải danh sách phim")
            }
        }
    }

    private fun addNominatedMovie(movieId: Int) {
        val ctx = context ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<CineTogetherApiService>(ctx)
                val response = service.addNominatedMovie(roomId, AddRoomMovieRequest(maPhim = movieId))
                if (!isAdded || _binding == null) return@launch

                val body = response.body()
                if (response.isSuccessful && body?.success == true && body.data != null) {
                    bindApiRoomDetail(body.data)
                    showCineMessage("Đã thêm phim vào danh sách đề cử")
                } else {
                    val err = extractCineErrorMessage(response.errorBody()?.string()) ?: body?.message ?: "Không thể thêm phim"
                    showCineMessage(err)
                }
            } catch (_: Exception) {
                if (isAdded) showCineMessage("Lỗi kết nối khi thêm phim")
            }
        }
    }

    private fun copyRoomCode(code: String) {
        val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("CineTogether Room Code", code)
        clipboard.setPrimaryClip(clip)
        showCineMessage("Đã sao chép mã phòng: $code")
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        pollingJob?.cancel()
        pollingJob = null
        super.onDestroyView()
        _binding = null
    }
}