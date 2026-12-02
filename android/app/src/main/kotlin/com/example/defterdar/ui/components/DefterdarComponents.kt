package com.example.defterdar.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.defterdar.R
import com.example.defterdar.ui.isValidIsoDate
import com.example.defterdar.ui.theme.DefterdarColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Standart Defterdar kart yüzeyi: sakin beyaz zemin, ince 1dp kenarlık ve dengeli iç boşluk.
 */
@Composable
fun DefterdarCard(
    modifier: Modifier = Modifier,
    containerColor: Color = DefterdarColors.SurfaceCard,
    borderColor: Color = DefterdarColors.BorderHairline,
    cornerRadius: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 0.5.dp
        ) {
            Column(modifier = Modifier.padding(16.dp), content = content)
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 0.5.dp
        ) {
            Column(modifier = Modifier.padding(16.dp), content = content)
        }
    }
}

/**
 * Sade bölüm başlığı ve 48dp erişilebilir dokunma alanına sahip sağ aksiyon etiketi.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = DefterdarColors.InkPrimary,
            modifier = Modifier.weight(1f)
        )
        if (actionText != null && onActionClick != null) {
            TextButton(
                onClick = onActionClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = actionText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DefterdarColors.BrandNavy
                )
            }
        }
    }
}

/**
 * Yumuşak arka planlı durum / kapsam etiketi (örn. Ortak Ev, Şahsi, Ödendi).
 */
@Composable
fun StatusPill(
    text: String,
    bgColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1
        )
    }
}

/**
 * Yükleniyor göstergeli standart birincil aksiyon butonu (min 48dp yükseklik, net disabled/loading durumu).
 */
@Composable
fun DefterdarPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    loadingText: String = "Kaydediliyor...",
    containerColor: Color = DefterdarColors.BrandNavyDark
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = Color.White,
            disabledContainerColor = DefterdarColors.SurfaceSubtle,
            disabledContentColor = DefterdarColors.InkMuted
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = DefterdarColors.InkSecondary
            )
            Spacer(Modifier.width(8.dp))
            Text(loadingText, fontWeight = FontWeight.SemiBold)
        } else {
            Text(text, fontWeight = FontWeight.Bold)
        }
    }
}

