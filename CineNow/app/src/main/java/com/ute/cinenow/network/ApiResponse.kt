package com.ute.cinenow.network

import com.google.gson.Gson
import retrofit2.Response

/**
 * Vỏ phản hồi chuẩn khớp với ApiResponse<T> của CineNow.WebAPI.
 */
data class ApiResponse<T>(
    val success: Boolean,
    val message: String,
    val data: T?,
    val errors: Any? = null
)

private val sharedErrorGson = Gson()

fun parseApiErrorMessage(response: Response<*>, fallback: String): String {
    val raw = try {
        response.errorBody()?.string()
    } catch (_: Exception) {
        null
    }
    if (raw.isNullOrBlank()) return fallback

    return try {
        val parsed = sharedErrorGson.fromJson(raw, ApiResponse::class.java)
        parsed?.message?.takeIf { it.isNotBlank() } ?: fallback
    } catch (_: Exception) {
        fallback
    }
}
