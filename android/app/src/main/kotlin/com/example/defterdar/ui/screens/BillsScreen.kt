package com.example.defterdar.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.defterdar.R
import com.example.defterdar.data.AidatItem
import com.example.defterdar.data.ExpenseItem
import com.example.defterdar.data.LedgerSnapshot
import com.example.defterdar.ui.components.DefterdarCard
import com.example.defterdar.ui.components.EditField
import com.example.defterdar.ui.components.EditKind
import com.example.defterdar.ui.components.EditRecordSheet
import com.example.defterdar.ui.components.SectionHeader
import com.example.defterdar.ui.components.StatusPill
import com.example.defterdar.ui.formatMoney
import com.example.defterdar.ui.theme.DefterdarColors
import com.example.defterdar.ui.theme.moneyStyle
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillsScreen(
    snapshot: LedgerSnapshot,
    privacyMode: Boolean,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onPayAidat: suspend (String) -> Boolean,
    onDeleteAidat: (AidatItem) -> Unit,
    onUpdateBill: suspend (
        id: String,
        date: String,
        merchant: String,
        itemName: String,
        category: String,
        quantity: Double,
        totalPrice: Double,
        scope: String,
        paymentMethod: String
    ) -> Boolean,
    onDeleteBill: (ExpenseItem) -> Unit,
    onAddBillClick: () -> Unit,
    onEditRecord: suspend (String, Map<String, Any>) -> Boolean
) {
    val cur = snapshot.settings.currency
    val scope = rememberCoroutineScope()
    var editingAidat by remember { mutableStateOf<AidatItem?>(null) }
    var editingBill by remember { mutableStateOf<ExpenseItem?>(null) }
    var expandedMonths by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pendingDeleteAidat by remember { mutableStateOf<AidatItem?>(null) }
    var pendingDeleteBill by remember { mutableStateOf<ExpenseItem?>(null) }
    var payingAidatIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    fun requestDeleteAidat(item: AidatItem) {
        if (snapshot.settings.confirmBeforeDelete) {
            pendingDeleteAidat = item
        } else {
            onDeleteAidat(item)
        }
    }

    fun requestDeleteBill(item: ExpenseItem) {
        if (snapshot.settings.confirmBeforeDelete) {
            pendingDeleteBill = item
        } else {
            onDeleteBill(item)
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Özet Kartları
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DefterdarCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ödenmemiş Aidat",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DefterdarColors.Coral
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = formatMoney(snapshot.aidatUnpaidTl, privacyMode, cur),
                            style = moneyStyle(18, FontWeight.ExtraBold),
                            color = DefterdarColors.InkPrimary
                        )
                        Text(
                            text = "${snapshot.aidatUnpaidCount} dönem",
                            fontSize = 11.sp,
                            color = DefterdarColors.InkMuted
                        )
                    }
                    DefterdarCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ev Faturaları",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DefterdarColors.BrandNavy
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = formatMoney(snapshot.evBillsAll, privacyMode, cur),
                            style = moneyStyle(18, FontWeight.ExtraBold),
                            color = DefterdarColors.InkPrimary
                        )
                        Text(
                            text = "Vodafone: ${formatMoney(snapshot.vodafoneAll, privacyMode, cur)}",
                            fontSize = 11.sp,
                            color = DefterdarColors.InkMuted
                        )
                    }
                }
            }

            // Aylık Bina Aidatı Sicili
            item {
                SectionHeader(
                    title = "Aylık Bina Aidatı (${formatMoney(snapshot.settings.monthlyAidatAmount, privacyMode, cur)} / Ay)",
                    actionText = "+ Ekle",
                    onActionClick = onAddBillClick
                )
            }

            if (snapshot.aidatList.isEmpty()) {
                item {
                    DefterdarCard {
                        Text(
                            text = "Kayıtlı aidat dönemi bulunmuyor.",
                            fontSize = 13.sp,
                            color = DefterdarColors.InkMuted
                        )
                    }
                }
            } else {
                items(snapshot.aidatList, key = { it.id }) { a ->
                    val isPaid = a.status == "paid"
                    val isPaying = a.id in payingAidatIds
                    DefterdarCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = a.monthLabel,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = DefterdarColors.InkPrimary
                                )
                                Spacer(Modifier.height(4.dp))
                                StatusPill(
                                    text = if (isPaid) "Ödendi • ${a.paidDate}" else "Ödenmedi",
                                    bgColor = if (isPaid) DefterdarColors.EmeraldSoft else DefterdarColors.GoldSoft,
                                    textColor = if (isPaid) DefterdarColors.EmeraldDark else DefterdarColors.GoldDark
                                )
                                if (a.notes.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = a.notes,
                                        fontSize = 11.sp,
                                        color = DefterdarColors.InkMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = formatMoney(a.amount, privacyMode, cur),
                                style = moneyStyle(15, FontWeight.ExtraBold),
                                color = DefterdarColors.InkPrimary
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        // Düğmeler ayrı satırda ve min 48dp dokunma alanında
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!isPaid) {
                                Button(
                                    onClick = {
                                        if (!isPaying) {
                                            scope.launch {
                                                payingAidatIds = payingAidatIds + a.id
                                                onPayAidat(a.id)
                                                payingAidatIds = payingAidatIds - a.id
                                            }
                                        }
                                    },
                                    enabled = !isPaying,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DefterdarColors.Emerald,
                                        contentColor = Color.White,
                                        disabledContainerColor = DefterdarColors.SurfaceSubtle,
                                        disabledContentColor = DefterdarColors.InkMuted
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pay_aidat_${a.id}")
                                ) {
                                    if (isPaying) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = DefterdarColors.InkSecondary
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("İşleniyor...", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    } else {
                                        Text("Öde", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            IconButton(
                                onClick = { editingAidat = a },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_edit),
                                    contentDescription = "Aidatı Düzenle",
                                    tint = DefterdarColors.InkSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { requestDeleteAidat(a) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_trash),
                                    contentDescription = "Aidatı Sil",
                                    tint = DefterdarColors.Coral,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Ay Ay Faturalar (Ev + Vodafone)
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader(title = "Ay Ay Fatura Dökümü")
            }

            if (snapshot.billsByMonth.isEmpty()) {
                item {
                    DefterdarCard {
                        Text(
                            text = "Henüz kayıtlı elektrik, doğalgaz, su, internet veya Vodafone faturası yok.",
                            fontSize = 13.sp,
                            color = DefterdarColors.InkMuted
                        )
                    }
                }
            } else {
                items(snapshot.billsByMonth, key = { it.monthKey }) { grp ->
                    val isExp = expandedMonths.contains(grp.monthKey)
                    DefterdarCard(
                        onClick = {
                            expandedMonths = if (isExp) expandedMonths - grp.monthKey else expandedMonths + grp.monthKey
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = grp.monthLabel,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = DefterdarColors.InkPrimary
                                )
                                Text(
                                    text = "${grp.items.size} fatura kaydı",
                                    fontSize = 12.sp,
                                    color = DefterdarColors.InkSecondary
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = formatMoney(grp.evTotal + grp.vodafoneTotal, privacyMode, cur),
                                        style = moneyStyle(15, FontWeight.ExtraBold),
                                        color = DefterdarColors.InkPrimary
                                    )
                                    Text(
                                        text = if (isExp) "Gizle" else "Detay",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = DefterdarColors.BrandNavy
                                    )
                                }
                                Icon(
                                    painter = painterResource(
                                        id = if (isExp) R.drawable.ic_chevron_down else R.drawable.ic_chevron_right
                                    ),
                                    contentDescription = if (isExp) "Daralt" else "Genişlet",
                                    tint = DefterdarColors.InkMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        AnimatedVisibility(visible = isExp) {
                            Column(
                                modifier = Modifier.padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HorizontalDivider(color = DefterdarColors.SurfaceSubtle)
                                grp.items.forEachIndexed { idx, bill ->
                                    val isSahsi = bill.expenseScope == "sahsi"
                                    Surface(
                                        onClick = { editingBill = bill },
                                        color = Color.Transparent,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = bill.itemName,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = DefterdarColors.InkPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${bill.date} • ${bill.merchant} • ${if (isSahsi) "Şahsi" else "Ortak Ev"}",
                                                    fontSize = 11.sp,
                                                    color = DefterdarColors.InkMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = formatMoney(bill.totalPrice, privacyMode, cur),
                                                style = moneyStyle(13, FontWeight.Bold),
                                                color = DefterdarColors.InkPrimary
                                            )
                                            IconButton(
                                                onClick = { editingBill = bill },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.ic_edit),
                                                    contentDescription = "Faturayı Düzenle",
                                                    tint = DefterdarColors.InkSecondary,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { requestDeleteBill(bill) },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.ic_trash),
                                                    contentDescription = "Faturayı Sil",
                                                    tint = DefterdarColors.Coral,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (idx < grp.items.lastIndex) {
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

    editingAidat?.let { a ->
        EditRecordSheet(
            title = "${a.monthLabel} Düzenle",
            fields = listOf(
                EditField(
                    key = "amount",
                    label = "Tutar",
                    initial = java.math.BigDecimal.valueOf(a.amount).stripTrailingZeros().toPlainString(),
                    kind = EditKind.MONEY,
                    required = true
                ),
                EditField(
                    key = "notes",
                    label = "Not",
                    initial = a.notes
                )
            ),
            onDismiss = { editingAidat = null }
        ) { body -> onEditRecord("/api/aidat/${a.id}", body) }
    }

    editingBill?.let { b ->
        EditExpenseBottomSheet(
            item = b,
            categories = snapshot.expenseCategories,
            categoryUsage = snapshot.categoryUsage,
            onDismiss = { editingBill = null },
            onSave = { date, merchant, name, cat, qty, total, expScope, payment ->
                onUpdateBill(b.id, date, merchant, name, cat, qty, total, expScope, payment)
            },
            onDelete = {
                val target = b
                editingBill = null
                requestDeleteBill(target)
            }
        )
    }

    pendingDeleteAidat?.let { a ->
        AlertDialog(
            onDismissRequest = { pendingDeleteAidat = null },
            containerColor = DefterdarColors.SurfaceCard,
            title = { Text("Aidat Kaydını Sil", fontWeight = FontWeight.Bold) },
            text = { Text("${a.monthLabel} aidat kaydını silmek istediğinize emin misiniz?") },
            confirmButton = {
                Button(
                    onClick = {
                        val target = a
                        pendingDeleteAidat = null
                        onDeleteAidat(target)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DefterdarColors.Coral),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Sil", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteAidat = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Vazgeç") }
            }
        )
    }

    pendingDeleteBill?.let { b ->
        AlertDialog(
            onDismissRequest = { pendingDeleteBill = null },
            containerColor = DefterdarColors.SurfaceCard,
            title = { Text("Fatura Kaydını Sil", fontWeight = FontWeight.Bold) },
            text = { Text("\"${b.itemName}\" (${b.date}) fatura kaydını silmek istediğinize emin misiniz?") },
            confirmButton = {
                Button(
                    onClick = {
                        val target = b
                        pendingDeleteBill = null
                        onDeleteBill(target)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DefterdarColors.Coral),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Sil", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteBill = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Vazgeç") }
            }
        )
    }
}
