package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.BusinessTypes
import com.example.domain.SalesCalculator
import com.example.domain.SkuSummary
import com.example.domain.SkuType
import com.example.ui.SalesUiState
import com.example.ui.ThreeMonthCardData
import com.example.ui.components.FilterDropdownField
import com.example.ui.components.skuBrandColor
import com.example.ui.theme.AbGraphite
import com.example.ui.theme.AbThemeColors
import com.example.ui.theme.TABULAR_NUMS_FEATURE

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThreeMonthReportScreen(
    uiState: SalesUiState,
    onSelectRep: (String) -> Unit,
    onSelectBusinessType: (String) -> Unit,
    onToggleIncludeCurrent: (Boolean) -> Unit
) {
    val cards = uiState.threeMonthCards
    val kpi = AbThemeColors.kpi
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Filters Card
        item {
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
                    Text(
                        text = "Báo cáo 3 tháng gần nhất",
                        style = MaterialTheme.typography.titleLarge
                    )

                    val canSwitchRep = uiState.authSession?.canSwitchRep != false
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterDropdownField(
                            label = "NV bán hàng",
                            selectedValue = uiState.reportSelectedRep,
                            options = if (canSwitchRep) listOf("Tất cả") + uiState.salesReps else listOf(uiState.reportSelectedRep),
                            onSelect = onSelectRep,
                            modifier = Modifier.weight(1f),
                            testTag = "report_rep_filter",
                            enabled = canSwitchRep
                        )
                        FilterDropdownField(
                            label = "Tên Loại Hình KD",
                            selectedValue = uiState.reportSelectedBusinessType,
                            options = BusinessTypes.options,
                            onSelect = onSelectBusinessType,
                            modifier = Modifier.weight(1f),
                            testTag = "report_biz_filter"
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = uiState.reportIncludeCurrentMonth,
                            onClick = { onToggleIncludeCurrent(true) },
                            label = { Text("Gồm tháng hiện tại (T, -1, -2)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = kpi.goldTint,
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.testTag("report_mode_current")
                        )
                        FilterChip(
                            selected = !uiState.reportIncludeCurrentMonth,
                            onClick = { onToggleIncludeCurrent(false) },
                            label = { Text("3 tháng trước (-1, -2, -3)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = kpi.goldTint,
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.testTag("report_mode_prev3")
                        )
                    }
                }
            }
        }

        // Visual Bar Comparison Chart
        item {
            ThreeMonthComparisonChart(
                cards = cards,
                factor250 = uiState.skuRules.group250Factor
            )
        }

        // 3-Month Columns / Cards
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 680.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        cards.forEach { card ->
                            MonthReportColumnCard(
                                card = card,
                                factor250 = uiState.skuRules.group250Factor,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        cards.forEach { card ->
                            MonthReportColumnCard(
                                card = card,
                                factor250 = uiState.skuRules.group250Factor,
                                modifier = Modifier.width(296.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun ThreeMonthComparisonChart(
    cards: List<ThreeMonthCardData>,
    factor250: Double
) {
    val kpi = AbThemeColors.kpi
    val maxVal = cards.maxOfOrNull {
        maxOf(it.summary.totalPhysicalCases.toDouble(), it.summary.totalStrCases)
    }?.coerceAtLeast(1.0) ?: 1.0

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
            Text(
                text = "So sánh Thùng tự nhiên vs Thùng tiêu chuẩn",
                style = MaterialTheme.typography.titleMedium
            )

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendDot(color = kpi.physicalCase, label = "Thùng tự nhiên")
                LegendDot(
                    color = kpi.goldAccent,
                    label = "Thùng tiêu chuẩn (${String.format(java.util.Locale.US, "%.2f", factor250)})"
                )
            }

            val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            val physColor = kpi.physicalCase
            val stdColor = kpi.goldAccent

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val count = cards.size.coerceAtLeast(1)
                val groupWidth = size.width / count
                val barWidth = (groupWidth * 0.24f).coerceIn(18f, 52f)
                val gap = 10f
                val chartHeight = size.height - 12f

                drawLine(
                    color = gridColor,
                    start = Offset(0f, chartHeight),
                    end = Offset(size.width, chartHeight),
                    strokeWidth = 2f
                )
                drawLine(
                    color = gridColor,
                    start = Offset(0f, chartHeight * 0.5f),
                    end = Offset(size.width, chartHeight * 0.5f),
                    strokeWidth = 1f
                )

                cards.reversed().forEachIndexed { index, card ->
                    val centerX = groupWidth * index + groupWidth / 2f
                    val physRatio = (card.summary.totalPhysicalCases / maxVal).toFloat().coerceIn(0f, 1f)
                    val strRatio = (card.summary.totalStrCases / maxVal).toFloat().coerceIn(0f, 1f)

                    val physH = (chartHeight * physRatio).coerceAtLeast(
                        if (card.summary.totalPhysicalCases > 0) 8f else 2f
                    )
                    val strH = (chartHeight * strRatio).coerceAtLeast(
                        if (card.summary.totalStrCases > 0.0) 8f else 2f
                    )

                    drawRoundRect(
                        color = physColor,
                        topLeft = Offset(centerX - barWidth - gap / 2f, chartHeight - physH),
                        size = Size(barWidth, physH),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawRoundRect(
                        color = stdColor,
                        topLeft = Offset(centerX + gap / 2f, chartHeight - strH),
                        size = Size(barWidth, strH),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                cards.reversed().forEach { card ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = card.summary.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = TABULAR_NUMS_FEATURE
                            )
                        )
                        Text(
                            text = "${card.summary.totalPhysicalCases} / ${SalesCalculator.formatStr(card.summary.totalStrCases)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = TABULAR_NUMS_FEATURE
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MonthReportColumnCard(
    card: ThreeMonthCardData,
    factor250: Double,
    modifier: Modifier = Modifier
) {
    val summary = card.summary
    val kpi = AbThemeColors.kpi

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // AB InBev Black & Gold Month Header Strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(kpi.headerBg)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = card.offsetLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = kpi.headerSubtitle
                        )
                        Text(
                            text = "Tháng ${summary.label}",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFeatureSettings = TABULAR_NUMS_FEATURE
                            ),
                            color = kpi.headerTitle
                        )
                    }
                    if (summary.newPocCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = AbGraphite,
                            border = BorderStroke(1.dp, kpi.goldAccent.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = "${summary.newPocCount} NEW POC",
                                style = MaterialTheme.typography.labelSmall,
                                color = kpi.goldAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Top 3 KPI Indicators: Thùng tự nhiên, Thùng tiêu chuẩn (0.76), DIS 1+
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReportKpiRow(
                        label = "Thùng tự nhiên",
                        value = "${summary.totalPhysicalCases} thùng",
                        valueColor = kpi.physicalCase,
                        bgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        borderColor = MaterialTheme.colorScheme.outline
                    )
                    ReportKpiRow(
                        label = "Thùng tiêu chuẩn (${String.format(java.util.Locale.US, "%.2f", factor250)})",
                        value = "${SalesCalculator.formatStr(summary.totalStrCases)} thùng",
                        valueColor = kpi.standardCase,
                        bgColor = kpi.goldTint,
                        borderColor = kpi.goldAccent.copy(alpha = 0.45f)
                    )
                    ReportKpiRow(
                        label = "DIS 1+ (KH/POC > 0)",
                        value = "${summary.uniqueDisCount}",
                        valueColor = kpi.disOnePlus,
                        bgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        borderColor = MaterialTheme.colorScheme.outline
                    )
                }

                HorizontalDivider()

                Text(
                    text = "Chi tiết 6 SKU (Thùng tự nhiên / DIS 1+)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SkuType.entries.forEach { sku ->
                        val s = summary.skuSummaries[sku] ?: SkuSummary(sku, 0, 0, 0)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = sku.label,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = skuBrandColor(sku),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 6.dp)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (s.newOpeningCount > 0) {
                                        "${s.totalCases} (${s.newOpeningCount} mới)"
                                    } else {
                                        "${s.totalCases}"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = TABULAR_NUMS_FEATURE
                                    )
                                )
                                Text(
                                    text = "DIS 1+: ${s.disCount}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = TABULAR_NUMS_FEATURE
                                    ),
                                    color = kpi.standardCase
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportKpiRow(
    label: String,
    value: String,
    valueColor: Color,
    bgColor: Color,
    borderColor: Color
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = TABULAR_NUMS_FEATURE
                ),
                color = valueColor
            )
        }
    }
}
