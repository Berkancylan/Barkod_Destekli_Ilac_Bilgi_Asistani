package com.example.ilacasistani.ui

import com.example.ilacasistani.domain.model.Drug
import com.example.ilacasistani.domain.model.RelatedDrug
import com.example.ilacasistani.domain.repository.ThemeMode

sealed interface Screen {
    data object Home : Screen
    data object Busy : Screen
    data object NeedsCode : Screen
    data class Choices(val items: List<RelatedDrug>) : Screen
    data class Detail(val drug: Drug, val fromHistory: Boolean, val tab: Int = 0) : Screen
    data object History : Screen
    data class Web(val url: String, val query: String) : Screen
    data class Problem(val text: String) : Screen
}

// Yükleme ve gizli WebView, geri tuşunda durak olmasın.
fun Screen.isTransient(): Boolean = this is Screen.Busy || this is Screen.Web

data class IlacUiState(
    val stack: List<Screen> = listOf(Screen.Home),
    val history: List<Drug> = emptyList(),
    val theme: ThemeMode = ThemeMode.SYSTEM
) {
    val screen: Screen get() = stack.last()
    val canGoBack: Boolean get() = stack.size > 1
}
