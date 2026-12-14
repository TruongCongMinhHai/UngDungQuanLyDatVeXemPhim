package com.ute.cinenow.ui.auth

import android.content.res.ColorStateList
import android.os.Bundle
import android.os.CountDownTimer
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentVerifyAccountBinding
import com.ute.cinenow.databinding.ItemOtpCellBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.AuthApiService
import com.ute.cinenow.network.ForgotPasswordRequest
import com.ute.cinenow.network.VerifyOtpRequest
import com.ute.cinenow.network.parseApiErrorMessage
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch
import java.util.Locale

class VerifyAccountFragment : Fragment() {

    private var _binding: FragmentVerifyAccountBinding? = null
    private val binding get() = _binding!!

    private val authApi by lazy { ApiClient.service<AuthApiService>(requireContext()) }

    private val cells = mutableListOf<ItemOtpCellBinding>()
    private var timer: CountDownTimer? = null
    private var canResend = false

    private var identifier: String = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVerifyAccountBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        identifier = arguments?.getString(ARG_IDENTIFIER).orEmpty()
        val maskedTarget = arguments?.getString(ARG_MASKED_TARGET)
        val devOtp = arguments?.getString(ARG_DEV_OTP)

        if (!maskedTarget.isNullOrBlank()) {
            binding.tvMaskedContact.text = maskedTarget
        }
        if (!devOtp.isNullOrBlank()) {
            showCineMessage("Mã xác minh (dev): $devOtp", subtitle = "Có hiệu lực trong 5 phút")
        }

        buildOtpCells()
        updateCells("")

        // Gõ số vào ô ẩn, 6 ô hiển thị cập nhật theo
        binding.etOtp.doOnTextChanged { text, _, _, _ ->
            binding.tvOtpError.visibility = View.GONE
            updateCells(text?.toString().orEmpty())
        }
        binding.etOtp.setOnFocusChangeListener { _, _ ->
            updateCells(binding.etOtp.text.toString())
        }

        // Bấm vào vùng 6 ô thì mở bàn phím
        binding.otpContainer.setOnClickListener { focusOtp() }

        binding.btnBack.setOnClickListener { findNavController().popBackStack() }

        binding.tvResend.setOnClickListener {
            if (canResend) {
                resendOtp()
            }
        }

        binding.btnVerify.setOnClickListener {
            val code = binding.etOtp.text.toString().trim()
            if (code.length < OTP_LENGTH) {
                binding.tvOtpError.text = "Vui lòng nhập đủ 6 chữ số"
                binding.tvOtpError.visibility = View.VISIBLE
            } else {
                verifyOtpWithApi(code)
            }
        }

        startTimer()
        binding.etOtp.post { focusOtp() }
    }

    private fun resendOtp() {
        if (identifier.isBlank()) {
            showCineMessage("Thiếu thông tin tài khoản để gửi lại mã")
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = authApi.forgotPassword(ForgotPasswordRequest(taiKhoan = identifier))
                if (!isAdded || _binding == null) return@launch

                val body = response.body()
                if (response.isSuccessful && body?.success == true && body.data != null) {
                    binding.etOtp.setText("")
                    startTimer()
                    val devOtp = body.data.devOtpCode
                    if (!devOtp.isNullOrBlank()) {
                        showCineMessage("Đã gửi lại mã (dev): $devOtp")
                    } else {
                        showCineMessage("Đã gửi lại mã xác minh")
                    }
                } else {
                    showCineMessage(parseApiErrorMessage(response, "Không thể gửi lại mã xác minh."))
                }
            } catch (_: Exception) {
                if (isAdded && _binding != null) {
                    showCineMessage("Không kết nối được tới máy chủ.")
                }
            }
        }
    }

    private fun verifyOtpWithApi(code: String) {
        if (identifier.isBlank()) {
            showCineMessage("Thiếu thông tin tài khoản. Vui lòng quay lại bước trước.")
            return
        }

        setLoading(true)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = authApi.verifyOtp(
                    VerifyOtpRequest(
                        taiKhoan = identifier,
                        maCode = code,
                        mucDich = "RESET_PASSWORD"
                    )
                )
                if (!isAdded || _binding == null) return@launch

                val body = response.body()
                if (response.isSuccessful && body?.success == true && body.data?.verified == true) {
                    val args = Bundle().apply {
                        putString(ResetPasswordFragment.ARG_IDENTIFIER, identifier)
                        putString(ResetPasswordFragment.ARG_OTP_CODE, code)
                    }
                    findNavController().navigate(R.id.resetPasswordFragment, args)
                } else {
                    val errMsg = body?.message
                        ?: parseApiErrorMessage(response, "Mã xác minh không hợp lệ.")
                    binding.tvOtpError.text = errMsg
                    binding.tvOtpError.visibility = View.VISIBLE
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
        binding.btnVerify.isEnabled = !loading
        binding.btnVerify.text = if (loading) "Đang xác minh..." else "Xác minh"
    }

    // Tạo 6 ô hiển thị từ layout item_otp_cell
    private fun buildOtpCells() {
        repeat(OTP_LENGTH) {
            val cell = ItemOtpCellBinding.inflate(layoutInflater, binding.otpCells, false)
            binding.otpCells.addView(cell.root)
            cells.add(cell)
        }
    }

    private fun updateCells(code: String) {
        val activeIndex =
            if (binding.etOtp.hasFocus() && code.length < OTP_LENGTH) code.length else -1

        cells.forEachIndexed { index, cell ->
            cell.tvDigit.text = code.getOrNull(index)?.toString().orEmpty()
            cell.root.isSelected = index == activeIndex

            val dashColor =
                if (index < code.length || index == activeIndex) R.color.cinenow_primary
                else R.color.cinenow_outline_variant
            cell.vDash.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(requireContext(), dashColor))
        }
    }

    private fun focusOtp() {
        binding.etOtp.requestFocus()
        WindowCompat.getInsetsController(requireActivity().window, binding.etOtp)
            .show(WindowInsetsCompat.Type.ime())
    }

    private fun startTimer() {
        timer?.cancel()
        canResend = false
        binding.tvResend.alpha = 0.5f
        binding.tvTimer.visibility = View.VISIBLE

        timer = object : CountDownTimer(RESEND_SECONDS * 1000L, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val seconds = (millisUntilFinished / 1000).toInt()
                _binding?.tvTimer?.text =
                    String.format(Locale.getDefault(), "(%02d:%02d)", seconds / 60, seconds % 60)
            }

            override fun onFinish() {
                canResend = true
                _binding?.let {
                    it.tvResend.alpha = 1f
                    it.tvTimer.visibility = View.GONE
                }
            }
        }.start()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        timer?.cancel()
        cells.clear()
        _binding = null
    }

    companion object {
        const val ARG_IDENTIFIER = "identifier"
        const val ARG_MASKED_TARGET = "masked_target"
        const val ARG_DEV_OTP = "dev_otp"
        private const val OTP_LENGTH = 6
        private const val RESEND_SECONDS = 59
    }
}
