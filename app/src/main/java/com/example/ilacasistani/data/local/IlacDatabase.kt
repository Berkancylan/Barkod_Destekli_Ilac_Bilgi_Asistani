package com.example.ilacasistani.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [DrugEntity::class], version = 1, exportSchema = false)
@TypeConverters(RelatedDrugConverters::class)
abstract class IlacDatabase : RoomDatabase() {
    abstract fun drugDao(): DrugDao

    companion object {
        @Volatile
        private var instance: IlacDatabase? = null

        // Uygulama boyunca tek Room örneği; her çağrıda yeni veritabanı açılmıyor.
        fun open(context: Context): IlacDatabase {
            instance?.let { return it }
            return synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    IlacDatabase::class.java,
                    "ilac.db"
                ).build().also { instance = it }
            }
        }
    }
}
