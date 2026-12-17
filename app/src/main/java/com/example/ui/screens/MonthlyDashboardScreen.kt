package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AuthSession
import com.example.domain.KpiCalculator
import com.example.domain.PeriodSummary
import com.example.domain.RepMonthlyStats
import com.example.domain.SalesCalculator
import com.example.domain.SkuSummary
import com.example.domain.SkuType
import com.example.domain.UserRole
import com.example.domain.WeeklyProgressItem
import com.example.ui.RepSortOption
import com.example.ui.SalesUiState
import com.example.ui.components.skuBrandColor
import com.example.ui.theme.AbGraphite
import com.example.ui.theme.AbThemeColors
import com.example.ui.theme.TABULAR_NUMS_FEATURE
import java.util.Locale

@Composable
fun MonthlyDashboardScreen(
    uiState: SalesUiState,
    repSortOption: RepSortOption = RepSortOption.VOL_DESC,
    onSelectRepSort: (RepSortOption) -> Unit = {},
    onShiftMonth: (Int) -> Unit
) {
    val kpi = AbThemeColors.kpi
    val summary = uiState.dashboardSummary ?: PeriodSummary(
        month = uiState.dashboardMonth,
        year = uiState.dashboardYear,
        label = String.format(Locale.US, "%02d/%d", uiState.dashboardMonth, uiState.dashboardYear),
        totalPhysicalCases = 0,
        totalStrCases = 0.0,
        uniqueDisCount = 0,
        newPocCount = 0,
        orderCount = 0,
        skuSummaries = emptyMap(),
        repStats = emptyList(),
        dis3PlusCount = 0,
        targetVol = 0,
        targetDis = 0,
        weeklyProgress = KpiCalculator.computeMonthWeekRanges(uiState.dashboardMonth, uiState.dashboardYear)
            .map { range ->
                WeeklyProgressItem(
                    weekIndex = range.weekIndex,
                    label = range.label,
                    dateRangeText = range.dateRangeText,
                    volAct = 0,
                    volLe = 0,
                    volGap = 0,
                    volCumAct = 0,
                    volCumLe = 0,
                    volCumGap = 0,
                    disAct = 0,
                    disLe = 0,
                    disGap = 0,
                    disCumAct = 0,
                    disCumLe = 0,
                    disCumGap = 0
                )
            }
    )

    val isM1Role = uiState.authSession?.role == UserRole.M1
    var showWeeklyDis by rememberSaveable { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    val canGoPrev = !(uiState.dashboardYear == 2026 && uiState.dashboardMonth <= 4)
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val showScrollToTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex >= 2 ||
                (listState.firstVisibleItemIndex >= 1 && listState.firstVisibleItemScrollOffset > 350)
        }
    }

    val sortedRepStats = remember(summary.repStats, repSortOption) {
        when (repSortOption) {
            RepSortOption.VOL_DESC -> summary.repStats.sortedWith(
                compareByDescending<RepMonthlyStats> { it.totalPhysicalCases }
                    .thenByDescending { it.uniqueDisCount }
                    .thenByDescending { it.totalStrCases }
            )
            RepSortOption.DIS_DESC -> summary.repStats.sortedWith(
                compareByDescending<RepMonthlyStats> { it.uniqueDisCount }
                    .thenByDescending { it.totalPhysicalCases }
                    .thenByDescending { it.newPocCount }
            )
            RepSortOption.NEW_POC_DESC -> summary.repStats.sortedWith(
                compareByDescending<RepMonthlyStats> { it.newPocCount }
                    .thenByDescending { it.totalPhysicalCases }
                    .thenByDescending { it.uniqueDisCount }
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = if (showScrollToTop) 72.dp else 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Month Switcher Header Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { onShiftMonth(-1) },
                            enabled = canGoPrev,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dash_prev_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Tháng trước"
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "DASHBOARD THÁNG ${summary.label}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = TABULAR_NUMS_FEATURE
                                )
                            )
                            Text(
                                text = "${summary.orderCount} đơn hàng • ${summary.repStats.size} NV bán hàng",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = { onShiftMonth(1) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dash_next_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Tháng sau"
                            )
                        }
                    }
                }
            }

            // Top KPI Overview Card (Row 1: Vol ACT/LE & DIS 1+ ACT/LE; Row 2: 3 equal tiles)
            item {
                TeamHeaderCard(
                    summary = summary,
                    factor250 = uiState.skuRules.group250Factor,
                    session = uiState.authSession,
                    showWeeklyDis = showWeeklyDis,
                    onToggleWeeklyDis = { showWeeklyDis = it }
                )
            }

            // For M2 / M3 / Admin: Show Weekly Progress directly below SKU breakdown and above Rep breakdown
            if (!isM1Role) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Box(modifier = Modifier.padding(14.dp)) {
                            WeeklyProgressContent(
                                weeklyProgress = summary.weeklyProgress,
                                showDisMetrics = showWeeklyDis,
                                onToggleDisMetrics = { showWeeklyDis = it }
                            )
                        }
                    }
                }
            }

            // Section Header Card: Per-Sales-Rep Breakdown + Sort Icon Dropdown
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = null,
                            tint = kpi.standardCase
                        )
                        Text(
                            text = "Chi tiết theo NV bán hàng",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isM1Role) {
                            Box {
                                IconButton(
                                    onClick = { showSortMenu = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("rep_sort_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Sort,
                                        contentDescription = "Sắp xếp NV bán hàng",
                                        tint = kpi.standardCase
                                    )
                                }
                                DropdownMenu(
                                    expanded = showSortMenu,
                                    onDismissRequest = { showSortMenu = false },
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    RepSortOption.entries.forEach { option ->
                                        val isSelected = repSortOption == option
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = option.label,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) kpi.standardCase else MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            trailingIcon = if (isSelected) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Đang chọn",
                                                        tint = kpi.standardCase,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            } else {
                                                null
                                            },
                                            onClick = {
                                                onSelectRepSort(option)
                                                showSortMenu = false
                                            },
                                            modifier = Modifier.testTag("rep_sort_${option.name}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (sortedRepStats.isEmpty()) {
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
                                imageVector = Icons.Default.BarChart,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp),
                                tint = kpi.standardCase
                            )
                            Text(
                                text = "Chưa có đơn hàng trong tháng ${summary.label}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Hãy nhập đơn hàng mới ở tab \"Lên đơn\" để xem số liệu Thùng tự nhiên, Thùng tiêu chuẩn (0.76), DIS 1+, DIS 3+ và NEW POC.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = sortedRepStats,
                    key = { it.repName },
                    contentType = { "rep_performance_card" }
                ) { rep ->
                    RepPerformanceCard(rep = rep)
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }

        // Smooth scroll-to-top button when scrolled down into the rep list (above bottom NavigationBar)
        AnimatedVisibility(
            visible = showScrollToTop,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 14.dp)
        ) {
            Surface(
                onClick = {
                    coroutineScope.launch {
                        listState.animateScrollToItem(0)
                    }
                },
                shape = RoundedCornerShape(24.dp),
                color = kpi.headerBg,
                border = BorderStroke(1.2.dp, kpi.goldAccent),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("dashboard_scroll_to_top_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowUpward,
                        contentDescription = "Trở về đầu trang",
                        tint = kpi.goldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Đầu trang",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = kpi.goldAccent,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeamHeaderCard(
    summary: PeriodSummary,
    factor250: Double,
    session: AuthSession?,
    showWeeklyDis: Boolean,
    onToggleWeeklyDis: (Boolean) -> Unit
) {
    val kpi = AbThemeColors.kpi
    val isM1Role = session?.role == UserRole.M1
    val headerLabel = if (isM1Role) {
        "KPI CÁ NHÂN • ${session?.displayName.orEmpty().uppercase()}"
    } else {
        "TỔNG TEAM SƠN HÀO HOA"
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, kpi.goldAccent.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(kpi.headerBg)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = headerLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = kpi.headerSubtitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tháng ${summary.label}",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFeatureSettings = TABULAR_NUMS_FEATURE
                            ),
                            color = kpi.headerTitle
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AbGraphite,
                        border = BorderStroke(1.dp, kpi.goldAccent.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "250ml = ${String.format(Locale.US, "%.2f", factor250)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = TABULAR_NUMS_FEATURE
                            ),
                            color = kpi.goldAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(kpi.goldAccent)
            )

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Row 1: 2 equal-width primary KPI tiles (Vol ACT/LE + Gap, DIS 1+ ACT/LE + Gap)
                KpiPrimaryComparisonRow(
                    volAct = summary.totalPhysicalCases,
                    volLe = summary.targetVol,
                    disAct = summary.uniqueDisCount,
                    disLe = summary.targetDis
                )

                // Row 2: 3 equal-width supplementary tracking tiles (Thùng tiêu chuẩn, DIS 3+, Tổng NEW POC)
                KpiSupplementaryRow(
                    strCases = summary.totalStrCases,
                    dis3Plus = summary.dis3PlusCount,
                    newPocCount = summary.newPocCount,
                    newPocLabel = "Tổng NEW POC"
                )

                HorizontalDivider()

                if (isM1Role) {
                    // M1: Hide SKU summary in top card; replace with M1's Weekly Progress (W1–W4)
                    WeeklyProgressContent(
                        weeklyProgress = summary.weeklyProgress,
                        showDisMetrics = showWeeklyDis,
                        onToggleDisMetrics = onToggleWeeklyDis
                    )
                } else {
                    // M2 / M3 / Admin: Keep aggregated SKU summary in top card
                    Text(
                        text = "Sản lượng từng SKU — Thùng tự nhiên (Mở mới) • DIS 1+",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        maxItemsInEachRow = 2
                    ) {
                        SkuType.entries.forEach { sku ->
                            val s = summary.skuSummaries[sku] ?: SkuSummary(sku, 0, 0, 0)
                            SkuStatPill(
                                skuSummary = s,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiPrimaryComparisonRow(
    volAct: Int,
    volLe: Int,
    disAct: Int,
    disLe: Int,
    modifier: Modifier = Modifier
) {
    val kpi = AbThemeColors.kpi
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        KpiComparisonTile(
            title = "Vol (Thùng tự nhiên)",
            act = volAct,
            le = volLe,
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            borderColor = MaterialTheme.colorScheme.outline,
            actColor = kpi.physicalCase,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("kpi_tile_vol")
        )
        KpiComparisonTile(
            title = "DIS 1+",
            act = disAct,
            le = disLe,
            containerColor = kpi.goldTint,
            borderColor = kpi.goldAccent.copy(alpha = 0.5f),
            actColor = kpi.standardCase,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("kpi_tile_dis1")
        )
    }
}

@Composable
private fun KpiComparisonTile(
    title: String,
    act: Int,
    le: Int,
    containerColor: Color,
    borderColor: Color,
    actColor: Color,
    modifier: Modifier = Modifier
) {
    val kpi = AbThemeColors.kpi
    val gap = act - le
    val gapColor = if (gap >= 0) kpi.positiveGreen else kpi.negativeRed

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = actColor,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = TABULAR_NUMS_FEATURE
                        )
                    ) {
                        append("$act")
                    }
                    withStyle(
                        SpanStyle(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = TABULAR_NUMS_FEATURE
                        )
                    ) {
                        append(" / $le")
                    }
                },
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Gap: ${KpiCalculator.formatSignedGap(gap)}",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = TABULAR_NUMS_FEATURE
                ),
                color = gapColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun KpiSupplementaryRow(
    strCases: Double,
    dis3Plus: Int,
    newPocCount: Int,
    newPocLabel: String,
    modifier: Modifier = Modifier
) {
    val kpi = AbThemeColors.kpi
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CompactSupplementaryTile(
            label = "Thùng tiêu chuẩn",
            value = SalesCalculator.formatStr(strCases),
            unit = "thùng",
            valueColor = kpi.standardCase,
            containerColor = kpi.goldTint.copy(alpha = 0.72f),
            borderColor = kpi.goldAccent.copy(alpha = 0.42f),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("kpi_tile_str")
        )
        CompactSupplementaryTile(
            label = "DIS 3+",
            value = "$dis3Plus",
            unit = "KH",
            valueColor = kpi.disOnePlus,
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            borderColor = MaterialTheme.colorScheme.outline,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("kpi_tile_dis3")
        )
        CompactSupplementaryTile(
            label = newPocLabel,
            value = "$newPocCount",
            unit = "mới",
            valueColor = kpi.newPoc,
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            borderColor = MaterialTheme.colorScheme.outline,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("kpi_tile_new_poc")
        )
    }
}

@Composable
private fun CompactSupplementaryTile(
    label: String,
    value: String,
    unit: String,
    valueColor: Color,
    containerColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    val unitColor = MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    lineHeight = 12.5.sp,
                    letterSpacing = 0.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = valueColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = TABULAR_NUMS_FEATURE
                        )
                    ) {
                        append(value)
                    }
                    if (unit.isNotEmpty()) {
                        append(" ")
                        withStyle(
                            SpanStyle(
                                color = unitColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        ) {
                            append(unit)
                        }
                    }
                },
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun WeeklyProgressContent(
    weeklyProgress: List<WeeklyProgressItem>,
    showDisMetrics: Boolean,
    onToggleDisMetrics: (Boolean) -> Unit
) {
    val kpi = AbThemeColors.kpi

    val totalVolAct = weeklyProgress.sumOf { it.volAct }
    val totalVolLe = weeklyProgress.sumOf { it.volLe }
    val totalVolGap = totalVolAct - totalVolLe
    val totalDisAct = weeklyProgress.sumOf { it.disAct }
    val totalDisLe = weeklyProgress.sumOf { it.disLe }
    val totalDisGap = totalDisAct - totalDisLe

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f).padding(end = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = kpi.standardCase
                )
                Text(
                    text = "Tiến độ tuần",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Mode Toggle Switch: Chỉ Vol (default) vs Vol & DIS 1+
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(modifier = Modifier.padding(2.dp)) {
                    WeeklyModeToggleButton(
                        label = "Chỉ Vol",
                        selected = !showDisMetrics,
                        onClick = { onToggleDisMetrics(false) },
                        modifier = Modifier.testTag("weekly_mode_vol")
                    )
                    WeeklyModeToggleButton(
                        label = "Vol & DIS 1+",
                        selected = showDisMetrics,
                        onClick = { onToggleDisMetrics(true) },
                        modifier = Modifier.testTag("weekly_mode_vol_dis")
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            weeklyProgress.forEach { item ->
                WeeklyProgressRowCard(
                    item = item,
                    showDisMetrics = showDisMetrics
                )
            }
        }

        // 2 equal-width summary tiles right below W4: Tổng 4W & Tổng Gap
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("weekly_total_4w_tile"),
                shape = RoundedCornerShape(12.dp),
                color = kpi.goldTint.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, kpi.goldAccent.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Tổng 4W",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = kpi.standardCase,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    if (!showDisMetrics) {
                        Text(
                            text = "$totalVolAct / $totalVolLe",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TABULAR_NUMS_FEATURE
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Vol: $totalVolAct / $totalVolLe",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = TABULAR_NUMS_FEATURE
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = "DIS 1+: $totalDisAct / $totalDisLe",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = TABULAR_NUMS_FEATURE
                                ),
                                color = kpi.disOnePlus,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("weekly_total_gap_tile"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Tổng Gap",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    if (!showDisMetrics) {
                        Text(
                            text = KpiCalculator.formatSignedGap(totalVolGap),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TABULAR_NUMS_FEATURE
                            ),
                            color = if (totalVolGap >= 0) kpi.positiveGreen else kpi.negativeRed,
                            maxLines = 1
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Vol: ${KpiCalculator.formatSignedGap(totalVolGap)}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = TABULAR_NUMS_FEATURE
                                ),
                                color = if (totalVolGap >= 0) kpi.positiveGreen else kpi.negativeRed,
                                maxLines = 1
                            )
                            Text(
                                text = "DIS 1+: ${KpiCalculator.formatSignedGap(totalDisGap)}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = TABULAR_NUMS_FEATURE
                                ),
                                color = if (totalDisGap >= 0) kpi.positiveGreen else kpi.negativeRed,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyModeToggleButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kpi = AbThemeColors.kpi
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) kpi.headerBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) kpi.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun WeeklyProgressRowCard(
    item: WeeklyProgressItem,
    showDisMetrics: Boolean
) {
    val kpi = AbThemeColors.kpi

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weekly_card_${item.label.lowercase(Locale.US)}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = kpi.headerBg
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TABULAR_NUMS_FEATURE
                            ),
                            color = kpi.goldAccent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = item.dateRangeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = TABULAR_NUMS_FEATURE
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (showDisMetrics) {
                    Text(
                        text = "Vol",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = kpi.standardCase
                    )
                }
            }

            WeeklyMetricColumnsRow(
                act = item.volAct,
                le = item.volLe,
                weekGap = item.volGap,
                cumGap = item.volCumGap
            )

            if (showDisMetrics) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "DIS 1+",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = kpi.disOnePlus
                    )
                }
                WeeklyMetricColumnsRow(
                    act = item.disAct,
                    le = item.disLe,
                    weekGap = item.disGap,
                    cumGap = item.disCumGap
                )
            }
        }
    }
}

