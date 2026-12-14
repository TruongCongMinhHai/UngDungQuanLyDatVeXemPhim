package com.ute.cinenow.ui.cinetogether

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentVoteResultBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.CineTogetherApiService
import com.ute.cinenow.network.RoomResultDto
import com.ute.cinenow.network.TokenManager
import com.ute.cinenow.ui.tickets.TicketDataRepository
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch

class VoteResultFragment : Fragment() {

    private var _binding: FragmentVoteResultBinding? = null
    private val binding get() = _binding!!

    private var roomId: Int = -1
    private var winningMovieTitle: String = "Dune: Hành Tinh Cát - Phần Hai"
    private var groupMemberCount: Int = 2

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVoteResultBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        roomId = arguments?.getInt("room_id", -1) ?: -1
        bindFallbackResultData()
        loadResultFromApi()
        setupHeader()
        setupListeners()
    }

    private fun bindFallbackResultData() {
        val winningMovieKey = arguments?.getString("winning_movie") ?: "dune"
        val groupName = arguments?.getString("group_name") ?: "UIT Movie Weekend"

        binding.tvResultGroupBanner.text = "Nhóm $groupName đã chọn được bộ phim ưng ý nhất"

        when (winningMovieKey) {
            "mai" -> {
                winningMovieTitle = "Mai"
                binding.imgResultPoster.setImageResource(R.drawable.poster_mai)
                binding.tvResultMovieTitle.text = "Mai"
                binding.tvResultMovieSubtitle.text = "Tâm lý, Tình cảm • 131 phút"
                binding.tvResultRatingFormat.text = "8.2 ★  |  Rạp 2D Phụ đề"
                binding.tvResultVoteStats.text = "2/3 thành viên vote (67%)"
                binding.tvResultCinema.text = "CGV Landmark 81"
                binding.tvResultShowtime.text = "Tối nay - 20:15"
                binding.tvResultTotalPrice.text = "285.000 đ"
                binding.tvResultPerPerson.text = "95.000 đ / người (MoMo)"
            }
            "ngoai" -> {
                winningMovieTitle = "Gia Tài Của Ngoại"
                binding.imgResultPoster.setImageResource(R.drawable.poster_gia_tai_cua_ngoai)
                binding.tvResultMovieTitle.text = "Gia Tài Của Ngoại"
                binding.tvResultMovieSubtitle.text = "Gia đình, Chính kịch • 125 phút"
                binding.tvResultRatingFormat.text = "8.5 ★  |  Rạp 2D Lồng tiếng"
                binding.tvResultVoteStats.text = "Hòa phiếu • Trưởng phòng quyết định"
                binding.tvResultCinema.text = "CGV Landmark 81"
                binding.tvResultShowtime.text = "Tối nay - 18:00"
                binding.tvResultTotalPrice.text = "300.000 đ"
                binding.tvResultPerPerson.text = "100.000 đ / người (MoMo)"
            }
            else -> {
                binding.imgResultPoster.setImageResource(R.drawable.poster_hanh_tinh_cat_2)
                binding.tvResultMovieTitle.text = "Dune: Hành Tinh Cát 2"
                binding.tvResultMovieSubtitle.text = "Khoa học viễn tưởng • 166 phút"
                binding.tvResultRatingFormat.text = "8.9 ★  |  Rạp IMAX 2D"
                binding.tvResultVoteStats.text = "2/3 thành viên vote (67%)"
                binding.tvResultCinema.text = "CGV Landmark 81"
                binding.tvResultShowtime.text = "Tối nay - 19:30"
                binding.tvResultTotalPrice.text = "360.000 đ"
                binding.tvResultPerPerson.text = "120.000 đ / người (MoMo)"
            }
        }
    }

    private fun loadResultFromApi() {
        if (roomId <= 0 || !TokenManager(requireContext()).isLoggedIn()) return

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<CineTogetherApiService>(requireContext())
                val response = service.getRoomResult(roomId)
                val result = response.body()?.data
                if (_binding == null) return@launch

                if (response.isSuccessful && response.body()?.success == true && result != null) {
                    bindApiResult(result)
                }
            } catch (_: Exception) {
                // Giữ dữ liệu fallback nếu mất kết nối
            }
        }
    }

    private fun bindApiResult(result: RoomResultDto) {
        val movieName = result.tenPhimChot ?: "Đang cập nhật"
        winningMovieTitle = movieName
        groupMemberCount = result.soThanhVienHienTai.coerceIn(1, 6)
        binding.tvResultGroupBanner.text = "Nhóm ${result.tenPhong} đã chọn được bộ phim ưng ý nhất"
        binding.imgResultPoster.setImageResource(
            TicketDataRepository.resolvePosterRes(result.duongDanPoster, movieName)
        )
        binding.tvResultMovieTitle.text = movieName
        binding.tvResultMovieSubtitle.text = "${result.phanLoaiTuoi ?: "P"} • ${result.thoiLuongPhut ?: 120} phút"
        binding.tvResultRatingFormat.text = "${result.diemDanhGiaTB ?: 8.5} ★  |  ${result.tenRap}"
        binding.tvResultVoteStats.text = "${result.soPhieuPhimThang}/${result.tongSoPhieu} phiếu (${result.tyLeDongThuan}%)"
        binding.tvResultCinema.text = result.tenRap
        binding.tvResultShowtime.text = "${TicketDataRepository.formatDate(result.thoiGianDuKien)} • ${result.soThanhVienHienTai} thành viên"

        if (result.danhSachChiaTien.isNotEmpty()) {
            val total = result.danhSachChiaTien.sumOf { it.soTienPhaiTra }
            val perPerson = total / result.danhSachChiaTien.size
            val wallet = result.danhSachChiaTien.firstOrNull()?.phuongThucVi ?: "Ví điện tử"
            binding.tvResultTotalPrice.text = TicketDataRepository.formatVnd(total)
            binding.tvResultPerPerson.text = "${TicketDataRepository.formatVnd(perPerson)} / người ($wallet)"
        } else {
            binding.tvResultTotalPrice.text = if (result.tuDongChiaTien) "Chia đều tự động" else "Thanh toán linh hoạt"
            binding.tvResultPerPerson.text = "${result.soThanhVienHienTai} thành viên • Chọn ghế để tính tổng"
        }
    }

    private fun setupHeader() {
        binding.header.onBackClick = {
            findNavController().navigateUp()
        }
    }

    private fun setupListeners() {
        binding.btnProceedBooking.setOnClickListener {
            showCineMessage("Chuyển sang tìm ghế phù hợp cho nhóm...")
            val args = Bundle().apply {
                putString(com.ute.cinenow.ui.movie.MovieDetailFragment.ARG_MOVIE_TITLE, winningMovieTitle)
                putInt(com.ute.cinenow.ui.seat.SeatSelectionFragment.ARG_PEOPLE_COUNT, groupMemberCount)
            }
            findNavController().navigate(R.id.smartSeatSetupFragment, args)
        }

        binding.btnBackToCineTogether.setOnClickListener {
            if (!findNavController().popBackStack(R.id.cineTogetherFragment, false)) {
                findNavController().navigate(R.id.cineTogetherFragment)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}