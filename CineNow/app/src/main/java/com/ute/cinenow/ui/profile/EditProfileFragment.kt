package com.ute.cinenow.ui.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.chip.Chip
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentEditProfileBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.CatalogApiService
import com.ute.cinenow.network.ProfileApiService
import com.ute.cinenow.network.TokenManager
import com.ute.cinenow.network.UpdateProfileRequest
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch
import org.json.JSONObject

class EditProfileFragment : Fragment() {

    private var _binding: FragmentEditProfileBinding? = null
    private val binding get() = _binding!!

    private data class GenreChipState(
        val genreId: Int,
        val baseTitle: String,
        var selected: Boolean
    )

    private var currentAvatarUrl: String? = null
    private var currentNgaySinh: String? = null
    private var currentTieuSu: String? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEditProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupDefaultGenreChips()
        setupLiveInputPreview()
        setupClickListeners()
        loadProfileAndGenresFromApi()
    }

    private fun genreChips(): List<Chip> = listOf(
        binding.chipSciFi,
        binding.chipAction,
        binding.chipAdventure,
        binding.chipAnimation,
        binding.chipHorror,
        binding.chipDrama
    )

    private fun setupDefaultGenreChips() {
        val defaultItems = listOf(
            binding.chipSciFi to GenreChipState(1, "Khoa học viễn tưởng", true),
            binding.chipAction to GenreChipState(2, "Hành động kịch tính", true),
            binding.chipAdventure to GenreChipState(3, "Hài hước vui nhộn", true),
            binding.chipHorror to GenreChipState(4, "Kinh dị rùng rợn", false),
            binding.chipDrama to GenreChipState(5, "Tâm lý gia đình", false),
            binding.chipAnimation to GenreChipState(6, "Hoạt hình phiêu lưu", false)
        )

        defaultItems.forEach { (chip, state) ->
            applyChipVisual(chip, state)
            chip.setOnClickListener {
                it.animatePress {
                    toggleChip(chip)
                }
            }
        }

        updateGenreCount()
    }

    private fun toggleChip(chip: Chip) {
        val state = chip.tag as? GenreChipState ?: return
        val currentCount = genreChips().count { (it.tag as? GenreChipState)?.selected == true }

        if (!state.selected && currentCount >= 5) {
            showCineMessage("Bạn chỉ được chọn tối đa 5 thể loại phim")
            return
        }

        state.selected = !state.selected
        applyChipVisual(chip, state)
        updateGenreCount()
    }

    private fun applyChipVisual(chip: Chip, state: GenreChipState) {
        chip.tag = state
        if (state.selected) {
            chip.setChipBackgroundColorResource(R.color.cinenow_primary)
            chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.cinenow_white))
            chip.text = state.baseTitle
        } else {
            chip.setChipBackgroundColorResource(R.color.cinenow_surface_container_low)
            chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.cinenow_text_primary))
            chip.text = "+ ${state.baseTitle}"
        }
    }

    private fun updateGenreCount() {
        val count = genreChips().count { (it.tag as? GenreChipState)?.selected == true }
        binding.tvGenreCount.text = "$count/5 đã chọn"
    }

    private fun loadProfileAndGenresFromApi() {
        val tokenManager = TokenManager(requireContext())
        if (!tokenManager.isLoggedIn()) return

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val catalogService = ApiClient.service<CatalogApiService>(requireContext())
                val genresRes = catalogService.getGenres()
                val genres = genresRes.body()?.data.orEmpty()

                val profileService = ApiClient.service<ProfileApiService>(requireContext())
                val profileRes = profileService.getMyProfile()
                val profile = profileRes.body()?.data

                if (_binding == null) return@launch

                if (profileRes.isSuccessful && profile != null) {
                    currentAvatarUrl = profile.anhDaiDien
                    currentNgaySinh = profile.ngaySinh
                    currentTieuSu = profile.tieuSu

                    binding.etFullName.setText(profile.hoTen)
                    binding.etPhone.setText(profile.soDienThoai)
                    binding.etEmail.setText(profile.email)
                    binding.etMSSV.setText(
                        if (!profile.mssv.isNullOrBlank()) "${profile.mssv} - Sinh viên UIT"
                        else "Chưa liên kết MSSV"
                    )

                    val selectedIds = profile.soThichTheLoais.map { it.maTheLoai }.toSet()
                    val chips = genreChips()

                    if (genres.isNotEmpty()) {
                        chips.forEachIndexed { index, chip ->
                            val genre = genres.getOrNull(index)
                            if (genre != null) {
                                chip.visibility = View.VISIBLE
                                applyChipVisual(
                                    chip,
                                    GenreChipState(
                                        genreId = genre.maTheLoai,
                                        baseTitle = genre.tenTheLoai,
                                        selected = genre.maTheLoai in selectedIds
                                    )
                                )
                            } else {
                                chip.visibility = View.GONE
                            }
                        }
                    } else {
                        chips.forEach { chip ->
                            val state = chip.tag as? GenreChipState ?: return@forEach
                            state.selected = state.genreId in selectedIds
                            applyChipVisual(chip, state)
                        }
                    }
                    updateGenreCount()
                }
            } catch (_: Exception) {
                // Giữ nguyên dữ liệu hiện có nếu chưa kết nối được API
            }
        }
    }

    private fun setupLiveInputPreview() {
        binding.etFullName.doOnTextChanged { text, _, _, _ ->
            binding.tvProfileNamePreview.text =
                if (text.isNullOrBlank()) "Họ và tên" else text.toString().trim()
        }
    }

    private fun setupClickListeners() {
        val avatarClickAction: (View) -> Unit = { view ->
            view.animatePress {
                showCineMessage("Mở thư viện chọn ảnh đại diện mới")
            }
        }
        binding.btnChangeAvatar.setOnClickListener(avatarClickAction)
        binding.imgLargeAvatar.setOnClickListener(avatarClickAction)

        binding.btnSaveProfile.setOnClickListener {
            it.animatePress {
                submitProfileUpdate()
            }
        }

        binding.btnCancelEdit.setOnClickListener {
            it.animatePress {
                findNavController().popBackStack()
            }
        }
    }

    private fun submitProfileUpdate() {
        val fullName = binding.etFullName.text?.toString()?.trim().orEmpty()
        val phone = binding.etPhone.text?.toString()?.trim().orEmpty()

        if (fullName.isEmpty()) {
            binding.tilFullName.error = "Họ và tên không được để trống"
            return
        } else {
            binding.tilFullName.error = null
        }

        if (phone.isEmpty()) {
            binding.tilPhone.error = "Số điện thoại không được để trống"
            return
        } else {
            binding.tilPhone.error = null
        }

        val tokenManager = TokenManager(requireContext())
        if (!tokenManager.isLoggedIn()) {
            showCineMessage("Đã lưu thông tin hồ sơ thành công")
            findNavController().popBackStack()
            return
        }

        val selectedGenreIds = genreChips()
            .filter { it.visibility == View.VISIBLE }
            .mapNotNull { it.tag as? GenreChipState }
            .filter { it.selected }
            .map { it.genreId }

        binding.btnSaveProfile.isEnabled = false

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<ProfileApiService>(requireContext())
                val response = service.updateMyProfile(
                    UpdateProfileRequest(
                        hoTen = fullName,
                        soDienThoai = phone,
                        anhDaiDien = currentAvatarUrl,
                        ngaySinh = currentNgaySinh,
                        tieuSu = currentTieuSu,
                        theLoaiIds = selectedGenreIds
                    )
                )

                if (_binding == null) return@launch
                binding.btnSaveProfile.isEnabled = true

                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    showCineMessage(body.message.ifBlank { "Cập nhật hồ sơ thành công" })
                    findNavController().popBackStack()
                } else {
                    val errorMsg = extractErrorMessage(response.errorBody()?.string())
                        ?: body?.message
                        ?: "Không thể cập nhật hồ sơ (${response.code()})"
                    showCineMessage(errorMsg)
                }
            } catch (ex: Exception) {
                if (_binding != null) {
                    binding.btnSaveProfile.isEnabled = true
                    showCineMessage("Lỗi kết nối máy chủ: ${ex.localizedMessage ?: "Không rõ"}")
                }
            }
        }
    }

    private fun extractErrorMessage(rawJson: String?): String? {
        if (rawJson.isNullOrBlank()) return null
        return try {
            JSONObject(rawJson).optString("message").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private fun View.animatePress(action: () -> Unit) {
        animate().scaleX(0.96f).scaleY(0.96f).setDuration(80).withEndAction {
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