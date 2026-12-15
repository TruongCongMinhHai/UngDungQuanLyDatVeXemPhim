package com.ute.cinenow.ui.home

import com.ute.cinenow.R

data class CineMatchMovie(
    val title: String,
    val description: String,
    val matchPercent: Int,
    val rating: String,
    val duration: String,
    val format: String,
    val price: String,
    val ageRating: String,
    val highlighted: Boolean,
    val posterRes: Int = R.drawable.bg_poster_placeholder,
    val movieId: Int = 0
)

data class HotMovie(
    val title: String,
    val genre: String,
    val duration: String,
    val rating: String,
    val ageRating: String,
    val posterRes: Int = R.drawable.bg_poster_placeholder,
    val movieId: Int = 0
)

data class UpcomingMovie(
    val title: String,
    val genre: String,
    val releaseDate: String,
    val posterRes: Int = R.drawable.bg_poster_placeholder,
    val movieId: Int = 0
)

fun resolveHomePosterRes(title: String, posterPath: String? = null): Int {
    val cleanTitle = title.trim().lowercase()
    val key = "${posterPath.orEmpty()} $cleanTitle".lowercase()
    return when {
        key.contains("hanh_tinh_cat") || key.contains("hành tinh cát") || key.contains("dune") ->
            R.drawable.poster_hanh_tinh_cat_2
        key.contains("lat_mat_8") || key.contains("lật mặt 8") ->
            R.drawable.poster_lat_mat_8
        key.contains("avatar") || key.contains("lửa và tro tàn") ->
            R.drawable.poster_avatar_lua_va_tro_tan
        key.contains("deadpool") ->
            R.drawable.poster_deadpool_wolverine
        key.contains("manh_ghep") || key.contains("mảnh ghép") || key.contains("inside out") ->
            R.drawable.poster_nhung_manh_ghep_cam_xuc
        key.contains("gia_tai") || key.contains("gia tài") ->
            R.drawable.poster_gia_tai_cua_ngoai
        key.contains("poster_mai") || cleanTitle == "mai" || cleanTitle.startsWith("mai:") || cleanTitle.startsWith("mai ") ->
            R.drawable.poster_mai
        key.contains("oppenheimer") ->
            R.drawable.poster_oppenheimer
        key.contains("ke_trom") || key.contains("kẻ trộm") || key.contains("giấc mơ") || key.contains("inception") ->
            R.drawable.poster_ke_trom_giac_mo
        key.contains("tham_hiem") || key.contains("thám hiểm") || key.contains("vũ trụ") || key.contains("interstellar") ->
            R.drawable.poster_tham_hiem_vu_tru
        key.contains("vung_dat") || key.contains("vùng đất") || key.contains("linh hồn") || key.contains("spirited") ->
            R.drawable.poster_vung_dat_linh_hon
        else -> R.drawable.bg_poster_placeholder
    }
}