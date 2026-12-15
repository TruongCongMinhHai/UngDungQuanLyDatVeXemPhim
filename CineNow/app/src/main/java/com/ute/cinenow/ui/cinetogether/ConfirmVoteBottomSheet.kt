package com.ute.cinenow.ui.cinetogether

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.ute.cinenow.R
import com.ute.cinenow.databinding.BottomSheetConfirmVoteBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.CineTogetherApiService
import com.ute.cinenow.network.FinalizeRoomRequest
import com.ute.cinenow.network.TokenManager
import com.ute.cinenow.ui.tickets.TicketDataRepository
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch

class ConfirmVoteBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetConfirmVoteBinding? = null
    private val binding get() = _binding!!

    private var roomId: Int = -1

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetConfirmVoteBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        roomId = arguments?.getInt("room_id", -1) ?: -1
        bindWinningMovieData()
        setupListeners()
    }

    private fun bindWinningMovieData() {
        val apiMovieTitle = arguments?.getString("movie_title")
        if (roomId > 0 && !apiMovieTitle.isNullOrBlank()) {
            val posterPath = arguments?.getString("poster_path")
            binding.imgConfirmPoster.setImageResource(
                TicketDataRepository.resolvePosterRes(posterPath, apiMovieTitle)
            )
            binding.tvConfirmMovieTitle.text = apiMovieTitle
            binding.tvConfirmMovieSubtitle.text = arguments?.getString("movie_subtitle") ?: "Phim được bình chọn"
            binding.tvConfirmCinema.text = arguments?.getString("cinema_name") ?: "Rạp CineNow"
            binding.tvConfirmShowtime.text = "Suất chiếu dự kiến theo nhóm"
            binding.tvConfirmVoteStats.text = arguments?.getString("vote_stats") ?: "✓ Dẫn đầu bình chọn"
            binding.tvConfirmPrice.text = "Tạm tính theo vé chọn"
            return
        }

        val winningMovieKey = arguments?.getString("winning_movie") ?: "dune"
        when (winningMovieKey) {
            "mai" -> {
                binding.imgConfirmPoster.setImageResource(R.drawable.poster_mai)
                binding.tvConfirmMovieTitle.text = "Mai"
                binding.tvConfirmMovieSubtitle.text = "Rạp 2D Phụ đề tiếng Việt"
                binding.tvConfirmCinema.text = "CGV Landmark 81"
                binding.tvConfirmShowtime.text = "Tối nay (20:15 - Phòng chiếu 03)"
                binding.tvConfirmVoteStats.text = "✓ 2/3 phiếu bình chọn (67%)"
                binding.tvConfirmPrice.text = "95.000 đ"
            }
            "ngoai" -> {
                binding.imgConfirmPoster.setImageResource(R.drawable.poster_gia_tai_cua_ngoai)
                binding.tvConfirmMovieTitle.text = "Gia Tài Của Ngoại"
                binding.tvConfirmMovieSubtitle.text = "Rạp 2D Lồng tiếng"
                binding.tvConfirmCinema.text = "CGV Landmark 81"
                binding.tvConfirmShowtime.text = "Tối nay (18:00 - Phòng chiếu 02)"
                binding.tvConfirmVoteStats.text = "✓ Hòa phiếu • Trưởng phòng quyết định"
                binding.tvConfirmPrice.text = "100.000 đ"
            }
            else -> {
                binding.imgConfirmPoster.setImageResource(R.drawable.poster_hanh_tinh_cat_2)
                binding.tvConfirmMovieTitle.text = "Dune: Hành Tinh Cát 2"
                binding.tvConfirmMovieSubtitle.text = "Rạp IMAX 2D • Phụ đề tiếng Việt"
                binding.tvConfirmCinema.text = "CGV Landmark 81"
                binding.tvConfirmShowtime.text = "Tối nay (19:30 - Phòng chiếu 01)"
                binding.tvConfirmVoteStats.text = "✓ 2/3 phiếu bình chọn (67%)"
                binding.tvConfirmPrice.text = "120.000 đ"
            }
        }
    }

    private fun setupListeners() {
        val winningMovieKey = arguments?.getString("winning_movie") ?: "dune"

        binding.btnCancelConfirm.setOnClickListener {
            dismiss()
        }

        binding.btnConfirmAndCloseVote.setOnClickListener {
            if (roomId > 0 && TokenManager(requireContext()).isLoggedIn()) {
                finalizeRoomWithApi()
                return@setOnClickListener
            }

            val movieName = when (winningMovieKey) {
                "mai" -> "Mai"
                "ngoai" -> "Gia Tài Của Ngoại"
                else -> "Dune: Hành Tinh Cát 2"
            }
            showCineMessage("Đã chốt bình chọn phim: $movieName")
            val navController = findNavController()
            dismiss()
            navController.navigate(
                R.id.voteResultFragment,
                bundleOf("winning_movie" to winningMovieKey)
            )
        }
    }

    private fun finalizeRoomWithApi() {
        binding.btnConfirmAndCloseVote.isEnabled = false
        val navController = findNavController()

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<CineTogetherApiService>(requireContext())
                                val selectedMovieId = arguments?.getInt("selected_movie_id", 0)?.takeIf { it > 0 }
                val response = service.finalizeRoom(roomId, FinalizeRoomRequest(maPhimChot = selectedMovieId))
                val body = response.body()
                if (_binding == null) return@launch

                binding.btnConfirmAndCloseVote.isEnabled = true
                if (response.isSuccessful && body?.success == true && body.data != null) {
                    val result = body.data
                    showCineMessage("Đã chốt phim: ${result.tenPhimChot ?: "Thành công"}")
                    dismiss()
                    navController.navigate(
                        R.id.voteResultFragment,
                        bundleOf(
                            "room_id" to result.maPhongXemChung,
                            "group_name" to result.tenPhong
                        )
                    )
                } else {
                    val err = extractCineErrorMessage(response.errorBody()?.string())
                        ?: body?.message
                        ?: "Không thể chốt phim (${response.code()})"
                    showCineMessage(err)
                }
            } catch (ex: Exception) {
                if (_binding != null) {
                    binding.btnConfirmAndCloseVote.isEnabled = true
                    showCineMessage("Lỗi kết nối máy chủ: ${ex.localizedMessage ?: "Không rõ"}")
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}