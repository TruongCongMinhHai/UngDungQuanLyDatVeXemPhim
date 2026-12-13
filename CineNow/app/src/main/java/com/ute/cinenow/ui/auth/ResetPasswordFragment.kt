package com.ute.cinenow.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentResetPasswordBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.AuthApiService
import com.ute.cinenow.network.ResetPasswordRequest
import com.ute.cinenow.network.parseApiErrorMessage
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch

class ResetPasswordFragment : Fragment() {

    private var _binding: FragmentResetPasswordBinding? = null
    private val binding get() = _binding!!

    private val authApi by lazy { ApiClient.service<AuthApiService>(requireContext()) }

    private var identifier: String = ""
    private var otpCode: String = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentResetPasswordBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        identifier = arguments?.getString(ARG_IDENTIFIER).orEmpty()
        otpCode = arguments?.getString(ARG_OTP_CODE).orEmpty()

        // Gõ dữ liệu hợp lệ vào ô đang báo lỗi thì lỗi tự mất
        binding.etNewPassword.doOnTextChanged { _, _, _, _ ->
            if (binding.tilNewPassword.error != null && newPasswordError() == null) {
                binding.tilNewPassword.error = null
            }
            // Đổi mật khẩu mới thì kiểm tra lại ô xác nhận
            if (binding.tilConfirmPassword.error != null && confirmError() == null) {
                binding.tilConfirmPassword.error = null
            }
        }
        binding.etConfirmPassword.doOnTextChanged { _, _, _, _ ->
            if (binding.tilConfirmPassword.error != null && confirmError() == null) {
                binding.tilConfirmPassword.error = null
            }
        }

        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.btnSave.setOnClickListener { submit() }

        // Bấm nút Xong trên bàn phím cũng giống bấm Lưu
        binding.etConfirmPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit()
                true
            } else {
                false
            }
        }
    }

    private fun submit() {
        binding.tilNewPassword.error = newPasswordError()
        binding.tilConfirmPassword.error = confirmError()

        if (binding.tilNewPassword.error != null || binding.tilConfirmPassword.error != null) {
            return
        }

        if (identifier.isBlank() || otpCode.isBlank()) {
            showCineMessage("Thiếu thông tin xác minh OTP. Vui lòng thực hiện lại từ bước Quên mật khẩu.")
            return
        }

        val newPassword = binding.etNewPassword.text.toString()
        setLoading(true)

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = authApi.resetPassword(
                    ResetPasswordRequest(
                        taiKhoan = identifier,
                        maCode = otpCode,
                        matKhauMoi = newPassword
                    )
                )
                if (!isAdded || _binding == null) return@launch

                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    findNavController().navigate(R.id.resetSuccessDialog)
                } else {
                    val errMsg = body?.message
                        ?: parseApiErrorMessage(response, "Không thể đặt lại mật khẩu.")
                    showCineMessage(errMsg)
                }
            } catch (_: Exception) {
                if (isAdded && _binding != null) {
                    showCineMessage("Không kết nối được tới máy chủ. Vui lòng kiểm tra CineNow.WebAPI.")
                }
            } finally {
                if (isAdded && _binding != null) {
                    setLoading(false)
                }
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.btnSave.isEnabled = !loading
        binding.btnSave.text = if (loading) "Đang lưu..." else "Lưu mật khẩu mới"
    }

    // Trả về nội dung lỗi, hoặc null nếu hợp lệ
    private fun newPasswordError(): String? {
        val password = binding.etNewPassword.text.toString()
        return when {
            password.isEmpty() -> "Vui lòng nhập mật khẩu mới"
            password.length < 8 -> "Mật khẩu tối thiểu 8 ký tự"
            !password.any { it.isLetter() } || !password.any { it.isDigit() } ->
                "Mật khẩu cần có cả chữ cái và chữ số"
            else -> null
        }
    }

    private fun confirmError(): String? {
        val confirm = binding.etConfirmPassword.text.toString()
        return when {
            confirm.isEmpty() -> "Vui lòng nhập lại mật khẩu mới"
            confirm != binding.etNewPassword.text.toString() -> "Mật khẩu xác nhận không khớp"
            else -> null
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val ARG_IDENTIFIER = "identifier"
        const val ARG_OTP_CODE = "otp_code"
    }
}
