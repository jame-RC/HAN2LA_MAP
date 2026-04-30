package com.foodmap.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "food_entries")
data class FoodEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val photoPath: String,
    val latitude: Double,
    val longitude: Double,
    val rating: String, // "夯", "顶级", "人上人", "NPC", "拉完了"
    val region: String,
    val address: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

object Rating {
    const val HANG = "夯"
    const val TOP = "顶级"
    const val REN_SHANG_REN = "人上人"
    const val NPC = "NPC"
    const val LA_WAN_LE = "拉完了"

    val all = listOf(HANG, TOP, REN_SHANG_REN, NPC, LA_WAN_LE)

    val displayOrder = listOf(HANG, TOP, REN_SHANG_REN, NPC, LA_WAN_LE)
}

object BeijingRegions {
    val districts = listOf(
        "东城区", "西城区", "朝阳区", "海淀区",
        "丰台区", "石景山区", "通州区", "大兴区",
        "房山区", "门头沟区", "昌平区", "顺义区",
        "平谷区", "怀柔区", "密云区", "延庆区"
    )
}
