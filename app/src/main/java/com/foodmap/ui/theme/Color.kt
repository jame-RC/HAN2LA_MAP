package com.foodmap.ui.theme

import androidx.compose.ui.graphics.Color

// Rating colors
val RatingHang = Color(0xFFD32F2F)        // Deep red - best
val RatingTop = Color(0xFFFF6F00)          // Orange
val RatingRenShangRen = Color(0xFFFFC107)  // Amber
val RatingNpc = Color(0xFF78909C)          // Blue grey
val RatingLaWanLe = Color(0xFF795548)      // Brown - worst

// App colors
val Primary = Color(0xFFE65100)            // Deep orange
val OnPrimary = Color(0xFFFFFFFF)
val Surface = Color(0xFFFFFBF5)
val Background = Color(0xFFFEFAF5)
val OnSurface = Color(0xFF1C1B1F)

fun ratingColor(rating: String): Color = when (rating) {
    "夯" -> RatingHang
    "顶级" -> RatingTop
    "人上人" -> RatingRenShangRen
    "NPC" -> RatingNpc
    "拉完了" -> RatingLaWanLe
    else -> Color.Gray
}
