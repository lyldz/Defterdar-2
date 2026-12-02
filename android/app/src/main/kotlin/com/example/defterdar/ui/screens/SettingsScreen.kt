package com.example.defterdar.ui.screens

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.defterdar.BuildConfig
import com.example.defterdar.R
import com.example.defterdar.data.AppSettings
import com.example.defterdar.data.DefterdarApi
import com.example.defterdar.data.LedgerSnapshot
import com.example.defterdar.ui.components.DefterdarCard
import com.example.defterdar.ui.components.DefterdarPrimaryButton
import com.example.defterdar.ui.normalizeServerUrl
import com.example.defterdar.ui.theme.DefterdarColors
import com.example.defterdar.update.AppReleaseInfo
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    initial: AppSettings,
    onSave: suspend (AppSettings) -> Boolean,
    onAddCategory: suspend (group: String, name: String) -> Boolean,
    onSyncGitHub: suspend () -> Unit,
    onReset: suspend () -> Boolean,
    onExport: suspend () -> Unit,
    onImport: suspend (String) -> Boolean,
    availableUpdate: AppReleaseInfo? = null,
    isCheckingUpdate: Boolean = false,
    onCheckUpdate: () -> Unit = {},
    onOpenUpdate: () -> Unit = {},
    snapshot: LedgerSnapshot = LedgerSnapshot(),
    onRefreshLedger: () -> Unit = {},
    onFeedback: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("defterdar_prefs", Context.MODE_PRIVATE) }

    var s by remember(initial) { mutableStateOf(initial) }
    var serverUrl by remember { mutableStateOf(DefterdarApi.baseUrl) }
    var isTestingServer by remember { mutableStateOf(false) }
    var serverTestOk by remember { mutableStateOf("") }
    var serverTestErr by remember { mutableStateOf("") }
    var openingStr by remember(initial) { mutableStateOf(initial.openingBalance.toString()) }
    var aidatStr by remember(initial) { mutableStateOf(initial.monthlyAidatAmount.toString()) }
    var autoLockStr by remember(initial) { mutableStateOf(initial.autoLockMinutes.toString()) }
    var sessionDaysStr by remember(initial) { mutableStateOf(initial.sessionMaxAgeDays.toString()) }
    var cycleDayStr by remember(initial) { mutableStateOf(initial.cycleStartDay.toString()) }
    var ocrEdgeStr by remember(initial) { mutableStateOf(initial.ocrTargetShortEdge.toString()) }
    var toastMsStr by remember(initial) { mutableStateOf(initial.toastDurationMs.toString()) }
    var newCategoryName by remember { mutableStateOf("") }
    var newCategoryGroup by remember { mutableStateOf("expenses") }
    var showResetDialog by remember { mutableStateOf(false) }
    var showPinSheet by remember { mutableStateOf(false) }
    var showCategorySheet by remember { mutableStateOf(false) }

    var isSavingSettings by remember { mutableStateOf(false) }
    var isAddingCategory by remember { mutableStateOf(false) }
    var isSyncingGitHub by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var isImporting by remember { mutableStateOf(false) }
    var isResetting by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!text.isNullOrBlank()) {
                    scope.launch {
                        isImporting = true
                        onImport(text)
                        isImporting = false
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Dosya okunamadı: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { if (!isResetting) showResetDialog = false },
            containerColor = DefterdarColors.SurfaceCard,
            title = { Text("Varsayılanlara Sıfırla", fontWeight = FontWeight.Bold) },
            text = { Text("Tüm sistem ayarları varsayılan değerlere dönsün mü? PIN kodlarınız ve muhasebe verileriniz korunur.") },
            confirmButton = {
                DefterdarPrimaryButton(
                    text = "Sıfırla",
                    loadingText = "Sıfırlanıyor...",
                    isLoading = isResetting,
                    containerColor = DefterdarColors.Coral,
                    onClick = {
                        scope.launch {
                            isResetting = true
                            onReset()
                            isResetting = false
                            showResetDialog = false
                        }
                    }
                )
            },
            dismissButton = {
                TextButton(
                    enabled = !isResetting,
                    onClick = { showResetDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("İptal") }
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // 1. GÜVENLİK & SUNUCU
        item {
            DefterdarCard {
                Text(
                    text = "1. Güvenlik & Sunucu Bağlantısı",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = DefterdarColors.InkPrimary
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it; serverTestOk = ""; serverTestErr = "" },
                    label = { Text("Sunucu URL") },
                    isError = serverUrl.isNotBlank() && normalizeServerUrl(serverUrl) == null,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val valid = normalizeServerUrl(serverUrl)
                            if (valid == null) {
                                serverTestErr = "Geçerli bir URL girin (http:// veya https://)."
                                serverTestOk = ""
                            } else {
                                scope.launch {
                                    isTestingServer = true
                                    serverTestOk = ""
                                    serverTestErr = ""
                                    val res = DefterdarApi.testConnection(valid)
                                    isTestingServer = false
                                    res.onSuccess { ms -> serverTestOk = "Bağlantı başarılı ($ms ms)" }
                                        .onFailure { err -> serverTestErr = err.message ?: "Bağlanılamadı" }
                                }
                            }
                        },
                        enabled = !isTestingServer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("test_server_button")
                    ) {
                        if (isTestingServer) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = DefterdarColors.BrandNavy
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Test ediliyor...", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        } else {
                            Text("Bağlantıyı Test Et", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    OutlinedButton(
                        onClick = { showPinSheet = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pin_users_button")
                    ) {
                        Text("PIN & Kullanıcılar", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (serverTestOk.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(serverTestOk, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DefterdarColors.EmeraldDark)
                }
                if (serverTestErr.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(serverTestErr, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = DefterdarColors.Coral)
                }
                Spacer(Modifier.height(8.dp))
                CleanToggleRow(
                    "PIN Kilidini Etkinleştir",
                    "Kapatılırsa açılışta doğrudan 1. kullanıcı olarak girer",
                    s.lockEnabled
                ) { s = s.copy(lockEnabled = it) }
                CleanToggleRow(
                    "Açılışta Gizli Mod (XXXXXX)",
                    "Tüm parasal tutarları varsayılan olarak maskeler",
                    s.privacyModeDefault
                ) { s = s.copy(privacyModeDefault = it) }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = autoLockStr,
                        onValueChange = { autoLockStr = it },
                        label = { Text("Otomatik Kilit (dk)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sessionDaysStr,
                        onValueChange = { sessionDaysStr = it },
                        label = { Text("Oturum (gün)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 2. MUHASEBE & DÖNEM KURALLARI
        item {
            DefterdarCard {
                Text(
                    text = "2. Muhasebe & Dönem Kuralları",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = DefterdarColors.InkPrimary
                )
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = openingStr,
                        onValueChange = { openingStr = it },
                        label = { Text("Başlangıç Bakiyesi") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = aidatStr,
                        onValueChange = { aidatStr = it },
                        label = { Text("Aylık Aidat") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = cycleDayStr,
                    onValueChange = { cycleDayStr = it },
                    label = { Text("Dönem Başlangıç Günü (1–31)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("TRY", "USD", "EUR").forEach { cur ->
                        FilterChip(
                            selected = s.currency == cur,
                            onClick = { s = s.copy(currency = cur) },
                            label = { Text(cur, fontWeight = FontWeight.SemiBold) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = s.defaultExpenseScope == "ortak",
                        onClick = { s = s.copy(defaultExpenseScope = "ortak") },
                        label = { Text("Varsayılan: Ortak Ev") }
                    )
                    FilterChip(
                        selected = s.defaultExpenseScope == "sahsi",
                        onClick = { s = s.copy(defaultExpenseScope = "sahsi") },
                        label = { Text("Varsayılan: Şahsi") }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = s.defaultPaymentMethod == "Kredi Kartı",
                        onClick = { s = s.copy(defaultPaymentMethod = "Kredi Kartı") },
                        label = { Text("Varsayılan: Kart") }
                    )
                    FilterChip(
                        selected = s.defaultPaymentMethod != "Kredi Kartı",
                        onClick = { s = s.copy(defaultPaymentMethod = "Nakit / Banka Hesabı") },
                        label = { Text("Varsayılan: Nakit") }
                    )
                }
                CleanToggleRow(
                    "Otomatik Fatura / Vodafone / Taş Ocağı Kuralları",
                    "Ev faturalarını Ortak, Vodafone ve Taş Ocağını Şahsi sabitler",
                    s.enforceSpecialRules
                ) { s = s.copy(enforceSpecialRules = it) }
                CleanToggleRow(
                    "Günlük Otomatik Yedekleme",
                    "Her gün ilk kayıtta sunucuda yedek alır",
                    s.autoDailyBackup
                ) { s = s.copy(autoDailyBackup = it) }
                CleanToggleRow(
                    "Otomatik Dönem Kapanış Arşivi",
                    "Dönem sonunda geçmiş dönemi mühürler",
                    s.autoClosingSnapshot
                ) { s = s.copy(autoClosingSnapshot = it) }
                CleanToggleRow(
                    "Dönem Başı Özet Bandı",
                    "Dönem başlangıç günlerinde önceki ay özetini gösterir",
                    s.showMorningClosingBanner
                ) { s = s.copy(showMorningClosingBanner = it) }
            }
        }

        // 3. FİŞ OCR & ARAYÜZ
        item {
            DefterdarCard {
                Text(
                    text = "3. Fiş OCR & Arayüz",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = DefterdarColors.InkPrimary
                )
                Spacer(Modifier.height(8.dp))
                CleanToggleRow("Fiş Otomatik Kırpma", "Arka planı temizleyip fiş kağıdına odaklanır", s.ocrAutoCrop) { s = s.copy(ocrAutoCrop = it) }
                CleanToggleRow("Fiş Otomatik Döndürme", "Yan çekilmiş fiş fotoğraflarını düzeltir", s.ocrAutoRotate) { s = s.copy(ocrAutoRotate = it) }
                CleanToggleRow("Silme Onayı", "Harcama, aidat veya borç silmeden önce onay ister", s.confirmBeforeDelete) { s = s.copy(confirmBeforeDelete = it) }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = ocrEdgeStr,
                        onValueChange = { ocrEdgeStr = it },
                        label = { Text("OCR Kenar (px)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = toastMsStr,
                        onValueChange = { toastMsStr = it },
                        label = { Text("Bildirim (ms)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // KAYDET BUTONU
        item {
            val validUrl = normalizeServerUrl(serverUrl)
            DefterdarPrimaryButton(
                text = "Tüm Ayarları Kaydet",
                loadingText = "Kaydediliyor...",
                isLoading = isSavingSettings,
                enabled = validUrl != null,
                containerColor = DefterdarColors.BrandNavyDark,
                onClick = {
                    if (validUrl == null) {
                        Toast.makeText(context, "Sunucu URL http:// veya https:// ile başlamalı.", Toast.LENGTH_SHORT).show()
                        return@DefterdarPrimaryButton
                    }
                    DefterdarApi.baseUrl = validUrl
                    prefs.edit().putString("server_url", validUrl).apply()
                    val updated = s.copy(
                        openingBalance = openingStr.replace(",", ".").toDoubleOrNull() ?: s.openingBalance,
                        monthlyAidatAmount = (aidatStr.replace(",", ".").toDoubleOrNull() ?: s.monthlyAidatAmount).coerceAtLeast(0.0),
                        autoLockMinutes = (autoLockStr.toIntOrNull() ?: s.autoLockMinutes).coerceIn(1, 60),
                        sessionMaxAgeDays = (sessionDaysStr.toIntOrNull() ?: s.sessionMaxAgeDays).coerceIn(1, 30),
                        cycleStartDay = (cycleDayStr.toIntOrNull() ?: s.cycleStartDay).coerceIn(1, 31),
                        ocrTargetShortEdge = (ocrEdgeStr.toIntOrNull() ?: s.ocrTargetShortEdge).coerceIn(600, 1600),
                        toastDurationMs = (toastMsStr.toIntOrNull() ?: s.toastDurationMs).coerceIn(1500, 8000)
                    )
                    scope.launch {
                        isSavingSettings = true
                        onSave(updated)
                        isSavingSettings = false
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("save_settings_button")
            )
        }

        // 4. KATEGORİ EKLE & YEDEKLEME
        item {
            DefterdarCard {
                Text(
                    text = "4. Yeni Kategori & Yedekleme",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = DefterdarColors.InkPrimary
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = newCategoryGroup == "expenses", onClick = { newCategoryGroup = "expenses" }, label = { Text("Harcama") })
                    FilterChip(selected = newCategoryGroup == "incomes", onClick = { newCategoryGroup = "incomes" }, label = { Text("Gelir") })
                    FilterChip(selected = newCategoryGroup == "hand_debt_subtabs", onClick = { newCategoryGroup = "hand_debt_subtabs" }, label = { Text("Borç Sekmesi") })
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newCategoryName,
                        onValueChange = { newCategoryName = it },
                        placeholder = { Text("Yeni kategori adı...") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    DefterdarPrimaryButton(
                        text = "Ekle",
                        loadingText = "...",
                        isLoading = isAddingCategory,
                        enabled = newCategoryName.isNotBlank(),
                        containerColor = DefterdarColors.BrandNavy,
                        onClick = {
                            val trimmed = newCategoryName.trim()
                            if (trimmed.isNotBlank()) {
                                scope.launch {
                                    isAddingCategory = true
                                    val ok = onAddCategory(newCategoryGroup, trimmed)
                                    isAddingCategory = false
                                    if (ok) newCategoryName = ""
                                }
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("add_category_button")
                    )
                }

                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showCategorySheet = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("manage_categories_button")
                ) {
                    Text("Kategorileri Sırala / Gizle", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = DefterdarColors.SurfaceSubtle)
                Spacer(Modifier.height(12.dp))

                DefterdarPrimaryButton(
                    text = "Private GitHub'a Yedekle",
                    loadingText = "Yedekleniyor...",
                    isLoading = isSyncingGitHub,
                    containerColor = DefterdarColors.Emerald,
                    onClick = {
                        scope.launch {
                            isSyncingGitHub = true
                            onSyncGitHub()
                            isSyncingGitHub = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sync_github_button")
                )

                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                isExporting = true
                                onExport()
                                isExporting = false
                            }
                        },
                        enabled = !isExporting,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            if (isExporting) "Hazırlanıyor..." else "JSON Dışa Aktar",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch("application/json") },
                        enabled = !isImporting,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            if (isImporting) "Aktarılıyor..." else "JSON İçe Aktar",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showResetDialog = true },
                    enabled = !isResetting,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DefterdarColors.Coral),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Varsayılanlara Sıfırla", fontWeight = FontWeight.Bold)
                }
            }
        }

        // 5. UYGULAMA & GÜNCELLEMELER
        item {
            DefterdarCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "5. Uygulama & Güncellemeler",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = DefterdarColors.InkPrimary
                        )
                        Text(
                            text = "Yüklü sürüm: v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            fontSize = 12.sp,
                            color = DefterdarColors.InkSecondary
                        )
                    }
                    if (availableUpdate != null) {
                        Text(
                            text = "v${availableUpdate.versionName} hazır",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = DefterdarColors.EmeraldDark
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (availableUpdate != null) {
                    DefterdarPrimaryButton(
                        text = "v${availableUpdate.versionName} Güncellemesini İndir",
                        containerColor = DefterdarColors.Emerald,
                        onClick = onOpenUpdate,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                }
                OutlinedButton(
                    onClick = onCheckUpdate,
                    enabled = !isCheckingUpdate,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    if (isCheckingUpdate) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = DefterdarColors.BrandNavy
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Güncellemeler denetleniyor...", fontWeight = FontWeight.SemiBold)
                    } else {
                        Text("Güncellemeleri Denetle", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showPinSheet) {
        var u1Name by remember(snapshot.user1Name) { mutableStateOf(snapshot.user1Name) }
        var u1Pin by remember { mutableStateOf("") }
        var u2Enabled by remember(snapshot.user2Enabled) { mutableStateOf(snapshot.user2Enabled) }
        var u2Name by remember(snapshot.user2Name) { mutableStateOf(snapshot.user2Name) }
        var u2Pin by remember { mutableStateOf("") }
        var err by remember { mutableStateOf("") }
        var saving by remember { mutableStateOf(false) }

        val u1PinTooShort = u1Pin.isNotEmpty() && u1Pin.length < 4
        val u2PinTooShort = u2Enabled && u2Pin.isNotEmpty() && u2Pin.length < 4
        val canSaveUsers = !saving && u1Name.isNotBlank() && !u1PinTooShort && (!u2Enabled || (u2Name.isNotBlank() && !u2PinTooShort))

        ModalBottomSheet(
            onDismissRequest = { if (!saving) showPinSheet = false },
            containerColor = DefterdarColors.SurfaceCard,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("PIN & Kullanıcı Yönetimi", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = DefterdarColors.InkPrimary)
                Text("Boş bırakılan PIN alanları değiştirilmez. Yeni PIN en az 4 hane olmalıdır.", fontSize = 12.sp, color = DefterdarColors.InkSecondary)

                OutlinedTextField(
                    value = u1Name,
                    onValueChange = { u1Name = it; err = "" },
                    label = { Text("1. Kullanıcı Adı") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = u1Pin,
                    onValueChange = { if (it.length <= 8) { u1Pin = it.filter(Char::isDigit); err = "" } },
                    label = { Text("1. Kullanıcı Yeni PIN (isteğe bağlı)") },
                    isError = u1PinTooShort,
                    supportingText = if (u1PinTooShort) {
                        { Text("En az 4 rakam olmalı", fontSize = 11.sp) }
                    } else null,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = DefterdarColors.SurfaceSubtle)
                CleanToggleRow(
                    "2. Kullanıcıyı Etkinleştir",
                    "Ortak ev görünümü için ikinci kullanıcı PIN girişi",
                    u2Enabled
                ) { u2Enabled = it }

                if (u2Enabled) {
                    OutlinedTextField(
                        value = u2Name,
                        onValueChange = { u2Name = it; err = "" },
                        label = { Text("2. Kullanıcı Adı") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = u2Pin,
                        onValueChange = { if (it.length <= 8) { u2Pin = it.filter(Char::isDigit); err = "" } },
                        label = { Text("2. Kullanıcı Yeni PIN (isteğe bağlı)") },
                        isError = u2PinTooShort,
                        supportingText = if (u2PinTooShort) {
                            { Text("En az 4 rakam olmalı", fontSize = 11.sp) }
                        } else null,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (err.isNotEmpty()) {
                    Text(err, color = DefterdarColors.Coral, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                DefterdarPrimaryButton(
                    text = "Kullanıcı Ayarlarını Kaydet",
                    loadingText = "Kaydediliyor...",
                    isLoading = saving,
                    enabled = canSaveUsers,
                    containerColor = DefterdarColors.BrandNavyDark,
                    onClick = {
                        if (u1PinTooShort) {
                            err = "1. Kullanıcı PIN en az 4 rakam olmalı."
                            return@DefterdarPrimaryButton
                        }
                        if (u2PinTooShort) {
                            err = "2. Kullanıcı PIN en az 4 rakam olmalı."
                            return@DefterdarPrimaryButton
                        }
                        scope.launch {
                            saving = true
                            val res = DefterdarApi.updateSecurityUsers(
                                user1Name = u1Name.trim(),
                                user1NewPin = u1Pin.ifBlank { null },
                                user2Enabled = u2Enabled,
                                user2Name = if (u2Enabled) u2Name.trim() else null,
                                user2NewPin = if (u2Enabled) u2Pin.ifBlank { null } else null
                            )
                            saving = false
                            res.onSuccess { msg ->
                                showPinSheet = false
                                onFeedback(msg)
                                onRefreshLedger()
                            }.onFailure { e ->
                                err = e.message ?: "Kaydedilemedi."
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showCategorySheet) {
        var manageGroup by remember { mutableStateOf("expenses") }
        val baseList = when (manageGroup) {
            "incomes" -> snapshot.incomeCategories
            "bank_deductions" -> snapshot.deductionCategories
            else -> snapshot.expenseCategories
        }
        var workingList by remember(manageGroup, baseList) { mutableStateOf(baseList) }
        var hiddenSet by remember(snapshot.hiddenCategories) { mutableStateOf(snapshot.hiddenCategories.toSet()) }
        var busy by remember { mutableStateOf(false) }
        var sheetErr by remember { mutableStateOf("") }

        ModalBottomSheet(
            onDismissRequest = { if (!busy) showCategorySheet = false },
            containerColor = DefterdarColors.SurfaceCard,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Kategorileri Sırala / Gizle", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = DefterdarColors.InkPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = manageGroup == "expenses", onClick = { manageGroup = "expenses"; sheetErr = "" }, label = { Text("Harcama") })
                    FilterChip(selected = manageGroup == "incomes", onClick = { manageGroup = "incomes"; sheetErr = "" }, label = { Text("Gelir") })
                    FilterChip(selected = manageGroup == "bank_deductions", onClick = { manageGroup = "bank_deductions"; sheetErr = "" }, label = { Text("Kesinti") })
                }

                if (sheetErr.isNotEmpty()) {
                    Text(sheetErr, color = DefterdarColors.Coral, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(workingList) { idx, cat ->
                        val isHidden = cat in hiddenSet
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isHidden) DefterdarColors.SurfaceSubtle else DefterdarColors.SurfaceCard,
                            border = BorderStroke(1.dp, DefterdarColors.BorderHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isHidden) "$cat (Gizli)" else cat,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isHidden) DefterdarColors.InkMuted else DefterdarColors.InkPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        enabled = !busy && idx > 0,
                                        onClick = {
                                            val prev = workingList
                                            val next = workingList.toMutableList()
                                            val tmp = next[idx - 1]
                                            next[idx - 1] = next[idx]
                                            next[idx] = tmp
                                            workingList = next
                                            sheetErr = ""
                                            scope.launch {
                                                busy = true
                                                val ok = DefterdarApi.reorderCategories(manageGroup, next)
                                                busy = false
                                                if (ok) {
                                                    onRefreshLedger()
                                                } else {
                                                    workingList = prev
                                                    sheetErr = "Sıralama kaydedilemedi."
                                                }
                                            }
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_arrow_up),
                                            contentDescription = "Yukarı Taşı",
                                            tint = if (!busy && idx > 0) DefterdarColors.InkPrimary else DefterdarColors.InkMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        enabled = !busy && idx < workingList.lastIndex,
                                        onClick = {
                                            val prev = workingList
                                            val next = workingList.toMutableList()
                                            val tmp = next[idx + 1]
                                            next[idx + 1] = next[idx]
                                            next[idx] = tmp
                                            workingList = next
                                            sheetErr = ""
                                            scope.launch {
                                                busy = true
                                                val ok = DefterdarApi.reorderCategories(manageGroup, next)
                                                busy = false
                                                if (ok) {
                                                    onRefreshLedger()
                                                } else {
                                                    workingList = prev
                                                    sheetErr = "Sıralama kaydedilemedi."
                                                }
                                            }
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_arrow_down),
                                            contentDescription = "Aşağı Taşı",
                                            tint = if (!busy && idx < workingList.lastIndex) DefterdarColors.InkPrimary else DefterdarColors.InkMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    TextButton(
                                        enabled = !busy,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        onClick = {
                                            sheetErr = ""
                                            scope.launch {
                                                busy = true
                                                val ok = DefterdarApi.toggleHideCategory(manageGroup, cat)
                                                busy = false
                                                if (ok) {
                                                    hiddenSet = if (isHidden) hiddenSet - cat else hiddenSet + cat
                                                    onRefreshLedger()
                                                } else {
                                                    sheetErr = "Kategori durumu güncellenemedi."
                                                }
                                            }
                                        }
                                    ) {
                                        Text(
                                            text = if (isHidden) "Göster" else "Gizle",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isHidden) DefterdarColors.EmeraldDark else DefterdarColors.Coral
                                        )
                                    }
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
private fun CleanToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = DefterdarColors.InkPrimary)
            Text(subtitle, fontSize = 11.sp, color = DefterdarColors.InkSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
