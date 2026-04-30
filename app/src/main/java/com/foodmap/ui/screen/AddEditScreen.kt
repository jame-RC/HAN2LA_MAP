package com.foodmap.ui.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.foodmap.data.entity.BeijingRegions
import com.foodmap.ui.component.RatingPicker
import com.foodmap.ui.viewmodel.FoodViewModel
import com.foodmap.util.CoordinateUtil
import com.foodmap.util.GeocodeUtil
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditScreen(
    viewModel: FoodViewModel,
    entryId: Long?,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEdit = entryId != null
    val currentEntry by viewModel.currentEntry.collectAsState()
    val pendingGeo by viewModel.pendingGeoInfo.collectAsState()
    val navigateBack by viewModel.navigateBack.collectAsState()

    var name by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var rating by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var latitude by remember { mutableStateOf(0.0) }
    var longitude by remember { mutableStateOf(0.0) }
    var hasLocation by remember { mutableStateOf(false) }
    var regionExpanded by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var isExtracting by remember { mutableStateOf(false) }
    var isGeocoding by remember { mutableStateOf(false) }

    // Load or reset
    LaunchedEffect(entryId) {
        if (entryId != null) {
            viewModel.loadEntry(entryId)
        } else {
            viewModel.clearCurrentEntry()
            // Reset all fields for new entry
            name = ""
            photoUri = null
            rating = ""
            region = ""
            address = ""
            note = ""
            latitude = 0.0
            longitude = 0.0
            hasLocation = false
            isExtracting = false
            isGeocoding = false
        }
    }

    LaunchedEffect(currentEntry) {
        currentEntry?.let {
            name = it.name
            photoUri = Uri.parse(it.photoPath)
            rating = it.rating
            region = it.region
            address = it.address
            note = it.note
            latitude = it.latitude
            longitude = it.longitude
            hasLocation = true
        }
    }

    // Handle geo info from photo → auto geocode
    LaunchedEffect(pendingGeo) {
        pendingGeo?.let { geo ->
            isExtracting = false
            if (geo.hasLocation) {
                // Convert WGS-84 (photo GPS) to GCJ-02 (AMap coordinate system)
                val (gcjLat, gcjLng) = CoordinateUtil.wgs84ToGcj02(geo.latitude, geo.longitude)
                latitude = gcjLat
                longitude = gcjLng
                hasLocation = true
                // Auto-detect region from GPS (use GCJ-02 for AMap geocoding)
                isGeocoding = true
                try {
                    val result = GeocodeUtil.reverseGeocode(gcjLat, gcjLng)
                    if (result != null && region.isBlank()) {
                        region = result.district
                        if (address.isBlank()) address = result.address
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                isGeocoding = false
            }
            viewModel.clearPendingGeo()
        }
    }

    LaunchedEffect(navigateBack) {
        if (navigateBack) {
            viewModel.onNavigateBackHandled()
            onNavigateBack()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            context.contentResolver.takePersistableUriPermission(it, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            photoUri = it
            isExtracting = true
            viewModel.onPhotoSelected(it)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "编辑美食" else "添加美食") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (isEdit) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "删除", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Photo section
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                    .clickable(enabled = !isEdit) { photoPicker.launch(arrayOf("image/*")) },
                contentAlignment = Alignment.Center
            ) {
                if (photoUri != null) {
                    Image(
                        painter = rememberAsyncImagePainter(photoUri),
                        contentDescription = "美食照片",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    if (isExtracting || isGeocoding) {
                        Box(
                            modifier = Modifier.fillMaxSize()
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator()
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    if (isGeocoding) "正在识别区域..." else "正在提取位置...",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "选择照片",
                            modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("从相册选择照片", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("自动提取GPS位置并识别区域", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                    }
                }
            }

            // Location info
            if (hasLocation) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
                        .padding(12.dp)
                ) {
                    Icon(Icons.Filled.MyLocation, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("已获取位置", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("%.6f, %.6f".format(latitude, longitude),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                }
            }

            // Name
            OutlinedTextField(
                value = name, onValueChange = { name = it },
                label = { Text("美食名称") }, placeholder = { Text("给这道美食起个名字") },
                modifier = Modifier.fillMaxWidth(), singleLine = true
            )

            // Rating
            RatingPicker(selectedRating = rating.ifEmpty { null }, onRatingSelected = { rating = it })

            // Region
            ExposedDropdownMenuBox(
                expanded = regionExpanded,
                onExpandedChange = { regionExpanded = it }
            ) {
                OutlinedTextField(
                    value = if (isGeocoding) "自动识别中..." else region,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("区域") },
                    placeholder = { Text(if (isGeocoding) "正在根据GPS识别..." else "选择区域") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = regionExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(expanded = regionExpanded, onDismissRequest = { regionExpanded = false }) {
                    BeijingRegions.districts.forEach { d ->
                        DropdownMenuItem(text = { Text(d) }, onClick = { region = d; regionExpanded = false })
                    }
                }
            }

            // Address
            OutlinedTextField(
                value = address, onValueChange = { address = it },
                label = { Text("地址") }, placeholder = { Text("GPS自动识别或手动输入") },
                modifier = Modifier.fillMaxWidth(), singleLine = true
            )

            // Note
            OutlinedTextField(
                value = note, onValueChange = { note = it },
                label = { Text("备注（可选）") }, placeholder = { Text("口味、特色、推荐菜...") },
                modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 4
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    if (isEdit && entryId != null) {
                        viewModel.updateEntry(entryId, name, rating, region, address, note)
                    } else {
                        viewModel.saveEntry(name, photoUri.toString(), latitude, longitude, rating, region, address, note)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = name.isNotBlank() && rating.isNotBlank() && region.isNotBlank() && (hasLocation || isEdit)
            ) {
                Text(if (isEdit) "保存修改" else "添加美食")
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDeleteDialog && currentEntry != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("删除这条记录？") },
            text = { Text("删除后无法恢复") },
            confirmButton = {
                TextButton(onClick = {
                    currentEntry?.let { viewModel.deleteEntry(it) }
                    showDeleteDialog = false; onNavigateBack()
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("取消") } }
        )
    }
}
