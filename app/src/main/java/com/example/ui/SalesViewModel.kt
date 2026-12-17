package com.example.ui

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.MasterCustomerEntity
import com.example.data.local.ProcessedLogo
import com.example.data.local.SellOutOrderEntity
import com.example.data.repository.NewOrderDraft
import com.example.data.repository.SalesRepository
import com.example.domain.AuthAccountInfo
import com.example.domain.AuthDefaults
import com.example.domain.AuthScopeHelper
import com.example.domain.AuthSession
import com.example.domain.BusinessTypes
import com.example.domain.HistoryFilterSummary
import com.example.domain.KpiCalculator
import com.example.domain.KpiConfigRecord
import com.example.domain.PeriodSummary
import com.example.domain.SalesCalculator
import com.example.domain.SkuConversionRules
import com.example.domain.SkuType
import com.example.domain.UserAuthRecord
import com.example.domain.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

enum class RepSortOption(val label: String) {
    VOL_DESC("Vol"),
    DIS_DESC("DIS 1+"),
    NEW_POC_DESC("NEW POC")
}

enum class HistoryTimeFilter(val label: String) {
    CURRENT_MONTH("Tháng hiện tại"),
    PREVIOUS_MONTH("Tháng trước"),
    ALL("Tất cả")
}

data class HistoryAdvancedFilter(
    val fromDateIso: String = "",
    val toDateIso: String = "",
    val repName: String = ALL_REPS,
    val selectedSkus: Set<SkuType> = emptySet(),
    val selectedClassifications: Set<String> = emptySet(),
    val selectedBusinessTypes: Set<String> = emptySet()
) {
    val activeCount: Int
        get() {
            var count = 0
            if (fromDateIso.isNotBlank() || toDateIso.isNotBlank()) count++
            if (repName != ALL_REPS) count++
            if (selectedSkus.isNotEmpty()) count++
            if (selectedClassifications.isNotEmpty()) count++
            if (selectedBusinessTypes.isNotEmpty()) count++
            return count
        }

    val isActive: Boolean get() = activeCount > 0

    companion object {
        const val ALL_REPS = "Tất cả NV bán hàng"
    }
}

data class HistoryFilterState(
    val timeFilter: HistoryTimeFilter = HistoryTimeFilter.CURRENT_MONTH,
    val searchQuery: String = "",
    val advanced: HistoryAdvancedFilter = HistoryAdvancedFilter()
)

data class OrderFormState(
    val selectedCustomer: MasterCustomerEntity? = null,
    val maM1: String = "",
    val tenM1: String = "",
    val maM2: String = "ABISF00084",
    val tenM2: String = "HOÀNG VĂN SƠN",
    val maM3: String = "",
    val tenM3: String = "",
    val maKh: String = "",
    val tenKh: String = "",
    val diaChi: String = "",
    val tuyenBanHang: String = "",
    val tenLoaiHinhKd: String = "",
    val nvBanHang: String = "",
    val phanLoaiKh: String = "",
    val ngayBanHangIso: String = "",
    val thang: Int = 12,
    val nam: Int = 2026,
    val bud330Text: String = "",
    val bud250Text: String = "",
    val ultra330Text: String = "",
    val co250Text: String = "",
    val budZeroText: String = "",
    val ultra250Text: String = "",
    val newPoc: String = "",
    val diaChiNewPoc: String = "",
    val moMoiBud330: Boolean = false,
    val moMoiBud250: Boolean = false,
    val moMoiUltra330: Boolean = false,
    val moMoiCo250: Boolean = false,
    val moMoiBudZero: Boolean = false,
    val moMoiUltra250: Boolean = false,
    val validationError: String? = null,
    val isSaving: Boolean = false,
    val lastSavedStt: Int? = null
) {
    val isOutsideMcpCustomer: Boolean
        get() = selectedCustomer != null && SalesCalculator.isOutsideMcp(selectedCustomer)

    val isFixedMcpCustomer: Boolean
        get() = selectedCustomer != null && !SalesCalculator.isOutsideMcp(selectedCustomer)

    val bud330: Int get() = bud330Text.toIntOrNull() ?: 0
    val bud250: Int get() = bud250Text.toIntOrNull() ?: 0
    val ultra330: Int get() = ultra330Text.toIntOrNull() ?: 0
    val co250: Int get() = co250Text.toIntOrNull() ?: 0
    val budZero: Int get() = budZeroText.toIntOrNull() ?: 0
    val ultra250: Int get() = ultra250Text.toIntOrNull() ?: 0

    val previewPhysicalCases: Int
        get() = bud330 + bud250 + ultra330 + co250 + budZero + ultra250

    fun previewStrCases(rules: SkuConversionRules = SkuConversionRules.DEFAULT): Double =
        SalesCalculator.calculateStr(
            bud330 = bud330,
            ultra330 = ultra330,
            budZero = budZero,
            bud250 = bud250,
            ultra250 = ultra250,
            co250 = co250,
            rules = rules
        )

    fun skuText(sku: SkuType): String = when (sku) {
        SkuType.BUD330 -> bud330Text
        SkuType.BUD250 -> bud250Text
        SkuType.ULTRA330 -> ultra330Text
        SkuType.CO250 -> co250Text
        SkuType.BUD_ZERO -> budZeroText
        SkuType.ULTRA250 -> ultra250Text
    }

    fun skuQty(sku: SkuType): Int = when (sku) {
        SkuType.BUD330 -> bud330
        SkuType.BUD250 -> bud250
        SkuType.ULTRA330 -> ultra330
        SkuType.CO250 -> co250
        SkuType.BUD_ZERO -> budZero
        SkuType.ULTRA250 -> ultra250
    }

    fun isSkuNew(sku: SkuType): Boolean = when (sku) {
        SkuType.BUD330 -> moMoiBud330
        SkuType.BUD250 -> moMoiBud250
        SkuType.ULTRA330 -> moMoiUltra330
        SkuType.CO250 -> moMoiCo250
        SkuType.BUD_ZERO -> moMoiBudZero
        SkuType.ULTRA250 -> moMoiUltra250
    }
}

data class ThreeMonthCardData(
    val offsetLabel: String,
    val summary: PeriodSummary
)

data class SyncState(
    val isSyncing: Boolean = false,
    val syncError: String? = null,
    val hasSyncedOnce: Boolean = false
)

data class AuthUiState(
    val isAuthenticating: Boolean = false,
    val authError: String? = null
)

private data class AuthFlowBundle(
    val loggedInUsername: String?,
    val remoteRecords: List<UserAuthRecord>,
    val authRevision: Int,
    val authUi: AuthUiState
)

