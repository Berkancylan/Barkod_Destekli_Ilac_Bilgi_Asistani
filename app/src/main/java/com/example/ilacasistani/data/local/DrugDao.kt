package com.example.ilacasistani.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DrugDao {
    // Liste değişince ekranı kendiliğinden günceller.
    @Query("SELECT * FROM ilaclar ORDER BY saved_at DESC")
    fun observe(): Flow<List<DrugEntity>>

    // Barkodla kayıt ararken bir kerelik okuma için.
    @Query("SELECT * FROM ilaclar ORDER BY saved_at DESC")
    suspend fun all(): List<DrugEntity>

    // Aynı adres varsa üzerine yazar.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DrugEntity): Long

    // Aynı kutu hem adıyla hem barkoduyla durmasın diye eski satırı siler.
    @Query("DELETE FROM ilaclar WHERE source_url = :sourceUrl OR (:barcode != '' AND barcode = :barcode)")
    suspend fun deleteSame(sourceUrl: String, barcode: String): Int

    @Query(
        "DELETE FROM ilaclar WHERE source_url NOT IN (SELECT source_url FROM (SELECT source_url FROM ilaclar ORDER BY saved_at DESC LIMIT 30))"
    )
    // En fazla 30 ilaç kalsın; eskiler düşer.
    suspend fun trim(): Int

    // Tüm geçmişi boşaltır.
    @Query("DELETE FROM ilaclar")
    suspend fun clear(): Int
}
