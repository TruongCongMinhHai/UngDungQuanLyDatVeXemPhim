package com.ute.cinenow.ui.auth

import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentLoginBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.AuthApiService
import com.ute.cinenow.network.LoginRequest
import com.ute.cinenow.network.TokenManager
import com.ute.cinenow.network.parseApiErrorMessage
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private val authApi by lazy { ApiClient.service<AuthApiService>(requireContext()) }
    private val tokenManager by lazy { TokenManager(requireContext()) }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Gõ vào ô thì xóa thông báo lỗi
        binding.etIdentifier.doOnTextChanged { text, _, _, _ ->
            if (!text.isNullOrBlank()) binding.tilIdentifier.error = null
        }
        binding.etPassword.doOnTextChanged { text, _, _, _ ->
            if (!text.isNullOrBlank()) binding.tilPassword.error = null
        }

        binding.btnLogin.setOnClickListener {
            if (validateInput()) {
                performLogin()
            }
        }

        binding.tvForgotPassword.setOnClickListener {
            findNavController().navigate(R.id.forgotPasswordFragment)
        }

        binding.tvRegister.setOnClickListener {
            findNavController().navigate(R.id.registerFragment)
        }
    }

    private fun performLogin() {
        val identifier = binding.etIdentifier.text.toString().trim()
        val password = binding.etPassword.text.toString()

        setLoading(true)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = authApi.login(
                    LoginRequest(
                        taiKhoan = identifier,
                        matKhau = password,
                        tenThietBi = "${Build.MANUFACTURER} ${Build.MODEL}"
                    )
                )
                if (!isAdded || _binding == null) return@launch

                val body = response.body()
                if (response.isSuccessful && body?.success == true && body.data != null) {
                    val authData = body.data
                    tokenManager.saveSession(
                        accessToken = authData.accessToken,
                        refreshToken = authData.refreshToken,
                        userId = authData.user.maNguoiDung,
                        fullName = authData.user.hoTen,
                        email = authData.user.email,
                        role = authData.user.vaiTro
                    )
                    findNavController().navigate(
                        R.id.homeFragment,
                        null,
                        navOptions {
                            popUpTo(R.id.loginFragment) { inclusive = true }
                        }
                    )
                } else {
                    val errMsg = body?.message
                        ?: parseApiErrorMessage(response, "Tài khoản hoặc mật khẩu không đúng.")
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
        binding.btnLogin.isEnabled = !loading
        binding.btnLogin.text = if (loading) "Đang đăng nhập..." else "Đăng nhập"
    }

    private fun validateInput(): Boolean {
        var valid = true

        if (binding.etIdentifier.text.isNullOrBlank()) {
            binding.tilIdentifier.error = "Vui lòng nhập email hoặc số điện thoại"
            valid = false
        } else {
            binding.tilIdentifier.error = null
        }

        if (binding.etPassword.text.isNullOrBlank()) {
            binding.tilPassword.error = "Vui lòng nhập mật khẩu"
            valid = false
        } else {
            binding.tilPassword.error = null
        }

        return valid
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
