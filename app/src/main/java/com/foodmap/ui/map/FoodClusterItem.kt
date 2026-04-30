package com.foodmap.ui.map

import com.amap.api.maps.model.LatLng

data class FoodClusterItem(
    val entryId: Long,
    val entryName: String,
    val entryRating: String,
    val photoPath: String,
    override val position: LatLng
) : ClusterItem {

    override val title: String get() = entryName
    override val snippet: String get() = entryId.toString()
}
