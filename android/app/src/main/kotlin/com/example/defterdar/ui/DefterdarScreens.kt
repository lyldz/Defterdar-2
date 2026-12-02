package com.example.defterdar.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.defterdar.R
import com.example.defterdar.data.*
import com.example.defterdar.ui.components.DefterdarLoadingSkeleton
import com.example.defterdar.ui.components.DefterdarPrimaryButton
import com.example.defterdar.ui.screens.*
import com.example.defterdar.ui.theme.DefterdarColors
import com.example.defterdar.ui.viewmodel.DefterdarViewModel
import com.example.defterdar.update.AppReleaseInfo
import com.example.defterdar.update.NotificationHelper
import com.example.defterdar.update.UpdateManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DefterdarApp(
    openUpdateSignal: Int = 0,
    vm: DefterdarViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val ui by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showCycleSheet by remember { mutableStateOf(false) }
    var showUpdateSheet by remember { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* izin sonucu NotificationHelper içinde dinamik kontrol edilir */ }

    LaunchedEffect(Unit) {
        vm.initCacheContext(context)
        val prefs = context.getSharedPreferences("defterdar_prefs", Context.MODE_PRIVATE)
        val savedUrl = prefs.getString("server_url", null)
        if (!savedUrl.isNullOrBlank()) {
            DefterdarApi.baseUrl = savedUrl
        }
        vm.checkInitialAuth()
    }

    LaunchedEffect(ui.isUnlocked) {
        if (ui.isUnlocked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val prefs = context.getSharedPreferences("defterdar_prefs", Context.MODE_PRIVATE)
            if (!NotificationHelper.hasNotificationPermission(context) && !prefs.getBoolean("notif_permission_asked", false)) {
                prefs.edit().putBoolean("notif_permission_asked", true).apply()
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(openUpdateSignal) {
        if (openUpdateSignal > 0) {
            vm.checkForUpdates(force = true)
            showUpdateSheet = true
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> vm.onAppBackgrounded()
                Lifecycle.Event.ON_START -> vm.onAppForegrounded()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun showFeedback(msg: String) {
        scope.launch(Dispatchers.Main) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    fun showFeedbackWithUndo(msg: String, onUndo: suspend () -> Boolean) {
        scope.launch(Dispatchers.Main) {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = "Geri Al",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                val restored = onUndo()
                if (restored) {
                    vm.refreshLedger()
                    snackbarHostState.showSnackbar("Kayıt geri alındı.", duration = SnackbarDuration.Short)
                } else {
                    snackbarHostState.showSnackbar("Kayıt geri alınamadı.", duration = SnackbarDuration.Short)
                }
            }
        }
    }

    suspend fun editRecord(path: String, body: Map<String, Any>): Boolean {
        val ok = DefterdarApi.updateRecord(path, org.json.JSONObject(body))
        if (ok) {
            showFeedback("Kayıt güncellendi.")
            vm.refreshLedger()
        }
        return ok
    }

    suspend fun updateExpenseItem(
        id: String,
        date: String,
        merchant: String,
        name: String,
        cat: String,
        qty: Double,
        total: Double,
        expScope: String,
        payment: String
    ): Boolean {
        val ok = DefterdarApi.updateExpense(id, date, merchant, name, cat, qty, total, expScope, payment)
        if (ok) {
            showFeedback("Harcama güncellendi.")
            vm.refreshLedger()
        } else {
            showFeedback("Harcama güncellenemedi.")
        }
        return ok
    }

    fun deleteExpenseWithUndo(item: ExpenseItem) {
        scope.launch {
            if (DefterdarApi.deleteExpense(item.id)) {
                vm.refreshLedger()
                showFeedbackWithUndo("Harcama silindi.") {
                    DefterdarApi.addExpense(
                        date = item.date.ifBlank { todayIso() },
                        merchant = item.merchant.ifBlank { "Genel" },
                        itemName = item.itemName,
                        category = item.category,
                        amount = item.totalPrice,
                        scope = item.expenseScope,
                        paymentMethod = item.paymentMethod,
                        isTasOcagi = item.isTasOcagi,
                        notes = item.notes
                    )
                }
            } else {
                showFeedback("Harcama silinemedi.")
            }
        }
    }

    if (ui.isCheckingAuth) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DefterdarColors.CanvasBg),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = DefterdarColors.BrandNavy)
        }
        return
    }

    if (!ui.isUnlocked) {
        PinLockScreen(onUnlockSuccess = { vm.onUnlockSuccess() })
        return
    }

    BackHandler(enabled = ui.activeTab != 0) {
        vm.selectTab(0)
    }

    Scaffold(
        containerColor = DefterdarColors.CanvasBg,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = DefterdarColors.SurfaceCard,
                        titleContentColor = DefterdarColors.InkPrimary,
                        actionIconContentColor = DefterdarColors.InkSecondary
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_brand_badge),
                                contentDescription = "Defterdar Logo",
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                            )
                            if (ui.activeTab == 5) {
                                Text(
                                    text = "Ayarlar",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = DefterdarColors.InkPrimary
                                )
                            } else {
                                Surface(
                                    onClick = { if (ui.snapshot.availableCycles.isNotEmpty()) showCycleSheet = true },
                                    enabled = ui.snapshot.availableCycles.isNotEmpty(),
                                    shape = RoundedCornerShape(999.dp),
                                    color = DefterdarColors.SurfaceSubtle,
                                    border = BorderStroke(1.dp, DefterdarColors.BorderHairline),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("cycle_selector_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = ui.snapshot.cycleLabel.ifBlank { "Defterdar" },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = DefterdarColors.InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (ui.snapshot.availableCycles.isNotEmpty()) {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_chevron_down),
                                                contentDescription = "Dönem Seç",
                                                tint = DefterdarColors.InkSecondary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { vm.togglePrivacy() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("privacy_toggle_button")
                        ) {
                            Icon(
                                painter = painterResource(id = if (ui.privacyMode) R.drawable.ic_eye_off else R.drawable.ic_eye_open),
                                contentDescription = if (ui.privacyMode) "Tutarları Göster" else "Tutarları Gizle",
                                tint = if (ui.privacyMode) DefterdarColors.BrandNavy else DefterdarColors.InkSecondary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        IconButton(
                            onClick = { vm.selectTab(if (ui.activeTab == 5) 0 else 5) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("settings_button")
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_settings_gear),
                                contentDescription = "Ayarlar",
                                tint = if (ui.activeTab == 5) DefterdarColors.BrandNavy else DefterdarColors.InkSecondary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        IconButton(
                            onClick = { vm.lockNow() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("lock_button")
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_lock_closed),
                                contentDescription = "Kilitle",
                                tint = DefterdarColors.InkSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                )
                HorizontalDivider(color = DefterdarColors.BorderHairline)
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = DefterdarColors.BorderHairline)
                NavigationBar(
                    containerColor = DefterdarColors.SurfaceCard,
                    tonalElevation = 0.dp
                ) {
                    val items = listOf(
                        Triple(R.drawable.ic_nav_wallet, "Bakiye", "nav_bakiye"),
                        Triple(R.drawable.ic_nav_receipt, "Harcamalar", "nav_harcamalar"),
                        Triple(R.drawable.ic_nav_add, "Ekle", "nav_ekle"),
                        Triple(R.drawable.ic_nav_bills, "Faturalar", "nav_faturalar"),
                        Triple(R.drawable.ic_nav_debts, "Borçlar", "nav_borclar")
                    )
                    items.forEachIndexed { index, (iconRes, label, tag) ->
                        val isSel = ui.activeTab == index
                        val isCenterAdd = index == 2
                        NavigationBarItem(
                            selected = isSel,
                            onClick = { vm.selectTab(index) },
                            modifier = Modifier.testTag(tag),
                            icon = {
                                if (isCenterAdd) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSel) DefterdarColors.BrandNavy else DefterdarColors.BrandNavyDark,
                                        shadowElevation = if (isSel) 2.dp else 1.dp
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(id = iconRes),
                                                contentDescription = label,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                } else {
                                    Icon(
                                        painter = painterResource(id = iconRes),
                                        contentDescription = label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = label,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = DefterdarColors.BrandNavy,
                                selectedTextColor = DefterdarColors.BrandNavy,
                                indicatorColor = if (isCenterAdd) Color.Transparent else DefterdarColors.BrandNavySoft,
                                unselectedIconColor = DefterdarColors.InkMuted,
                                unselectedTextColor = DefterdarColors.InkMuted
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (ui.isOfflinePreview) {
                val savedStr = LedgerCache.formatSavedTime(ui.offlineCachedAtMs)
                Surface(
                    color = DefterdarColors.GoldSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (savedStr.isNotBlank()) "Çevrimdışı Önizleme • Son veri: $savedStr" else "Çevrimdışı Önizleme",
                            fontSize = 12.sp,
                            color = DefterdarColors.GoldDark,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { vm.refreshLedger() },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Yenile", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DefterdarColors.GoldDark)
                        }
                    }
                }
            }

            ui.errorMessage?.let { err ->
                Surface(
                    color = DefterdarColors.CoralSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = err,
                            fontSize = 12.sp,
                            color = DefterdarColors.CoralDark,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { vm.refreshLedger() },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Tekrar Dene", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DefterdarColors.CoralDark)
                        }
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                if (ui.isLoading && ui.snapshot.expenses.isEmpty()) {
                    DefterdarLoadingSkeleton()
                } else {
                    Crossfade(
                        targetState = ui.activeTab,
                        animationSpec = tween(durationMillis = 180),
                        label = "tabCrossfade"
                    ) { tab ->
                        when (tab) {
                            0 -> OverviewScreen(
                                snapshot = ui.snapshot,
                                privacyMode = ui.privacyMode,
                                isRefreshing = ui.isRefreshing,
                                onRefresh = { vm.refreshLedger(isPullRefresh = true) },
                                onOpenExpensesWithScope = { vm.openExpensesWithScope(it) },
                                onOpenExpensesWithGroup = { vm.openExpensesWithGroup(it) },
                                onOpenExpensesWithQuery = { vm.openExpensesWithQuery(it) },
                                onGoTab = { vm.selectTab(it) },
                                onOpenEntryMode = { vm.openEntryWithMode(it) },
                                onApplyRecurring = { id, amount, date ->
                                    val ok = DefterdarApi.applyRecurring(id, amount, date)
                                    if (ok) { showFeedback("Tekrarlayan işlem eklendi."); vm.refreshLedger() }
                                    ok
                                },
                                onDeleteRecurring = { id ->
                                    val ok = DefterdarApi.deleteRecurring(id)
                                    showFeedback(if (ok) "Tekrarlayan işlem silindi." else "Silinemedi.")
                                    if (ok) vm.refreshLedger()
                                    ok
                                },
                                onSaveBudgets = { b ->
                                    val ok = DefterdarApi.updateBudgets(b)
                                    if (ok) { showFeedback("Bütçe limitleri kaydedildi."); vm.refreshLedger() }
                                    ok
                                },
                                availableUpdate = ui.availableUpdate,
                                onOpenUpdate = { showUpdateSheet = true }
                            )

                            1 -> ExpensesScreen(
                                snapshot = ui.snapshot,
                                privacyMode = ui.privacyMode,
                                initialScopeFilter = ui.initialExpenseScopeFilter,
                                initialGroupFilter = ui.initialExpenseGroupFilter,
                                initialSearchQuery = ui.initialExpenseSearchQuery,
                                filterNonce = ui.expenseFilterNonce,
                                isRefreshing = ui.isRefreshing,
                                onRefresh = { vm.refreshLedger(isPullRefresh = true) },
                                onToggleScope = { id ->
                                    val ok = DefterdarApi.toggleExpenseScope(id)
                                    if (ok) {
                                        showFeedback("Ortak / Şahsi kapsamı güncellendi.")
                                        vm.refreshLedger()
                                    } else {
                                        showFeedback("Bu kalem kilitli veya değiştirilemedi.")
                                    }
                                    ok
                                },
                                onUpdateExpense = { id, date, merchant, name, cat, qty, total, expScope, payment ->
                                    updateExpenseItem(id, date, merchant, name, cat, qty, total, expScope, payment)
                                },
                                onDelete = { item -> deleteExpenseWithUndo(item) },
                                onGoEntry = { vm.openEntryWithMode(0) }
                            )

                            2 -> EntryScreen(
                                snapshot = ui.snapshot,
                                initialMode = ui.initialEntryMode,
                                modeNonce = ui.entryModeNonce,
                                onSaved = { msg ->
                                    showFeedback(msg)
                                    vm.refreshLedger()
                                }
                            )

                            3 -> BillsScreen(
                                snapshot = ui.snapshot,
                                privacyMode = ui.privacyMode,
                                isRefreshing = ui.isRefreshing,
                                onRefresh = { vm.refreshLedger(isPullRefresh = true) },
                                onPayAidat = { id ->
                                    val ok = DefterdarApi.markAidatPaid(id)
                                    if (ok) {
                                        showFeedback("Aidat ödendi olarak işlendi.")
                                        vm.refreshLedger()
                                    } else {
                                        showFeedback("Aidat ödenemedi.")
                                    }
                                    ok
                                },
                                onDeleteAidat = { aidat ->
                                    scope.launch {
                                        if (DefterdarApi.deleteAidat(aidat.id)) {
                                            vm.refreshLedger()
                                            val restoreKey = aidat.monthKey.ifBlank { currentMonthIso() }
                                            showFeedbackWithUndo("Aidat kaydı silindi.") {
                                                DefterdarApi.addAidatMonth(restoreKey, aidat.amount, aidat.status, aidat.notes)
                                            }
                                        } else {
                                            showFeedback("Aidat kaydı silinemedi.")
                                        }
                                    }
                                },
                                onUpdateBill = { id, date, merchant, name, cat, qty, total, expScope, payment ->
                                    updateExpenseItem(id, date, merchant, name, cat, qty, total, expScope, payment)
                                },
                                onDeleteBill = { bill -> deleteExpenseWithUndo(bill) },
                                onAddBillClick = { vm.openEntryWithMode(2) },
                                onEditRecord = { path, body -> editRecord(path, body) }
                            )

                            4 -> DebtsScreen(
                                snapshot = ui.snapshot,
                                privacyMode = ui.privacyMode,
                                isRefreshing = ui.isRefreshing,
                                onRefresh = { vm.refreshLedger(isPullRefresh = true) },
                                onPayHandDebt = { id, amt, dt ->
                                    val ok = DefterdarApi.payHandDebt(id, amt, dt)
                                    if (ok) { showFeedback("Borç ödemesi işlendi."); vm.refreshLedger() }
                                    ok
                                },
                                onDeleteHandDebt = { debt ->
                                    scope.launch {
                                        if (DefterdarApi.deleteHandDebt(debt.id)) {
                                            vm.refreshLedger()
                                            showFeedbackWithUndo("Borç kaydı silindi.") {
                                                DefterdarApi.addHandDebt(
                                                    subtab = debt.subtab,
                                                    creditor = debt.creditor,
                                                    assetType = debt.assetType,
                                                    amount = debt.remainingAmount.coerceAtLeast(debt.originalAmount),
                                                    borrowDate = debt.borrowDate.ifBlank { todayIso() },
                                                    notes = debt.notes
                                                )
                                            }
                                        } else {
                                            showFeedback("Borç kaydı silinemedi.")
                                        }
                                    }
                                },
                                onPayCreditCard = { id, amt, dt ->
                                    val ok = DefterdarApi.payCreditCard(id, amt, dt)
                                    if (ok) { showFeedback("Kart ödemesi işlendi."); vm.refreshLedger() }
                                    ok
                                },
                                onDeleteCreditCard = { card ->
                                    scope.launch {
                                        if (DefterdarApi.deleteCreditCard(card.id)) {
                                            vm.refreshLedger()
                                            showFeedbackWithUndo("Kart borcu silindi.") {
                                                DefterdarApi.addCreditCard(
                                                    bankName = card.bankName,
                                                    cardName = card.cardName,
                                                    statementDebt = card.remainingDebt.coerceAtLeast(card.statementDebt),
                                                    minPayment = card.minPayment,
                                                    dueDate = card.dueDate
                                                )
                                            }
                                        } else {
                                            showFeedback("Kart borcu silinemedi.")
                                        }
                                    }
                                },
                                onDeleteIncome = { inc ->
                                    scope.launch {
                                        if (DefterdarApi.deleteIncome(inc.id)) {
                                            vm.refreshLedger()
                                            showFeedbackWithUndo("Gelir kaydı silindi.") {
                                                DefterdarApi.addIncome(
                                                    date = inc.date.ifBlank { todayIso() },
                                                    category = inc.category,
                                                    title = inc.title,
                                                    amount = inc.amount
                                                )
                                            }
                                        } else {
                                            showFeedback("Gelir kaydı silinemedi.")
                                        }
                                    }
                                },
                                onDeleteDeduction = { ded ->
                                    scope.launch {
                                        if (DefterdarApi.deleteBankDeduction(ded.id)) {
                                            vm.refreshLedger()
                                            showFeedbackWithUndo("Banka kesintisi silindi.") {
                                                DefterdarApi.addBankDeduction(
                                                    date = ded.date.ifBlank { todayIso() },
                                                    category = ded.category,
                                                    bankName = ded.bankName,
                                                    title = ded.title,
                                                    amount = ded.amount
                                                )
                                            }
                                        } else {
                                            showFeedback("Banka kesintisi silinemedi.")
                                        }
                                    }
                                },
                                onUpdateGoldPrices = { g24, g22, cey, yar, tam, cum, usd, eur ->
                                    val ok = DefterdarApi.updateGoldPrices(g24, g22, cey, yar, tam, cum, usd, eur)
                                    if (ok) { showFeedback("Altın & döviz kurları güncellendi."); vm.refreshLedger() }
                                    ok
                                },
                                onAddDebtClick = { vm.openEntryWithMode(4) },
                                onEditRecord = { path, body -> editRecord(path, body) },
                                onAddSettlement = { cycleStart, amount, notes ->
                                    val ok = DefterdarApi.addSettlement(cycleStart = cycleStart, amount = amount, notes = notes)
                                    if (ok) {
                                        showFeedback("Mahsuplaşma kaydı eklendi.")
                                        vm.refreshLedger()
                                    }
                                    ok
                                }
                            )

                            5 -> SettingsScreen(
                                initial = ui.snapshot.settings,
                                onSave = { updated ->
                                    val ok = DefterdarApi.updateSettings(updated)
                                    if (ok) {
                                        showFeedback("Ayarlar kaydedildi.")
                                        vm.refreshLedger()
                                    } else {
                                        showFeedback("Ayarlar kaydedilemedi.")
                                    }
                                    ok
                                },
                                onAddCategory = { grp, name ->
                                    val ok = DefterdarApi.addCategory(grp, name)
                                    if (ok) {
                                        showFeedback("\"$name\" kategorisi eklendi.")
                                        vm.refreshLedger()
                                    } else {
                                        showFeedback("Kategori eklenemedi.")
                                    }
                                    ok
                                },
                                onSyncGitHub = {
                                    val res = DefterdarApi.syncGitHub()
                                    res.onSuccess { showFeedback(it) }
                                        .onFailure { showFeedback(it.message ?: "GitHub yedeği başarısız.") }
                                },
                                onReset = {
                                    val ok = DefterdarApi.resetSettings()
                                    if (ok) {
                                        showFeedback("Ayarlar varsayılanlara sıfırlandı.")
                                        vm.refreshLedger()
                                    } else {
                                        showFeedback("Sıfırlama başarısız.")
                                    }
                                    ok
                                },
                                onExport = {
                                    val res = DefterdarApi.exportSettingsJson()
                                    res.onSuccess { jsonText ->
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/json"
                                            putExtra(Intent.EXTRA_SUBJECT, "defterdar-ayarlar.json")
                                            putExtra(Intent.EXTRA_TEXT, jsonText)
                                        }
                                        context.startActivity(Intent.createChooser(share, "Ayarları Dışa Aktar"))
                                    }.onFailure { err ->
                                        Toast.makeText(context, err.message ?: "Hata", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onImport = { rawJson ->
                                    val ok = DefterdarApi.importSettingsJson(rawJson)
                                    if (ok) {
                                        showFeedback("Ayarlar içe aktarıldı.")
                                        vm.refreshLedger()
                                    } else {
                                        showFeedback("Geçersiz JSON dosyası.")
                                    }
                                    ok
                                },
                                availableUpdate = ui.availableUpdate,
                                isCheckingUpdate = ui.isCheckingUpdate,
                                onCheckUpdate = {
                                    vm.checkForUpdates(
                                        force = true,
                                        onFound = { showUpdateSheet = true },
                                        onMessage = { msg -> showFeedback(msg) }
                                    )
                                },
                                onOpenUpdate = { showUpdateSheet = true },
                                snapshot = ui.snapshot,
                                onRefreshLedger = { vm.refreshLedger() },
                                onFeedback = { showFeedback(it) }
                            )
                        }
                    }
                }

                // Sakin arduvaz bildirim + Geri Al (Undo) aksiyonu (üstte: alt butonları kapatmaz)
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = DefterdarColors.BrandNavyDark,
                        contentColor = Color.White,
                        actionColor = Color(0xFF6EE7B7),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }
        }
    }

    if (showCycleSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCycleSheet = false },
            containerColor = DefterdarColors.SurfaceCard,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Hesap Dönemi Seçin", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = DefterdarColors.InkPrimary)
                Spacer(Modifier.height(4.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ui.snapshot.availableCycles, key = { it.start }) { cycle ->
                        val isCurrent = cycle.start == ui.snapshot.cycleStart
                        Surface(
                            onClick = {
                                showCycleSheet = false
                                vm.selectCycle(cycle.start)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCurrent) DefterdarColors.BrandNavySoft else DefterdarColors.SurfaceSubtle,
                            border = BorderStroke(1.dp, if (isCurrent) DefterdarColors.BrandNavyBorder else Color.Transparent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = cycle.label,
                                    fontSize = 14.sp,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isCurrent) DefterdarColors.BrandNavy else DefterdarColors.InkPrimary
                                )
                                if (isCurrent) {
                                    Text("Aktif", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DefterdarColors.BrandNavy)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val pendingUpdate = ui.availableUpdate
    if (showUpdateSheet && pendingUpdate != null) {
        UpdateAvailableSheet(
            release = pendingUpdate,
            onDismiss = { showUpdateSheet = false },
            onFeedback = { showFeedback(it) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UpdateAvailableSheet(
    release: AppReleaseInfo,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isDownloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var errorText by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        containerColor = DefterdarColors.SurfaceCard,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_brand_badge),
                    contentDescription = "Defterdar Logo",
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column {
                    Text(
                        text = "Defterdar v${release.versionName}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = DefterdarColors.InkPrimary
                    )
                    val sizeText = UpdateManager.formatFileSize(release.apkSize)
                    Text(
                        text = if (sizeText.isNotBlank()) "Yeni sürüm hazır • $sizeText" else "Yeni sürüm hazır",
                        fontSize = 12.sp,
                        color = DefterdarColors.EmeraldDark,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (release.releaseNotes.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DefterdarColors.SurfaceSubtle,
                    border = BorderStroke(1.dp, DefterdarColors.BorderHairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                ) {
                    Text(
                        text = release.releaseNotes,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = DefterdarColors.InkPrimary,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp)
                    )
                }
            }

            if (isDownloading) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("APK indiriliyor...", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = DefterdarColors.InkSecondary)
                        Text("${(progress * 100).toInt()}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DefterdarColors.BrandNavy)
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = DefterdarColors.Emerald,
                        trackColor = DefterdarColors.SurfaceSubtle,
                        drawStopIndicator = {}
                    )
                }
            }

            if (errorText.isNotBlank()) {
                Text(errorText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = DefterdarColors.Coral)
            }

            DefterdarPrimaryButton(
                text = "İndir ve Kur",
                loadingText = "İndiriliyor...",
                isLoading = isDownloading,
                containerColor = DefterdarColors.Emerald,
                onClick = {
                    if (!UpdateManager.canRequestPackageInstalls(context)) {
                        onFeedback("Önce Defterdar için uygulama yükleme iznini açın.")
                        UpdateManager.openInstallPermissionSettings(context)
                        return@DefterdarPrimaryButton
                    }
                    scope.launch {
                        isDownloading = true
                        progress = 0f
                        errorText = ""
                        val res = UpdateManager.downloadApk(
                            context = context,
                            baseUrl = DefterdarApi.baseUrl,
                            release = release,
                            onProgress = { p -> progress = p }
                        )
                        isDownloading = false
                        res.onSuccess { file ->
                            onDismiss()
                            UpdateManager.launchApkInstaller(context, file)
                        }.onFailure { err ->
                            errorText = err.message ?: "APK indirilemedi."
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
