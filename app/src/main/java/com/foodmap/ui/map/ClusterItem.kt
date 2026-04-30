package com.foodmap.ui.map

import com.amap.api.maps.model.LatLng

interface ClusterItem {
    val position: LatLng
    val title: String
    val snippet: String
}
