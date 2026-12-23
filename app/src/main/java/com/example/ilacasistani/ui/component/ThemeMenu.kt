package com.example.ilacasistani.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.ilacasistani.domain.repository.ThemeMode
import androidx.compose.ui.Modifier

// Menüdeki yazı.
private val ThemeMode.label get() = when (this) {
    ThemeMode.SYSTEM -> "Sistem ayarı"
    ThemeMode.LIGHT -> "Açık"
    ThemeMode.DARK -> "Koyu"
}

// Menüdeki ikon.
private val ThemeMode.icon get() = when (this) {
    ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
    ThemeMode.LIGHT -> Icons.Rounded.LightMode
    ThemeMode.DARK -> Icons.Rounded.DarkMode
}

// Sistem, açık ve koyu seçeneklerini menüden verir.
@Composable
fun ThemeMenu(selected: ThemeMode, onChange: (ThemeMode) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow, CircleShape)
        ) {
            Icon(selected.icon, "Tema seç, ${selected.label}", tint = MaterialTheme.colorScheme.primary)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ThemeMode.entries.forEach { mode ->
                DropdownMenuItem(
                    text = { Text(mode.label) },
                    leadingIcon = { Icon(mode.icon, contentDescription = null) },
                    trailingIcon = {
                        if (mode == selected) Icon(Icons.Rounded.Check, "Seçili", tint = MaterialTheme.colorScheme.primary)
                    },
                    onClick = {
                        expanded = false
                        onChange(mode)
                    }
                )
            }
        }
    }
}
