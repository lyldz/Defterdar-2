package com.example.defterdar.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.defterdar.R
import com.example.defterdar.data.LedgerSnapshot
import com.example.defterdar.ui.components.BudgetCard
import com.example.defterdar.ui.components.CategoryBadge
import com.example.defterdar.ui.components.CategoryDonutCard
import com.example.defterdar.ui.components.RecurringCard
import com.example.defterdar.ui.components.DailySpendCard
import com.example.defterdar.ui.components.DefterdarCard
import com.example.defterdar.ui.components.SectionHeader
import com.example.defterdar.ui.components.StatusPill
import com.example.defterdar.ui.formatMoney
import com.example.defterdar.ui.theme.DefterdarColors
import com.example.defterdar.ui.theme.moneyStyle
import com.example.defterdar.update.AppReleaseInfo
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverviewScreen(
    snapshot: LedgerSnapshot,
    privacyMode: Boolean,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenExpensesWithScope: (String) -> Unit,
    onGoTab: (Int) -> Unit,
    onApplyRecurring: suspend (String, Double, String) -> Boolean,
    onDeleteRecurring: suspend (String) -> Boolean,
    onSaveBudgets: suspend (Map<String, Double>) -> Boolean,
    availableUpdate: AppReleaseInfo? = null,
    onOpenUpdate: () -> Unit = {}
) {
    val cur = snapshot.settings.currency
    val cycleProgress = computeCycleProgress(snapshot.cycleStart, snapshot.cycleEnd)

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // 0. YENİ SÜRÜM BİLDİRİM BANDI (Güncelleme varsa görünür)
            if (availableUpdate != null) {
                item {
                    Surface(
                        onClick = onOpenUpdate,
                        shape = RoundedCornerShape(16.dp),
                        color = DefterdarColors.EmeraldSoft,
                        border = BorderStroke(1.dp, DefterdarColors.EmeraldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(DefterdarColors.Emerald),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_stat_defterdar),
                                        contentDescription = "Güncelleme",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Defterdar v${availableUpdate.versionName} hazır",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DefterdarColors.EmeraldDark
                                    )
                                    Text(
                                        text = "Yenilikleri incele ve tek tıkla güncelle",
                                        fontSize = 11.sp,
                                        color = DefterdarColors.InkSecondary
                                    )
                                }
                            }
                            StatusPill(
                                text = "İndir",
                                bgColor = DefterdarColors.Emerald,
                                textColor = Color.White
                            )
                        }
                    }
                }
            }

            // 1. HERO BAKİYE KARTI (Çok katmanlı Lacivert-Zümrüt Fintech Gradient)
            item {
                val heroGradient = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0B132B),
                        Color(0xFF162A63),
                        Color(0xFF0F3D4C)
                    )
                )
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .background(heroGradient)
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Hesapta Kalan Net Para",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFCBD5E1)
                            )
                            if (snapshot.cycleLabel.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = snapshot.cycleLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Text(
                            text = formatMoney(snapshot.walletBalance, privacyMode, cur),
                            style = moneyStyle(30, FontWeight.ExtraBold),
                            color = Color.White
                        )

                        if (cycleProgress != null) {
                            val (elapsedDays, totalDays, fraction) = cycleProgress
                            val remaining = (totalDays - elapsedDays).coerceAtLeast(0)
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Dönem ritmi • $elapsedDays / $totalDays. gün",
                                        fontSize = 11.sp,
                                        color = Color(0xFF94A3B8)
                                    )
                                    Text(
                                        text = if (remaining > 0) "$remaining gün kaldı" else "Dönem sonu",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF6EE7B7)
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { fraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = Color(0xFF10B981),
                                    trackColor = Color.White.copy(alpha = 0.12f),
                                    drawStopIndicator = {}
                                )
                            }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeroMetricCol(
                                label = "Hesaba Giren",
                                value = formatMoney(snapshot.walletInflow, privacyMode, cur),
                                valueColor = Color(0xFF6EE7B7),
                                modifier = Modifier.weight(1f)
                            )
                            HeroMetricCol(
                                label = "Nakit Çıkan",
                                value = formatMoney(snapshot.walletOutflow, privacyMode, cur),
                                valueColor = Color(0xFFFCA5A5),
                                modifier = Modifier.weight(1f)
                            )
                            HeroMetricCol(
                                label = "Kart Yükü",
                                value = formatMoney(snapshot.cardCycleSpend, privacyMode, cur),
                                valueColor = Color(0xFFFCD34D),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 2. DÖNEM BAŞI KAPANIS BANDI (Yalnızca aktifse görünür)
            if (snapshot.showMorningClosingBanner && snapshot.previousClosing != null) {
                val prev = snapshot.previousClosing
                item {
                    DefterdarCard(
                        containerColor = DefterdarColors.BrandNavySoft,
                        borderColor = DefterdarColors.BrandNavyBorder
                    ) {
                        Text(
                            text = "Önceki Dönem Kapanış Özeti • ${prev.cycleLabel}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = DefterdarColors.BrandNavy
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Toplam: ${formatMoney(prev.cycleTotal, privacyMode, cur)}",
                                style = moneyStyle(13, FontWeight.Bold),
                                color = DefterdarColors.InkPrimary
                            )
                            Text(
                                text = "Ortak: ${formatMoney(prev.cycleOrtak, privacyMode, cur)}",
                                style = moneyStyle(12, FontWeight.SemiBold),
                                color = DefterdarColors.EmeraldDark
                            )
                        }
                    }
                }
            }

            // 3. SAKİN DİKKAT ŞERİDİ (Ödenmemiş aidat varsa)
            if (snapshot.aidatUnpaidCount > 0) {
                item {
                    Surface(
                        onClick = { onGoTab(3) },
                        shape = RoundedCornerShape(14.dp),
                        color = DefterdarColors.GoldSoft,
                        border = BorderStroke(1.dp, DefterdarColors.GoldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_alert_circle),
                                    contentDescription = null,
                                    tint = DefterdarColors.GoldDark,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${snapshot.aidatUnpaidCount} ödenmemiş aidat (${formatMoney(snapshot.aidatUnpaidTl, privacyMode, cur)})",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DefterdarColors.GoldDark
                                )
                            }
                            Icon(
                                painter = painterResource(id = R.drawable.ic_chevron_right),
                                contentDescription = "İncele",
                                tint = DefterdarColors.GoldDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Tekrarlayanlar ve bütçe limitleri
            item { RecurringCard(snapshot.recurring, privacyMode, cur, onApplyRecurring, onDeleteRecurring) }
            item { BudgetCard(snapshot.groups, privacyMode, cur, onSaveBudgets) }

            // Grafikler: kategori dağılımı + günlük harcama (seçili dönem)
            item { CategoryDonutCard(snapshot.groups, privacyMode, cur) }
            item { DailySpendCard(snapshot.dailyTotals, privacyMode, cur) }

            // 4. DÖNEM DENGESİ (2x2 Sade Beyaz Kartlar)
            item {
                SectionHeader(title = "Dönem Özeti")
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OverviewStatTile(
                        label = "Ortak Ev",
                        value = formatMoney(snapshot.cycleOrtak, privacyMode, cur),
                        caption = "Dönem harcaması",
                        accentColor = DefterdarColors.Emerald,
                        onClick = { onOpenExpensesWithScope("ortak") },
                        modifier = Modifier.weight(1f)
                    )
                    OverviewStatTile(
                        label = "Şahsi",
                        value = formatMoney(snapshot.cycleSahsi, privacyMode, cur),
                        caption = "Kişisel harcamalar",
                        accentColor = DefterdarColors.Indigo,
                        onClick = { onOpenExpensesWithScope("sahsi") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OverviewStatTile(
                        label = "Toplam Borç",
                        value = formatMoney(snapshot.totalDebtTl, privacyMode, cur),
                        caption = "Altın, elden ve kart",
                        accentColor = DefterdarColors.Coral,
                        onClick = { onGoTab(4) },
                        modifier = Modifier.weight(1f)
                    )
                    OverviewStatTile(
                        label = "Taş Ocağı",
                        value = if (snapshot.tasOcagiDone) formatMoney(snapshot.tasOcagiCycle, privacyMode, cur) else "Çekilmedi",
                        caption = if (snapshot.tasOcagiDone) "Bu dönem işlendi" else "Henüz girilmedi",
                        accentColor = if (snapshot.tasOcagiDone) DefterdarColors.Emerald else DefterdarColors.Gold,
                        onClick = { onGoTab(4) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 5. MARKET ETİKETLERİ & POŞET ÖZETİ
            item {
                DefterdarCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Market Etiketleri",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = DefterdarColors.InkPrimary
                        )
                        if (snapshot.totalBagCount > 0) {
                            StatusPill(
                                text = "${snapshot.totalBagCount} poşet • ${formatMoney(snapshot.totalBagCost, privacyMode, cur)}",
                                bgColor = DefterdarColors.GoldSoft,
                                textColor = DefterdarColors.GoldDark
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    val topTags = snapshot.merchantTags.filter { it.second > 0.0 }.take(6)
                    if (topTags.isEmpty()) {
                        Text(
                            text = "Bu dönemde etiketli market harcaması yok.",
                            fontSize = 13.sp,
                            color = DefterdarColors.InkMuted
                        )
                    } else {
                        val maxTagVal = topTags.maxOf { it.second }.coerceAtLeast(1.0)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            topTags.forEach { (tag, total) ->
                                val ratio = (total / maxTagVal).toFloat().coerceIn(0.06f, 1f)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = tag,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = DefterdarColors.InkPrimary
                                        )
                                        Text(
                                            text = formatMoney(total, privacyMode, cur),
                                            style = moneyStyle(13, FontWeight.Bold),
                                            color = DefterdarColors.InkPrimary
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(DefterdarColors.SurfaceSubtle)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(ratio)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(DefterdarColors.BrandNavy)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. SON İŞLEMLER (Sade Önizleme + Tümünü Gör)
            item {
                val recent = snapshot.expenses.take(4)
                DefterdarCard {
                    SectionHeader(
                        title = "Son İşlemler",
                        actionText = if (snapshot.expenses.isNotEmpty()) "Tümünü Gör" else null,
                        onActionClick = { onOpenExpensesWithScope("") }
                    )
                    Spacer(Modifier.height(8.dp))
                    if (recent.isEmpty()) {
                        Text(
                            text = "Henüz kayıtlı harcama bulunmuyor.",
                            fontSize = 13.sp,
                            color = DefterdarColors.InkMuted
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            recent.forEachIndexed { idx, item ->
                                val isSahsi = item.expenseScope == "sahsi"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenExpensesWithScope("") }
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        CategoryBadge(
                                            category = item.category.ifBlank { item.itemName },
                                            size = 34.dp
                                        )
                                        Column {
                                            Text(
                                                text = item.itemName,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = DefterdarColors.InkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${item.date} • ${item.merchant.ifBlank { item.merchantTag }} • ${if (isSahsi) "Şahsi" else "Ortak"}",
                                                fontSize = 11.sp,
                                                color = DefterdarColors.InkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Text(
                                        text = formatMoney(item.totalPrice, privacyMode, cur),
                                        style = moneyStyle(13, FontWeight.Bold),
                                        color = DefterdarColors.InkPrimary
                                    )
                                }
                                if (idx < recent.lastIndex) {
                                    HorizontalDivider(color = DefterdarColors.SurfaceSubtle)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMetricCol(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = Color(0xFF94A3B8),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = moneyStyle(13, FontWeight.Bold),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OverviewStatTile(
    label: String,
    value: String,
    caption: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    DefterdarCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = DefterdarColors.InkSecondary
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = value,
            style = moneyStyle(17, FontWeight.ExtraBold),
            color = DefterdarColors.InkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = caption,
            fontSize = 11.sp,
            color = DefterdarColors.InkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun computeCycleProgress(cycleStart: String, cycleEnd: String): Triple<Int, Int, Float>? {
    if (cycleStart.isBlank() || cycleEnd.isBlank()) return null
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val startMs = sdf.parse(cycleStart)?.time ?: return null
        val endMs = sdf.parse(cycleEnd)?.time ?: return null
        val dayMs = 86_400_000L
        val totalDays = (((endMs - startMs) / dayMs).toInt() + 1).coerceAtLeast(1)
        val nowMs = System.currentTimeMillis()
        val elapsedDays = (((nowMs - startMs) / dayMs).toInt() + 1).coerceIn(1, totalDays)
        val fraction = (elapsedDays.toFloat() / totalDays.toFloat()).coerceIn(0f, 1f)
        Triple(elapsedDays, totalDays, fraction)
    } catch (_: Exception) {
        null
    }
}
