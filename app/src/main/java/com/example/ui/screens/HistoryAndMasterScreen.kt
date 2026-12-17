package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.MasterCustomerEntity
import com.example.data.local.SellOutOrderEntity
import com.example.data.repository.SalesRepository
import com.example.domain.BusinessTypes
import com.example.domain.SalesCalculator
import com.example.domain.SkuConversionRules
import com.example.domain.SkuType
import com.example.ui.HistoryAdvancedFilter
import com.example.ui.HistoryTimeFilter
import com.example.ui.SalesUiState
import com.example.ui.components.CustomerRowCard
import com.example.ui.components.FilterDropdownField
import com.example.ui.components.skuBrandColor
import com.example.ui.theme.AbThemeColors
import com.example.ui.theme.TABULAR_NUMS_FEATURE
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private enum class DateFieldTarget {
    FROM,
    TO
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HistoryAndMasterScreen(
    uiState: SalesUiState,
    historySearchQuery: String = uiState.historySearchQuery,
    customerSearchQuery: String = uiState.customerSearchQuery,
    onSetHistoryTimeFilter: (HistoryTimeFilter) -> Unit,
    onSetHistorySearchQuery: (String) -> Unit,
    onApplyHistoryAdvancedFilter: (HistoryAdvancedFilter) -> Unit,
    onResetHistoryAdvancedFilter: () -> Unit,
    onSetCustomerSearchQuery: (String) -> Unit,
    onSetCustomerFilterRep: (String) -> Unit,
    onSetCustomerFilterBusinessType: (String) -> Unit,
    onQuickOrderCustomer: (MasterCustomerEntity) -> Unit
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    val kpi = AbThemeColors.kpi
    val historyListState = rememberLazyListState()
    val masterListState = rememberLazyListState()

    var isAdvancedExpanded by remember { mutableStateOf(false) }
    var draftFilter by remember { mutableStateOf(uiState.historyAdvancedFilter) }
    var activeDatePickerTarget by remember { mutableStateOf<DateFieldTarget?>(null) }

    LaunchedEffect(uiState.historyAdvancedFilter) {
        draftFilter = uiState.historyAdvancedFilter
    }

    if (activeDatePickerTarget != null) {
        val target = activeDatePickerTarget!!
        val initialIso = if (target == DateFieldTarget.FROM) {
            draftFilter.fromDateIso
        } else {
            draftFilter.toDateIso
        }
        val todayEndUtc = remember {
            val localCal = Calendar.getInstance()
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                set(Calendar.YEAR, localCal.get(Calendar.YEAR))
                set(Calendar.MONTH, localCal.get(Calendar.MONTH))
                set(Calendar.DAY_OF_MONTH, localCal.get(Calendar.DAY_OF_MONTH))
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis
        }
        val initialMillis = remember(initialIso) {
            val parts = initialIso.split("-")
            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            if (parts.size == 3) {
                utcCal.set(
                    parts[0].toIntOrNull() ?: utcCal.get(Calendar.YEAR),
                    (parts[1].toIntOrNull() ?: (utcCal.get(Calendar.MONTH) + 1)) - 1,
                    parts[2].toIntOrNull() ?: utcCal.get(Calendar.DAY_OF_MONTH),
                    12, 0, 0
                )
            }
            utcCal.timeInMillis
        }

        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= todayEndUtc
                }
            }
        )

        DatePickerDialog(
            onDismissRequest = { activeDatePickerTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = millis
                            }
                            val pickedIso = String.format(
                                Locale.US,
                                "%04d-%02d-%02d",
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH) + 1,
                                cal.get(Calendar.DAY_OF_MONTH)
                            )
                            draftFilter = if (target == DateFieldTarget.FROM) {
                                val adjustedTo = if (draftFilter.toDateIso.isNotBlank() &&
                                    pickedIso > draftFilter.toDateIso
                                ) {
                                    pickedIso
                                } else {
                                    draftFilter.toDateIso
                                }
                                draftFilter.copy(fromDateIso = pickedIso, toDateIso = adjustedTo)
                            } else {
                                val adjustedFrom = if (draftFilter.fromDateIso.isNotBlank() &&
                                    pickedIso < draftFilter.fromDateIso
                                ) {
                                    pickedIso
                                } else {
                                    draftFilter.fromDateIso
                                }
                                draftFilter.copy(fromDateIso = adjustedFrom, toDateIso = pickedIso)
                            }
                        }
                        activeDatePickerTarget = null
                    }
                ) {
                    Text("Chọn", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { activeDatePickerTarget = null }) {
                    Text("Hủy")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(
            selectedTabIndex = selectedSubTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            indicator = {
                TabRowDefaults.PrimaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(selectedSubTab),
                    color = kpi.goldAccent,
                    width = 64.dp
                )
            }
        ) {
            Tab(
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                text = {
                    Text(
                        text = "Sell_Out_History (${uiState.orders.size})",
                        fontWeight = if (selectedSubTab == 0) FontWeight.Bold else FontWeight.Medium
                    )
                },
                modifier = Modifier.testTag("subtab_history")
            )
            Tab(
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                text = {
                    Text(
                        text = "Master_KH (${uiState.customers.size})",
                        fontWeight = if (selectedSubTab == 1) FontWeight.Bold else FontWeight.Medium
                    )
                },
                modifier = Modifier.testTag("subtab_master_kh")
            )
        }

        if (selectedSubTab == 0) {
            val orders = uiState.filteredHistoryOrders
            val summary = uiState.historySummary
            val activeAdvCount = uiState.historyAdvancedFilter.activeCount
            val hasCustomDates = uiState.historyAdvancedFilter.fromDateIso.isNotBlank() ||
                uiState.historyAdvancedFilter.toDateIso.isNotBlank()

            var visibleOrderLimit by remember(orders) { mutableIntStateOf(80) }
            val visibleOrders = remember(orders, visibleOrderLimit) {
                if (orders.size <= visibleOrderLimit) orders else orders.take(visibleOrderLimit)
            }
            val shouldLoadMoreOrders by remember(orders.size, visibleOrderLimit) {
                derivedStateOf {
                    val lastIdx = historyListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                    visibleOrderLimit < orders.size && lastIdx >= visibleOrders.size - 10
                }
            }
            LaunchedEffect(shouldLoadMoreOrders) {
                if (shouldLoadMoreOrders) {
                    visibleOrderLimit = (visibleOrderLimit + 80).coerceAtMost(orders.size)
                }
            }

            LazyColumn(
                state = historyListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "history_filter_header", contentType = "history_header") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Compact single-line search bar (bound directly to immediate input StateFlow)
                            CompactSingleLineSearchBox(
                                query = historySearchQuery,
                                onQueryChange = onSetHistorySearchQuery,
                                placeholder = "Tìm Tên KH, Mã KH, New Poc, NV bán hàng, STT",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("history_search_input")
                            )

                            // 3 equal-width quick time buttons on 1 single row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HistoryTimeFilter.entries.forEach { filter ->
                                    val selected = !hasCustomDates && uiState.historyFilter == filter
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onSetHistoryTimeFilter(filter) }
                                            .testTag("history_filter_${filter.name}"),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) {
                                            kpi.goldTint
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            width = if (selected) 1.3.dp else 1.dp,
                                            color = if (selected) {
                                                kpi.goldAccent
                                            } else {
                                                MaterialTheme.colorScheme.outline
                                            }
                                        )
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = filter.label,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontSize = 11.sp,
                                                    letterSpacing = (-0.1).sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                                ),
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onSurface
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            // Funnel "Tùy chỉnh" button row with standardized "NV bán hàng" terminology
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (activeAdvCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(kpi.goldAccent)
                                        )
                                        Text(
                                            text = "Đang bật $activeAdvCount bộ lọc nâng cao",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = kpi.standardCase,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else {
                                        Text(
                                            text = "Lọc theo ngày, NV bán hàng, SKU...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                val highlightToggle = isAdvancedExpanded || activeAdvCount > 0
                                Surface(
                                    modifier = Modifier
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { isAdvancedExpanded = !isAdvancedExpanded }
                                        .testTag("history_custom_filter_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (highlightToggle) {
                                        kpi.goldTint
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    },
                                    border = BorderStroke(
                                        width = if (highlightToggle) 1.3.dp else 1.dp,
                                        color = if (highlightToggle) {
                                            kpi.goldAccent
                                        } else {
                                            MaterialTheme.colorScheme.outline
                                        }
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FilterAlt,
                                            contentDescription = "Bộ lọc tùy chỉnh",
                                            modifier = Modifier.size(16.dp),
                                            tint = if (highlightToggle) {
                                                kpi.standardCase
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        Text(
                                            text = "Tùy chỉnh",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        if (activeAdvCount > 0) {
                                            Surface(
                                                shape = CircleShape,
                                                color = kpi.headerBg
                                            ) {
                                                Text(
                                                    text = "$activeAdvCount",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFeatureSettings = TABULAR_NUMS_FEATURE
                                                    ),
                                                    color = kpi.goldAccent,
                                                    modifier = Modifier.padding(
                                                        horizontal = 5.dp,
                                                        vertical = 1.dp
                                                    )
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = if (isAdvancedExpanded) {
                                                Icons.Default.KeyboardArrowUp
                                            } else {
                                                Icons.Default.KeyboardArrowDown
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Expandable Advanced Filter Panel with Multi-Select for SKU, Phân loại KH, Tên Loại hình KD
                            AnimatedVisibility(visible = isAdvancedExpanded) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                                    border = BorderStroke(1.dp, kpi.goldAccent.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("history_advanced_filter_panel")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "BỘ LỌC NÂNG CAO",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = kpi.standardCase
                                        )

                                        // Khoảng thời gian: Từ ngày - Đến ngày
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            HistoryDateField(
                                                label = "Từ ngày",
                                                isoDate = draftFilter.fromDateIso,
                                                onClick = { activeDatePickerTarget = DateFieldTarget.FROM },
                                                onClear = {
                                                    draftFilter = draftFilter.copy(fromDateIso = "")
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("history_from_date_field")
                                            )
                                            HistoryDateField(
                                                label = "Đến ngày",
                                                isoDate = draftFilter.toDateIso,
                                                onClick = { activeDatePickerTarget = DateFieldTarget.TO },
                                                onClear = {
                                                    draftFilter = draftFilter.copy(toDateIso = "")
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("history_to_date_field")
                                            )
                                        }

                                        // NV bán hàng
                                        val canSwitchRep = uiState.authSession?.canSwitchRep != false
                                        FilterDropdownField(
                                            label = "NV bán hàng",
                                            selectedValue = if (canSwitchRep) {
                                                draftFilter.repName
                                            } else {
                                                uiState.authSession?.displayName ?: draftFilter.repName
                                            },
                                            options = if (canSwitchRep) {
                                                listOf(HistoryAdvancedFilter.ALL_REPS) + uiState.salesReps
                                            } else {
                                                listOf(uiState.authSession?.displayName ?: draftFilter.repName)
                                            },
                                            onSelect = { rep ->
                                                draftFilter = draftFilter.copy(repName = rep)
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            testTag = "history_adv_rep_dropdown",
                                            enabled = canSwitchRep
                                        )

                                        // Multi-select SKU (lọc SL > 0)
                                        MultiSelectFilterBox(
                                            title = "SKU (lọc sản lượng > 0)",
                                            options = SkuType.entries,
                                            selectedOptions = draftFilter.selectedSkus,
                                            labelFor = { it.label },
                                            onToggle = { sku ->
                                                val next = if (sku in draftFilter.selectedSkus) {
                                                    draftFilter.selectedSkus - sku
                                                } else {
                                                    draftFilter.selectedSkus + sku
                                                }
                                                draftFilter = draftFilter.copy(selectedSkus = next)
                                            },
                                            onClearAll = {
                                                draftFilter = draftFilter.copy(selectedSkus = emptySet())
                                            },
                                            testTagPrefix = "history_multi_sku"
                                        )

                                        // Multi-select Phân loại KH
                                        MultiSelectFilterBox(
                                            title = "Phân loại KH",
                                            options = uiState.historyClassificationOptions,
                                            selectedOptions = draftFilter.selectedClassifications,
                                            labelFor = { it },
                                            onToggle = { cls ->
                                                val next = if (cls in draftFilter.selectedClassifications) {
                                                    draftFilter.selectedClassifications - cls
                                                } else {
                                                    draftFilter.selectedClassifications + cls
                                                }
                                                draftFilter = draftFilter.copy(selectedClassifications = next)
                                            },
                                            onClearAll = {
                                                draftFilter = draftFilter.copy(selectedClassifications = emptySet())
                                            },
                                            testTagPrefix = "history_multi_class"
                                        )

                                        // Multi-select Tên Loại hình KD
                                        MultiSelectFilterBox(
                                            title = "Tên Loại hình KD",
                                            options = uiState.historyBusinessTypeOptions,
                                            selectedOptions = draftFilter.selectedBusinessTypes,
                                            labelFor = { it },
                                            onToggle = { biz ->
                                                val next = if (biz in draftFilter.selectedBusinessTypes) {
                                                    draftFilter.selectedBusinessTypes - biz
                                                } else {
                                                    draftFilter.selectedBusinessTypes + biz
                                                }
                                                draftFilter = draftFilter.copy(selectedBusinessTypes = next)
                                            },
                                            onClearAll = {
                                                draftFilter = draftFilter.copy(selectedBusinessTypes = emptySet())
                                            },
                                            testTagPrefix = "history_multi_biz"
                                        )

                                        // Same-row Action Buttons: Xóa bộ lọc & Áp dụng
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    draftFilter = HistoryAdvancedFilter()
                                                    onResetHistoryAdvancedFilter()
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("history_clear_filter_button"),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteSweep,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = "Xóa bộ lọc",
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                            Button(
                                                onClick = {
                                                    onApplyHistoryAdvancedFilter(draftFilter)
                                                    isAdvancedExpanded = false
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("history_apply_filter_button"),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                                )
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = "Áp dụng",
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Gold Summary Card with exact 5 metrics in order
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = kpi.goldTint,
                                border = BorderStroke(1.dp, kpi.goldAccent.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    SummaryMetricRow(
                                        label = "Tổng số đơn lọc:",
                                        value = "${summary.filteredOrderCount} đơn",
                                        valueColor = MaterialTheme.colorScheme.onSurface,
                                        testTag = "history_filtered_count"
                                    )
                                    SummaryMetricRow(
                                        label = "Tổng số Mã KH:",
                                        value = "${summary.uniqueCustomerCount} Mã KH",
                                        valueColor = kpi.disOnePlus,
                                        testTag = "history_filtered_unique_kh"
                                    )
                                    SummaryMetricRow(
                                        label = "Thùng tự nhiên:",
                                        value = "${summary.totalPhysicalCases} thùng",
                                        valueColor = kpi.physicalCase,
                                        testTag = "history_filtered_phys"
                                    )
                                    SummaryMetricRow(
                                        label = "Thùng tiêu chuẩn:",
                                        value = "${SalesCalculator.formatStr(summary.totalStrCases)} thùng",
                                        valueColor = kpi.standardCase,
                                        testTag = "history_filtered_str"
                                    )
                                    SummaryMetricRow(
                                        label = "Tổng số New poc:",
                                        value = "${summary.newPocCount} New poc",
                                        valueColor = kpi.newPoc,
                                        testTag = "history_filtered_new_poc"
                                    )
                                }
                            }
                        }
                    }
                }

                if (orders.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    modifier = Modifier.size(40.dp),
                                    tint = kpi.standardCase
                                )
                                Text(
                                    text = "Chưa có đơn hàng phù hợp",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Thử thay đổi khoảng thời gian hoặc bấm \"Xóa bộ lọc\" để xem lại các đơn trong Sell_Out_History.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = visibleOrders,
                        key = { it.stt },
                        contentType = { "order_history_card" }
                    ) { order ->
                        OrderHistoryCard(
                            order = order,
                            businessType = SalesCalculator.resolveOrderBusinessType(
                                order,
                                uiState.businessTypeByMaKh
                            ),
                            skuRules = uiState.skuRules
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        } else {
            val canFilterCustRep = uiState.authSession?.canSwitchRep != false
            val filteredCustomers = remember(
                uiState.customers,
                uiState.customerSearchQuery,
                uiState.customerFilterRep,
                uiState.customerFilterBusinessType,
                canFilterCustRep
            ) {
                val q = uiState.customerSearchQuery.trim()
                uiState.customers.filter { c ->
                    val repOk = !canFilterCustRep || uiState.customerFilterRep == "Tất cả" ||
                        c.tenM1.equals(uiState.customerFilterRep, ignoreCase = true)
                    val bizOk = uiState.customerFilterBusinessType == BusinessTypes.ALL ||
                        c.tenLoaiHinhKd == uiState.customerFilterBusinessType
                    val qOk = q.isEmpty() ||
                        c.tenKh.contains(q, ignoreCase = true) ||
                        c.maKh.contains(q, ignoreCase = true) ||
                        c.diaChi.contains(q, ignoreCase = true) ||
                        c.tuyenBanHang.contains(q, ignoreCase = true)
                    repOk && bizOk && qOk
                }
            }

            var visibleCustLimit by remember(filteredCustomers) { mutableIntStateOf(100) }
            val visibleCustomers = remember(filteredCustomers, visibleCustLimit) {
                if (filteredCustomers.size <= visibleCustLimit) filteredCustomers else filteredCustomers.take(visibleCustLimit)
            }
            val shouldLoadMoreCustomers by remember(filteredCustomers.size, visibleCustLimit) {
                derivedStateOf {
                    val lastIdx = masterListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                    visibleCustLimit < filteredCustomers.size && lastIdx >= visibleCustomers.size - 12
                }
            }
            LaunchedEffect(shouldLoadMoreCustomers) {
                if (shouldLoadMoreCustomers) {
                    visibleCustLimit = (visibleCustLimit + 100).coerceAtMost(filteredCustomers.size)
                }
            }

            LazyColumn(
                state = masterListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "master_filter_header", contentType = "master_header") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = customerSearchQuery,
                                onValueChange = onSetCustomerSearchQuery,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("master_kh_search_input"),
                                placeholder = {
                                    Text(
                                        text = "Tìm khách hàng trong Master_KH...",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (customerSearchQuery.isNotEmpty()) {
                                        IconButton(onClick = { onSetCustomerSearchQuery("") }) {
                                            Icon(Icons.Default.Close, contentDescription = "Xóa tìm kiếm")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp)
                            )

                            val canSwitchMasterRep = uiState.authSession?.canSwitchRep != false
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterDropdownField(
                                    label = "NV bán hàng",
                                    selectedValue = uiState.customerFilterRep,
                                    options = if (canSwitchMasterRep) {
                                        listOf("Tất cả") + uiState.salesReps
                                    } else {
                                        listOf(uiState.customerFilterRep)
                                    },
                                    onSelect = onSetCustomerFilterRep,
                                    modifier = Modifier.weight(1f),
                                    testTag = "master_rep_filter",
                                    enabled = canSwitchMasterRep
                                )
                                FilterDropdownField(
                                    label = "Loại hình KD",
                                    selectedValue = uiState.customerFilterBusinessType,
                                    options = BusinessTypes.options,
                                    onSelect = onSetCustomerFilterBusinessType,
                                    modifier = Modifier.weight(1f),
                                    testTag = "master_biz_filter"
                                )
                            }

                            Text(
                                text = "Hiển thị ${filteredCustomers.size} / ${uiState.customers.size} khách hàng (chạm để lên đơn nhanh)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                items(
                    items = visibleCustomers,
                    key = { it.id },
                    contentType = { "master_customer_card" }
                ) { customer ->
                    CustomerRowCard(
                        customer = customer,
                        onClick = { onQuickOrderCustomer(customer) },
                        actionLabel = "Lên đơn"
                    )
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun CompactSingleLineSearchBox(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Xóa tìm kiếm",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> MultiSelectFilterBox(
    title: String,
    options: List<T>,
    selectedOptions: Set<T>,
    labelFor: (T) -> String,
    onToggle: (T) -> Unit,
    onClearAll: () -> Unit,
    testTagPrefix: String
) {
    val kpi = AbThemeColors.kpi
    val selectedCount = selectedOptions.size

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selectedCount > 0) {
                kpi.goldAccent.copy(alpha = 0.75f)
            } else {
                MaterialTheme.colorScheme.outline
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (selectedCount > 0) {
                            kpi.headerBg
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = if (selectedCount > 0) "Đã chọn $selectedCount" else "Tất cả",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TABULAR_NUMS_FEATURE
                            ),
                            color = if (selectedCount > 0) {
                                kpi.goldAccent
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (selectedCount > 0) {
                    Text(
                        text = "Bỏ chọn",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = kpi.standardCase,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onClearAll)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                options.forEachIndexed { idx, item ->
                    val checked = item in selectedOptions
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { onToggle(item) }
                            .testTag("${testTagPrefix}_$idx"),
                        shape = RoundedCornerShape(9.dp),
                        color = if (checked) {
                            kpi.goldTint
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        },
                        border = BorderStroke(
                            width = if (checked) 1.2.dp else 1.dp,
                            color = if (checked) {
                                kpi.goldAccent
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (checked) {
                                    Icons.Default.CheckBox
                                } else {
                                    Icons.Default.CheckBoxOutlineBlank
                                },
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = if (checked) {
                                    kpi.standardCase
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = labelFor(item),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    letterSpacing = 0.sp,
                                    fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricRow(
    label: String,
    value: String,
    valueColor: Color,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = TABULAR_NUMS_FEATURE
            ),
            color = valueColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun HistoryDateField(
    label: String,
    isoDate: String,
    onClick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kpi = AbThemeColors.kpi
    val hasDate = isoDate.isNotBlank()
    val displayText = if (hasDate) {
        SalesRepository.formatIsoDateToDisplay(isoDate)
    } else {
        "Chọn ngày"
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (hasDate) {
            kpi.goldTint.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (hasDate) kpi.goldAccent else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (hasDate) FontWeight.Bold else FontWeight.Medium,
                        fontFeatureSettings = TABULAR_NUMS_FEATURE
                    ),
                    color = if (hasDate) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    softWrap = false
                )
            }
            if (hasDate) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Xóa $label",
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = "Chọn $label",
                    modifier = Modifier.size(16.dp),
                    tint = kpi.standardCase
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderHistoryCard(
    order: SellOutOrderEntity,
    businessType: String,
    skuRules: SkuConversionRules
) {
    val kpi = AbThemeColors.kpi
    val phys = SalesCalculator.physicalCases(order)
    val str = SalesCalculator.calculateOrderStr(order, skuRules)
    val isNewOrder = order.phanLoaiKh.equals("NEW", ignoreCase = true)
    val cleanMaKh = order.maKh.trim()
    val cleanNewPoc = order.newPoc.trim()

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = kpi.headerBg
                ) {
                    Text(
                        text = "#${order.stt}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = TABULAR_NUMS_FEATURE
                        ),
                        color = kpi.goldAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = SalesRepository.formatIsoDateToDisplay(order.ngayBanHang),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFeatureSettings = TABULAR_NUMS_FEATURE
                    ),
                    maxLines = 1,
                    softWrap = false
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isNewOrder) kpi.goldTint else MaterialTheme.colorScheme.surfaceVariant,
                    border = if (isNewOrder) BorderStroke(1.dp, kpi.goldAccent.copy(alpha = 0.5f)) else null
                ) {
                    Text(
                        text = order.phanLoaiKh,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isNewOrder) kpi.newPoc else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = if (isNewOrder && cleanNewPoc.isNotEmpty()) {
                    "$cleanNewPoc (${order.tenKh})"
                } else {
                    order.tenKh
                },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            val addressToShow = if (isNewOrder && order.diaChiNewPoc.isNotBlank()) {
                order.diaChiNewPoc
            } else {
                order.diaChi
            }
            if (addressToShow.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = addressToShow,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = kpi.standardCase
                    )
                    Text(
                        text = order.nvBanHang,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
                if (cleanMaKh.isNotEmpty()) {
                    Text(
                        text = "Mã KH: $cleanMaKh",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = TABULAR_NUMS_FEATURE
                        ),
                        color = kpi.disOnePlus
                    )
                } else if (cleanNewPoc.isNotEmpty()) {
                    Text(
                        text = "New Poc: $cleanNewPoc",
                        style = MaterialTheme.typography.labelSmall,
                        color = kpi.newPoc
                    )
                }
                if (businessType.isNotBlank()) {
                    Text(
                        text = "Loại hình KD: $businessType",
                        style = MaterialTheme.typography.labelSmall,
                        color = kpi.standardCase
                    )
                }
            }

            HorizontalDivider()

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Thùng tự nhiên",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$phys thùng",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TABULAR_NUMS_FEATURE
                            ),
                            color = kpi.physicalCase,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = kpi.goldTint,
                    border = BorderStroke(1.dp, kpi.goldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Thùng tiêu chuẩn",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${SalesCalculator.formatStr(str)} thùng",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TABULAR_NUMS_FEATURE
                            ),
                            color = kpi.standardCase,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SkuType.entries.forEach { sku ->
                    val q = SalesCalculator.skuQty(order, sku)
                    val isNew = SalesCalculator.isSkuNewOpening(order, sku)
                    if (q > 0 || isNew) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isNew) kpi.goldTint else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (isNew) BorderStroke(1.dp, kpi.goldAccent.copy(alpha = 0.5f)) else null
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${sku.label}:",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = skuBrandColor(sku)
                                )
                                Text(
                                    text = buildString {
                                        append("$q")
                                        if (isNew) append(" ★Mới")
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = TABULAR_NUMS_FEATURE
                                    ),
                                    color = if (isNew) kpi.newPoc else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
