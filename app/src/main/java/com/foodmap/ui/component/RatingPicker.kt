package com.foodmap.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.SentimentDissatisfied
import androidx.compose.material.icons.filled.SentimentNeutral
import androidx.compose.material.icons.filled.SentimentSatisfied
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class RatingOption(
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val description: String
)

val ratingOptions = mapOf(
    "夯" to RatingOption("夯", Icons.Filled.Favorite, Color(0xFFD32F2F), "无与伦比"),
    "顶级" to RatingOption("顶级", Icons.Filled.Star, Color(0xFFFF6F00), "非常好吃"),
    "人上人" to RatingOption("人上人", Icons.Filled.SentimentSatisfied, Color(0xFFFFC107), "好吃"),
    "NPC" to RatingOption("NPC", Icons.Filled.SentimentNeutral, Color(0xFF78909C), "一般般"),
    "拉完了" to RatingOption("拉完了", Icons.Filled.SentimentDissatisfied, Color(0xFF795548), "踩雷了")
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RatingPicker(
    selectedRating: String?,
    onRatingSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = "评价",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ratingOptions.forEach { (key, option) ->
                FilterChip(
                    selected = selectedRating == key,
                    onClick = { onRatingSelected(key) },
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = option.label,
                                tint = if (selectedRating == key) option.color else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(
                                text = option.label,
                                fontWeight = if (selectedRating == key) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                )
            }
        }
    }
}
