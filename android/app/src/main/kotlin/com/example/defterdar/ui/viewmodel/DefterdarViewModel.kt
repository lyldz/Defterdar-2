package com.example.defterdar.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.defterdar.data.DefterdarApi
import com.example.defterdar.data.LedgerCache
import com.example.defterdar.data.LedgerSnapshot
import com.example.defterdar.update.AppReleaseInfo
import com.example.defterdar.update.UpdateManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DefterdarUiState(
    val isCheckingAuth: Boolean = true,
    val isUnlocked: Boolean = false,
    val privacyMode: Boolean = false,
    val privacyInitialized: Boolean = false,
    val activeTab: Int = 0, // 0=Bakiye, 1=Harcamalar, 2=+Ekle, 3=Faturalar, 4=Borçlar, 5=Ayarlar
    val selectedCycleStart: String? = null,
    val initialExpenseScopeFilter: String = "",
    val initialExpenseGroupFilter: String? = null,
    val initialExpenseSearchQuery: String = "",
    val expenseFilterNonce: Int = 0,
    val initialEntryMode: Int = 0, // 0=Hızlı Harcama, 1=Fiş/PDF, 2=Fatura & Aidat, 3=Maaş & Gelir, 4=Borç & Kart
    val entryModeNonce: Int = 0,
    val snapshot: LedgerSnapshot = LedgerSnapshot(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val isOfflinePreview: Boolean = false,
    val offlineCachedAtMs: Long = 0L,
    val availableUpdate: AppReleaseInfo? = null,
    val isCheckingUpdate: Boolean = false
)

class DefterdarViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(DefterdarUiState())
    val uiState: StateFlow<DefterdarUiState> = _uiState.asStateFlow()

    private var backgroundTimestampMs: Long = 0L
    private var appContext: Context? = null

    fun initCacheContext(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
        }
    }

    fun checkInitialAuth() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingAuth = true) }
            val res = DefterdarApi.fetchAuthStatus()
            res.onSuccess { status ->
                val canEnter = !status.lockEnabled || status.authenticated
                _uiState.update {
                    it.copy(
                        isCheckingAuth = false,
                        isUnlocked = canEnter,
                        privacyMode = if (!it.privacyInitialized) status.privacyModeDefault else it.privacyMode,
                        privacyInitialized = true
                    )
                }
                if (canEnter) {
                    refreshLedger()
                    checkForUpdates(force = false)
                }
            }.onFailure {
                _uiState.update { it.copy(isCheckingAuth = false, isUnlocked = false) }
            }
        }
    }

    fun onUnlockSuccess() {
        _uiState.update { it.copy(isUnlocked = true, errorMessage = null) }
        refreshLedger()
        checkForUpdates(force = false)
    }

    fun checkForUpdates(
        force: Boolean = false,
        onFound: (() -> Unit)? = null,
        onMessage: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingUpdate = true) }
            val res = UpdateManager.fetchLatestRelease(DefterdarApi.baseUrl, force = force)
            res.onSuccess { info ->
                val hasNew = UpdateManager.isUpdateAvailable(info)
                _uiState.update {
                    it.copy(
                        isCheckingUpdate = false,
                        availableUpdate = if (hasNew) info else null
                    )
                }
                if (hasNew) {
                    onFound?.invoke()
                    onMessage?.invoke("Yeni sürüm bulundu: v${info.versionName}")
                } else {
                    onMessage?.invoke("Defterdar güncel (v${com.example.defterdar.BuildConfig.VERSION_NAME}).")
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isCheckingUpdate = false) }
                if (onMessage != null) {
                    onMessage(err.message ?: "Güncelleme kontrolü başarısız.")
                }
            }
        }
    }

    fun lockNow() {
        viewModelScope.launch {
            DefterdarApi.logout()
            _uiState.update { it.copy(isUnlocked = false) }
        }
    }

    fun onAppBackgrounded() {
        backgroundTimestampMs = System.currentTimeMillis()
    }

    fun onAppForegrounded() {
        val state = _uiState.value
        if (!state.isUnlocked || !state.snapshot.settings.lockEnabled || backgroundTimestampMs == 0L) return
        val elapsedMs = System.currentTimeMillis() - backgroundTimestampMs
        val timeoutMs = state.snapshot.settings.autoLockMinutes.coerceIn(1, 60) * 60_000L
        if (elapsedMs >= timeoutMs) {
            backgroundTimestampMs = 0L
            lockNow()
        }
    }

    fun togglePrivacy() {
        _uiState.update { it.copy(privacyMode = !it.privacyMode) }
    }

    fun selectTab(tabIndex: Int) {
        _uiState.update { st ->
            if (tabIndex == 2) {
                st.copy(activeTab = 2, initialEntryMode = 0, entryModeNonce = st.entryModeNonce + 1)
            } else {
                st.copy(activeTab = tabIndex)
            }
        }
    }

    fun openExpensesWithScope(scope: String) {
        _uiState.update {
            it.copy(
                activeTab = 1,
                initialExpenseScopeFilter = scope,
                initialExpenseGroupFilter = null,
                initialExpenseSearchQuery = "",
                expenseFilterNonce = it.expenseFilterNonce + 1
            )
        }
    }

    fun openExpensesWithGroup(groupId: String) {
        _uiState.update {
            it.copy(
                activeTab = 1,
                initialExpenseScopeFilter = "",
                initialExpenseGroupFilter = groupId,
                initialExpenseSearchQuery = "",
                expenseFilterNonce = it.expenseFilterNonce + 1
            )
        }
    }

    fun openExpensesWithQuery(query: String) {
        _uiState.update {
            it.copy(
                activeTab = 1,
                initialExpenseScopeFilter = "",
                initialExpenseGroupFilter = null,
                initialExpenseSearchQuery = query,
                expenseFilterNonce = it.expenseFilterNonce + 1
            )
        }
    }

    fun openEntryWithMode(mode: Int) {
        _uiState.update {
            it.copy(
                activeTab = 2,
                initialEntryMode = mode.coerceIn(0, 4),
                entryModeNonce = it.entryModeNonce + 1
            )
        }
    }

    fun selectCycle(cycleStart: String?) {
        _uiState.update { it.copy(selectedCycleStart = cycleStart) }
        refreshLedger(cycleStart = cycleStart)
    }

    fun refreshLedger(isPullRefresh: Boolean = false, cycleStart: String? = _uiState.value.selectedCycleStart) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !isPullRefresh && it.snapshot.expenses.isEmpty(),
                    isRefreshing = isPullRefresh,
                    errorMessage = null
                )
            }
            val res = DefterdarApi.fetchLedger(cycleStart)
            res.onSuccess { snap ->
                val raw = DefterdarApi.lastRawLedgerJson
                val ctx = appContext
                if (cycleStart.isNullOrBlank() && ctx != null && !raw.isNullOrBlank()) {
                    LedgerCache.save(ctx, raw)
                }
                _uiState.update { st ->
                    st.copy(
                        snapshot = snap,
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = null,
                        isOfflinePreview = false,
                        privacyMode = if (!st.privacyInitialized) snap.settings.privacyModeDefault else st.privacyMode,
                        privacyInitialized = true
                    )
                }
            }.onFailure { err ->
                if (err.message == "LOCKED") {
                    _uiState.update { it.copy(isUnlocked = false, isLoading = false, isRefreshing = false) }
                } else {
                    val cached = appContext?.let { LedgerCache.load(it) }
                    if (cached != null) {
                        _uiState.update { st ->
                            st.copy(
                                snapshot = if (st.snapshot.expenses.isEmpty()) cached.snapshot else st.snapshot,
                                isLoading = false,
                                isRefreshing = false,
                                isOfflinePreview = true,
                                offlineCachedAtMs = cached.savedAtMs,
                                errorMessage = null
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isRefreshing = false,
                                isOfflinePreview = false,
                                errorMessage = err.message ?: "Veriler alınamadı"
                            )
                        }
                    }
                }
            }
        }
    }
}
