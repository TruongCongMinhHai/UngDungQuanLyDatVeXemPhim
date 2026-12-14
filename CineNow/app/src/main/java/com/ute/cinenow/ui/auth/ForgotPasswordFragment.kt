package com.ute.cinenow.ui.auth

import android.os.Bundle
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentForgotPasswordBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.AuthApiService
import com.ute.cinenow.network.ForgotPasswordRequest
import com.ute.cinenow.network.parseApiErrorMessage
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch

class ForgotPasswordFragment : Fragment() {

    private var _binding: FragmentForgotPasswordBinding? = null
    private val binding get() = _binding!!

    private val authApi by lazy { ApiClient.service<AuthApiService>(requireContext()) }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentForgotPasswordBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Gõ dữ liệu hợp lệ vào ô đang báo lỗi thì lỗi tự mất
        binding.etIdentifier.doOnTextChanged { _, _, _, _ ->
            if (binding.tilIdentifier.error != null && identifierError() == null) {
                binding.tilIdentifier.error = null
            }
        }

        binding.btnBack.setOnClickListener { findNavController().popBackStack() }

        binding.btnContinue.setOnClickListener { submit() }

        // Bấm nút Xong trên bàn phím cũng giống bấm Tiếp tục
        binding.etIdentifier.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit()
                true
            } else {
                false
            }
        }
    }

    private fun submit() {
        val error = identifierError()
        binding.tilIdentifier.error = error
        if (error != null) return

        val identifier = binding.etIdentifier.text.toString().trim()
        setLoading(true)

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = authApi.forgotPassword(ForgotPasswordRequest(taiKhoan = identifier))
                if (!isAdded || _binding == null) return@launch

                val body = response.body()
                if (response.isSuccessful && body?.success == true && body.data != null) {
                    val args = Bundle().apply {
                        putString(VerifyAccountFragment.ARG_IDENTIFIER, identifier)
                        putString(VerifyAccountFragment.ARG_MASKED_TARGET, body.data.maskedTarget)
                        putString(VerifyAccountFragment.ARG_DEV_OTP, body.data.devOtpCode)
                    }
                    findNavController().navigate(R.id.verifyAccountFragment, args)
                } else {
                    val errMsg = body?.message
                        ?: parseApiErrorMessage(response, "Không tìm thấy tài khoản.")
                    binding.tilIdentifier.error = errMsg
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
        binding.btnContinue.isEnabled = !loading
        binding.btnContinue.text = if (loading) "Đang gửi mã..." else "Tiếp tục"
    }

    // Trả về nội dung lỗi, hoặc null nếu hợp lệ (email hoặc số điện thoại)
    private fun identifierError(): String? {
        val input = binding.etIdentifier.text.toString().trim()
        return when {
            input.isEmpty() -> "Vui lòng nhập email hoặc số điện thoại"
            Patterns.EMAIL_ADDRESS.matcher(input).matches() -> null
            Regex("^(0|\\+84)\\d{9}$").matches(input) -> null
            else -> "Email hoặc số điện thoại không hợp lệ"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
