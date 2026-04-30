package com.foodmap.ui.map

import com.amap.api.maps.AMap
import com.amap.api.maps.Projection
import com.amap.api.maps.model.BitmapDescriptorFactory
import com.amap.api.maps.model.LatLng
import com.amap.api.maps.model.LatLngBounds
import com.amap.api.maps.model.Marker
import com.amap.api.maps.model.MarkerOptions
import android.graphics.Point
import kotlin.math.pow

data class Cluster<T : ClusterItem>(
    val items: List<T>,
    val position: LatLng
)

class ClusterManager<T : ClusterItem>(
    private val aMap: AMap,
    private val renderer: ClusterRenderer<T>,
    private val clusterSize: Int = 80
) {
    private var items: List<T> = emptyList()
    private var markers: List<Marker> = emptyList()
    var onClusterClick: ((Cluster<T>) -> Unit)? = null
    var onClusterItemClick: ((T) -> Boolean)? = null

    fun setItems(newItems: List<T>) {
        items = newItems
        recalculate()
    }

    fun clearItems() {
        items = emptyList()
        markers.forEach { it.remove() }
        markers = emptyList()
    }

    fun recalculate() {
        markers.forEach { it.remove() }
        markers = emptyList()

        if (items.isEmpty()) return

        val zoom = aMap.cameraPosition.zoom
        val projection = aMap.projection
        val clusters = performClustering(items, zoom, projection)

        val newMarkers = mutableListOf<Marker>()
        for (cluster in clusters) {
            if (cluster.items.size == 1) {
                val item = cluster.items[0]
                val rendered = renderer.getClusterItemBitmap(item)
                val desc = BitmapDescriptorFactory.fromBitmap(rendered.bitmap)
                val marker = aMap.addMarker(
                    MarkerOptions()
                        .position(item.position)
                        .icon(desc)
                        .anchor(rendered.anchorX, rendered.anchorY)
                        .infoWindowEnable(false)
                )
                marker?.let { m ->
                    m.setObject(item)
                    newMarkers.add(m)
                }
            } else {
                val bitmap = renderer.getClusterBitmap(cluster.items.size)
                val desc = BitmapDescriptorFactory.fromBitmap(bitmap)
                val marker = aMap.addMarker(
                    MarkerOptions()
                        .position(cluster.position)
                        .icon(desc)
                        .anchor(0.5f, 0.5f)
                        .infoWindowEnable(false)
                )
                marker?.let { m ->
                    m.setObject(cluster)
                    newMarkers.add(m)
                }
            }
        }
        markers = newMarkers
    }

    fun onMarkerClick(marker: Marker): Boolean {
        val obj = marker.getObject()
        if (obj is Cluster<*>) {
            @Suppress("UNCHECKED_CAST")
            onClusterClick?.invoke(obj as Cluster<T>)
            return true
        }
        if (obj is ClusterItem) {
            @Suppress("UNCHECKED_CAST")
            return onClusterItemClick?.invoke(obj as T) ?: false
        }
        return false
    }

    private fun performClustering(items: List<T>, zoom: Float, projection: Projection): List<Cluster<T>> {
        if (items.isEmpty()) return emptyList()

        // Grid cell size in pixels — smaller = more zoom required before clustering
        val cellPx = (clusterSize * 0.5 * 2.0.pow((17.0 - zoom).coerceIn(0.0, 5.0))).toInt().coerceIn(30, 200)

        // Group items into grid cells
        data class CellKey(val x: Int, val y: Int)
        val cells = mutableMapOf<CellKey, MutableList<T>>()

        for (item in items) {
            val screenPoint: Point = projection.toScreenLocation(item.position)
            val cx = screenPoint.x / cellPx
            val cy = screenPoint.y / cellPx
            cells.getOrPut(CellKey(cx, cy)) { mutableListOf() }.add(item)
        }

        return cells.values.map { cellItems ->
            // Cluster center = average of all item positions
            var latSum = 0.0
            var lngSum = 0.0
            for (item in cellItems) {
                latSum += item.position.latitude
                lngSum += item.position.longitude
            }
            val center = LatLng(latSum / cellItems.size, lngSum / cellItems.size)
            Cluster(cellItems, center)
        }
    }

    // Store arbitrary objects on markers using a map
    private val markerObjectMap = mutableMapOf<Marker, Any>()

    private fun Marker.setObject(obj: Any) { markerObjectMap[this] = obj }
    private fun Marker.getObject(): Any? = markerObjectMap[this]

    // Clean up marker map when markers are removed
    private fun cleanupMarkerMap() {
        val iter = markerObjectMap.iterator()
        while (iter.hasNext()) {
            if (iter.next().key.isRemoved) iter.remove()
        }
    }
}
