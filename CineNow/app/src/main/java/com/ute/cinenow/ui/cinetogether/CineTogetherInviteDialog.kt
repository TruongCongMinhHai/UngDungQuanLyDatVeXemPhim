package com.ute.cinenow.ui.cinetogether

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doOnTextChanged
import com.ute.cinenow.network.InvitableFriendDto

internal fun showMultiInviteFriendsDialog(
    context: Context,
    roomCode: String,
    friends: List<InvitableFriendDto>,
    onSendInvites: (selectedIds: List<Int>) -> Unit,
    onShareCode: () -> Unit
) {
    if (friends.isEmpty()) {
        AlertDialog.Builder(context)
            .setTitle("Mời bạn bè CineConnect")
            .setMessage("Bạn chưa có bạn bè nào trên CineConnect. Bạn có thể chia sẻ mã phòng $roomCode để bạn bè nhập trực tiếp.")
            .setPositiveButton("Sao chép mã phòng") { _, _ -> onShareCode() }
            .setNegativeButton("Đóng", null)
            .show()
        return
    }

    val density = context.resources.displayMetrics.density
    fun dp(v: Int) = (v * density).toInt()

    val selectedIds = linkedSetOf<Int>()

    val root = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(12), dp(18), dp(6))
    }

    val searchInput = EditText(context).apply {
        hint = "Tìm bạn bè theo tên hoặc email..."
        textSize = 14f
        setSingleLine(true)
        setPadding(dp(10), dp(10), dp(10), dp(10))
    }

    val selectedCounter = TextView(context).apply {
        text = "Đã chọn: 0 bạn bè"
        textSize = 12f
        setTextColor(Color.parseColor("#4F46E5"))
        setTypeface(null, Typeface.BOLD)
        setPadding(0, dp(6), 0, dp(8))
    }

    val scroll = ScrollView(context).apply {
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(260)
        )
    }

    val listLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
    }
    scroll.addView(listLayout)

    fun renderFiltered(query: String) {
        listLayout.removeAllViews()
        val kw = query.trim().lowercase()
        val filtered = if (kw.isEmpty()) {
            friends
        } else {
            friends.filter {
                it.hoTen.lowercase().contains(kw) || it.email.lowercase().contains(kw)
            }
        }

        if (filtered.isEmpty()) {
            listLayout.addView(TextView(context).apply {
                text = "Không tìm thấy bạn bè phù hợp."
                textSize = 13f
                setTextColor(Color.parseColor("#64748B"))
                setPadding(0, dp(16), 0, dp(16))
            })
            return
        }

        filtered.forEach { friend ->
            val canSelect = !friend.daLaThanhVien && !friend.daGuiLoiMoiDangCho
            val statusSuffix = when {
                friend.daLaThanhVien -> " (Đã tham gia)"
                friend.daGuiLoiMoiDangCho -> " (Đang chờ phản hồi)"
                else -> ""
            }
            val cb = CheckBox(context).apply {
                text = "${friend.hoTen}$statusSuffix\n${friend.email}"
                textSize = 13.5f
                isEnabled = canSelect
                isChecked = selectedIds.contains(friend.maNguoiDung)
                setPadding(dp(6), dp(8), dp(6), dp(8))
                setTextColor(if (canSelect) Color.parseColor("#0F172A") else Color.parseColor("#94A3B8"))
                setOnCheckedChangeListener { _, checked ->
                    if (checked) selectedIds.add(friend.maNguoiDung)
                    else selectedIds.remove(friend.maNguoiDung)
                    selectedCounter.text = "Đã chọn: ${selectedIds.size} bạn bè"
                }
            }
            listLayout.addView(cb)
        }
    }

    searchInput.doOnTextChanged { text, _, _, _ ->
        renderFiltered(text?.toString().orEmpty())
    }

    renderFiltered("")

    root.addView(searchInput)
    root.addView(selectedCounter)
    root.addView(scroll)

    val dialog = AlertDialog.Builder(context)
        .setTitle("Mời bạn bè CineConnect")
        .setView(root)
        .setPositiveButton("Gửi lời mời", null)
        .setNeutralButton("Sao chép mã") { _, _ -> onShareCode() }
        .setNegativeButton("Đóng", null)
        .create()

    dialog.setOnShowListener {
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            if (selectedIds.isEmpty()) {
                selectedCounter.text = "Vui lòng chọn ít nhất 1 bạn bè để gửi lời mời!"
                selectedCounter.setTextColor(Color.parseColor("#DC2626"))
                return@setOnClickListener
            }
            dialog.dismiss()
            onSendInvites(selectedIds.toList())
        }
    }

    dialog.show()
}