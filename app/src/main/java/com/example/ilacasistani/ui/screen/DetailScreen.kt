package com.example.ilacasistani.ui.screen

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ilacasistani.domain.model.Drug
import com.example.ilacasistani.domain.model.RelatedDrug
import com.example.ilacasistani.domain.model.Price
import java.util.Locale

// Prospektüs özeti, uyarılar ve fiyatı olan muadilleri gösterir.
@Composable
fun DetailScreen(
    drug: Drug,
    fromHistory: Boolean,
    tab: Int,
    onSelectTab: (Int) -> Unit,
    onOpen: (RelatedDrug) -> Unit,
    onRemove: (Drug) -> Unit,
    onBack: () -> Unit
) {
    val facts = remember(drug) {
        listOf(
            "Etken madde" to drug.activeIngredient,
            "Form" to sentenceCase(drug.form),
            "Üretici" to drug.producer,
            "ATC kodu" to drug.atcCode
        ).filter { it.second.isNotBlank() }
    }

    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        TopBar("İlaç bilgisi", onBack) {
            IconButton(
                onClick = { onRemove(drug) },
                modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = "Geçmişten kaldır", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item("drug") { SummaryHero(drug, fromHistory) }
            item("tabs") { DetailTabs(tab, onSelectTab) }
            when (tab) {
                0 -> {
                    if (facts.isNotEmpty()) item("facts") { FactGrid(facts) }
                    item("purpose") { InfoCard("Ne için kullanılır?", Icons.Rounded.MedicalInformation, drug.purpose) }
                    item("usage") { InfoCard("Nasıl kullanılır?", Icons.Rounded.Schedule, drug.usage) }
                }
                1 -> {
                    item("avoid") { WarningCard(drug.avoid) }
                    item("warnings") { InfoCard("Uyarılar ve önlemler", Icons.Rounded.Shield, drug.warnings) }
                    item("sideEffects") { InfoCard("Yan etkileri", Icons.Rounded.Warning, drug.sideEffects) }
                }
                else -> {
                    if (drug.equivalents.isEmpty() && drug.otherForms.isEmpty()) {
                        item("empty") {
                            Text(
                                "Fiyatı belirtilen muadil veya farklı bir form bulunamadı.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    relatedDrugs("Aynı etken maddeli ilaçlar", drug.equivalents, drug.listedPrice, onOpen)
                    relatedDrugs("Diğer form ve dozları", drug.otherForms, drug.listedPrice, onOpen)
                }
            }
        }
    }
}

// İlacın adı, barkodu ve fiyatını üst kartta toplar.
@Composable
private fun SummaryHero(drug: Drug, fromHistory: Boolean) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(24.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                if (fromHistory) "GEÇMİŞTEN" else "İLAÇLENS",
                modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 8.dp, vertical = 3.dp),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
            Text(drug.name, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineSmall)
            if (drug.barcode.isNotBlank()) {
                Text(drug.barcode, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
            }
        }
        if (drug.price.isNotBlank() || drug.reimbursement.isNotBlank() || drug.prescription.isNotBlank()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                if (drug.price.isNotBlank()) {
                    Column(Modifier.weight(1f)) {
                        Text("Kaynakta listelenen fiyat", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        Text(drug.price, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.headlineMedium)
                    }
                } else Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (drug.reimbursement.isNotBlank()) {
                        Chip(if (drug.reimbursement.startsWith("SGK", true)) drug.reimbursement else "SGK ${drug.reimbursement}", filled = true)
                    }
                    if (drug.prescription.isNotBlank()) Chip(drug.prescription, filled = false)
                }
            }
        }
    }
}

// SGK veya reçete etiketini küçük hap olarak çizer.
@Composable
private fun Chip(text: String, filled: Boolean) {
    Text(
        text,
        modifier = Modifier.clip(CircleShape).background(if (filled) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 10.dp, vertical = 4.dp),
        color = if (filled) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

// Özet, prospektüs ve muadil sekmeleri.
@Composable
private fun DetailTabs(selected: Int, onSelect: (Int) -> Unit) {
    val labels = listOf("Özet", "Prospektüs", "Muadiller")
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(16.dp)).padding(4.dp)
    ) {
        labels.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow)
                    .clickable { onSelect(index) }.padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// Etken madde, form, üretici kutularını ikişerli dizer.
@Composable
private fun FactGrid(facts: List<Pair<String, String>>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        facts.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (label, value) ->
                    Column(
                        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainerLowest)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(label, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            value,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = if (label == "ATC kodu") FontFamily.Monospace else FontFamily.Default,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

// Kullanım veya yan etki metnini kart içinde gösterir.
@Composable
private fun InfoCard(title: String, icon: ImageVector, body: String) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(20.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Text(title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
        }
        if (body.isBlank()) {
            Text("Kaynakta bu bilgi bulunmuyor.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        } else {
            ExpandableText(body)
        }
    }
}

// Kimler kullanmamalı metnini kırmızı kartta tutar.
@Composable
private fun WarningCard(body: String) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.errorContainer)
            .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.2f), RoundedCornerShape(20.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Block, null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(22.dp))
            Text("Kimler kullanmamalı?", color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.titleMedium)
        }
        if (body.isBlank()) {
            Text("Kaynakta bu bilgi bulunmuyor.", color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium)
        } else {
            ExpandableText(body, color = MaterialTheme.colorScheme.onErrorContainer)
        }
    }
}

// Satırları tek bir Column'a koyunca görünmeyen muadilleri de baştan çiziyorduk.
private fun LazyListScope.relatedDrugs(
    title: String,
    drugs: List<RelatedDrug>,
    current: Price?,
    onOpen: (RelatedDrug) -> Unit
) {
    if (drugs.isEmpty()) return
    item(key = title) { Text(title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium) }
    items(drugs, key = { "$title-${it.url}" }, contentType = { "alternative" }) { item ->
        val price = item.price ?: return@items
        val badge = remember(current, price) { price.comparedTo(current) }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                .clickable { onOpen(item) }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                if (item.description.isNotBlank()) {
                    Text(
                        item.description, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    badge,
                    modifier = Modifier.padding(top = 2.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer).padding(horizontal = 10.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// Uzun metni kısaltır; devamını gör ile açar.
@Composable
private fun ExpandableText(text: String, color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    var open by rememberSaveable(text) { mutableStateOf(false) }
    val preview = remember(text) {
        val start = text.lineSequence().filter { it.isNotBlank() }.take(3).joinToString("\n").take(180).trimEnd()
        if (start.length < text.trimEnd().length) "$start…" else text
    }
    val needsMore = preview != text
    Column(Modifier.animateContentSize()) {
        Text(if (open || !needsMore) text else preview, color = color, style = MaterialTheme.typography.bodyMedium)
        if (needsMore) {
            TextButton(onClick = { open = !open }, contentPadding = PaddingValues(0.dp), modifier = Modifier.heightIn(min = 36.dp)) {
                Text(if (open) "Daha az göster" else "Devamını gör", fontWeight = FontWeight.SemiBold)
                Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, Modifier.padding(start = 4.dp).size(18.dp))
            }
        }
    }
}

// Geri düğmesi ve başlık.
@Composable
fun TopBar(title: String, onBack: () -> Unit, action: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Geri", tint = MaterialTheme.colorScheme.onSurface)
        }
        Text(
            title,
            Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        action()
    }
}

// Form gibi kısa yazıların ilk harfini büyük yapar.
private fun sentenceCase(value: String): String {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) return trimmed
    val first = trimmed.substring(0, 1).uppercase(Locale.forLanguageTag("tr"))
    return first + trimmed.substring(1)
}
