package com.example.ilacasistani.ui.screen

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Help
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.ilacasistani.R
import com.example.ilacasistani.domain.model.Drug
import com.example.ilacasistani.domain.repository.ThemeMode
import com.example.ilacasistani.ui.component.ThemeMenu
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// Arama, kamera ve son bakılan ilaçlar.
@Composable
fun HomeScreen(
    history: List<Drug>,
    theme: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    onSearch: (String) -> Unit,
    onScan: (String) -> Unit,
    onHistory: () -> Unit,
    onSaved: (Drug) -> Unit
) {
    val context = LocalContext.current
    var pendingPhoto by rememberSaveable { mutableStateOf<String?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }
    var helpOpen by remember { mutableStateOf(false) }

    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = pendingPhoto?.let(Uri::parse)
        if (saved && uri != null) {
            localError = null
            onScan(uri.toString())
        }
    }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            localError = null
            onScan(uri.toString())
        }
    }
    val openCamera = {
        try {
            val uri = captureUri(context)
            pendingPhoto = uri.toString()
            takePhoto.launch(uri)
        } catch (_: ActivityNotFoundException) {
            localError = "Bu cihazda kamera bulunamadı. Galeriden bir fotoğraf seçebilirsiniz."
        }
    }
    val openGallery = {
        try {
            pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (_: ActivityNotFoundException) {
            localError = "Fotoğraf seçici açılamadı. İlaç adı veya barkod ile arama yapabilirsiniz."
        }
    }

    if (helpOpen) {
        AlertDialog(
            onDismissRequest = { helpOpen = false },
            confirmButton = { TextButton(onClick = { helpOpen = false }) { Text("Tamam") } },
            title = { Text("Nasıl çalışır?") },
            text = {
                Text(
                    "İlaç adı, etken madde veya barkod yazın. Barkodu okutmak için kutunun fotoğrafını çekebilir veya galeriden seçebilirsiniz.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().navigationBarsPadding().imePadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item("header") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Image(
                    painterResource(R.drawable.ic_launcher_art),
                    contentDescription = null,
                    modifier = Modifier.size(44.dp).clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                Column(Modifier.weight(1f)) {
                    Text("İlaçLens", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text("İlacınıza yakından bakın", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                ThemeMenu(theme, onThemeChange)
                IconButton(
                    onClick = { helpOpen = true },
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Help, "Nasıl çalışır?", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item("search") {
            Box(Modifier.padding(vertical = 14.dp)) {
                SearchField(onSearch, onEdit = { localError = null })
            }
        }
        item("scan") {
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ActionCard(
                    title = "Barkod tara",
                    subtitle = "Kamerayla okut",
                    icon = Icons.Rounded.PhotoCamera,
                    primary = true,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = openCamera
                )
                ActionCard(
                    title = "Galeriden seç",
                    subtitle = "Fotoğraftan okut",
                    icon = Icons.Rounded.Image,
                    primary = false,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = openGallery
                )
            }
        }
        localError?.let { error ->
            item("error") {
                Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
        }
        item("recent") {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Son bakılanlar", Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                if (history.isNotEmpty()) TextButton(onClick = onHistory) { Text("Tümünü gör") }
            }
        }
        if (history.isEmpty()) {
            item { Text("Henüz bakılan ilaç yok.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
        } else {
            items(history.take(3), key = { it.sourceUrl }) { drug ->
                RecentDrug(drug, onSaved)
            }
        }
    }
}

// İlaç adı veya barkod yazılan kutu.
@Composable
private fun SearchField(onSearch: (String) -> Unit, onEdit: () -> Unit) {
    // Her harfte sadece arama kutusunu güncellemek yeterli.
    var query by rememberSaveable { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current
    val search = {
        if (query.isNotBlank()) {
            keyboard?.hide()
            onSearch(query)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Hangi ilacı arıyorsunuz?", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onSurface)
        Text(
            "İlaç adı, etken madde yazın veya kutuyu okutun.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            Modifier.fillMaxWidth().padding(top = 4.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                .padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
            BasicTextField(
                value = query,
                onValueChange = { query = it; onEdit() },
                modifier = Modifier.weight(1f),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                singleLine = true,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { search() }),
                decorationBox = { inner ->
                    Box {
                        if (query.isEmpty()) {
                            Text(
                                "İlaç adı veya barkod",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        inner()
                    }
                }
            )
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (query.isBlank()) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.primary)
                    .clickable(enabled = query.isNotBlank(), onClick = search),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Aramayı başlat", tint = if (query.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}

// Ana sayfadaki son bakılan ilaç satırı.
@Composable
private fun RecentDrug(drug: Drug, onSaved: (Drug) -> Unit) {
    val detail = remember(drug) {
        listOf(drug.activeIngredient, recentWhen(drug.savedAt)).filter { it.isNotBlank() }.joinToString(" • ")
    }
    Surface(
        onClick = { onSaved(drug) },
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    drug.name,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (detail.isNotBlank()) {
                    Text(
                        detail,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// Kamera veya galeri kartı.
@Composable
private fun ActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    primary: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier
            .clip(shape)
            .background(if (primary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest)
            .then(if (primary) Modifier else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), shape))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(16.dp)).background(if (primary) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = if (primary) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer)
        }
        Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = if (primary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = if (primary) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// Çekilen fotoğrafı geçici dosyaya yazar.
private fun captureUri(context: android.content.Context): Uri {
    val file = File(context.cacheDir, "kutu_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

// "Bugün, 14:20" gibi kısa zaman yazar.
private fun recentWhen(savedAt: Long): String {
    if (savedAt <= 0L) return ""
    val time = SimpleDateFormat("HH:mm", Locale.forLanguageTag("tr")).format(Date(savedAt))
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = savedAt }
    val dayDelta = now.get(Calendar.DAY_OF_YEAR) - then.get(Calendar.DAY_OF_YEAR)
    val sameYear = now.get(Calendar.YEAR) == then.get(Calendar.YEAR)
    return when {
        sameYear && dayDelta == 0 -> "Bugün, $time"
        sameYear && dayDelta == 1 -> "Dün, $time"
        else -> SimpleDateFormat("d MMM, HH:mm", Locale.forLanguageTag("tr")).format(Date(savedAt))
    }
}
