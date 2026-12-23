package com.example.ilacasistani.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import com.example.ilacasistani.ui.screen.BusyScreen
import com.example.ilacasistani.ui.screen.ChoiceScreen
import com.example.ilacasistani.ui.screen.DetailScreen
import com.example.ilacasistani.ui.screen.HistoryScreen
import com.example.ilacasistani.ui.screen.HomeScreen
import com.example.ilacasistani.ui.screen.NeedsCodeScreen
import com.example.ilacasistani.ui.screen.ProblemScreen
import com.example.ilacasistani.ui.screen.WebScreen

// Açık ekranı ViewModel'deki yığına göre çizer.
@Composable
fun IlacApp(ui: IlacUiState, model: IlacViewModel) {
    BackHandler(enabled = ui.canGoBack) { model.back() }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        AnimatedContent(
            targetState = ui.screen,
            // Sadece sekme değişince bütün detay sayfasını yeniden açmayalım.
            contentKey = { screen ->
                if (screen is Screen.Detail) screen.drug.sourceUrl to screen.drug.savedAt else screen
            },
            transitionSpec = {
                val loading = targetState.isTransient() || initialState.isTransient()
                if (loading) {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                } else {
                    (slideInHorizontally(tween(230)) { it / 5 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(200)) { -it / 6 } + fadeOut(tween(180)))
                }
            },
            label = "screens"
        ) { screen ->
            when (screen) {
                Screen.Home -> HomeScreen(
                    history = ui.history,
                    theme = ui.theme,
                    onThemeChange = model::setTheme,
                    onSearch = model::lookup,
                    onScan = model::onImage,
                    onHistory = model::openHistory,
                    onSaved = model::openSaved
                )
                Screen.Busy -> BusyScreen()
                Screen.NeedsCode -> NeedsCodeScreen(model::lookup, model::back)
                is Screen.Choices -> ChoiceScreen(screen.items, model::openLink, model::back)
                is Screen.Detail -> DetailScreen(
                    drug = screen.drug,
                    fromHistory = screen.fromHistory,
                    tab = screen.tab,
                    onSelectTab = model::selectDetailTab,
                    onOpen = model::openLink,
                    onRemove = model::remove,
                    onBack = model::back
                )
                Screen.History -> HistoryScreen(
                    ui.history, model::openSaved, model::remove, model::clearHistory, model::back
                )
                is Screen.Web -> WebScreen(
                    url = screen.url,
                    onResult = { raw, url -> model.onWebResult(screen, raw, url) },
                    onGiveUp = { model.webGaveUp(screen) }
                )
                is Screen.Problem -> ProblemScreen(screen.text, model::home)
            }
        }
    }
}
