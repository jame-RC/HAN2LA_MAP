package com.foodmap.data.repository

import com.foodmap.data.dao.FoodEntryDao
import com.foodmap.data.entity.BeijingRegions
import com.foodmap.data.entity.FoodEntry
import com.foodmap.data.entity.Rating
import kotlinx.coroutines.flow.Flow

class FoodRepository(private val dao: FoodEntryDao) {
    val allEntries: Flow<List<FoodEntry>> = dao.getAll()

    suspend fun getById(id: Long): FoodEntry? = dao.getById(id)

    suspend fun insert(entry: FoodEntry): Long = dao.insert(entry)

    suspend fun update(entry: FoodEntry) = dao.update(entry)

    suspend fun delete(entry: FoodEntry) = dao.delete(entry)

    fun filterBy(regions: Set<String>, ratings: Set<String>): Flow<List<FoodEntry>> {
        val r = if (regions.isEmpty()) BeijingRegions.districts else regions.toList()
        val g = if (ratings.isEmpty()) Rating.all else ratings.toList()
        return dao.filter(r, g)
    }
}