private data class ConfigFlowBundle(
    val skuRules: SkuConversionRules,
    val kpiConfigs: List<KpiConfigRecord>,
    val appLogoBitmap: Bitmap?
)

private data class ScopedDataBundle(
    val allCustomers: List<MasterCustomerEntity>,
    val allOrders: List<SellOutOrderEntity>,
    val customers: List<MasterCustomerEntity>,
    val orders: List<SellOutOrderEntity>,
    val salesReps: List<String>,
    val businessLookup: Map<String, String>,
    val classificationOptions: List<String>,
    val businessTypeOptions: List<String>,
    val maxStt: Int,
    val skuRules: SkuConversionRules,
    val allKpiConfigs: List<KpiConfigRecord>,
    val appLogoBitmap: Bitmap?,
    val activeSession: AuthSession?,
    val isAuthenticating: Boolean,
    val authError: String?,
    val availableAccountCount: Int
)

private data class DashboardResult(
    val month: Int,
    val year: Int,
    val summary: PeriodSummary?
)

private data class ThreeMonthResult(
    val repFilter: String,
    val bizFilter: String,
    val includeCurrent: Boolean,
    val cards: List<ThreeMonthCardData>
)

private data class HistoryResult(
    val timeFilter: HistoryTimeFilter,
    val searchQuery: String,
    val advanced: HistoryAdvancedFilter,
    val orders: List<SellOutOrderEntity>,
    val summary: HistoryFilterSummary
)

data class SalesUiState(
    val customers: List<MasterCustomerEntity> = emptyList(),
    val salesReps: List<String> = emptyList(),
    val orders: List<SellOutOrderEntity> = emptyList(),
    val businessTypeByMaKh: Map<String, String> = emptyMap(),
    val skuRules: SkuConversionRules = SkuConversionRules.DEFAULT,
    val nextStt: Int = 1,
    val orderForm: OrderFormState = OrderFormState(),
    val dashboardMonth: Int = 12,
    val dashboardYear: Int = 2026,
    val dashboardSummary: PeriodSummary? = null,
    val reportSelectedRep: String = "Tất cả",
    val reportSelectedBusinessType: String = BusinessTypes.ALL,
    val reportIncludeCurrentMonth: Boolean = true,
    val threeMonthCards: List<ThreeMonthCardData> = emptyList(),
    val historyFilter: HistoryTimeFilter = HistoryTimeFilter.CURRENT_MONTH,
    val historySearchQuery: String = "",
    val historyAdvancedFilter: HistoryAdvancedFilter = HistoryAdvancedFilter(),
    val historyClassificationOptions: List<String> = emptyList(),
    val historyBusinessTypeOptions: List<String> = BusinessTypes.options.drop(1),
    val filteredHistoryOrders: List<SellOutOrderEntity> = emptyList(),
    val historySummary: HistoryFilterSummary = HistoryFilterSummary(0, 0, 0, 0.0, 0),
    val customerSearchQuery: String = "",
    val customerFilterRep: String = "Tất cả",
    val customerFilterBusinessType: String = BusinessTypes.ALL,
    val isMasterLoaded: Boolean = false,
    val isSyncing: Boolean = false,
    val syncError: String? = null,
    val hasSyncedOnce: Boolean = false,
    val appLogoBitmap: Bitmap? = null,
    val appSessionPlaceholder: Boolean = false,
    val authSession: AuthSession? = null,
    val isAuthenticating: Boolean = false,
    val authError: String? = null,
    val availableAccountCount: Int = 1,
    val rememberedUsername: String = "",
    val rememberedPassword: String = "",
    val rememberedMe: Boolean = false
)