/** Takvim düğmeli tarih alanı (YYYY-AA-GG); elle yazmak da serbest, anlık format doğrulamalı. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String = "Tarih",
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }
    val hasFormatError = value.isNotBlank() && !isValidIsoDate(value)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = hasFormatError,
        supportingText = if (hasFormatError) {
            { Text("YYYY-AA-GG formatında olmalı", fontSize = 11.sp) }
        } else null,
        trailingIcon = {
            IconButton(
                onClick = { showPicker = true },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_calendar),
                    contentDescription = "Takvimden Tarih Seç",
                    tint = DefterdarColors.InkSecondary,
                    modifier = Modifier.size(19.dp)
                )
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth()
    )
    if (showPicker) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        onValueChange(
                            SimpleDateFormat("yyyy-MM-dd", Locale.US)
                                .apply { timeZone = TimeZone.getTimeZone("UTC") }
                                .format(Date(it))
                        )
                    }
                    showPicker = false
                }) { Text("Seç", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("İptal") } }
        ) { DatePicker(state = state) }
    }
}

/** Aramalı kategori seçici; sık kullanılanlar üstte, 48dp erişilebilir satırlar. */
@Composable
fun CategoryPickerDialog(
    categories: List<String>,
    usage: Map<String, Int>,
    selected: String,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val trLocale = Locale.forLanguageTag("tr-TR")
    val shown = remember(categories, usage, query) {
        val q = query.trim().lowercase(trLocale)
        categories.filter { q.isEmpty() || it.lowercase(trLocale).contains(q) }
            .sortedByDescending { usage[it] ?: 0 }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DefterdarColors.SurfaceCard,
        title = { Text("Kategori Seçin", fontWeight = FontWeight.Bold, color = DefterdarColors.InkPrimary) },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Kategori ara...", fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_search),
                            contentDescription = null,
                            tint = DefterdarColors.InkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_close),
                                    contentDescription = "Temizle",
                                    tint = DefterdarColors.InkSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                if (shown.isEmpty()) {
                    Text(
                        "Eşleşen kategori bulunamadı.",
                        fontSize = 13.sp,
                        color = DefterdarColors.InkMuted,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(shown) { c ->
                            val isSel = c == selected
                            Surface(
                                onClick = { onPick(c) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSel) DefterdarColors.BrandNavySoft else Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        c,
                                        color = if (isSel) DefterdarColors.BrandNavy else DefterdarColors.InkPrimary,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 14.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    val n = usage[c] ?: 0
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (n > 0) {
                                            Text("$n", fontSize = 11.sp, color = DefterdarColors.InkMuted)
                                        }
                                        if (isSel) {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_check),
                                                contentDescription = "Seçili",
                                                tint = DefterdarColors.BrandNavy,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Kapat", fontWeight = FontWeight.SemiBold) } }
    )
}

/** Tek tip düzenleme alanı tanımı (EditRecordSheet için). */
data class EditField(
    val key: String,
    val label: String,
    val initial: String,
    val kind: EditKind = EditKind.TEXT,
    val required: Boolean = false
)

enum class EditKind { TEXT, MONEY, DATE }

/**
 * Gelir, kesinti, kart, borç ve aidat için ortak düzenleme sayfası.
 * Canlı alan doğrulaması ile geçersiz girişlerde kaydet tuşu pasif kalır.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditRecordSheet(
    title: String,
    fields: List<EditField>,
    onDismiss: () -> Unit,
    onSave: suspend (Map<String, Any>) -> Boolean
) {
    val values = remember(fields) { mutableStateMapOf<String, String>().apply { fields.forEach { put(it.key, it.initial) } } }
    var err by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val validationHint = remember(fields, values.toMap()) {
        var hint: String? = null
        for (f in fields) {
            val v = values[f.key].orEmpty().trim()
            when (f.kind) {
                EditKind.MONEY -> {
                    val d = v.replace(",", ".").toDoubleOrNull()
                    if (d == null || d < 0.0) {
                        hint = "${f.label}: geçerli bir tutar girin."
                        break
                    }
                }
                EditKind.DATE -> {
                    if (v.isNotEmpty() && !isValidIsoDate(v)) {
                        hint = "${f.label}: YYYY-AA-GG formatında olmalı."
                        break
                    }
                }
                EditKind.TEXT -> {
                    if (f.required && v.isBlank()) {
                        hint = "${f.label} boş bırakılamaz."
                        break
                    }
                }
            }
        }
        hint
    }

    ModalBottomSheet(
        onDismissRequest = { if (!saving) onDismiss() },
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
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = DefterdarColors.InkPrimary)
            fields.forEach { f ->
                val raw = values[f.key].orEmpty()
                when (f.kind) {
                    EditKind.DATE -> DateField(raw, { values[f.key] = it; err = "" }, f.label)
                    else -> {
                        val isMoneyErr = f.kind == EditKind.MONEY && raw.isNotBlank() &&
                            (raw.trim().replace(",", ".").toDoubleOrNull()?.let { it < 0.0 } ?: true)
                        OutlinedTextField(
                            value = raw,
                            onValueChange = { values[f.key] = it; err = "" },
                            label = { Text(f.label) },
                            isError = isMoneyErr || (f.required && raw.isBlank()),
                            keyboardOptions = if (f.kind == EditKind.MONEY) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            val displayError = err.ifBlank { validationHint.orEmpty() }
            if (displayError.isNotEmpty()) {
                Text(displayError, color = DefterdarColors.Coral, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            DefterdarPrimaryButton(
                text = "Değişiklikleri Kaydet",
                isLoading = saving,
                enabled = validationHint == null,
                onClick = {
                    val out = mutableMapOf<String, Any>()
                    for (f in fields) {
                        val v = values[f.key].orEmpty().trim()
                        when (f.kind) {
                            EditKind.MONEY -> {
                                val d = v.replace(",", ".").toDoubleOrNull()
                                if (d == null || d < 0.0) { err = "${f.label}: geçerli bir tutar girin."; return@DefterdarPrimaryButton }
                                out[f.key] = d
                            }
                            EditKind.DATE -> {
                                if (v.isNotEmpty() && !isValidIsoDate(v)) { err = "${f.label}: YYYY-AA-GG formatında olmalı."; return@DefterdarPrimaryButton }
                                if (v.isNotEmpty()) out[f.key] = v
                            }
                            EditKind.TEXT -> out[f.key] = v
                        }
                    }
                    scope.launch {
                        saving = true
                        val ok = onSave(out)
                        saving = false
                        if (ok) onDismiss() else err = "Kaydedilemedi. Bağlantıyı kontrol edin."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Kategori adına göre anlamsal pastel dairesel rozet.
 */
@Composable
fun CategoryBadge(
    category: String,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val tr = Locale.forLanguageTag("tr-TR")
    val low = category.trim().lowercase(tr)
    val (bg, fg, tag) = when {
        low.contains("market") || low.contains("gıda") || low.contains("manav") || low.contains("fırın") || low.contains("kasap") ->
            Triple(DefterdarColors.EmeraldSoft, DefterdarColors.EmeraldDark, "MK")
        low.contains("elektrik") || low.contains("su ") || low == "su" || low.contains("doğalgaz") || low.contains("internet") || low.contains("fatura") || low.contains("vodafone") ->
            Triple(DefterdarColors.GoldSoft, DefterdarColors.GoldDark, "FT")
        low.contains("aidat") || low.contains("kira") || low.contains("ev ") ->
            Triple(DefterdarColors.BrandNavySoft, DefterdarColors.BrandNavy, "EV")
        low.contains("sağlık") || low.contains("eczane") || low.contains("hastane") ->
            Triple(DefterdarColors.CoralSoft, DefterdarColors.CoralDark, "SG")
        low.contains("ulaşım") || low.contains("yakıt") || low.contains("akaryakıt") || low.contains("otobüs") || low.contains("taksi") ->
            Triple(DefterdarColors.BrandNavySoft, DefterdarColors.BrandNavy, "UL")
        low.contains("yemek") || low.contains("kafe") || low.contains("kahve") || low.contains("taş ocağı") || low.contains("restoran") ->
            Triple(DefterdarColors.IndigoSoft, DefterdarColors.IndigoDark, "YM")
        low.contains("altın") || low.contains("döviz") || low.contains("borç") || low.contains("kart") ->
            Triple(DefterdarColors.GoldSoft, DefterdarColors.GoldDark, "₺")
        low.contains("giyim") || low.contains("alışveriş") || low.contains("elektronik") ->
            Triple(DefterdarColors.IndigoSoft, DefterdarColors.IndigoDark, "AL")
        else -> {
            val initials = category.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                .take(2).joinToString("") { it.take(1).uppercase(tr) }.ifBlank { "•" }
            Triple(DefterdarColors.SurfaceSubtle, DefterdarColors.InkSecondary, initials)
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = tag,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            color = fg,
            maxLines = 1
        )
    }
}

/**
 * Sakin Fintech tarzı animasyonlu Shimmer Skeleton yükleme iskeleti.
 */
@Composable
fun DefterdarLoadingSkeleton(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translate by transition.animateFloat(
        initialValue = -300f,
        targetValue = 1100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerX"
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            DefterdarColors.SurfaceSubtle,
            DefterdarColors.BorderHairline,
            DefterdarColors.SurfaceSubtle
        ),
        start = Offset(translate - 260f, 0f),
        end = Offset(translate, 220f)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(184.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(brush)
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(14.dp)).background(brush))
            Box(Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(14.dp)).background(brush))
            Box(Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(14.dp)).background(brush))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f).height(88.dp).clip(RoundedCornerShape(16.dp)).background(brush))
            Box(Modifier.weight(1f).height(88.dp).clip(RoundedCornerShape(16.dp)).background(brush))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(brush)
        )
    }
}
