package com.ute.cinenow.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.PopupMenu
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.ute.cinenow.R
import com.ute.cinenow.adapter.HomeCineMatchAdapter
import com.ute.cinenow.adapter.HomeHotMovieAdapter
import com.ute.cinenow.adapter.HomeUpcomingAdapter
import com.ute.cinenow.databinding.FragmentHomeBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.HomeApiService
import com.ute.cinenow.network.HomeAreaDto
import com.ute.cinenow.network.HomeResponseDto
import com.ute.cinenow.network.NotificationApiService
import com.ute.cinenow.network.TokenManager
import com.ute.cinenow.ui.movie.MovieDetailFragment
import com.ute.cinenow.utils.ReminderStore
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var cineMatchAdapter: HomeCineMatchAdapter
    private lateinit var hotMovieAdapter: HomeHotMovieAdapter
    private lateinit var upcomingAdapter: HomeUpcomingAdapter

    private val homeApi by lazy { ApiClient.service<HomeApiService>(requireContext()) }
    private val notificationApi by lazy { ApiClient.service<NotificationApiService>(requireContext()) }
    private val tokenManager by lazy { TokenManager(requireContext()) }

    private var availableAreas: List<HomeAreaDto> = emptyList()
    private var selectedKhuVucId: Int? = null
    private var unreadNotificationCount: Int = 0

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bindUserHeader()
        setupLists()
        setupClicks()
        loadHomeFromApi(selectedKhuVucId)
    }

    override fun onResume() {
        super.onResume()
        refreshNotificationDot()
    }

    private fun refreshNotificationDot() {
        if (!tokenManager.isLoggedIn()) {
            unreadNotificationCount = 0
            binding.viewNotificationDot.isVisible = false
            return
        }
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val resp = notificationApi.getMyNotifications(unreadOnly = true)
                if (!isAdded || _binding == null) return@launch
                val count = resp.body()?.data?.soChuaDoc ?: return@launch
                unreadNotificationCount = count
                binding.viewNotificationDot.isVisible = count > 0
            } catch (_: Exception) {
                // Giữ trạng thái hiện tại nếu mất mạng
            }
        }
    }

    private fun bindUserHeader() {
        val fullName = tokenManager.getUserName()
        if (!fullName.isNullOrBlank()) {
            binding.tvGreeting.text = "Xin chào, $fullName!"
        }
    }

    private fun setupLists() {
        cineMatchAdapter = HomeCineMatchAdapter(
            items = sampleCineMatch(),
            onItemClick = { movie -> openMovieDetail(movie.movieId, movie.title) },
            onBookClick = { movie ->
                openShowtime(
                    movieId = movie.movieId,
                    title = movie.title,
                    ageRating = movie.ageRating,
                    duration = movie.duration,
                    format = movie.format,
                    genre = "",
                    rating = movie.rating,
                    posterRes = movie.posterRes
                )
            }
        )
        binding.rvCineMatch.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCineMatch.adapter = cineMatchAdapter

        hotMovieAdapter = HomeHotMovieAdapter(
            items = sampleHotMovies(),
            onItemClick = { movie -> openMovieDetail(movie.movieId, movie.title) },
            onBookClick = { movie ->
                openShowtime(
                    movieId = movie.movieId,
                    title = movie.title,
                    ageRating = movie.ageRating,
                    duration = movie.duration,
                    format = "",
                    genre = movie.genre,
                    rating = movie.rating,
                    posterRes = movie.posterRes
                )
            }
        )
        binding.rvHotMovies.layoutManager =
            LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.rvHotMovies.adapter = hotMovieAdapter

        upcomingAdapter = HomeUpcomingAdapter(
            items = sampleUpcoming(),
            onItemClick = { movie -> openMovieDetail(movie.movieId, movie.title) },
            onReminderChanged = { movie, isOn ->
                syncReminderWithApi(movie.movieId, isOn)
                showCineMessage(
                    message = if (isOn) "Đã bật nhắc nhở" else "Đã tắt nhắc nhở",
                    subtitle = movie.title,
                    actionLabel = "HOÀN TÁC",
                    onAction = {
                        ReminderStore.set(movie.title, !isOn)
                        upcomingAdapter.refresh(movie.title)
                        syncReminderWithApi(movie.movieId, !isOn)
                    }
                )
            }
        )
        binding.rvUpcoming.layoutManager = LinearLayoutManager(requireContext())
        binding.rvUpcoming.adapter = upcomingAdapter
    }

    private fun setupClicks() {
        binding.btnNotification.setOnClickListener {
            navigate(R.id.notificationsFragment)
        }
        binding.btnLocation.setOnClickListener { showLocationMenu() }

        binding.cardSearch.setOnClickListener { navigate(R.id.exploreFragment) }
        binding.btnCreateRoom.setOnClickListener { navigate(R.id.createRoomFragment) }
        binding.btnExploreConnect.setOnClickListener { navigate(R.id.cineConnectFragment) }
        binding.chipMood.setOnClickListener { navigate(R.id.cineMatchPreferencesFragment) }

        binding.btnSeeAllHot.setOnClickListener { navigate(R.id.exploreFragment) }
        binding.btnSeeSchedule.setOnClickListener { navigate(R.id.exploreFragment) }
    }

    private fun loadHomeFromApi(khuVucId: Int?) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = homeApi.getHome(khuVucId)
                if (!isAdded || _binding == null) return@launch

                val body = response.body()
                if (response.isSuccessful && body?.success == true && body.data != null) {
                    applyApiHomeData(body.data)
                }
            } catch (_: Exception) {
                // Giữ dữ liệu mẫu cục bộ nếu API chưa chạy hoặc mất kết nối
            }
        }
    }

    private fun applyApiHomeData(data: HomeResponseDto) {
        availableAreas = data.areas
        selectedKhuVucId = data.selectedKhuVucId
        binding.tvLocation.text = data.selectedKhuVucTen

        unreadNotificationCount = data.unreadNotificationCount
        binding.viewNotificationDot.isVisible = unreadNotificationCount > 0

        if (data.cineMatchMovies.isNotEmpty()) {
            val mappedCineMatch = data.cineMatchMovies.map { dto ->
                CineMatchMovie(
                    title = dto.tenPhim,
                    description = dto.moTaGoiY,
                    matchPercent = dto.diemKhopPhanTram,
                    rating = String.format(Locale.US, "%.1f", dto.diemDanhGiaTB),
                    duration = "${dto.thoiLuongPhut} phút",
                    format = dto.dinhDangNoiBat,
                    price = formatMinPrice(dto.giaThapNhat),
                    ageRating = dto.phanLoaiTuoi,
                    highlighted = dto.noiBat,
                    posterRes = resolveHomePosterRes(dto.tenPhim, dto.duongDanPoster),
                    movieId = dto.maPhim
                )
            }
            cineMatchAdapter.submitList(mappedCineMatch)
        }

        if (data.hotMovies.isNotEmpty()) {
            val mappedHot = data.hotMovies.map { dto ->
                HotMovie(
                    title = dto.tenPhim,
                    genre = dto.theLoais.joinToString(", ").ifBlank { "Đang cập nhật" },
                    duration = "${dto.thoiLuongPhut} phút",
                    rating = String.format(Locale.US, "%.1f", dto.diemDanhGiaTB),
                    ageRating = dto.phanLoaiTuoi,
                    posterRes = resolveHomePosterRes(dto.tenPhim, dto.duongDanPoster),
                    movieId = dto.maPhim
                )
            }
            hotMovieAdapter.submitList(mappedHot)
        }

        if (data.upcomingMovies.isNotEmpty()) {
            val mappedUpcoming = data.upcomingMovies.map { dto ->
                ReminderStore.set(dto.tenPhim, dto.daBatNhacNho)
                UpcomingMovie(
                    title = dto.tenPhim,
                    genre = dto.theLoais.joinToString(", ").ifBlank { "Sắp khởi chiếu" },
                    releaseDate = formatDateDisplay(dto.ngayKhoiChieu),
                    posterRes = resolveHomePosterRes(dto.tenPhim, dto.duongDanPoster),
                    movieId = dto.maPhim
                )
            }
            upcomingAdapter.submitList(mappedUpcoming)
        }
    }

    private fun showLocationMenu() {
        if (availableAreas.isEmpty()) {
            toast("Đang dùng khu vực mặc định (chưa kết nối API)")
            return
        }

        val popup = PopupMenu(requireContext(), binding.btnLocation)
        availableAreas.forEachIndexed { index, area ->
            popup.menu.add(Menu.NONE, area.maKhuVuc, index, area.tenKhuVuc)
        }
        popup.setOnMenuItemClickListener { item ->
            val areaId = item.itemId
            if (areaId != selectedKhuVucId) {
                selectedKhuVucId = areaId
                binding.tvLocation.text = item.title
                loadHomeFromApi(areaId)
            }
            true
        }
        popup.show()
    }

    private fun syncReminderWithApi(movieId: Int, turnOn: Boolean) {
        if (movieId <= 0 || !tokenManager.isLoggedIn()) return

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                if (turnOn) {
                    homeApi.enableReminder(movieId)
                } else {
                    homeApi.disableReminder(movieId)
                }
            } catch (_: Exception) {
                // Giữ trạng thái cục bộ trong ReminderStore nếu lỗi mạng
            }
        }
    }

    private fun formatMinPrice(price: Double?): String {
        if (price == null || price <= 0) return "Đang mở bán"
        val formatter = NumberFormat.getNumberInstance(Locale("vi", "VN"))
        return "Từ ${formatter.format(price.toLong())}đ"
    }

    private fun formatDateDisplay(rawDate: String?): String {
        if (rawDate.isNullOrBlank()) return "Đang cập nhật"
        val parts = rawDate.split("-")
        return if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else rawDate
    }

    private fun navigate(destinationId: Int) = findNavController().navigate(destinationId)

    // Mở Chi tiết phim đúng với phim vừa bấm (truyền cả movieId + tên phim)
    private fun openMovieDetail(movieId: Int, title: String) = findNavController().navigate(
        R.id.movieDetailFragment,
        bundleOf(
            MovieDetailFragment.ARG_MOVIE_ID to movieId,
            MovieDetailFragment.ARG_MOVIE_TITLE to title
        )
    )

    // Mở Chọn suất chiếu đúng với phim vừa bấm
    private fun openShowtime(
        movieId: Int,
        title: String,
        ageRating: String,
        duration: String,
        format: String,
        genre: String,
        rating: String,
        posterRes: Int
    ) = findNavController().navigate(
        R.id.showtimeFragment,
        bundleOf(
            MovieDetailFragment.ARG_MOVIE_ID to movieId,
            MovieDetailFragment.ARG_MOVIE_TITLE to title,
            "arg_movie_age" to ageRating,
            "arg_movie_duration" to duration,
            "arg_movie_format" to format,
            "arg_movie_genre" to genre,
            "arg_movie_rating" to rating,
            "arg_movie_poster_res" to posterRes
        )
    )

    private fun toast(message: String) = showCineMessage(message)

    // ---------- Dữ liệu giả lập (fallback khi chưa có API) ----------
    private fun sampleCineMatch() = listOf(
        CineMatchMovie(
            title = "Hành Tinh Cát 2",
            description = "Khớp thể loại: Hành động + Nhóm 3 người",
            matchPercent = 95, rating = "9.1", duration = "166 phút", format = "IMAX",
            price = "Từ 110.000đ", ageRating = "T16", highlighted = true,
            posterRes = R.drawable.poster_hanh_tinh_cat_2
        ),
        CineMatchMovie(
            title = "Gia Tài Của Ngoại",
            description = "Khớp tâm trạng: Xúc động + Cuối tuần",
            matchPercent = 92, rating = "9.3", duration = "120 phút", format = "2D Phụ đề",
            price = "Từ 85.000đ", ageRating = "P", highlighted = false,
            posterRes = R.drawable.poster_gia_tai_cua_ngoai
        )
    )

    private fun sampleHotMovies() = listOf(
        HotMovie(
            "Mai: Kỷ Nguyên Mới", "Tâm lý, Tình cảm", "125 phút", "8.8", "T18",
            R.drawable.poster_mai
        ),
        HotMovie(
            "Hành Tinh Cát 2", "Khoa học viễn tưởng", "166 phút", "9.1", "T16",
            R.drawable.poster_hanh_tinh_cat_2
        ),
        HotMovie(
            "Gia Tài Của Ngoại", "Gia đình, Tâm lý", "120 phút", "9.3", "P",
            R.drawable.poster_gia_tai_cua_ngoai
        )
    )

    private fun sampleUpcoming() = listOf(
        UpcomingMovie(
            "Deadpool & Wolverine", "Hành động, Hài hước", "26/07/2025",
            R.drawable.poster_deadpool_wolverine
        ),
        UpcomingMovie(
            "Những Mảnh Ghép Cảm Xúc", "Hoạt hình, Phiêu lưu", "14/08/2025",
            R.drawable.poster_nhung_manh_ghep_cam_xuc
        )
    )

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
