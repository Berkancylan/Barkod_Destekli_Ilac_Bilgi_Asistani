package com.example.ilacasistani

import com.example.ilacasistani.data.local.DrugDao
import com.example.ilacasistani.data.local.DrugEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class MemoryDrugDao : DrugDao {
    private val items = MutableStateFlow<List<DrugEntity>>(emptyList())

    override fun observe(): Flow<List<DrugEntity>> = items.asStateFlow()

    override suspend fun all(): List<DrugEntity> = items.value

    override suspend fun upsert(entity: DrugEntity): Long {
        items.update { current -> listOf(entity) + current.filterNot { it.sourceUrl == entity.sourceUrl } }
        return 1
    }

    override suspend fun deleteSame(sourceUrl: String, barcode: String): Int {
        var removed = 0
        items.update { current ->
            val next = current.filterNot { it.sourceUrl == sourceUrl || (barcode.isNotBlank() && it.barcode == barcode) }
            removed = current.size - next.size
            next
        }
        return removed
    }

    override suspend fun trim(): Int {
        var removed = 0
        items.update { current ->
            val next = current.sortedByDescending { it.savedAt }.take(30)
            removed = current.size - next.size
            next
        }
        return removed
    }

    override suspend fun clear(): Int {
        val size = items.value.size
        items.value = emptyList()
        return size
    }
}
