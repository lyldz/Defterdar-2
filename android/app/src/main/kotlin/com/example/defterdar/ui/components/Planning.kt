package com.example.defterdar.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.defterdar.R
import com.example.defterdar.data.CategoryGroup
import com.example.defterdar.data.RecurringItem
import com.example.defterdar.ui.formatMoney
import com.example.defterdar.ui.parseHexColor
import com.example.defterdar.ui.theme.DefterdarColors
import com.example.defterdar.ui.todayIso
import kotlinx.coroutines.launch

private fun plain(x: Double): String = java.math.BigDecimal.valueOf(x).stripTrailingZeros().toPlainString()

/** Grup bütçeleri: harcanan / limit çubuğu; %80'de kehribar, aşınca kiremit/mercan. */
@Composable
fun BudgetCard(
    groups: List<CategoryGroup>,
    privacyMode: Boolean,
    currency: String,
    onSaveBudgets: suspend (Map<String, Double>) -> Boolean
) {
    var editing by remember { mutableStateOf(false) }
    val withBudget = groups.filter { it.budget > 0.0 }
    var expanded by remember(withBudget.isNotEmpty()) { mutableStateOf(withBudget.isNotEmpty()) }

    DefterdarCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Bütçe Limitleri", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = DefterdarColors.InkPrimary)
                if (withBudget.isEmpty()) {
                    Text("Limit tanımlanmadı", fontSize = 12.sp, color = DefterdarColors.InkMuted)
                }
            }
            TextButton(
                onClick = { editing = true },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    if (withBudget.isEmpty()) "Bütçe Belirle" else "Düzenle",
                    fontWeight = FontWeight.SemiBold,
                    color = DefterdarColors.BrandNavy
                )
            }
        }
        AnimatedVisibility(visible = expanded && withBudget.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                withBudget.sortedByDescending { it.cycleTotal / it.budget }.forEach { g ->
                    val ratio = (g.cycleTotal / g.budget).toFloat()
                    val barColor = when {
                        ratio >= 1f -> DefterdarColors.Coral
                        ratio >= 0.8f -> DefterdarColors.Gold
                        else -> parseHexColor(g.colorHex)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth()) {
                            Text(
                                g.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DefterdarColors.InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "${formatMoney(g.cycleTotal, privacyMode, currency)} / ${formatMoney(g.budget, privacyMode, currency)}",
                                fontSize = 12.sp,
                                color = if (ratio >= 0.8f) barColor else DefterdarColors.InkSecondary,
                                fontWeight = if (ratio >= 0.8f) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(DefterdarColors.SurfaceSubtle)
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth(ratio.coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(barColor)
                            )
                        }
                        if (ratio >= 1f) {
                            Text("Limit %${((ratio - 1f) * 100).toInt()} aşıldı", fontSize = 11.sp, color = DefterdarColors.Coral, fontWeight = FontWeight.SemiBold)
                        } else if (ratio >= 0.8f) {
                            Text("Limitin %${(ratio * 100).toInt()}'i kullanıldı", fontSize = 11.sp, color = DefterdarColors.Gold, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
    if (editing) {
        EditRecordSheet(
            title = "Dönemlik Bütçe Limitleri (0 = limit yok)",
            fields = groups.map { EditField(it.id, it.name, plain(it.budget), EditKind.MONEY) },
            onDismiss = { editing = false }
        ) { values -> onSaveBudgets(values.mapValues { (it.value as? Double) ?: 0.0 }) }
    }
}

/** Tekrarlayan işlemler: bu dönem eklenmemiş olanlar tek dokunuşla eklenir, açılır/kapanır sakin görünüm. */
@Composable
fun RecurringCard(
    items: List<RecurringItem>,
    privacyMode: Boolean,
    currency: String,
    onApply: suspend (String, Double, String) -> Boolean,
    onDelete: suspend (String) -> Boolean
) {
    var applying by remember { mutableStateOf<RecurringItem?>(null) }
    var deleting by remember { mutableStateOf<RecurringItem?>(null) }
    var deletingBusy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val pending = items.count { !it.doneThisCycle }
    var expanded by remember(pending) { mutableStateOf(pending > 0) }

    DefterdarCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = items.isNotEmpty()) { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Tekrarlayan İşlemler", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = DefterdarColors.InkPrimary)
                Spacer(Modifier.height(2.dp))
                Text(
                    if (items.isEmpty()) "Formlarda \"Her dönem tekrarla\" seçilen kayıtlar burada görünür."
                    else if (pending == 0) "Bu dönemin tüm tekrarlayan işlemleri eklendi."
                    else "Bu dönem eklenmeyi bekleyen: $pending",
                    fontSize = 12.sp,
                    color = if (pending > 0) DefterdarColors.GoldDark else DefterdarColors.InkMuted
                )
            }
            if (items.isNotEmpty()) {
                Icon(
                    painter = painterResource(id = if (expanded) R.drawable.ic_chevron_down else R.drawable.ic_chevron_right),
                    contentDescription = if (expanded) "Daralt" else "Genişlet",
                    tint = DefterdarColors.InkSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        AnimatedVisibility(visible = expanded && items.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HorizontalDivider(color = DefterdarColors.SurfaceSubtle)
                items.sortedBy { it.doneThisCycle }.forEach { r ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                r.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DefterdarColors.InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${when (r.kind) { "income" -> "Gelir"; "deduction" -> "Kesinti"; else -> "Gider" }} • ${formatMoney(r.amount, privacyMode, currency)}",
                                fontSize = 11.sp,
                                color = DefterdarColors.InkSecondary
                            )
                        }
                        if (r.doneThisCycle) {
                            StatusPill(text = "Eklendi", bgColor = DefterdarColors.EmeraldSoft, textColor = DefterdarColors.EmeraldDark)
                        } else {
                            Button(
                                onClick = { applying = r },
                                colors = ButtonDefaults.buttonColors(containerColor = DefterdarColors.BrandNavyDark),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 44.dp)
                            ) {
                                Text("Ekle", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        IconButton(
                            onClick = { deleting = r },
                            enabled = !deletingBusy,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_trash),
                                contentDescription = "Tekrarlayanı Sil",
                                tint = DefterdarColors.Coral,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
    applying?.let { r ->
        EditRecordSheet(
            title = "${r.title} — bu dönem ekle",
            fields = listOf(
                EditField("amount", "Tutar (bu seferlik)", plain(r.amount), EditKind.MONEY, required = true),
                EditField("date", "Tarih", todayIso(), EditKind.DATE)
            ),
            onDismiss = { applying = null }
        ) { v -> onApply(r.id, (v["amount"] as? Double) ?: r.amount, (v["date"] as? String) ?: todayIso()) }
    }
    deleting?.let { r ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            containerColor = DefterdarColors.SurfaceCard,
            title = { Text("Tekrarlayanı Sil", fontWeight = FontWeight.Bold) },
            text = { Text("\"${r.title}\" artık her dönem önerilmesin mi? Daha önce eklenen kayıtlar silinmez.") },
            confirmButton = {
                Button(
                    onClick = {
                        val id = r.id
                        deleting = null
                        scope.launch {
                            deletingBusy = true
                            onDelete(id)
                            deletingBusy = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DefterdarColors.Coral),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("Sil", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Vazgeç") } }
        )
    }
}
