package com.foodmap.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.foodmap.data.AppDatabase
import com.foodmap.data.entity.BeijingRegions
import com.foodmap.data.entity.FoodEntry
import com.foodmap.data.entity.Rating
import com.foodmap.data.repository.FoodRepository
import com.foodmap.util.ExifUtil
import com.foodmap.util.GeoInfo
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FoodViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: FoodRepository by lazy {
        FoodRepository(AppDatabase.getInstance(getApplication()).foodEntryDao())
    }

    // Filter state
    private val _selectedRegions = MutableStateFlow<Set<String>>(emptySet())
    val selectedRegions: StateFlow<Set<String>> = _selectedRegions.asStateFlow()

    private val _selectedRatings = MutableStateFlow<Set<String>>(emptySet())
    val selectedRatings: StateFlow<Set<String>> = _selectedRatings.asStateFlow()

    val isFilterActive: StateFlow<Boolean> = combine(
        _selectedRegions, _selectedRatings
    ) { regions, ratings ->
        regions.isNotEmpty() || ratings.isNotEmpty()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    @OptIn(ExperimentalCoroutinesApi::class)
    val entries: StateFlow<List<FoodEntry>> = combine(
        _selectedRegions, _selectedRatings
    ) { regions, ratings ->
        repository.filterBy(regions, ratings)
    }.flatMapLatest { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Current editing entry
    private val _currentEntry = MutableStateFlow<FoodEntry?>(null)
    val currentEntry: StateFlow<FoodEntry?> = _currentEntry.asStateFlow()

    // UI events
    private val _navigateBack = MutableStateFlow(false)
    val navigateBack: StateFlow<Boolean> = _navigateBack.asStateFlow()

    private val _pendingGeoInfo = MutableStateFlow<GeoInfo?>(null)
    val pendingGeoInfo: StateFlow<GeoInfo?> = _pendingGeoInfo.asStateFlow()

    fun onPhotoSelected(uri: Uri) {
        android.util.Log.d("FoodVM", "onPhotoSelected: uri=$uri")
        val geo = ExifUtil.extractGeo(getApplication(), uri)
        android.util.Log.d("FoodVM", "extractGeo result: hasLocation=${geo.hasLocation}, lat=${geo.latitude}, lon=${geo.longitude}")
        _pendingGeoInfo.value = geo
    }

    fun clearPendingGeo() {
        _pendingGeoInfo.value = null
    }

    fun saveEntry(
        name: String,
        photoPath: String,
        latitude: Double,
        longitude: Double,
        rating: String,
        region: String,
        address: String,
        note: String
    ) {
        viewModelScope.launch {
            val entry = FoodEntry(
                name = name,
                photoPath = photoPath,
                latitude = latitude,
                longitude = longitude,
                rating = rating,
                region = region,
                address = address,
                note = note
            )
            repository.insert(entry)
            _navigateBack.value = true
        }
    }

    fun updateEntry(
        id: Long,
        name: String,
        rating: String,
        region: String,
        address: String,
        note: String
    ) {
        viewModelScope.launch {
            val existing = repository.getById(id) ?: return@launch
            repository.update(
                existing.copy(
                    name = name,
                    rating = rating,
                    region = region,
                    address = address,
                    note = note
                )
            )
            _navigateBack.value = true
        }
    }

    fun loadEntry(id: Long) {
        viewModelScope.launch {
            _currentEntry.value = repository.getById(id)
        }
    }

    fun clearCurrentEntry() {
        _currentEntry.value = null
    }

    fun deleteEntry(entry: FoodEntry) {
        viewModelScope.launch {
            repository.delete(entry)
        }
    }

    fun onNavigateBackHandled() {
        _navigateBack.value = false
    }

    fun toggleRegion(region: String) {
        _selectedRegions.value = _selectedRegions.value.toggleItem(region)
    }

    fun toggleRating(rating: String) {
        _selectedRatings.value = _selectedRatings.value.toggleItem(rating)
    }

    fun clearFilters() {
        _selectedRegions.value = emptySet()
        _selectedRatings.value = emptySet()
    }

    val allRegions = BeijingRegions.districts
    val allRatings = Rating.all

    private fun <T> Set<T>.toggleItem(item: T): Set<T> {
        return if (item in this) this - item else this + item
    }
}
