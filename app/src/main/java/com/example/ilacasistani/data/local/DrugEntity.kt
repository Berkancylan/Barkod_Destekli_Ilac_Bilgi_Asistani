package com.example.ilacasistani.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.ilacasistani.domain.model.RelatedDrug

@Entity(
    tableName = "ilaclar",
    indices = [Index(value = ["barcode"])]
)
data class DrugEntity(
    @PrimaryKey
    @ColumnInfo(name = "source_url")
    val sourceUrl: String,
    val name: String,
    val barcode: String,
    @ColumnInfo(name = "active_ingredient")
    val activeIngredient: String,
    val producer: String,
    val price: String,
    val prescription: String,
    val reimbursement: String,
    val form: String,
    @ColumnInfo(name = "atc_code")
    val atcCode: String,
    val purpose: String,
    val usage: String,
    val avoid: String,
    val warnings: String,
    @ColumnInfo(name = "side_effects")
    val sideEffects: String,
    val equivalents: List<RelatedDrug>,
    @ColumnInfo(name = "other_forms")
    val otherForms: List<RelatedDrug>,
    @ColumnInfo(name = "saved_at")
    val savedAt: Long
)
