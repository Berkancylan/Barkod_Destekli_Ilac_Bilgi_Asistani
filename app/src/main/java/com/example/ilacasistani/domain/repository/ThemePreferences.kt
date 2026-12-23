package com.example.ilacasistani.domain.repository

enum class ThemeMode { SYSTEM, LIGHT, DARK }

interface ThemePreferences {
    // Kayıtlı açık / koyu tercihini okur.
    suspend fun load(): ThemeMode
    // Yeni tercihi diske yazar.
    suspend fun save(mode: ThemeMode)
}
