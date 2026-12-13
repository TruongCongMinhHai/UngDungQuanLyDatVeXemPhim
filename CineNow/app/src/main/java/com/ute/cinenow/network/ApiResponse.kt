package com.ute.cinenow.network

/**
 * Vỏ phản hồi chuẩn khớp với ApiResponse<T> của CineNow.WebAPI.
 */
data class ApiResponse<T>(
    val success: Boolean,
    val message: String,
    val data: T?,
    val errors: Any? = null
)
