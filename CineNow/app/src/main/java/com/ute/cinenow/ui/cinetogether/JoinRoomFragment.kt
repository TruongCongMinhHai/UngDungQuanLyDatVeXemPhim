package com.ute.cinenow.ui.cinetogether

import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.ute.cinenow.R
import com.ute.cinenow.databinding.FragmentJoinRoomBinding
import com.ute.cinenow.network.ApiClient
import com.ute.cinenow.network.CineTogetherApiService
import com.ute.cinenow.network.JoinRoomRequest
import com.ute.cinenow.network.TokenManager
import com.ute.cinenow.utils.showCineMessage
import kotlinx.coroutines.launch

class JoinRoomFragment : Fragment() {

    private var _binding: FragmentJoinRoomBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentJoinRoomBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupActions()
    }

    private fun setupActions() {
        binding.header.onBackClick = {
            if (!findNavController().popBackStack()) {
                findNavController().navigate(R.id.cineTogetherFragment)
            }
        }

        binding.etPinCode.doOnTextChanged { _, _, _, _ ->
            binding.tilPinCode.error = null
        }

        binding.btnPastePin.setOnClickListener {
            it.animatePress {
                val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clipData = clipboard.primaryClip
                if (clipData != null && clipData.itemCount > 0) {
                    val pastedText = clipData.getItemAt(0).text?.toString()?.trim().orEmpty()
                    if (pastedText.isNotEmpty()) {
                        binding.etPinCode.setText(pastedText)
                        showCineMessage("Đã dán mã PIN từ bộ nhớ tạm")
                    } else {
                        showCineMessage("Bộ nhớ tạm đang trống")
                    }
                } else {
                    showCineMessage("Bộ nhớ tạm đang trống")
                }
            }
        }

        binding.cardSuggestedRoom.setOnClickListener {
            it.animatePress {
                binding.etPinCode.setText("CT8821")
                showCineMessage("Đã điền mã phòng gợi ý")
            }
        }

        binding.btnSubmitJoinRoom.setOnClickListener {
            it.animatePress {
                submitJoinRoom()
            }
        }

        binding.btnGoCreateRoom.setOnClickListener {
            it.animatePress {
                findNavController().navigate(R.id.createRoomFragment)
            }
        }

        binding.btnCancel.setOnClickListener {
            it.animatePress {
                findNavController().popBackStack()
            }
        }
    }

    private fun submitJoinRoom() {
        val rawInput = binding.etPinCode.text?.toString()?.trim().orEmpty()
        if (rawInput.isEmpty()) {
            binding.tilPinCode.error = "Vui lòng nhập mã PIN phòng"
            return
        }

        val tokenManager = TokenManager(requireContext())
        if (!tokenManager.isLoggedIn()) {
            val formattedPin = if (rawInput.startsWith("CT", ignoreCase = true) || rawInput.startsWith("#")) {
                rawInput
            } else {
                "CT-$rawInput"
            }
            showCineMessage("Tham gia phòng $formattedPin thành công!")
            findNavController().navigate(R.id.votingRoomFragment)
            return
        }

        val cleanPin = rawInput.replace(" ", "").removePrefix("#").uppercase()
        binding.btnSubmitJoinRoom.isEnabled = false

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = ApiClient.service<CineTogetherApiService>(requireContext())
                val response = service.joinRoom(JoinRoomRequest(maPinPhong = cleanPin))

                if (_binding == null) return@launch
                binding.btnSubmitJoinRoom.isEnabled = true

                val body = response.body()
                if (response.isSuccessful && body?.success == true && body.data != null) {
                    val room = body.data
                    showCineMessage(body.message.ifBlank { "Tham gia phòng ${room.maPinPhong} thành công!" })
                    findNavController().navigate(
                        R.id.votingRoomFragment,
                        bundleOf("room_id" to room.maPhongXemChung)
                    )
                } else {
                    val errorMsg = extractCineErrorMessage(response.errorBody()?.string())
                        ?: body?.message
                        ?: "Không thể tham gia phòng (${response.code()})"
                    binding.tilPinCode.error = errorMsg
                    showCineMessage(errorMsg)
                }
            } catch (ex: Exception) {
                if (_binding != null) {
                    binding.btnSubmitJoinRoom.isEnabled = true
                    showCineMessage("Lỗi kết nối máy chủ: ${ex.localizedMessage ?: "Không rõ"}")
                }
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