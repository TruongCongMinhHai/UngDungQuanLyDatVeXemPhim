package com.ute.cinenow.ui.cinetogether

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentVotingRoomBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.CineTogetherApiService
import com.ute.cinenow.network.NominatedMovieVoteDto
import com.ute.cinenow.network.RoomDetailDto
import com.ute.cinenow.network.TokenManager
import com.ute.cinenow.network.VoteMovieRequest
import com.ute.cinenow.ui.tickets.TicketDataRepository
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch

class VotingRoomFragment : Fragment() {

    private var _binding: FragmentVotingRoomBinding? = null
    private val binding get() = _binding!!

    // Fallback mock state khi chưa đăng nhập JWT
    private var myVotedMovieId = 1

    // Real API state
    private var roomId: Int = -1
    private var currentRoomDetail: RoomDetailDto? = null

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
        updateMockVoteUI()
        loadRoomDetailFromApi()
    }

    private fun setupHeader() {
        binding.header.onBackClick = {
            findNavController().navigateUp()
        }
    }

    private fun loadRoomDetailFromApi() {
        if (roomId <= 0 || !TokenManager(requireContext()).isLoggedIn()) return

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<CineTogetherApiService>(requireContext())
                val response = service.getRoomDetail(roomId)
                val detail = response.body()?.data
                if (_binding == null) return@launch

                if (response.isSuccessful && response.body()?.success == true && detail != null) {
                    bindApiRoomDetail(detail)
                } else if (response.code() == 403 || response.code() == 404) {
                    val err = extractCineErrorMessage(response.errorBody()?.string())
                        ?: "Chỉ thành viên của phòng mới được xem nội dung bình chọn."
                    showCineMessage(err)
                    findNavController().navigateUp()
                }
            } catch (_: Exception) {
                // Giữ dữ liệu fallback nếu mất kết nối
            }
        }
    }

    private fun bindApiRoomDetail(detail: RoomDetailDto) {
        currentRoomDetail = detail
        binding.tvRoomName.text = detail.tenPhong
        binding.tvRoomPin.text = "Mã phòng: ${detail.maPinPhong}"
        binding.tvMemberStatus.text = "${detail.soThanhVienHienTai}/${detail.soThanhVienToiDa} thành viên"
        binding.tvCountdown.text = "Rạp: ${detail.tenRap}"

        val isVotingOpen = detail.trangThaiPhong == "DANG_BINH_CHON"
        binding.btnConfirmVote.text = when {
            !isVotingOpen -> "Xem kết quả chốt phim"
            detail.laTruongPhong -> "Chốt phim"
            else -> "Chờ trưởng nhóm chốt phim"
        }
        binding.btnConfirmVote.alpha = if (!isVotingOpen || detail.laTruongPhong) 1f else 0.65f

        val primaryColor = ContextCompat.getColor(requireContext(), R.color.cinenow_primary)
        val outlineColor = ContextCompat.getColor(requireContext(), R.color.cinenow_outline)
        val whiteColor = ContextCompat.getColor(requireContext(), R.color.cinenow_white)

        val slots = listOf(
            SlotViews(binding.cardMovie1, binding.tvLeaderMovie1, binding.btnVoteMovie1, binding.progressMovie1, binding.tvVotesMovie1),
            SlotViews(binding.cardMovie2, binding.tvLeaderMovie2, binding.btnVoteMovie2, binding.progressMovie2, binding.tvVotesMovie2),
            SlotViews(binding.cardMovie3, binding.tvLeaderMovie3, binding.btnVoteMovie3, binding.progressMovie3, binding.tvVotesMovie3)
        )

        val movies = detail.danhSachPhimDeCu
        val maxVotes = movies.maxOfOrNull { it.soPhieu } ?: 0
        val tiedAtTop = maxVotes > 0 && movies.count { it.soPhieu == maxVotes } > 1

        slots.forEachIndexed { index, slot ->
            val movie = movies.getOrNull(index)
            if (movie == null) {
                slot.card.visibility = View.GONE
                return@forEachIndexed
            }

            slot.card.visibility = View.VISIBLE
            findFirstShapeableImage(slot.card)?.setImageResource(
                TicketDataRepository.resolvePosterRes(movie.duongDanPoster, movie.tenPhim)
            )

            val tvs = TicketDataRepository.collectTextViews(slot.card)
            if (tvs.size >= 4) {
                tvs[0].text = movie.tenPhim
                tvs[2].text = "${movie.phanLoaiTuoi} • ${movie.thoiLuongPhut} phút"
                tvs[3].text = "${movie.diemDanhGiaTB} ★  |  ${detail.tenRap}"
            }

            val isMine = movie.toiDaChon || (detail.maPhimToiDaBau == movie.maPhim)
            if (isMine) {
                slot.card.strokeColor = primaryColor
                slot.card.strokeWidth = 4
                slot.btnVote.text = "Đã bình chọn ✓"
                slot.btnVote.backgroundTintList = ColorStateList.valueOf(primaryColor)
                slot.btnVote.setTextColor(whiteColor)
            } else {
                slot.card.strokeColor = outlineColor
                slot.card.strokeWidth = 2
                slot.btnVote.text = "Bình chọn"
                slot.btnVote.backgroundTintList = ColorStateList.valueOf(whiteColor)
                slot.btnVote.setTextColor(primaryColor)
            }
            slot.btnVote.isEnabled = isVotingOpen

            slot.progress.progress = movie.tyLePhanTram
            slot.tvVotes.text = if (movie.nguoiDaChon.isNotEmpty()) {
                "${movie.soPhieu} phiếu (${movie.tyLePhanTram}%) • ${movie.nguoiDaChon.joinToString(", ")}"
            } else {
                "${movie.soPhieu} phiếu (${movie.tyLePhanTram}%)"
            }

            if (movie.laPhimDanDau) {
                slot.tvLeader.visibility = View.VISIBLE
                slot.tvLeader.text = if (tiedAtTop) "Trưởng phòng chọn" else "Dẫn đầu"
            } else {
                slot.tvLeader.visibility = View.GONE
            }
        }
    }

    private fun setupListeners() {
        binding.btnCopyPin.setOnClickListener {
            val pin = currentRoomDetail?.maPinPhong ?: "889966"
            val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("CineTogether Room PIN", pin)
            clipboard.setPrimaryClip(clip)
            showCineMessage("Đã sao chép mã phòng: $pin")
        }

        val openMembersAction: (View) -> Unit = {
            val bundle = bundleOf(
                "room_id" to roomId,
                "room_pin" to (currentRoomDetail?.maPinPhong ?: "CT-8821"),
                "is_leader" to (currentRoomDetail?.laTruongPhong ?: false)
            )
            findNavController().navigate(R.id.roomMembersBottomSheet, bundle)
        }
        binding.btnViewMembers.setOnClickListener(openMembersAction)
        binding.btnOpenMembers.setOnClickListener(openMembersAction)

        binding.btnConfirmVote.setOnClickListener {
            val detail = currentRoomDetail
            if (detail != null) {
                if (detail.trangThaiPhong != "DANG_BINH_CHON") {
                    findNavController().navigate(
                        R.id.voteResultFragment,
                        bundleOf("room_id" to roomId, "group_name" to detail.tenPhong)
                    )
                    return@setOnClickListener
                }
                if (!detail.laTruongPhong) {
                    showCineMessage("Chỉ trưởng phòng mới có quyền chốt phim")
                    return@setOnClickListener
                }

                val winner = detail.danhSachPhimDeCu.firstOrNull { it.laPhimDanDau }
                    ?: detail.danhSachPhimDeCu.firstOrNull()
                val bundle = bundleOf(
                    "room_id" to roomId,
                    "group_name" to detail.tenPhong,
                    "cinema_name" to detail.tenRap,
                    "movie_title" to (winner?.tenPhim ?: ""),
                    "movie_subtitle" to "${winner?.phanLoaiTuoi ?: "P"} • ${winner?.thoiLuongPhut ?: 120} phút",
                    "poster_path" to (winner?.duongDanPoster ?: ""),
                    "vote_stats" to "✓ ${winner?.soPhieu ?: 0}/${detail.tongSoPhieuDaBau} phiếu bình chọn (${winner?.tyLePhanTram ?: 0}%)"
                )
                findNavController().navigate(R.id.confirmVoteBottomSheet, bundle)
            } else {
                val winningKey = getMockWinningMovieKey()
                findNavController().navigate(
                    R.id.confirmVoteBottomSheet,
                    bundleOf("winning_movie" to winningKey)
                )
            }
        }

        binding.btnVoteMovie1.setOnClickListener { handleVoteSlot(0, 1, "Bạn đã bình chọn cho Dune: Hành Tinh Cát 2") }
        binding.btnVoteMovie2.setOnClickListener { handleVoteSlot(1, 2, "Bạn đã bình chọn cho Mai (Phim đang dẫn đầu!)") }
        binding.btnVoteMovie3.setOnClickListener { handleVoteSlot(2, 3, "Hòa phiếu! Lựa chọn của bạn (Trưởng phòng) sẽ quyết định.") }
    }

    private fun handleVoteSlot(slotIndex: Int, fallbackMovieNum: Int, fallbackMsg: String) {
        val detail = currentRoomDetail
        if (detail != null && roomId > 0 && TokenManager(requireContext()).isLoggedIn()) {
            val movie = detail.danhSachPhimDeCu.getOrNull(slotIndex) ?: return
            if (movie.toiDaChon || detail.maPhimToiDaBau == movie.maPhim) return

            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val service = ApiClient.service<CineTogetherApiService>(requireContext())
                    val response = service.voteMovie(roomId, VoteMovieRequest(maPhim = movie.maPhim))
                    val body = response.body()
                    if (_binding == null) return@launch

                    if (response.isSuccessful && body?.success == true && body.data != null) {
                        bindApiRoomDetail(body.data)
                        showCineMessage(body.message.ifBlank { "Đã bình chọn phim ${movie.tenPhim}" })
                    } else {
                        val err = extractCineErrorMessage(response.errorBody()?.string())
                            ?: body?.message
                            ?: "Không thể bình chọn (${response.code()})"
                        showCineMessage(err)
                    }
                } catch (ex: Exception) {
                    if (_binding != null) {
                        showCineMessage("Lỗi kết nối máy chủ: ${ex.localizedMessage ?: "Không rõ"}")
                    }
                }
            }
            return
        }

        if (myVotedMovieId != fallbackMovieNum) {
            myVotedMovieId = fallbackMovieNum
            updateMockVoteUI()
            showCineMessage(fallbackMsg)
        }
    }

    private fun getMockWinningMovieKey(): String {
        return when (myVotedMovieId) {
            2 -> "mai"
            3 -> "ngoai"
            else -> "dune"
        }
    }

    private fun updateMockVoteUI() {
        val primaryColor = ContextCompat.getColor(requireContext(), R.color.cinenow_primary)
        val outlineColor = ContextCompat.getColor(requireContext(), R.color.cinenow_outline)
        val whiteColor = ContextCompat.getColor(requireContext(), R.color.cinenow_white)

        if (myVotedMovieId == 1) {
            binding.cardMovie1.strokeColor = primaryColor
            binding.cardMovie1.strokeWidth = 4
            binding.btnVoteMovie1.text = "Đã bình chọn ✓"
            binding.btnVoteMovie1.backgroundTintList = ColorStateList.valueOf(primaryColor)
            binding.btnVoteMovie1.setTextColor(whiteColor)
            binding.progressMovie1.progress = 67
            binding.tvVotesMovie1.text = "2 phiếu (67%) • Bạn, Hải đã chọn"
            binding.tvLeaderMovie1.visibility = View.VISIBLE
        } else {
            binding.cardMovie1.strokeColor = outlineColor
            binding.cardMovie1.strokeWidth = 2
            binding.btnVoteMovie1.text = "Bình chọn"
            binding.btnVoteMovie1.backgroundTintList = ColorStateList.valueOf(whiteColor)
            binding.btnVoteMovie1.setTextColor(primaryColor)
            binding.progressMovie1.progress = 33
            binding.tvVotesMovie1.text = "1 phiếu (33%) • Hải đã chọn"
            binding.tvLeaderMovie1.visibility = View.GONE
        }

        if (myVotedMovieId == 2) {
            binding.cardMovie2.strokeColor = primaryColor
            binding.cardMovie2.strokeWidth = 4
            binding.btnVoteMovie2.text = "Đã bình chọn ✓"
            binding.btnVoteMovie2.backgroundTintList = ColorStateList.valueOf(primaryColor)
            binding.btnVoteMovie2.setTextColor(whiteColor)
            binding.progressMovie2.progress = 67
            binding.tvVotesMovie2.text = "2 phiếu (67%) • Bạn, Nguyên đã chọn"
            binding.tvLeaderMovie2.visibility = View.VISIBLE
        } else {
            binding.cardMovie2.strokeColor = outlineColor
            binding.cardMovie2.strokeWidth = 2
            binding.btnVoteMovie2.text = "Bình chọn"
            binding.btnVoteMovie2.backgroundTintList = ColorStateList.valueOf(whiteColor)
            binding.btnVoteMovie2.setTextColor(primaryColor)
            binding.progressMovie2.progress = 33
            binding.tvVotesMovie2.text = "1 phiếu (33%) • Nguyên đã chọn"
            binding.tvLeaderMovie2.visibility = View.GONE
        }

        if (myVotedMovieId == 3) {
            binding.cardMovie3.strokeColor = primaryColor
            binding.cardMovie3.strokeWidth = 4
            binding.btnVoteMovie3.text = "Đã bình chọn ✓"
            binding.btnVoteMovie3.backgroundTintList = ColorStateList.valueOf(primaryColor)
            binding.btnVoteMovie3.setTextColor(whiteColor)
            binding.progressMovie3.progress = 33
            binding.tvVotesMovie3.text = "1 phiếu (33%) • Bạn đã chọn"
            binding.tvLeaderMovie3.visibility = View.VISIBLE
            binding.tvLeaderMovie3.text = "Trưởng phòng chọn"
        } else {
            binding.cardMovie3.strokeColor = outlineColor
            binding.cardMovie3.strokeWidth = 2
            binding.btnVoteMovie3.text = "Bình chọn"
            binding.btnVoteMovie3.backgroundTintList = ColorStateList.valueOf(whiteColor)
            binding.btnVoteMovie3.setTextColor(primaryColor)
            binding.progressMovie3.progress = 0
            binding.tvVotesMovie3.text = "0 phiếu (0%)"
            binding.tvLeaderMovie3.visibility = View.GONE
        }

        binding.btnConfirmVote.text = "Chốt phim"
    }

    private data class SlotViews(
        val card: MaterialCardView,
        val tvLeader: TextView,
        val btnVote: MaterialButton,
        val progress: ProgressBar,
        val tvVotes: TextView
    )

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}