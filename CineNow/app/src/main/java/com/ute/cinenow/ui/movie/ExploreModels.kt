package com.ute.cinenow.ui.movie

import com.ute.cinenow.R

enum class MovieStatus { NOW, SOON }

data class ExploreMovie(
    val title: String,
    val genres: List<String>,
    val durationMin: Int,
    val rating: Double,
    val ageRating: String,
    val formats: List<String>,
    val status: MovieStatus,
    val posterRes: Int = R.drawable.bg_poster_placeholder,
    val movieId: Int = 0,
    val originalTitle: String = ""
)