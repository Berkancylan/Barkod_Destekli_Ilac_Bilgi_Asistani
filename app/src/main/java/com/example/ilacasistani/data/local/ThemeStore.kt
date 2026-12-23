package com.example.ilacasistani.data.local

import android.content.Context
import androidx.core.content.edit
import com.example.ilacasistani.domain.repository.ThemeMode
import com.example.ilacasistani.domain.repository.ThemePreferences
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class ThemeStore(context: Context, private val io: CoroutineDispatcher) : ThemePreferences {
    private val preferences by lazy { context.getSharedPreferences("ayarlar", Context.MODE_PRIVATE) }

    // Seçilen temayı SharedPreferences'tan okur.
    override suspend fun load(): ThemeMode = withContext(io) {
        val saved = preferences.getString("tema", null)
        ThemeMode.entries.firstOrNull { it.name == saved } ?: ThemeMode.SYSTEM
    }

    // Seçilen temayı telefona yazar.
    override suspend fun save(mode: ThemeMode) = withContext(io) {
        preferences.edit { putString("tema", mode.name) }
    }
}
