package com.foodmap.ui.screen

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.compose.rememberAsyncImagePainter
import com.amap.api.maps.AMap
import com.amap.api.maps.CameraUpdateFactory
import com.amap.api.maps.model.LatLng
import com.amap.api.maps.model.LatLngBounds
import com.foodmap.data.entity.FoodEntry
import com.foodmap.ui.component.FilterSheet
import com.foodmap.ui.component.ratingOptions
import com.foodmap.ui.map.ClusterManager
import com.foodmap.ui.map.FoodClusterItem
import com.foodmap.ui.map.FoodClusterRenderer
import com.foodmap.ui.theme.ratingColor
import com.foodmap.ui.viewmodel.FoodViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    viewModel: FoodViewModel,
    onAddClick: () -> Unit,
    onEntryClick: (Long) -> Unit
) {
    val entries by viewModel.entries.collectAsState()
    val selectedRegions by viewModel.selectedRegions.collectAsState()
    val selectedRatings by viewModel.selectedRatings.collectAsState()
    var showFilter by remember { mutableStateOf(false) }
    var showMap by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val bottomSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current

    Box(modifier = Modifier.fillMaxSize()) {

        if (showMap) {
            var mapViewRef by remember { mutableStateOf<com.amap.api.maps.MapView?>(null) }
            var currentZoom by remember { mutableStateOf(15f) }
            var cameraInitialized by remember { mutableStateOf(false) }
            var lastEntryCount by remember { mutableStateOf(0) }
            var clusterManagerRef by remember { mutableStateOf<ClusterManager<FoodClusterItem>?>(null) }
            var rendererRef by remember { mutableStateOf<FoodClusterRenderer?>(null) }

            mapViewRef?.let { mv ->
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> mv.onResume()
                            Lifecycle.Event.ON_PAUSE -> mv.onPause()
                            Lifecycle.Event.ON_DESTROY -> mv.onDestroy()
                            else -> {}
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    mv.onResume()
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        mv.onPause()
                        mv.onDestroy()
                    }
                }
            }

            AndroidView(
                factory = { ctx ->
                    com.amap.api.maps.MapView(ctx).apply {
                        onCreate(null)
                        mapViewRef = this
                        map?.apply {
                            uiSettings.isZoomControlsEnabled = false
                            uiSettings.isScaleControlsEnabled = false
                            showMapText(false)

                            val renderer = FoodClusterRenderer(ctx, 15f)
                            rendererRef = renderer
                            val cm = ClusterManager(this, renderer)
                            cm.onClusterItemClick = { item ->
                                onEntryClick(item.entryId)
                                true
                            }
                            cm.onClusterClick = { cluster ->
                                val builder = LatLngBounds.Builder()
                                cluster.items.forEach { builder.include(it.position) }
                                animateCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 80))
                            }
                            clusterManagerRef = cm

                            setOnMarkerClickListener { marker ->
                                cm.onMarkerClick(marker)
                            }

                            setOnCameraChangeListener(object : AMap.OnCameraChangeListener {
                                override fun onCameraChange(focus: com.amap.api.maps.model.CameraPosition?) {}
                                override fun onCameraChangeFinish(focus: com.amap.api.maps.model.CameraPosition?) {
                                    focus?.zoom?.let { newZoom ->
                                        currentZoom = newZoom
                                        renderer.updateZoom(newZoom)
                                        cm.recalculate()
                                    }
                                }
                            })
                        }
                    }
                },
                update = { mapView ->
                    val aMap = mapView.map ?: return@AndroidView
                    val cm = clusterManagerRef ?: return@AndroidView

                    if (entries.isNotEmpty()) {
                        val clusterItems = entries.map { entry ->
                            FoodClusterItem(
                                entryId = entry.id,
                                entryName = entry.name,
                                entryRating = entry.rating,
                                photoPath = entry.photoPath,
                                position = LatLng(entry.latitude, entry.longitude)
                            )
                        }
                        cm.setItems(clusterItems)

                        val needFit = !cameraInitialized || entries.size != lastEntryCount
                        if (needFit) {
                            val builder = LatLngBounds.Builder()
                            entries.forEach { builder.include(LatLng(it.latitude, it.longitude)) }
                            aMap.moveCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 80))
                            cameraInitialized = true
                            lastEntryCount = entries.size
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // === List View ===
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 80.dp, start = 12.dp, end = 12.dp, top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (entries.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                            Text("还没有美食记录\n点击右下角 + 添加", style = MaterialTheme.typography.bodyLarge, color = Color.Gray)
                        }
                    }
                }
                items(entries) { entry -> FoodCard(entry, { onEntryClick(entry.id) }) }
            }
        }

        // === Bottom bar ===
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter),
            shadowElevation = 8.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (entries.isEmpty()) "美食地图" else "${entries.size} 家美食",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showMap = !showMap }) {
                    Icon(
                        if (showMap) Icons.Filled.FormatListBulleted else Icons.Filled.Map,
                        contentDescription = if (showMap) "列表" else "地图",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = { showFilter = true }) {
                    Icon(
                        Icons.Filled.FilterList,
                        contentDescription = "筛选",
                        tint = if (viewModel.isFilterActive.collectAsState().value)
                            MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // === FAB ===
        FloatingActionButton(
            onClick = onAddClick,
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp).padding(bottom = 56.dp),
            containerColor = MaterialTheme.colorScheme.primary
        ) {
            Icon(Icons.Filled.Add, contentDescription = "添加", tint = MaterialTheme.colorScheme.onPrimary)
        }
    }

    if (showFilter) {
        FilterSheet(
            sheetState = bottomSheetState,
            allRegions = viewModel.allRegions,
            allRatings = viewModel.allRatings,
            selectedRegions = selectedRegions,
            selectedRatings = selectedRatings,
            onToggleRegion = viewModel::toggleRegion,
            onToggleRating = viewModel::toggleRating,
            onClearFilters = viewModel::clearFilters,
            onDismiss = { scope.launch { bottomSheetState.hide() }; showFilter = false }
        )
    }
}

@Composable
private fun FoodCard(entry: FoodEntry, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = rememberAsyncImagePainter(Uri.parse(entry.photoPath)),
                contentDescription = null,
                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val opt = ratingOptions[entry.rating]
                    if (opt != null) {
                        Icon(opt.icon, null, tint = ratingColor(entry.rating), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(entry.rating, style = MaterialTheme.typography.bodySmall,
                            color = ratingColor(entry.rating), fontWeight = FontWeight.Medium)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(entry.region, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }
                if (entry.note.isNotEmpty()) {
                    Text(entry.note, style = MaterialTheme.typography.bodySmall, color = Color.Gray,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
