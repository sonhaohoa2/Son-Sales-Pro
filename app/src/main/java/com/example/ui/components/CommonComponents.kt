package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.MasterCustomerEntity
import com.example.domain.BusinessTypes
import com.example.domain.SalesCalculator
import com.example.domain.SkuType
import com.example.ui.theme.AbThemeColors
import com.example.ui.theme.TABULAR_NUMS_FEATURE

@Composable
fun skuBrandColor(sku: SkuType): Color {
    val kpi = AbThemeColors.kpi
    return when (sku) {
        SkuType.BUD330, SkuType.BUD250, SkuType.BUD_ZERO -> kpi.skuBudweiser
        SkuType.CO250 -> kpi.skuCorona
        SkuType.ULTRA330, SkuType.ULTRA250 -> kpi.skuUltra
    }
}

@Composable
fun DualVolumeMetricsRow(
    physicalCases: Int,
    strCases: Double,
    strLabel: String = "Thùng tiêu chuẩn",
    modifier: Modifier = Modifier,
    disCount: Int? = null,
    newPocCount: Int? = null
) {
    val kpi = AbThemeColors.kpi

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricTile(
                label = "Thùng tự nhiên",
                value = physicalCases.toString(),
                unit = "thùng",
                accentColor = kpi.physicalCase,
                tileBackground = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                borderColor = MaterialTheme.colorScheme.outline,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = strLabel,
                value = SalesCalculator.formatStr(strCases),
                unit = "thùng",
                accentColor = kpi.standardCase,
                tileBackground = kpi.goldTint,
                borderColor = kpi.goldAccent.copy(alpha = 0.45f),
                modifier = Modifier.weight(1f)
            )
        }
        if (disCount != null || newPocCount != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (disCount != null) {
                    MetricTile(
                        label = "DIS 1+",
                        value = disCount.toString(),
                        unit = "điểm bán",
                        accentColor = kpi.disOnePlus,
                        tileBackground = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.8f),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (newPocCount != null) {
                    MetricTile(
                        label = "Tổng NEW POC",
                        value = newPocCount.toString(),
                        unit = "mở mới",
                        accentColor = kpi.newPoc,
                        tileBackground = kpi.goldTint.copy(alpha = 0.7f),
                        borderColor = kpi.goldAccent.copy(alpha = 0.35f),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    unit: String,
    accentColor: Color,
    tileBackground: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = tileBackground,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = TABULAR_NUMS_FEATURE
                    ),
                    color = accentColor
                )
                Text(
                    text = unit,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }
    }
}

