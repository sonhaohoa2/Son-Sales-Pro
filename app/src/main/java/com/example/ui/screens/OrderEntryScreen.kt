package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.MasterCustomerEntity
import com.example.data.repository.SalesRepository
import com.example.domain.CustomerClassification
import com.example.domain.SkuType
import com.example.ui.OrderFormState
import com.example.ui.SalesUiState
import com.example.ui.components.CustomerPickerSheet
import com.example.ui.components.DualVolumeMetricsRow
import com.example.ui.components.FilterDropdownField
import com.example.ui.components.skuBrandColor
import com.example.ui.theme.AbThemeColors
import com.example.ui.theme.TABULAR_NUMS_FEATURE
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OrderEntryScreen(
    uiState: SalesUiState,
    form: OrderFormState = uiState.orderForm,
    onSelectCustomer: (MasterCustomerEntity) -> Unit,
    onUpdateNvBanHang: (String) -> Unit,
    onUpdatePhanLoaiKh: (String) -> Unit,
    onUpdateOrderDate: (Int, Int, Int) -> Unit,
    onUpdateSkuQtyText: (SkuType, String) -> Unit,
    onStepSkuQty: (SkuType, Int) -> Unit,
    onToggleSkuNewOpening: (SkuType) -> Unit,
    onUpdateNewPoc: (String) -> Unit,
    onUpdateDiaChiNewPoc: (String) -> Unit,
    onSaveOrder: () -> Unit,
    onDismissSavedBanner: () -> Unit,
    onRetrySync: () -> Unit = {}
) {
    val kpi = AbThemeColors.kpi
    val listState = rememberLazyListState()
    var showCustomerPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    // Centered Modal confirmation on successful order save (with auto-dismiss or confirm button)
    if (form.lastSavedStt != null) {
        LaunchedEffect(form.lastSavedStt) {
            delay(4000)
            onDismissSavedBanner()
        }
        AlertDialog(
            onDismissRequest = onDismissSavedBanner,
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = kpi.goldAccent,
                    modifier = Modifier.size(44.dp)
                )
            },
            title = {
                Text(
                    text = "Đã lưu đơn hàng thành công!",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = "Đơn STT #${form.lastSavedStt} đã được ghi nhận vào Sell_Out_History.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = onDismissSavedBanner,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("saved_order_confirm_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("Xác nhận")
                }
            }
        )
    }

    if (showCustomerPicker) {
        CustomerPickerSheet(
            customers = uiState.customers,
            salesReps = uiState.salesReps,
            initialRepFilter = form.nvBanHang.ifBlank { "Tất cả" },
            onSelectCustomer = onSelectCustomer,
            onDismiss = { showCustomerPicker = false },
            canFilterByRep = uiState.authSession?.canSwitchRep != false
        )
    }

    if (showDatePicker) {
        val todayEndUtc = remember {
            val localCal = Calendar.getInstance()
            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                set(Calendar.YEAR, localCal.get(Calendar.YEAR))
                set(Calendar.MONTH, localCal.get(Calendar.MONTH))
                set(Calendar.DAY_OF_MONTH, localCal.get(Calendar.DAY_OF_MONTH))
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }
            utcCal.timeInMillis
        }
        val initialSelectedUtc = remember(form.ngayBanHangIso) {
            val parts = form.ngayBanHangIso.split("-")
            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            if (parts.size == 3) {
                utcCal.set(
                    parts[0].toIntOrNull() ?: 2026,
                    (parts[1].toIntOrNull() ?: 12) - 1,
                    parts[2].toIntOrNull() ?: 1,
                    12, 0, 0
                )
            }
            utcCal.timeInMillis
        }

        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialSelectedUtc,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= todayEndUtc
                }
            }
        )

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = millis
                            }
                            onUpdateOrderDate(
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH) + 1,
                                cal.get(Calendar.DAY_OF_MONTH)
                            )
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Xác nhận")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Hủy")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Order Header Card: STT & Single-line Date
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "ĐƠN HÀNG SELL-OUT",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = kpi.standardCase,
                            maxLines = 1
                        )
                        Text(
                            text = "STT #${uiState.nextStt}",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = TABULAR_NUMS_FEATURE
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = "Kỳ báo cáo: Tháng ${form.thang}/${form.nam}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.testTag("order_date_button"),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = "Chọn ngày bán hàng",
                            modifier = Modifier.size(15.dp),
                            tint = kpi.standardCase
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = SalesRepository.formatIsoDateToDisplay(form.ngayBanHangIso),
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFeatureSettings = TABULAR_NUMS_FEATURE
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }

        // Section 1: Customer Selection & Classification Card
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = kpi.headerBg
                            ) {
                                Text(
                                    text = "1",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFeatureSettings = TABULAR_NUMS_FEATURE
                                    ),
                                    color = kpi.goldAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "Khách hàng & Phân loại",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Button(
                            onClick = { showCustomerPicker = true },
                            modifier = Modifier.testTag("pick_customer_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.PersonSearch,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (form.tenKh.isBlank()) "Chọn KH" else "Đổi KH")
                        }
                    }

                    if (form.tenKh.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = form.tenKh,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (form.isOutsideMcpCustomer) kpi.goldTint else kpi.headerBg,
                                        border = BorderStroke(
                                            1.dp,
                                            if (form.isOutsideMcpCustomer) {
                                                kpi.goldAccent.copy(alpha = 0.65f)
                                            } else {
                                                kpi.headerBg
                                            }
                                        )
                                    ) {
                                        Text(
                                            text = form.maKh.ifBlank { "NGOÀI MCP" },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = TABULAR_NUMS_FEATURE
                                            ),
                                            color = if (form.isOutsideMcpCustomer) kpi.newPoc else kpi.goldAccent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (form.diaChi.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = form.diaChi,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Route,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Tuyến: ${form.tuyenBanHang.ifBlank { "Không có" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (form.tenLoaiHinhKd.isNotBlank() || form.isFixedMcpCustomer) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Storefront,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp),
                                                tint = kpi.standardCase
                                            )
                                            Text(
                                                text = "Loại hình KD: ${form.tenLoaiHinhKd.ifBlank { "Chưa cập nhật" }}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = kpi.standardCase,
                                                modifier = Modifier.testTag("customer_business_type_label")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (uiState.isSyncing && uiState.customers.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = kpi.goldAccent,
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "Đang tải danh sách khách hàng từ Google Sheets...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else if (uiState.customers.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Chưa có dữ liệu Master_KH từ Google Sheets.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onRetrySync) {
                                    Text("Tải lại", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCustomerPicker = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = kpi.standardCase
                                )
                                Text(
                                    text = "Chạm để chọn khách hàng từ Master_KH (${uiState.customers.size} điểm bán)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    FilterDropdownField(
                        label = "NV bán hàng *",
                        selectedValue = form.nvBanHang,
                        options = uiState.salesReps,
                        onSelect = onUpdateNvBanHang,
                        testTag = "sales_rep_dropdown",
                        enabled = uiState.authSession?.canSwitchRep != false
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Phân loại KH *",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (form.isFixedMcpCustomer) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = kpi.goldTint,
                                border = BorderStroke(1.dp, kpi.goldAccent.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("fixed_mcp_classification_box")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = form.phanLoaiKh,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = kpi.headerBg
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = "Cố định từ Master_KH",
                                                modifier = Modifier.size(12.dp),
                                                tint = kpi.goldAccent
                                            )
                                            Text(
                                                text = "TRONG MCP",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = kpi.goldAccent
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                CustomerClassification.outsideMcpOptions.forEach { option ->
                                    val selected = form.phanLoaiKh == option.value
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onUpdatePhanLoaiKh(option.value) },
                                        label = {
                                            Text(
                                                text = option.displayLabel,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        modifier = Modifier.testTag("class_chip_${option.value}"),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = kpi.goldTint,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSurface
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = MaterialTheme.colorScheme.outline,
                                            selectedBorderColor = kpi.goldAccent
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Conditional NEW POC fields
                    AnimatedVisibility(visible = form.phanLoaiKh == "NEW") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = kpi.goldTint.copy(alpha = 0.75f),
                            border = BorderStroke(1.dp, kpi.goldAccent.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AddBusiness,
                                        contentDescription = null,
                                        tint = kpi.newPoc,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Thông tin New POC *",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = kpi.newPoc
                                    )
                                }
                                OutlinedTextField(
                                    value = form.newPoc,
                                    onValueChange = onUpdateNewPoc,
                                    label = { Text("New poc *") },
                                    placeholder = { Text("VD: CH Tạp Hóa Minh Anh") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("new_poc_input"),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                OutlinedTextField(
                                    value = form.diaChiNewPoc,
                                    onValueChange = onUpdateDiaChiNewPoc,
                                    label = { Text("Địa chỉ new poc *") },
                                    placeholder = { Text("Số nhà, đường, phường/xã...") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("new_poc_address_input"),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 2: SKU Input Section (6 SKUs in Physical Cases)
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = kpi.headerBg
                        ) {
                            Text(
                                text = "2",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = TABULAR_NUMS_FEATURE
                                ),
                                color = kpi.goldAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = "Nhập thùng tự nhiên theo SKU",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    // 330ML Group Block
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "NHÓM 330ML • Hệ số quy đổi ${String.format(java.util.Locale.US, "%.2f", uiState.skuRules.group330Factor)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = kpi.physicalCase
                            )
                            listOf(SkuType.BUD330, SkuType.ULTRA330, SkuType.BUD_ZERO).forEach { sku ->
                                key(sku) {
                                    val onQtyChange = remember(sku) { { value: String -> onUpdateSkuQtyText(sku, value) } }
                                    val onStep = remember(sku) { { delta: Int -> onStepSkuQty(sku, delta) } }
                                    val onToggleNew = remember(sku) { { onToggleSkuNewOpening(sku) } }
                                    SkuInputRow(
                                        sku = sku,
                                        qtyText = form.skuText(sku),
                                        isNewOpening = form.isSkuNew(sku),
                                        allowNewOpening = form.phanLoaiKh != "KHÁCH LẺ",
                                        onQtyChange = onQtyChange,
                                        onStep = onStep,
                                        onToggleNewOpening = onToggleNew
                                    )
                                }
                            }
                        }
                    }

                    // 250ML Group Block
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = kpi.goldTint.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, kpi.goldAccent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "NHÓM 250ML • Hệ số quy đổi ${String.format(java.util.Locale.US, "%.2f", uiState.skuRules.group250Factor)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = kpi.standardCase
                            )
                            listOf(SkuType.BUD250, SkuType.ULTRA250, SkuType.CO250).forEach { sku ->
                                key(sku) {
                                    val onQtyChange = remember(sku) { { value: String -> onUpdateSkuQtyText(sku, value) } }
                                    val onStep = remember(sku) { { delta: Int -> onStepSkuQty(sku, delta) } }
                                    val onToggleNew = remember(sku) { { onToggleSkuNewOpening(sku) } }
                                    SkuInputRow(
                                        sku = sku,
                                        qtyText = form.skuText(sku),
                                        isNewOpening = form.isSkuNew(sku),
                                        allowNewOpening = form.phanLoaiKh != "KHÁCH LẺ",
                                        onQtyChange = onQtyChange,
                                        onStep = onStep,
                                        onToggleNewOpening = onToggleNew
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Live Totals Preview + Validation + Save Button
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, kpi.goldAccent.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = kpi.headerBg
                        ) {
                            Text(
                                text = "3",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = TABULAR_NUMS_FEATURE
                                ),
                                color = kpi.goldAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = "Tổng hợp sản lượng đơn hàng",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    val previewPhys = remember(
                        form.bud330Text, form.bud250Text, form.ultra330Text,
                        form.co250Text, form.budZeroText, form.ultra250Text
                    ) { form.previewPhysicalCases }
                    val previewStr = remember(
                        form.bud330Text, form.bud250Text, form.ultra330Text,
                        form.co250Text, form.budZeroText, form.ultra250Text,
                        uiState.skuRules
                    ) { form.previewStrCases(uiState.skuRules) }

                    DualVolumeMetricsRow(
                        physicalCases = previewPhys,
                        strCases = previewStr,
                        strLabel = "Thùng tiêu chuẩn"
                    )

                    if (form.validationError != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = form.validationError,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onSaveOrder,
                        enabled = !form.isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_order_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        if (form.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Save,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (form.isSaving) {
                                "Đang gửi lên Google Sheets..."
                            } else {
                                "Lưu đơn hàng (STT #${uiState.nextStt})"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun SkuInputRow(
    sku: SkuType,
    qtyText: String,
    isNewOpening: Boolean,
    allowNewOpening: Boolean,
    onQtyChange: (String) -> Unit,
    onStep: (Int) -> Unit,
    onToggleNewOpening: () -> Unit
) {
    val kpi = AbThemeColors.kpi
    val brandColor = skuBrandColor(sku)
    val qty = qtyText.toIntOrNull() ?: 0
    val activeBg = if (qty > 0) {
        kpi.goldTint
    } else {
        MaterialTheme.colorScheme.surface
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = activeBg,
        border = BorderStroke(
            width = 1.dp,
            color = if (qty > 0) {
                kpi.goldAccent
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = sku.label,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = brandColor,
                    maxLines = 2,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = { onStep(-1) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dec_${sku.name}")
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Giảm ${sku.label}")
                    }

                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = onQtyChange,
                        modifier = Modifier
                            .width(64.dp)
                            .testTag("qty_${sku.name}"),
                        placeholder = {
                            Text(
                                text = "0",
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = LocalTextStyle.current.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = TABULAR_NUMS_FEATURE,
                            textAlign = TextAlign.Center
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )

                    IconButton(
                        onClick = { onStep(1) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("inc_${sku.name}")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Tăng ${sku.label}")
                    }
                }
            }

            if (allowNewOpening) {
                val canCheckNew = qty > 0
                val checked = isNewOpening && canCheckNew

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = canCheckNew, onClick = onToggleNewOpening),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NewReleases,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = when {
                                checked -> kpi.newPoc
                                canCheckNew -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            }
                        )
                        Text(
                            text = if (canCheckNew) {
                                "Mở mới ${sku.shortLabel}"
                            } else {
                                "Mở mới ${sku.shortLabel} (nhập SL > 0)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = when {
                                checked -> kpi.newPoc
                                canCheckNew -> MaterialTheme.colorScheme.onSurfaceVariant
                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            },
                            maxLines = 2
                        )
                    }

                    Checkbox(
                        checked = checked,
                        enabled = canCheckNew,
                        onCheckedChange = { if (canCheckNew) onToggleNewOpening() },
                        colors = CheckboxDefaults.colors(
                            checkedColor = MaterialTheme.colorScheme.primary,
                            checkmarkColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("new_sku_${sku.name}")
                    )
                }
            }
        }
    }
}