@Composable
private fun WeeklyMetricColumnsRow(
    act: Int,
    le: Int,
    weekGap: Int,
    cumGap: Int
) {
    val kpi = AbThemeColors.kpi
    val weekGapColor = if (weekGap >= 0) kpi.positiveGreen else kpi.negativeRed
    val cumGapColor = if (cumGap >= 0) kpi.positiveGreen else kpi.negativeRed

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Column(modifier = Modifier.weight(1.1f)) {
            Text(
                text = "ACT / LE",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$act / $le",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = TABULAR_NUMS_FEATURE
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
        Column(modifier = Modifier.weight(0.95f), horizontalAlignment = Alignment.End) {
            Text(
                text = "Gap tuần",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = KpiCalculator.formatSignedGap(weekGap),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = TABULAR_NUMS_FEATURE
                ),
                color = weekGapColor,
                textAlign = TextAlign.End,
                maxLines = 1
            )
        }
        Column(modifier = Modifier.weight(1.05f), horizontalAlignment = Alignment.End) {
            Text(
                text = "Gap cộng dồn",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = KpiCalculator.formatSignedGap(cumGap),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = TABULAR_NUMS_FEATURE
                ),
                color = cumGapColor,
                textAlign = TextAlign.End,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RepPerformanceCard(rep: RepMonthlyStats) {
    val kpi = AbThemeColors.kpi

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = kpi.headerBg
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = kpi.goldAccent,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = rep.repName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${rep.orderCount} đơn • ${rep.uniqueDisCount} DIS 1+ • ${rep.dis3PlusCount} DIS 3+ • ${rep.newPocCount} NEW POC",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = TABULAR_NUMS_FEATURE
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Row 1: Rep KPI Comparison against kpi_config (Vol ACT/LE + Gap, DIS 1+ ACT/LE + Gap)
            KpiPrimaryComparisonRow(
                volAct = rep.totalPhysicalCases,
                volLe = rep.targetVol,
                disAct = rep.uniqueDisCount,
                disLe = rep.targetDis
            )

            // Row 2: 3 supplementary horizontal tiles (Thùng tiêu chuẩn, DIS 3+, NEW POC)
            KpiSupplementaryRow(
                strCases = rep.totalStrCases,
                dis3Plus = rep.dis3PlusCount,
                newPocCount = rep.newPocCount,
                newPocLabel = "NEW POC"
            )

            // 6 SKUs in 2-col layout so full names (including BUD ZERO 0.0) never truncate
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = 2
            ) {
                SkuType.entries.forEach { sku ->
                    val s = rep.skuSummaries[sku] ?: SkuSummary(sku, 0, 0, 0)
                    SkuStatPill(
                        skuSummary = s,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun SkuStatPill(
    skuSummary: SkuSummary,
    modifier: Modifier = Modifier
) {
    val kpi = AbThemeColors.kpi
    val brandColor = skuBrandColor(skuSummary.sku)
    val hasSales = skuSummary.totalCases > 0
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (hasSales) {
            kpi.goldTint.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        },
        border = BorderStroke(
            1.dp,
            if (hasSales) {
                kpi.goldAccent.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = skuSummary.sku.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = brandColor,
                maxLines = 2
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${skuSummary.totalCases} thùng",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = TABULAR_NUMS_FEATURE
                    ),
                    color = if (hasSales) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    }
                )
                if (skuSummary.newOpeningCount > 0) {
                    Text(
                        text = "(${skuSummary.newOpeningCount})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = kpi.newPoc
                    )
                }
            }
            Text(
                text = "DIS 1+: ${skuSummary.disCount}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = TABULAR_NUMS_FEATURE
                ),
                color = kpi.disOnePlus
            )
        }
    }
}