@Composable
fun FilterDropdownField(
    label: String,
    selectedValue: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "filter_dropdown",
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = enabled) { expanded = true },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (enabled) 0.35f else 0.22f),
            border = BorderStroke(
                1.dp,
                if (enabled) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                        text = selectedValue.ifBlank { "Chưa chọn" },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (enabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (enabled) Icons.Default.ArrowDropDown else Icons.Default.Lock,
                    contentDescription = if (enabled) "Chọn $label" else "$label đã khóa",
                    modifier = Modifier.size(if (enabled) 24.dp else 16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        DropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = option,
                                fontWeight = if (option == selectedValue) FontWeight.Bold else FontWeight.Normal
                            )
                            if (option == selectedValue) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = AbThemeColors.kpi.standardCase
                                )
                            }
                        }
                    },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomerPickerSheet(
    customers: List<MasterCustomerEntity>,
    salesReps: List<String>,
    initialRepFilter: String,
    onSelectCustomer: (MasterCustomerEntity) -> Unit,
    onDismiss: () -> Unit,
    canFilterByRep: Boolean = true
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var selectedRep by remember { mutableStateOf(initialRepFilter.ifBlank { "Tất cả" }) }
    var selectedBizType by remember { mutableStateOf(BusinessTypes.ALL) }
    var onlyOutsideMcp by remember { mutableStateOf(false) }
    val kpi = AbThemeColors.kpi

    val filtered = remember(customers, searchQuery, selectedRep, selectedBizType, onlyOutsideMcp, canFilterByRep) {
        val q = searchQuery.trim()
        customers.filter { c ->
            val repOk = !canFilterByRep || selectedRep == "Tất cả" || c.tenM1.equals(selectedRep, ignoreCase = true)
            val bizOk = selectedBizType == BusinessTypes.ALL || c.tenLoaiHinhKd == selectedBizType
            val mcpOk = !onlyOutsideMcp || SalesCalculator.isOutsideMcp(c)
            val qOk = q.isEmpty() ||
                c.tenKh.contains(q, ignoreCase = true) ||
                c.maKh.contains(q, ignoreCase = true) ||
                c.diaChi.contains(q, ignoreCase = true) ||
                c.tuyenBanHang.contains(q, ignoreCase = true) ||
                c.tenM1.contains(q, ignoreCase = true)
            repOk && bizOk && mcpOk && qOk
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Chọn khách hàng (Master_KH)",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${filtered.size} / ${customers.size} khách hàng",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Đóng")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_picker_search"),
                placeholder = { Text("Tìm Tên KH, Mã KH, Địa chỉ, Tuyến...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Xóa tìm kiếm")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterDropdownField(
                    label = "NV bán hàng (M1)",
                    selectedValue = selectedRep,
                    options = if (canFilterByRep) listOf("Tất cả") + salesReps else listOf(selectedRep),
                    onSelect = { selectedRep = it },
                    modifier = Modifier.weight(1f),
                    testTag = "picker_rep_filter",
                    enabled = canFilterByRep
                )
                FilterDropdownField(
                    label = "Loại hình KD",
                    selectedValue = selectedBizType,
                    options = BusinessTypes.options,
                    onSelect = { selectedBizType = it },
                    modifier = Modifier.weight(1f),
                    testTag = "picker_biz_filter"
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = onlyOutsideMcp,
                    onClick = { onlyOutsideMcp = !onlyOutsideMcp },
                    label = { Text("Nhóm NGOÀI MCP (NEW / KHÁCH LẺ)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = kpi.goldTint,
                        selectedLabelColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { Spacer(modifier = Modifier.height(4.dp)) }
                items(filtered, key = { it.id }) { customer ->
                    CustomerRowCard(
                        customer = customer,
                        onClick = {
                            onSelectCustomer(customer)
                            onDismiss()
                        }
                    )
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerRowCard(
    customer: MasterCustomerEntity,
    onClick: () -> Unit,
    actionLabel: String? = null
) {
    val kpi = AbThemeColors.kpi
    val isOutside = SalesCalculator.isOutsideMcp(customer)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = customer.tenKh,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (!isOutside) kpi.headerBg else kpi.goldTint,
                    border = BorderStroke(
                        1.dp,
                        if (!isOutside) kpi.headerBg else kpi.goldAccent.copy(alpha = 0.65f)
                    )
                ) {
                    Text(
                        text = customer.maKh.ifBlank { "NGOÀI MCP" },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = TABULAR_NUMS_FEATURE
                        ),
                        color = if (!isOutside) kpi.goldAccent else kpi.newPoc,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (customer.diaChi.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier
                            .size(14.dp)
                            .padding(top = 2.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = customer.diaChi,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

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
                    if (customer.tenM1.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = kpi.standardCase
                            )
                            Text(
                                text = customer.tenM1,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (customer.tuyenBanHang.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Route,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = customer.tuyenBanHang,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (actionLabel != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            if (customer.tenLoaiHinhKd.isNotBlank() || customer.phanLoaiKh.isNotBlank()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (customer.tenLoaiHinhKd.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storefront,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = kpi.standardCase
                            )
                            Text(
                                text = customer.tenLoaiHinhKd,
                                style = MaterialTheme.typography.labelSmall,
                                color = kpi.standardCase
                            )
                        }
                    }
                    if (customer.phanLoaiKh.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = kpi.goldTint,
                            border = BorderStroke(1.dp, kpi.goldAccent.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "Phân loại: ${customer.phanLoaiKh}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
