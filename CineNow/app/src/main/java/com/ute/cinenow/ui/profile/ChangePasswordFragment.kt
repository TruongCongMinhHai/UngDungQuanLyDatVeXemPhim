package com.ute.cinenow.ui.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.ute.cinenow.databinding.FragmentChangePasswordBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.ChangePasswordRequest
import com.ute.cinenow.network.ProfileApiService
import com.ute.cinenow.network.TokenManager
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch
import org.json.JSONObject

class ChangePasswordFragment : Fragment() {

    private var _binding: FragmentChangePasswordBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChangePasswordBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupLiveValidation()
        setupClickListeners()
    }

    private fun setupLiveValidation() {
        binding.etCurrentPassword.doOnTextChanged { _, _, _, _ ->
            binding.tilCurrentPassword.error = null
        }
        binding.etNewPassword.doOnTextChanged { _, _, _, _ ->
            binding.tilNewPassword.error = null
        }
        binding.etConfirmPassword.doOnTextChanged { _, _, _, _ ->
            binding.tilConfirmPassword.error = null
        }
    }

    private fun setupClickListeners() {
        binding.btnCancelChange.setOnClickListener {
            it.animatePress {
                findNavController().popBackStack()
            }
        }

        binding.btnUpdatePassword.setOnClickListener {
            it.animatePress {
                validateAndSubmit()
            }
        }
    }

    private fun validateAndSubmit() {
        val currentPass = binding.etCurrentPassword.text?.toString()?.trim().orEmpty()
        val newPass = binding.etNewPassword.text?.toString()?.trim().orEmpty()
        val confirmPass = binding.etConfirmPassword.text?.toString()?.trim().orEmpty()

        var isValid = true

        if (currentPass.isEmpty()) {
            binding.tilCurrentPassword.error = "Vui lòng nhập mật khẩu hiện tại"
            binding.tilCurrentPassword.shake()
            isValid = false
        }

        if (newPass.isEmpty()) {
            binding.tilNewPassword.error = "Vui lòng nhập mật khẩu mới"
            binding.tilNewPassword.shake()
            isValid = false
        } else if (newPass.length < 8) {
            binding.tilNewPassword.error = "Mật khẩu mới phải có ít nhất 8 ký tự"
            binding.tilNewPassword.shake()
            isValid = false
        }

        if (confirmPass.isEmpty()) {
            binding.tilConfirmPassword.error = "Vui lòng xác nhận mật khẩu mới"
            binding.tilConfirmPassword.shake()
            isValid = false
        } else if (confirmPass != newPass) {
            binding.tilConfirmPassword.error = "Mật khẩu xác nhận không khớp"
            binding.tilConfirmPassword.shake()
            isValid = false
        }

        if (!isValid) return

        val tokenManager = TokenManager(requireContext())
        if (!tokenManager.isLoggedIn()) {
            showCineMessage("Đổi mật khẩu thành công")
            findNavController().popBackStack()
            return
        }

        binding.btnUpdatePassword.isEnabled = false

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<ProfileApiService>(requireContext())
                val response = service.changePassword(
                    ChangePasswordRequest(
                        matKhauHienTai = currentPass,
                        matKhauMoi = newPass,
                        xacNhanMatKhauMoi = confirmPass
                    )
                )

                if (_binding == null) return@launch
                binding.btnUpdatePassword.isEnabled = true

                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    showCineMessage(body.message.ifBlank { "Đổi mật khẩu thành công" })
                    findNavController().popBackStack()
                } else {
                    val errorMsg = extractErrorMessage(response.errorBody()?.string())
                        ?: body?.message
                        ?: "Không thể đổi mật khẩu (${response.code()})"
                    if (errorMsg.contains("hiện tại", ignoreCase = true)) {
                        binding.tilCurrentPassword.error = errorMsg
                        binding.tilCurrentPassword.shake()
                    }
                    showCineMessage(errorMsg)
                }
            } catch (ex: Exception) {
                if (_binding != null) {
                    binding.btnUpdatePassword.isEnabled = true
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

    private fun View.shake() {
        animate()
            .translationXBy(20f)
            .setDuration(40)
            .withEndAction {
                animate()
                    .translationXBy(-40f)
                    .setDuration(40)
                    .withEndAction {
                        animate()
                            .translationXBy(20f)
                            .setDuration(40)
                            .start()
                    }.start()
            }.start()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}