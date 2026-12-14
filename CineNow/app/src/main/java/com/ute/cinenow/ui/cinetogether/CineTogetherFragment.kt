package com.ute.cinenow.ui.cinetogether

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.imageview.ShapeableImageView
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentCineTogetherBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.CineTogetherApiService
import com.ute.cinenow.network.TokenManager
import com.ute.cinenow.ui.tickets.TicketDataRepository
import kotlinx.coroutines.launch
import org.json.JSONObject

internal fun extractCineErrorMessage(rawJson: String?): String? {
    if (rawJson.isNullOrBlank()) return null
    return try {
        JSONObject(rawJson).optString("message").takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}

internal fun findFirstShapeableImage(root: View): ShapeableImageView? {
    if (root is ShapeableImageView) return root
    if (root is ViewGroup) {
        for (i in 0 until root.childCount) {
            val found = findFirstShapeableImage(root.getChildAt(i))
            if (found != null) return found
        }
    }
    return null
}

class CineTogetherFragment : Fragment() {

    private var _binding: FragmentCineTogetherBinding? = null
    private val binding get() = _binding!!

    private var activeRoomId: Int = -1
    private var recentRoomId: Int = -1
    private var recentGroupName: String = "Hội bạn K17 UIT"

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCineTogetherBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupNavigation()
        loadOverviewFromApi()
    }

    private fun loadOverviewFromApi() {
        val tokenManager = TokenManager(requireContext())
        if (!tokenManager.isLoggedIn()) return

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<CineTogetherApiService>(requireContext())
                val response = service.getRoomsOverview()
                val overview = response.body()?.data
                if (_binding == null) return@launch

                if (response.isSuccessful && response.body()?.success == true && overview != null) {
                    val active = overview.phongDangBinhChon.firstOrNull()
                    if (active != null) {
                        activeRoomId = active.maPhongXemChung
                        binding.cardActiveRoom.visibility = View.VISIBLE
                        val tvs = TicketDataRepository.collectTextViews(binding.cardActiveRoom)
                        if (tvs.size >= 6) {
                            tvs[0].text = "● Đang bình chọn"
                            tvs[1].text = "Mã: #${active.maPinPhong}"
                            tvs[2].text = active.tenPhong
                            tvs[3].text = "Rạp đề xuất: ${active.tenRap} • ${active.soThanhVienHienTai}/${active.soThanhVienToiDa} thành viên"
                            tvs[4].text = "Phim dẫn đầu: ${active.phimDanDauHoacDaChot ?: "Đang chờ bình chọn"}"
                            tvs[5].text = if (active.tuDongChiaTien) {
                                "Tự động chia tiền qua ví điện tử"
                            } else {
                                "Tự thanh toán tại quầy / ví cá nhân"
                            }
                        }
                        findFirstShapeableImage(binding.cardActiveRoom)?.setImageResource(
                            TicketDataRepository.resolvePosterRes(
                                active.duongDanPoster,
                                active.phimDanDauHoacDaChot.orEmpty()
                            )
                        )
                    } else {
                        activeRoomId = -1
                        binding.cardActiveRoom.visibility = View.GONE
                    }

                    val recent = overview.buoiXemGanDay.firstOrNull()
                    if (recent != null) {
                        recentRoomId = recent.maPhongXemChung
                        recentGroupName = recent.tenPhong
                        binding.cardRecentGroup.visibility = View.VISIBLE
                        val tvs = TicketDataRepository.collectTextViews(binding.cardRecentGroup)
                        if (tvs.size >= 2) {
                            tvs[0].text = "${recent.tenPhong} - ${recent.phimDanDauHoacDaChot ?: "Đã chốt phim"}"
                            tvs[1].text = "${TicketDataRepository.formatDate(recent.thoiGianDuKien)} • Đã chốt phim thành công"
                        }
                        findFirstShapeableImage(binding.cardRecentGroup)?.setImageResource(
                            TicketDataRepository.resolvePosterRes(
                                recent.duongDanPoster,
                                recent.phimDanDauHoacDaChot.orEmpty()
                            )
                        )
                    } else {
                        recentRoomId = -1
                        binding.cardRecentGroup.visibility = View.GONE
                    }
                }
            } catch (_: Exception) {
                // Giữ giao diện mặc định nếu chưa bật WebAPI hoặc mất kết nối
            }
        }
    }

    private fun setupNavigation() {
        binding.btnCreateRoom.setOnClickListener {
            it.animatePress {
                findNavController().navigate(R.id.createRoomFragment)
            }
        }

        binding.btnJoinRoom.setOnClickListener {
            it.animatePress {
                findNavController().navigate(R.id.joinRoomFragment)
            }
        }

        val openVotingRoomAction: (View) -> Unit = { view ->
            view.animatePress {
                val bundle = bundleOf("room_id" to activeRoomId)
                findNavController().navigate(R.id.votingRoomFragment, bundle)
            }
        }
        binding.btnEnterActiveRoom.setOnClickListener(openVotingRoomAction)
        binding.cardActiveRoom.setOnClickListener(openVotingRoomAction)

        binding.cardRecentGroup.setOnClickListener {
            it.animatePress {
                val bundle = bundleOf(
                    "room_id" to recentRoomId,
                    "winning_movie" to "mai",
                    "group_name" to recentGroupName
                )
                findNavController().navigate(R.id.voteResultFragment, bundle)
            }
        }
    }

    private fun View.animatePress(action: () -> Unit) {
        animate().scaleX(0.97f).scaleY(0.97f).setDuration(80).withEndAction {
            animate().scaleX(1.0f).scaleY(1.0f).setDuration(80).withEndAction {
                action()
            }.start()
        }.start()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}