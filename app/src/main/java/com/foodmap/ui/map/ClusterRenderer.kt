package com.foodmap.ui.map

import android.graphics.Bitmap

data class RenderedMarker(val bitmap: Bitmap, val anchorX: Float = 0.5f, val anchorY: Float = 1.0f)

interface ClusterRenderer<T : ClusterItem> {
    fun getClusterBitmap(clusterSize: Int): Bitmap
    fun getClusterItemBitmap(item: T): RenderedMarker
}