@OptIn(FlowPreview::class)
class SalesViewModel(
    private val repository: SalesRepository
) : ViewModel() {

    private val currentCalendar = Calendar.getInstance()
    private val currentDay = currentCalendar.get(Calendar.DAY_OF_MONTH)
    private val currentMonth = currentCalendar.get(Calendar.MONTH) + 1
    private val currentYear = currentCalendar.get(Calendar.YEAR)

    private val isSubmittingOrder = AtomicBoolean(false)

    // Decoupled fast-path UI input flows (never re-trigger Dashboard/3-Month/History aggregations per keystroke)
    private val _formState = MutableStateFlow(createInitialFormState())
    private val _historySearchInput = MutableStateFlow("")
    private val _customerSearchInput = MutableStateFlow("")
    private val _repSortOption = MutableStateFlow(RepSortOption.VOL_DESC)

    val historySearchInput: StateFlow<String> = _historySearchInput.asStateFlow()
    val customerSearchInput: StateFlow<String> = _customerSearchInput.asStateFlow()
    val repSortOption: StateFlow<RepSortOption> = _repSortOption.asStateFlow()

    private val _dashboardPeriod = MutableStateFlow(currentMonth to currentYear)
    private val _reportFilters = MutableStateFlow(
        Triple("Tất cả", BusinessTypes.ALL, true)
    )
    private val _historyFilter = MutableStateFlow(HistoryFilterState())
    private val _customerFilter = MutableStateFlow(
        Triple("", "Tất cả", BusinessTypes.ALL)
    )
    private val _syncState = MutableStateFlow(SyncState(isSyncing = true))
    private val _authUiState = MutableStateFlow(AuthUiState())

    private val debouncedHistorySearch = _historySearchInput
        .debounce(180)
        .distinctUntilChanged()

    private val debouncedCustomerSearch = _customerSearchInput
        .debounce(180)
        .distinctUntilChanged()

    private val authBundleFlow = combine(
        repository.loggedInUsername,
        repository.remoteAuthRecords,
        repository.authRevision,
        _authUiState
    ) { loggedInUser, remoteRecs, revision, authUi ->
        AuthFlowBundle(
            loggedInUsername = loggedInUser,
            remoteRecords = remoteRecs,
            authRevision = revision,
            authUi = authUi
        )
    }

    private val configBundleFlow = combine(
        repository.skuRules,
        repository.kpiConfigs,
        repository.appLogoBitmap
    ) { skuRules, kpiConfigs, appLogo ->
        ConfigFlowBundle(
            skuRules = skuRules,
            kpiConfigs = kpiConfigs,
            appLogoBitmap = appLogo
        )
    }

    private val scopedDataFlow: StateFlow<ScopedDataBundle?> = combine(
        repository.allCustomers,
        repository.allOrders,
        configBundleFlow,
        authBundleFlow
    ) { allCustomers, allOrders, configBundle, authBundle ->
        val directory = AuthScopeHelper.buildAccountDirectory(
            customers = allCustomers,
            orders = allOrders,
            remoteAuthRecords = authBundle.remoteRecords
        )
        val activeSession = authBundle.loggedInUsername?.let { code ->
            val account = directory[code] ?: AuthAccountInfo(
                username = code,
                displayName = if (code == AuthDefaults.SUPREME_ADMIN_CODE) {
                    AuthDefaults.SUPREME_ADMIN_NAME
                } else {
                    code
                },
                role = if (code == AuthDefaults.SUPREME_ADMIN_CODE) UserRole.ADMIN else UserRole.M1
            )
            AuthSession(
                username = account.username,
                displayName = account.displayName,
                role = account.role,
                isUsingDefaultPassword = repository.isUsingDefaultPassword(account.username),
                rememberMe = repository.isRememberMeSaved()
            )
        }

        // Strict Hierarchical Scoping:
        // ADMIN (ABISF00084) -> all data; M3 -> maM3; M2 -> maM2; M1 -> maM1 only.
        val customers = if (activeSession != null) {
            AuthScopeHelper.filterCustomersForSession(allCustomers, activeSession)
        } else {
            emptyList()
        }
        val orders = if (activeSession != null) {
            AuthScopeHelper.filterOrdersForSession(allOrders, activeSession)
        } else {
            emptyList()
        }

        val businessLookup = SalesCalculator.buildBusinessTypeLookup(customers)
        val reps = if (activeSession?.role == UserRole.M1) {
            listOf(activeSession.displayName).filter { it.isNotBlank() }
        } else {
            KpiCalculator.sortRepNamesAlphabetically(
                customers.map { it.tenM1 } + orders.map { it.nvBanHang }
            )
        }

        val classificationOptions =
            (orders.map { it.phanLoaiKh } + customers.map { it.phanLoaiKh } + listOf("NEW", "KHÁCH LẺ"))
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.equals("Tất cả", ignoreCase = true) }
                .distinct()
                .sorted()

        val businessTypeOptions =
            (BusinessTypes.options.drop(1) +
                orders.map { SalesCalculator.resolveOrderBusinessType(it, businessLookup) } +
                customers.map { it.tenLoaiHinhKd })
                .map { it.trim() }
                .filter { it.isNotEmpty() && it != BusinessTypes.ALL }
                .distinct()

        val maxStt = allOrders.maxOfOrNull { it.stt } ?: 0

        ScopedDataBundle(
            allCustomers = allCustomers,
            allOrders = allOrders,
            customers = customers,
            orders = orders,
            salesReps = reps,
            businessLookup = businessLookup,
            classificationOptions = classificationOptions,
            businessTypeOptions = businessTypeOptions,
            maxStt = maxStt,
            skuRules = configBundle.skuRules,
            allKpiConfigs = configBundle.kpiConfigs,
            appLogoBitmap = configBundle.appLogoBitmap,
            activeSession = activeSession,
            isAuthenticating = authBundle.authUi.isAuthenticating,
            authError = authBundle.authUi.authError,
            availableAccountCount = directory.size
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    private val activeSessionFlow = scopedDataFlow
        .map { it?.activeSession }
        .distinctUntilChanged()

    val orderFormState: StateFlow<OrderFormState> = combine(
        _formState,
        activeSessionFlow
    ) { rawForm, activeSession ->
        when {
            activeSession?.role == UserRole.M1 -> rawForm.copy(
                maM1 = activeSession.username,
                tenM1 = activeSession.displayName,
                nvBanHang = activeSession.displayName
            )
            activeSession?.role == UserRole.M2 && rawForm.selectedCustomer == null -> rawForm.copy(
                maM2 = activeSession.username,
                tenM2 = activeSession.displayName
            )
            activeSession?.role == UserRole.M3 && rawForm.selectedCustomer == null -> rawForm.copy(
                maM3 = activeSession.username,
                tenM3 = activeSession.displayName
            )
            else -> rawForm
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = _formState.value
    )

    private val dashboardSummaryFlow = combine(
        scopedDataFlow,
        _dashboardPeriod
    ) { scoped, dashPeriod ->
        val (dashMonth, dashYear) = dashPeriod
        if (scoped == null) {
            return@combine DashboardResult(dashMonth, dashYear, null)
        }
        val dashOrders = scoped.orders.filter { it.thang == dashMonth && it.nam == dashYear }
        val rawSummary = SalesCalculator.aggregateOrders(
            orders = dashOrders,
            month = dashMonth,
            year = dashYear,
            rules = scoped.skuRules
        )
        val kpiSnapshot = KpiCalculator.buildMonthlyKpiSnapshot(
            month = dashMonth,
            year = dashYear,
            scopedOrders = dashOrders,
            allKpiConfigs = scoped.allKpiConfigs,
            allCustomers = scoped.allCustomers,
            allOrders = scoped.allOrders,
            session = scoped.activeSession
        )
        val enrichedSummary = rawSummary.copy(
            targetVol = kpiSnapshot.targetVol,
            targetDis = kpiSnapshot.targetDis,
            weeklyProgress = kpiSnapshot.weeklyProgress,
            repStats = rawSummary.repStats.map { rep ->
                val repTarget = kpiSnapshot.targetForRep(rep.maM1, rep.repName)
                rep.copy(
                    targetVol = repTarget.targetVol,
                    targetDis = repTarget.targetDis
                )
            }
        )
        DashboardResult(dashMonth, dashYear, enrichedSummary)
    }.flowOn(Dispatchers.Default)

    private val threeMonthCardsFlow = combine(
        scopedDataFlow,
        _reportFilters
    ) { scoped, reportFilters ->
        val (rawRepFilter, bizFilter, includeCurrent) = reportFilters
        if (scoped == null) {
            return@combine ThreeMonthResult(rawRepFilter, bizFilter, includeCurrent, emptyList())
        }
        val activeSession = scoped.activeSession
        val repFilter = if (activeSession?.role == UserRole.M1) {
            activeSession.displayName
        } else {
            rawRepFilter
        }
        val filteredForReport = scoped.orders.filter { order ->
            val repMatch = repFilter == "Tất cả" ||
                activeSession?.role == UserRole.M1 ||
                order.nvBanHang.equals(repFilter, ignoreCase = true)
            val bizType = SalesCalculator.resolveOrderBusinessType(order, scoped.businessLookup)
            val bizMatch = bizFilter == BusinessTypes.ALL || bizType == bizFilter
            repMatch && bizMatch
        }
        val monthPairs = SalesCalculator.recentThreeMonths(
            anchorMonth = currentMonth,
            anchorYear = currentYear,
            includeAnchor = includeCurrent
        )
        val cards = monthPairs.mapIndexed { idx, (m, y) ->
            val offsetLabel = if (includeCurrent) {
                when (idx) {
                    0 -> "Tháng hiện tại"
                    1 -> "Tháng -1"
                    else -> "Tháng -2"
                }
            } else {
                "Tháng -${idx + 1}"
            }
            val periodOrders = filteredForReport.filter { it.thang == m && it.nam == y }
            ThreeMonthCardData(
                offsetLabel = offsetLabel,
                summary = SalesCalculator.aggregateOrders(periodOrders, m, y, rules = scoped.skuRules)
            )
        }
        ThreeMonthResult(repFilter, bizFilter, includeCurrent, cards)
    }.flowOn(Dispatchers.Default)

    private val historyResultFlow = combine(
        scopedDataFlow,
        _historyFilter,
        debouncedHistorySearch
    ) { scoped, historyState, debouncedSearch ->
        if (scoped == null) {
            return@combine HistoryResult(
                timeFilter = historyState.timeFilter,
                searchQuery = debouncedSearch,
                advanced = historyState.advanced,
                orders = emptyList(),
                summary = HistoryFilterSummary(0, 0, 0, 0.0, 0)
            )
        }
        val activeSession = scoped.activeSession
        val effectiveAdvFilter = if (activeSession?.role == UserRole.M1) {
            historyState.advanced.copy(repName = HistoryAdvancedFilter.ALL_REPS)
        } else {
            historyState.advanced
        }
        val filteredHistory = filterHistoryOrders(
            orders = scoped.orders,
            timeFilter = historyState.timeFilter,
            searchQuery = debouncedSearch,
            advanced = effectiveAdvFilter,
            businessLookup = scoped.businessLookup,
            currentMonth = currentMonth,
            currentYear = currentYear
        )
        val historySummary = SalesCalculator.summarizeFilteredHistory(
            orders = filteredHistory,
            selectedSkus = effectiveAdvFilter.selectedSkus,
            rules = scoped.skuRules
        )
        HistoryResult(
            timeFilter = historyState.timeFilter,
            searchQuery = debouncedSearch,
            advanced = effectiveAdvFilter,
            orders = filteredHistory,
            summary = historySummary
        )
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<SalesUiState> = combine(
        scopedDataFlow,
        dashboardSummaryFlow,
        threeMonthCardsFlow,
        historyResultFlow,
        _customerFilter,
        debouncedCustomerSearch,
        _syncState
    ) { values ->
        val scoped = values[0] as ScopedDataBundle?
        val dash = values[1] as DashboardResult
        val report = values[2] as ThreeMonthResult
        val history = values[3] as HistoryResult
        @Suppress("UNCHECKED_CAST")
        val custFilter = values[4] as Triple<String, String, String>
        val debouncedCustQuery = values[5] as String
        val sync = values[6] as SyncState

        if (scoped == null) {
            return@combine SalesUiState(
                dashboardMonth = dash.month,
                dashboardYear = dash.year,
                isSyncing = sync.isSyncing,
                syncError = sync.syncError,
                hasSyncedOnce = sync.hasSyncedOnce,
                appLogoBitmap = repository.appLogoBitmap.value,
                rememberedUsername = repository.getRememberedUsername(),
                rememberedPassword = repository.getRememberedPassword(),
                rememberedMe = repository.isRememberMeSaved()
            )
        }

        val effectiveCustomerRep = if (scoped.activeSession?.role == UserRole.M1) {
            scoped.activeSession.displayName
        } else {
            custFilter.second
        }

        SalesUiState(
            customers = scoped.customers,
            salesReps = scoped.salesReps,
            orders = scoped.orders,
            businessTypeByMaKh = scoped.businessLookup,
            skuRules = scoped.skuRules,
            nextStt = scoped.maxStt + 1,
            orderForm = orderFormState.value,
            dashboardMonth = dash.month,
            dashboardYear = dash.year,
            dashboardSummary = dash.summary,
            reportSelectedRep = report.repFilter,
            reportSelectedBusinessType = report.bizFilter,
            reportIncludeCurrentMonth = report.includeCurrent,
            threeMonthCards = report.cards,
            historyFilter = history.timeFilter,
            historySearchQuery = history.searchQuery,
            historyAdvancedFilter = history.advanced,
            historyClassificationOptions = scoped.classificationOptions,
            historyBusinessTypeOptions = scoped.businessTypeOptions,
            filteredHistoryOrders = history.orders,
            historySummary = history.summary,
            customerSearchQuery = debouncedCustQuery,
            customerFilterRep = effectiveCustomerRep,
            customerFilterBusinessType = custFilter.third,
            isMasterLoaded = scoped.allCustomers.isNotEmpty(),
            isSyncing = sync.isSyncing,
            syncError = sync.syncError,
            hasSyncedOnce = sync.hasSyncedOnce,
            appLogoBitmap = scoped.appLogoBitmap,
            authSession = scoped.activeSession,
            isAuthenticating = scoped.isAuthenticating,
            authError = scoped.authError,
            availableAccountCount = scoped.availableAccountCount,
            rememberedUsername = repository.getRememberedUsername(),
            rememberedPassword = repository.getRememberedPassword(),
            rememberedMe = repository.isRememberMeSaved()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SalesUiState(
            orderForm = createInitialFormState(),
            dashboardMonth = currentMonth,
            dashboardYear = currentYear,
            isSyncing = true,
            appLogoBitmap = repository.appLogoBitmap.value,
            rememberedUsername = repository.getRememberedUsername(),
            rememberedPassword = repository.getRememberedPassword(),
            rememberedMe = repository.isRememberMeSaved()
        )
    )

    init {
        refreshFromGoogleSheets(force = true)
    }

    private fun currentSession(): AuthSession? =
        scopedDataFlow.value?.activeSession ?: uiState.value.authSession

    fun setRepSortOption(option: RepSortOption) {
        _repSortOption.value = option
    }

    fun login(usernameInput: String, passwordInput: String, rememberMe: Boolean) {
        val code = AuthDefaults.normalizeCode(usernameInput)
        if (code.isEmpty()) {
            _authUiState.update { it.copy(authError = "Vui lòng nhập Tên đăng nhập (Mã ABISF...).") }
            return
        }
        if (passwordInput.isEmpty()) {
            _authUiState.update { it.copy(authError = "Vui lòng nhập Mật khẩu.") }
            return
        }

        viewModelScope.launch {
            _authUiState.update { it.copy(isAuthenticating = true, authError = null) }
            try {
                var customers = repository.allCustomers.first()
                var orders = repository.allOrders.first()
                var remoteRecs = repository.remoteAuthRecords.value
                var directory = AuthScopeHelper.buildAccountDirectory(customers, orders, remoteRecs)

                // If account not found in local cache yet (e.g. cold start), sync once from Google Sheets
                if (directory[code] == null) {
                    try {
                        _syncState.update { it.copy(isSyncing = true, syncError = null) }
                        repository.syncFromGoogleSheets()
                        _syncState.update {
                            it.copy(isSyncing = false, syncError = null, hasSyncedOnce = true)
                        }
                        customers = repository.allCustomers.first()
                        orders = repository.allOrders.first()
                        remoteRecs = repository.remoteAuthRecords.value
                        directory = AuthScopeHelper.buildAccountDirectory(customers, orders, remoteRecs)
                    } catch (_: Exception) {
                        _syncState.update { it.copy(isSyncing = false) }
                    }
                }

                val result = repository.authenticate(
                    usernameInput = code,
                    passwordInput = passwordInput,
                    rememberMe = rememberMe,
                    directory = directory
                )
                result.onSuccess { account ->
                    _authUiState.update { it.copy(isAuthenticating = false, authError = null) }
                    _formState.value = createInitialFormStateForAccount(account)
                    _reportFilters.value = Triple("Tất cả", BusinessTypes.ALL, true)
                    _customerFilter.value = Triple("", "Tất cả", BusinessTypes.ALL)
                    _customerSearchInput.value = ""
                    _historyFilter.value = HistoryFilterState()
                    _historySearchInput.value = ""
                }.onFailure { err ->
                    _authUiState.update {
                        it.copy(
                            isAuthenticating = false,
                            authError = err.message ?: "Đăng nhập thất bại."
                        )
                    }
                }
            } catch (e: Exception) {
                _authUiState.update {
                    it.copy(
                        isAuthenticating = false,
                        authError = e.message ?: "Không thể đăng nhập."
                    )
                }
            }
        }
    }

    fun clearAuthError() {
        _authUiState.update { it.copy(authError = null) }
    }

    fun logout() {
        repository.logout()
        _authUiState.value = AuthUiState()
        _formState.value = createInitialFormState()
        _reportFilters.value = Triple("Tất cả", BusinessTypes.ALL, true)
        _customerFilter.value = Triple("", "Tất cả", BusinessTypes.ALL)
        _customerSearchInput.value = ""
        _historyFilter.value = HistoryFilterState()
        _historySearchInput.value = ""
    }

    suspend fun changeOwnPassword(currentPassword: String, newPassword: String): Result<String> {
        val session = currentSession()
            ?: return Result.failure(IllegalStateException("Chưa đăng nhập."))
        return repository.changePassword(
            username = session.username,
            currentPassword = currentPassword,
            newPassword = newPassword,
            displayName = session.displayName,
            roleHint = session.role.badgeLabel
        )
    }

    suspend fun resetOwnPasswordToDefault(): Result<String> {
        val session = currentSession()
            ?: return Result.failure(IllegalStateException("Chưa đăng nhập."))
        return repository.resetPasswordToDefault(
            username = session.username,
            displayName = session.displayName,
            roleHint = session.role.badgeLabel
        )
    }

    suspend fun updateAdminLogo(password: String, processedLogo: ProcessedLogo?): Result<Bitmap?> {
        return try {
            val updated = repository.updateAdminLogo(password, processedLogo)
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun refreshFromGoogleSheets(force: Boolean = false) {
        if (!force && _syncState.value.isSyncing) return
        viewModelScope.launch {
            _syncState.update { it.copy(isSyncing = true, syncError = null) }
            try {
                repository.syncFromGoogleSheets()
                _syncState.update {
                    it.copy(isSyncing = false, syncError = null, hasSyncedOnce = true)
                }
            } catch (e: Exception) {
                _syncState.update {
                    it.copy(
                        isSyncing = false,
                        syncError = e.message ?: "Không thể tải dữ liệu từ Google Sheets. Kiểm tra kết nối mạng."
                    )
                }
            }
        }
    }

    fun dismissSyncError() {
        _syncState.update { it.copy(syncError = null) }
    }

    private fun createInitialFormState(): OrderFormState {
        val iso = String.format(Locale.US, "%04d-%02d-%02d", currentYear, currentMonth, currentDay)
        return OrderFormState(
            ngayBanHangIso = iso,
            thang = currentMonth,
            nam = currentYear
        )
    }

    private fun createInitialFormStateForAccount(account: AuthAccountInfo?): OrderFormState {
        val base = createInitialFormState()
        return when (account?.role) {
            UserRole.M1 -> base.copy(
                maM1 = account.username,
                tenM1 = account.displayName,
                nvBanHang = account.displayName
            )
            UserRole.M2 -> base.copy(
                maM2 = account.username,
                tenM2 = account.displayName
            )
            UserRole.M3 -> base.copy(
                maM3 = account.username,
                tenM3 = account.displayName
            )
            else -> base
        }
    }

    private fun createInitialFormStateForSession(session: AuthSession?): OrderFormState {
        val base = createInitialFormState()
        return when (session?.role) {
            UserRole.M1 -> base.copy(
                maM1 = session.username,
                tenM1 = session.displayName,
                nvBanHang = session.displayName
            )
            UserRole.M2 -> base.copy(
                maM2 = session.username,
                tenM2 = session.displayName
            )
            UserRole.M3 -> base.copy(
                maM3 = session.username,
                tenM3 = session.displayName
            )
            else -> base
        }
    }

    fun selectCustomer(customer: MasterCustomerEntity) {
        val session = currentSession()
        val isOutside = SalesCalculator.isOutsideMcp(customer)
        val defaultClass = if (isOutside) {
            "KHÁCH LẺ"
        } else {
            SalesCalculator.resolveFixedMcpClassification(customer)
        }
        _formState.update { state ->
            val clearNew = defaultClass != "NEW"
            val clearOpenings = defaultClass == "KHÁCH LẺ"
            val resolvedRep = if (session?.role == UserRole.M1) {
                session.displayName
            } else {
                customer.tenM1.ifBlank { state.nvBanHang }
            }
            state.copy(
                selectedCustomer = customer,
                maM1 = if (session?.role == UserRole.M1) session.username else customer.maM1,
                tenM1 = if (session?.role == UserRole.M1) session.displayName else customer.tenM1,
                maM2 = customer.maM2.ifBlank {
                    if (session?.role == UserRole.M2) session.username else "ABISF00084"
                },
                tenM2 = customer.tenM2.ifBlank {
                    if (session?.role == UserRole.M2) session.displayName else "HOÀNG VĂN SƠN"
                },
                maM3 = customer.maM3.ifBlank {
                    if (session?.role == UserRole.M3) session.username else ""
                },
                tenM3 = customer.tenM3.ifBlank {
                    if (session?.role == UserRole.M3) session.displayName else ""
                },
                maKh = customer.maKh,
                tenKh = customer.tenKh,
                diaChi = customer.diaChi,
                tuyenBanHang = customer.tuyenBanHang,
                tenLoaiHinhKd = customer.tenLoaiHinhKd.trim(),
                nvBanHang = resolvedRep,
                phanLoaiKh = defaultClass,
                newPoc = if (clearNew) "" else state.newPoc,
                diaChiNewPoc = if (clearNew) "" else state.diaChiNewPoc,
                moMoiBud330 = if (clearOpenings) false else state.moMoiBud330,
                moMoiBud250 = if (clearOpenings) false else state.moMoiBud250,
                moMoiUltra330 = if (clearOpenings) false else state.moMoiUltra330,
                moMoiCo250 = if (clearOpenings) false else state.moMoiCo250,
                moMoiBudZero = if (clearOpenings) false else state.moMoiBudZero,
                moMoiUltra250 = if (clearOpenings) false else state.moMoiUltra250,
                validationError = null
            )
        }
    }

    fun updateNvBanHang(repName: String) {
        val session = currentSession()
        if (session?.role == UserRole.M1) return
        _formState.update { state ->
            state.copy(nvBanHang = repName, validationError = null)
        }
    }

    fun updatePhanLoaiKh(classification: String) {
        _formState.update { state ->
            if (state.isFixedMcpCustomer) {
                return@update state
            }
            if (classification != "NEW" && classification != "KHÁCH LẺ") {
                return@update state
            }
            val isRetail = classification == "KHÁCH LẺ"
            val isNew = classification == "NEW"
            state.copy(
                phanLoaiKh = classification,
                newPoc = if (isNew) state.newPoc else "",
                diaChiNewPoc = if (isNew) state.diaChiNewPoc else "",
                moMoiBud330 = if (isRetail) false else state.moMoiBud330,
                moMoiBud250 = if (isRetail) false else state.moMoiBud250,
                moMoiUltra330 = if (isRetail) false else state.moMoiUltra330,
                moMoiCo250 = if (isRetail) false else state.moMoiCo250,
                moMoiBudZero = if (isRetail) false else state.moMoiBudZero,
                moMoiUltra250 = if (isRetail) false else state.moMoiUltra250,
                validationError = null
            )
        }
    }

    fun updateOrderDate(year: Int, month: Int, dayOfMonth: Int) {
        val selectedCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        if (selectedCal.timeInMillis > todayCal.timeInMillis) {
            _formState.update {
                it.copy(validationError = "Không được chọn ngày bán hàng ở tương lai.")
            }
            return
        }
        val iso = String.format(Locale.US, "%04d-%02d-%02d", year, month, dayOfMonth)
        _formState.update {
            it.copy(
                ngayBanHangIso = iso,
                thang = month,
                nam = year,
                validationError = null
            )
        }
    }

    fun updateSkuQtyText(sku: SkuType, raw: String) {
        val digits = raw.filter { it.isDigit() }.take(5)
        val parsedQty = if (digits.isEmpty()) 0 else digits.toIntOrNull() ?: 0
        val clean = if (parsedQty <= 0) "" else parsedQty.toString()
        _formState.update { state ->
            when (sku) {
                SkuType.BUD330 -> state.copy(
                    bud330Text = clean,
                    moMoiBud330 = if (parsedQty <= 0) false else state.moMoiBud330,
                    validationError = null
                )
                SkuType.BUD250 -> state.copy(
                    bud250Text = clean,
                    moMoiBud250 = if (parsedQty <= 0) false else state.moMoiBud250,
                    validationError = null
                )
                SkuType.ULTRA330 -> state.copy(
                    ultra330Text = clean,
                    moMoiUltra330 = if (parsedQty <= 0) false else state.moMoiUltra330,
                    validationError = null
                )
                SkuType.CO250 -> state.copy(
                    co250Text = clean,
                    moMoiCo250 = if (parsedQty <= 0) false else state.moMoiCo250,
                    validationError = null
                )
                SkuType.BUD_ZERO -> state.copy(
                    budZeroText = clean,
                    moMoiBudZero = if (parsedQty <= 0) false else state.moMoiBudZero,
                    validationError = null
                )
                SkuType.ULTRA250 -> state.copy(
                    ultra250Text = clean,
                    moMoiUltra250 = if (parsedQty <= 0) false else state.moMoiUltra250,
                    validationError = null
                )
            }
        }
    }

    fun stepSkuQty(sku: SkuType, delta: Int) {
        _formState.update { state ->
            val current = state.skuQty(sku)
            val next = (current + delta).coerceAtLeast(0)
            val nextText = if (next == 0) "" else next.toString()
            when (sku) {
                SkuType.BUD330 -> state.copy(
                    bud330Text = nextText,
                    moMoiBud330 = if (next <= 0) false else state.moMoiBud330,
                    validationError = null
                )
                SkuType.BUD250 -> state.copy(
                    bud250Text = nextText,
                    moMoiBud250 = if (next <= 0) false else state.moMoiBud250,
                    validationError = null
                )
                SkuType.ULTRA330 -> state.copy(
                    ultra330Text = nextText,
                    moMoiUltra330 = if (next <= 0) false else state.moMoiUltra330,
                    validationError = null
                )
                SkuType.CO250 -> state.copy(
                    co250Text = nextText,
                    moMoiCo250 = if (next <= 0) false else state.moMoiCo250,
                    validationError = null
                )
                SkuType.BUD_ZERO -> state.copy(
                    budZeroText = nextText,
                    moMoiBudZero = if (next <= 0) false else state.moMoiBudZero,
                    validationError = null
                )
                SkuType.ULTRA250 -> state.copy(
                    ultra250Text = nextText,
                    moMoiUltra250 = if (next <= 0) false else state.moMoiUltra250,
                    validationError = null
                )
            }
        }
    }

    fun toggleSkuNewOpening(sku: SkuType) {
        _formState.update { state ->
            if (state.phanLoaiKh == "KHÁCH LẺ") {
                return@update state.copy(
                    validationError = "Khách lẻ không được tích mở mới SKU."
                )
            }
            val currentlyChecked = state.isSkuNew(sku)
            if (!currentlyChecked && state.skuQty(sku) <= 0) {
                return@update state.copy(
                    validationError = "SKU ${sku.label} chưa nhập số lượng bán nên không thể tích Mở mới"
                )
            }
            when (sku) {
                SkuType.BUD330 -> state.copy(moMoiBud330 = !currentlyChecked, validationError = null)
                SkuType.BUD250 -> state.copy(moMoiBud250 = !currentlyChecked, validationError = null)
                SkuType.ULTRA330 -> state.copy(moMoiUltra330 = !currentlyChecked, validationError = null)
                SkuType.CO250 -> state.copy(moMoiCo250 = !currentlyChecked, validationError = null)
                SkuType.BUD_ZERO -> state.copy(moMoiBudZero = !currentlyChecked, validationError = null)
                SkuType.ULTRA250 -> state.copy(moMoiUltra250 = !currentlyChecked, validationError = null)
            }
        }
    }

    fun updateNewPoc(value: String) {
        _formState.update { it.copy(newPoc = value, validationError = null) }
    }

    fun updateDiaChiNewPoc(value: String) {
        _formState.update { it.copy(diaChiNewPoc = value, validationError = null) }
    }

    fun clearSavedBanner() {
        _formState.update { it.copy(lastSavedStt = null) }
    }

    fun saveOrder() {
        if (!isSubmittingOrder.compareAndSet(false, true)) return

        val currentSession = currentSession()
        val raw = _formState.value
        val state = if (currentSession?.role == UserRole.M1) {
            raw.copy(
                maM1 = currentSession.username,
                tenM1 = currentSession.displayName,
                nvBanHang = currentSession.displayName
            )
        } else {
            raw
        }

        val error = validateOrderForm(state)
        if (error != null) {
            isSubmittingOrder.set(false)
            _formState.update { it.copy(validationError = error) }
            return
        }

        val isRetail = state.phanLoaiKh == "KHÁCH LẺ"
        val isNew = state.phanLoaiKh == "NEW"

        val draft = NewOrderDraft(
            maM1 = state.maM1,
            tenM1 = state.tenM1.ifBlank { state.nvBanHang },
            maM2 = state.maM2.ifBlank { "ABISF00084" },
            tenM2 = state.tenM2.ifBlank { "HOÀNG VĂN SƠN" },
            maKh = state.maKh,
            tenKh = state.tenKh.ifBlank { state.newPoc.trim() },
            diaChi = state.diaChi.ifBlank { state.diaChiNewPoc.trim() },
            tuyenBanHang = state.tuyenBanHang,
            bud330 = state.bud330,
            bud250 = state.bud250,
            ultra330 = state.ultra330,
            co250 = state.co250,
            budZero = state.budZero,
            ultra250 = state.ultra250,
            phanLoaiKh = state.phanLoaiKh,
            tenLoaiHinhKd = state.tenLoaiHinhKd.trim(),
            nvBanHang = state.nvBanHang.trim(),
            ngayBanHangIso = state.ngayBanHangIso,
            thang = state.thang,
            nam = state.nam,
            newPoc = if (isNew) state.newPoc.trim() else "",
            diaChiNewPoc = if (isNew) state.diaChiNewPoc.trim() else "",
            moMoiBud330 = if (isRetail || state.bud330 <= 0) false else state.moMoiBud330,
            moMoiBud250 = if (isRetail || state.bud250 <= 0) false else state.moMoiBud250,
            moMoiUltra330 = if (isRetail || state.ultra330 <= 0) false else state.moMoiUltra330,
            moMoiCo250 = if (isRetail || state.co250 <= 0) false else state.moMoiCo250,
            moMoiBudZero = if (isRetail || state.budZero <= 0) false else state.moMoiBudZero,
            moMoiUltra250 = if (isRetail || state.ultra250 <= 0) false else state.moMoiUltra250,
            maM3 = state.maM3,
            tenM3 = state.tenM3
        )

        _formState.update { it.copy(isSaving = true, validationError = null) }

        viewModelScope.launch {
            try {
                // Step 1: Fast local Room insert (~15-30ms) so UI resets and updates immediately
                val optimistic = repository.prepareOptimisticOrder(draft)
                val fresh = createInitialFormStateForSession(currentSession)
                _formState.value = fresh.copy(lastSavedStt = optimistic.stt)
                isSubmittingOrder.set(false)

                // Step 2: Background POST to Google Apps Script without re-fetching full doGet
                launch {
                    try {
                        val synced = repository.syncOrderToRemote(optimistic)
                        if (synced.stt != optimistic.stt) {
                            _formState.update { form ->
                                if (form.lastSavedStt == optimistic.stt) {
                                    form.copy(lastSavedStt = synced.stt)
                                } else {
                                    form
                                }
                            }
                        }
                    } catch (e: Exception) {
                        _formState.update { form ->
                            if (form.lastSavedStt == optimistic.stt) {
                                form.copy(lastSavedStt = null)
                            } else {
                                form
                            }
                        }
                        _syncState.update {
                            it.copy(
                                syncError = "Không thể gửi đơn #${optimistic.stt} lên Google Sheets: " +
                                    (e.message ?: "Vui lòng kiểm tra kết nối mạng.")
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                isSubmittingOrder.set(false)
                _formState.update {
                    it.copy(
                        isSaving = false,
                        validationError = e.message
                            ?: "Không thể lưu đơn hàng. Vui lòng thử lại."
                    )
                }
            }
        }
    }

    fun deleteOrder(stt: Int) {
        viewModelScope.launch {
            repository.deleteOrder(stt)
        }
    }

    fun shiftDashboardMonth(delta: Int) {
        val current = _dashboardPeriod.value
        val next = SalesCalculator.shiftMonth(current.first, current.second, delta)
        val isBeforeApr2026 = next.second < 2026 || (next.second == 2026 && next.first < 4)
        if (!isBeforeApr2026) {
            _dashboardPeriod.value = next
        }
    }

    fun setDashboardPeriod(month: Int, year: Int) {
        _dashboardPeriod.value = month to year
    }

    fun setReportRepFilter(rep: String) {
        if (currentSession()?.role == UserRole.M1) return
        _reportFilters.update { it.copy(first = rep) }
    }

    fun setReportBusinessTypeFilter(businessType: String) {
        _reportFilters.update { it.copy(second = businessType) }
    }

    fun setReportIncludeCurrentMonth(include: Boolean) {
        _reportFilters.update { it.copy(third = include) }
    }

    fun setHistoryTimeFilter(filter: HistoryTimeFilter) {
        _historyFilter.update { state ->
            state.copy(
                timeFilter = filter,
                advanced = state.advanced.copy(fromDateIso = "", toDateIso = "")
            )
        }
    }

    fun setHistorySearchQuery(query: String) {
        _historySearchInput.value = query
    }

    fun applyHistoryAdvancedFilter(advanced: HistoryAdvancedFilter) {
        val sanitized = if (currentSession()?.role == UserRole.M1) {
            advanced.copy(repName = HistoryAdvancedFilter.ALL_REPS)
        } else {
            advanced
        }
        _historyFilter.update { state ->
            val hasDateRange = sanitized.fromDateIso.isNotBlank() || sanitized.toDateIso.isNotBlank()
            state.copy(
                timeFilter = if (hasDateRange) HistoryTimeFilter.ALL else state.timeFilter,
                advanced = sanitized
            )
        }
    }

    fun resetHistoryAdvancedFilter() {
        _historyFilter.update { state ->
            state.copy(
                timeFilter = HistoryTimeFilter.CURRENT_MONTH,
                advanced = HistoryAdvancedFilter()
            )
        }
    }

    fun setCustomerSearchQuery(query: String) {
        _customerSearchInput.value = query
    }

    fun setCustomerFilterRep(rep: String) {
        if (currentSession()?.role == UserRole.M1) return
        _customerFilter.update { it.copy(second = rep) }
    }

    fun setCustomerFilterBusinessType(businessType: String) {
        _customerFilter.update { it.copy(third = businessType) }
    }

    fun buildCsvExport(orders: List<SellOutOrderEntity>): String {
        return repository.exportSellOutHistoryCsv(orders)
    }

    companion object {
        fun validateOrderForm(state: OrderFormState): String? {
            if (state.nvBanHang.isBlank()) {
                return "Bắt buộc chọn NV bán hàng."
            }
            if (state.phanLoaiKh.isBlank()) {
                return "Bắt buộc chọn Phân loại KH."
            }
            for (sku in SkuType.entries) {
                if (state.isSkuNew(sku) && state.skuQty(sku) <= 0) {
                    return "SKU ${sku.label} chưa nhập số lượng bán nên không thể tích Mở mới"
                }
            }
            if (state.previewPhysicalCases <= 0) {
                return "Bắt buộc nhập số lượng thùng tự nhiên (> 0) cho ít nhất 1 SKU."
            }
            if (state.phanLoaiKh == "NEW") {
                if (state.newPoc.isBlank()) {
                    return "Phân loại NEW bắt buộc nhập tên New poc."
                }
                if (state.diaChiNewPoc.isBlank()) {
                    return "Phân loại NEW bắt buộc nhập Địa chỉ new poc."
                }
                val anyValidNewSku = SkuType.entries.any { sku ->
                    state.isSkuNew(sku) && state.skuQty(sku) > 0
                }
                if (!anyValidNewSku) {
                    return "Chọn mở mới ít nhất 1 SKU."
                }
            }
            return null
        }

        fun filterHistoryOrders(
            orders: List<SellOutOrderEntity>,
            timeFilter: HistoryTimeFilter,
            searchQuery: String,
            advanced: HistoryAdvancedFilter,
            businessLookup: Map<String, String>,
            currentMonth: Int,
            currentYear: Int
        ): List<SellOutOrderEntity> {
            val (prevMonth, prevYear) = SalesCalculator.shiftMonth(currentMonth, currentYear, -1)
            val trimmedQuery = searchQuery.trim()
            val hasCustomDateRange = advanced.fromDateIso.isNotBlank() || advanced.toDateIso.isNotBlank()
            val selectedSkus = advanced.selectedSkus
            val selectedClasses = advanced.selectedClassifications
            val selectedBizTypes = advanced.selectedBusinessTypes

            return orders.filter { order ->
                val timeOk = if (hasCustomDateRange) {
                    val orderDate = order.ngayBanHang.trim()
                    val afterFrom = advanced.fromDateIso.isBlank() ||
                        (orderDate.isNotEmpty() && orderDate >= advanced.fromDateIso)
                    val beforeTo = advanced.toDateIso.isBlank() ||
                        (orderDate.isNotEmpty() && orderDate <= advanced.toDateIso)
                    afterFrom && beforeTo
                } else {
                    when (timeFilter) {
                        HistoryTimeFilter.CURRENT_MONTH -> order.thang == currentMonth && order.nam == currentYear
                        HistoryTimeFilter.PREVIOUS_MONTH -> order.thang == prevMonth && order.nam == prevYear
                        HistoryTimeFilter.ALL -> true
                    }
                }
                val repOk = advanced.repName == HistoryAdvancedFilter.ALL_REPS ||
                    order.nvBanHang.trim().equals(advanced.repName.trim(), ignoreCase = true)
                val skuOk = selectedSkus.isEmpty() ||
                    selectedSkus.any { sku -> SalesCalculator.skuQty(order, sku) > 0 }
                val orderClass = order.phanLoaiKh.trim()
                val classOk = selectedClasses.isEmpty() ||
                    selectedClasses.any { cls -> orderClass.equals(cls.trim(), ignoreCase = true) }
                val resolvedBiz = SalesCalculator.resolveOrderBusinessType(order, businessLookup).trim()
                val bizOk = selectedBizTypes.isEmpty() ||
                    selectedBizTypes.any { biz -> resolvedBiz.equals(biz.trim(), ignoreCase = true) }
                val searchOk = if (trimmedQuery.isEmpty()) {
                    true
                } else {
                    order.tenKh.contains(trimmedQuery, ignoreCase = true) ||
                        order.maKh.contains(trimmedQuery, ignoreCase = true) ||
                        order.newPoc.contains(trimmedQuery, ignoreCase = true) ||
                        order.diaChiNewPoc.contains(trimmedQuery, ignoreCase = true) ||
                        order.nvBanHang.contains(trimmedQuery, ignoreCase = true) ||
                        order.phanLoaiKh.contains(trimmedQuery, ignoreCase = true) ||
                        order.tenLoaiHinhKd.contains(trimmedQuery, ignoreCase = true) ||
                        order.diaChi.contains(trimmedQuery, ignoreCase = true) ||
                        order.stt.toString() == trimmedQuery
                }
                timeOk && repOk && skuOk && classOk && bizOk && searchOk
            }
        }

        fun provideFactory(repository: SalesRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SalesViewModel(repository) as T
                }
            }
        }
    }
}
