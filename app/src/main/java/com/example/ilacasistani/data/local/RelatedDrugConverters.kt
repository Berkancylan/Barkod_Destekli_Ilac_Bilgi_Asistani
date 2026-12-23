package com.example.ilacasistani.data.local

import androidx.room.TypeConverter
import com.example.ilacasistani.domain.model.RelatedDrug
import com.example.ilacasistani.domain.model.pricedAlternatives
import org.json.JSONArray
import org.json.JSONObject

class RelatedDrugConverters {
    // SQLite liste tutmadığı için muadilleri tek bir JSON metnine çeviriyoruz.
    @TypeConverter
    fun fromRelated(items: List<RelatedDrug>): String =
        JSONArray().apply {
            items.forEach { put(JSONObject().put("title", it.title).put("url", it.url).put("note", it.note)) }
        }.toString()

    // Kolondaki metni muadil listesine geri çevirir; fiyatsızları atar.
    @TypeConverter
    fun toRelated(raw: String): List<RelatedDrug> {
        if (raw.isBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).asSequence().map { index ->
                val item = array.getJSONObject(index)
                RelatedDrug(item.optString("title"), item.optString("url"), item.optString("note"))
            }.pricedAlternatives()
        } catch (_: Exception) {
            emptyList()
        }
    }
}
