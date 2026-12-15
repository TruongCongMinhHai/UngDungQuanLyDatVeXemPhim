package com.ute.cinenow.ui.cinetogether

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentCreateRoomBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.CatalogApiService
import com.ute.cinenow.network.CinemaDto
import com.ute.cinenow.network.CineTogetherApiService
import com.ute.cinenow.network.CreateRoomRequest
import com.ute.cinenow.network.TokenManager
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CreateRoomFragment : Fragment() {

    private var _binding: FragmentCreateRoomBinding? = null
    private val binding get() = _binding!!

    private var selectedTime = "Cuối tuần này"
    private var selectedMemberCount = "4 người"
    private var isAutoSplitBill = true

    private var dbCinemas: List<CinemaDto> = emptyList()
    private var selectedCinemaId: Int? = null
    private var selectedCinema = "CGV Landmark 81 (Bình Thạnh)"
    private val cinemaAreas = arrayOf(
        "CGV Landmark 81 (Bình Thạnh)",
        "CGV Vincom Center Đồng Khởi (Quận 1)",
        "CGV Sư Vạn Hạnh (Quận 10)",
        "CGV Giga Mall Thủ Đức (TP. Thủ Đức)",
        "CGV Crescent Mall (Quận 7)",
        "Cinestar Sinh Viên (TP. Thủ Đức - Dĩ An)",
        "Cinestar Quốc Thanh (Quận 1)",
        "Lotte Cinema Cantavil (TP. Thủ Đức)",
        "Lotte Cinema Nowzone (Quận 5)",
        "Galaxy Cinema Nguyễn Du (Quận 1)",
        "Galaxy Cinema Tân Bình",
        "Galaxy Cinema Quang Trung (Gò Vấp)",
        "BHD Star Thảo Điền (TP. Thủ Đức)",
        "BHD Star 3/2 (Quận 10)",
        "Beta Cinemas Quang Trung (Gò Vấp)",
        "Mega GS Cao Thắng (Quận 3)",
        "Toàn TP. Hồ Chí Minh (Tất cả cụm rạp)",
        "Toàn Hà Nội (Tất cả cụm rạp)",
        "Toàn Đà Nẵng (Tất cả cụm rạp)"
    )

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCreateRoomBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupInteractiveSelectors()
        setupCinemaSelector()
        loadCinemasFromApi()
        setupActions()
        updateSplitBillCardVisual(binding.switchSplitBill.isChecked)
    }

    private fun setupCinemaSelector() {
        binding.actvCinema.setSimpleItems(cinemaAreas)
        binding.actvCinema.setText(selectedCinema, false)

        binding.actvCinema.setOnItemClickListener { _, _, position, _ ->
            if (dbCinemas.isNotEmpty() && position in dbCinemas.indices) {
                selectedCinema = dbCinemas[position].tenRap
                selectedCinemaId = dbCinemas[position].maRapChieu
            } else if (position in cinemaAreas.indices) {
                selectedCinema = cinemaAreas[position]
                selectedCinemaId = null
            }
        }

        binding.actvCinema.setOnClickListener {
            binding.actvCinema.showDropDown()
        }
    }

    private fun loadCinemasFromApi() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<CatalogApiService>(requireContext())
                val response = service.getCinemas()
                val list = response.body()?.data.orEmpty()
                if (_binding == null || list.isEmpty()) return@launch

                dbCinemas = list
                val names = list.map { it.tenRap }.toTypedArray()
                binding.actvCinema.setSimpleItems(names)
                selectedCinema = list.first().tenRap
                selectedCinemaId = list.first().maRapChieu
                binding.actvCinema.setText(selectedCinema, false)
            } catch (_: Exception) {
                // Giữ danh sách rạp mặc định nếu chưa kết nối được API
            }
        }
    }

    private fun setupInteractiveSelectors() {
        val timeChips = listOf(
            binding.chipTimeWeekend to "Cuối tuần này",
            binding.chipTimeTonight to "Tối nay (sau 19h)",
            binding.chipTimeTomorrow to "Ngày mai"
        )
        timeChips.forEach { (chip, text) ->
            chip.setOnClickListener {
                it.animatePress {
                    selectedTime = text
                    updateChipsVisual(timeChips.map { it.first }, chip)
                }
            }
        }

        val memberChips = listOf(
            binding.chipMember2 to "2 người",
            binding.chipMember4 to "4 người",
            binding.chipMember6 to "6 người",
            binding.chipMember8 to "8+ người"
        )
        memberChips.forEach { (chip, text) ->
            chip.setOnClickListener {
                it.animatePress {
                    selectedMemberCount = text
                    updateChipsVisual(memberChips.map { it.first }, chip)
                }
            }
        }

        binding.switchSplitBill.setOnCheckedChangeListener { _, isChecked ->
            isAutoSplitBill = isChecked
            updateSplitBillCardVisual(isChecked)
            if (isChecked) {
                showCineMessage("Đã bật tự động chia đều tiền vé qua ví điện tử")
            } else {
                showCineMessage("Đã tắt tính năng tự động chia tiền vé")
            }
        }

        binding.cardSplitBill.setOnClickListener {
            binding.switchSplitBill.toggle()
        }
    }

    private fun updateSplitBillCardVisual(isChecked: Boolean) {
        val primaryColor = ContextCompat.getColor(requireContext(), R.color.cinenow_primary)
        val outlineColor = ContextCompat.getColor(requireContext(), R.color.cinenow_outline)
        val containerColor = ContextCompat.getColor(requireContext(), R.color.cinenow_primary_container)
        val whiteColor = ContextCompat.getColor(requireContext(), R.color.cinenow_white)
        val offTrackColor = Color.parseColor("#CBD5E1")
        val offThumbColor = Color.parseColor("#94A3B8")

        if (isChecked) {
            binding.cardSplitBill.strokeColor = primaryColor
            binding.cardSplitBill.strokeWidth = 3
            binding.cardSplitBill.setCardBackgroundColor(ColorStateList.valueOf(containerColor))
            binding.switchSplitBill.trackTintList = ColorStateList.valueOf(primaryColor)
            binding.switchSplitBill.thumbTintList = ColorStateList.valueOf(whiteColor)
        } else {
            binding.cardSplitBill.strokeColor = outlineColor
            binding.cardSplitBill.strokeWidth = 2
            binding.cardSplitBill.setCardBackgroundColor(ColorStateList.valueOf(whiteColor))
            binding.switchSplitBill.trackTintList = ColorStateList.valueOf(offTrackColor)
            binding.switchSplitBill.thumbTintList = ColorStateList.valueOf(offThumbColor)
        }
    }

    private fun updateChipsVisual(allChips: List<TextView>, selectedChip: TextView) {
        allChips.forEach { chip ->
            if (chip == selectedChip) {
                chip.backgroundTintList = ContextCompat.getColorStateList(requireContext(), R.color.cinenow_primary)
                chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.cinenow_white))
                chip.setTypeface(null, android.graphics.Typeface.BOLD)
            } else {
                chip.backgroundTintList = ContextCompat.getColorStateList(requireContext(), R.color.cinenow_surface_container_low)
                chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.cinenow_text_primary))
                chip.setTypeface(null, android.graphics.Typeface.NORMAL)
            }
        }
    }

    private fun setupActions() {
        binding.header.onBackClick = {
            if (!findNavController().popBackStack()) {
                findNavController().navigate(R.id.cineTogetherFragment)
            }
        }

        binding.etRoomName.doOnTextChanged { _, _, _, _ ->
            binding.tilRoomName.error = null
        }

        binding.btnSubmitCreateRoom.setOnClickListener {
            it.animatePress {
                submitCreateRoom()
            }
        }

        binding.btnCancel.setOnClickListener {
            it.animatePress {
                findNavController().popBackStack()
            }
        }
    }

    private fun submitCreateRoom() {
        val roomName = binding.etRoomName.text?.toString()?.trim().orEmpty()
        if (roomName.isEmpty()) {
            binding.tilRoomName.error = "Vui lòng nhập tên cho phòng xem phim"
            binding.etRoomName.requestFocus()
            return
        }

        val tokenManager = TokenManager(requireContext())
        if (!tokenManager.isLoggedIn()) {
            val randomPin = (100000..999999).random()
            showCineMessage("Tạo phòng '$roomName' thành công! Mã phòng: $randomPin")
            findNavController().navigate(R.id.votingRoomFragment)
            return
        }

        binding.btnSubmitCreateRoom.isEnabled = false

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<CineTogetherApiService>(requireContext())
                val response = service.createRoom(
                    CreateRoomRequest(
                        tenPhong = roomName,
                        maRapChieu = selectedCinemaId,
                        thoiGianDuKien = buildIsoExpectedTime(selectedTime),
                        soThanhVienToiDa = parseMaxMembers(selectedMemberCount),
                        tuDongChiaTien = isAutoSplitBill
                    )
                )

                if (_binding == null) return@launch
                binding.btnSubmitCreateRoom.isEnabled = true

                val body = response.body()
                if (response.isSuccessful && body?.success == true && body.data != null) {
                    val room = body.data
                    showCineMessage("Tạo phòng '${room.tenPhong}' thành công! Mã phòng: ${room.maPinPhong}")
                    findNavController().navigate(
                        R.id.votingRoomFragment,
                        bundleOf("room_id" to room.maPhongXemChung)
                    )
                } else {
                    val errorMsg = extractCineErrorMessage(response.errorBody()?.string())
                        ?: body?.message
                        ?: "Không thể tạo phòng (${response.code()})"
                    showCineMessage(errorMsg)
                }
            } catch (ex: Exception) {
                if (_binding != null) {
                    binding.btnSubmitCreateRoom.isEnabled = true
                    showCineMessage("Lỗi kết nối máy chủ: ${ex.localizedMessage ?: "Không rõ"}")
                }
            }
        }
    }

    private fun parseMaxMembers(label: String): Int {
        return when {
            label.startsWith("2") -> 2
            label.startsWith("6") -> 6
            label.startsWith("8") -> 8
            else -> 4
        }
    }

    private fun buildIsoExpectedTime(timeLabel: String): String {
        val cal = Calendar.getInstance()
        when {
            timeLabel.contains("Ngày mai") -> cal.add(Calendar.DAY_OF_YEAR, 1)
            timeLabel.contains("Cuối tuần") -> {
                val daysUntilSat = (Calendar.SATURDAY - cal.get(Calendar.DAY_OF_WEEK) + 7) % 7
                cal.add(Calendar.DAY_OF_YEAR, if (daysUntilSat == 0) 7 else daysUntilSat)
            }
        }
        cal.set(Calendar.HOUR_OF_DAY, 19)
        cal.set(Calendar.MINUTE, 30)
        cal.set(Calendar.SECOND, 0)
        return SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(cal.time)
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