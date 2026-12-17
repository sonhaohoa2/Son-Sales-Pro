package com.example

import android.app.Activity
import android.app.ActivityManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.AppDatabase
import com.example.data.local.LogoDecodeResult
import com.example.data.local.LogoStorage
import com.example.data.local.ProcessedLogo
import com.example.data.repository.SalesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import com.example.ui.SalesViewModel
import com.example.ui.screens.AccountDialog
import com.example.ui.screens.HistoryAndMasterScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MonthlyDashboardScreen
import com.example.ui.screens.OrderEntryScreen
import com.example.ui.screens.ThreeMonthReportScreen
import com.example.ui.theme.AbGraphite
import com.example.ui.theme.AbThemeColors
import com.example.ui.theme.Montserrat
import com.example.ui.theme.SonSalesProTheme
import com.example.ui.theme.TABULAR_NUMS_FEATURE

const val ROUTE_ORDER_ENTRY = "order_entry"
const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_THREE_MONTH_REPORT = "three_month_report"
const val ROUTE_HISTORY = "history"

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val appNavTabs = listOf(
    NavTab(
        route = ROUTE_ORDER_ENTRY,
        label = "Lên đơn",
        selectedIcon = Icons.Filled.AddShoppingCart,
        unselectedIcon = Icons.Outlined.AddShoppingCart,
        testTag = "nav_order_entry"
    ),
    NavTab(
        route = ROUTE_DASHBOARD,
        label = "Dashboard",
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_dashboard"
    ),
    NavTab(
        route = ROUTE_THREE_MONTH_REPORT,
        label = "3 Tháng",
        selectedIcon = Icons.Filled.Assessment,
        unselectedIcon = Icons.Outlined.Assessment,
        testTag = "nav_three_month"
    ),
    NavTab(
        route = ROUTE_HISTORY,
        label = "Lịch sử",
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_history"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SonSalesProTheme {
                SonSalesProApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SonSalesProApp() {
    val context = LocalContext.current
    val repository = remember(context.applicationContext) {
        val db = AppDatabase.getInstance(context.applicationContext)
        SalesRepository(
            context = context.applicationContext,
            masterCustomerDao = db.masterCustomerDao(),
            sellOutHistoryDao = db.sellOutHistoryDao()
        )
    }
    val viewModel: SalesViewModel = viewModel(
        factory = SalesViewModel.provideFactory(repository)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showLogoDialog by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.appLogoBitmap) {
        val activity = context as? Activity ?: return@LaunchedEffect
        @Suppress("DEPRECATION")
        activity.setTaskDescription(
            ActivityManager.TaskDescription(
                "Son Sales Pro",
                uiState.appLogoBitmap
            )
        )
    }

    val activeSession = uiState.authSession
    if (activeSession == null) {
        LoginScreen(
            uiState = uiState,
            onLogin = viewModel::login,
            onClearError = viewModel::clearAuthError,
            onRetrySync = { viewModel.refreshFromGoogleSheets(force = true) }
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_ORDER_ENTRY
    val kpiColors = AbThemeColors.kpi

    if (showLogoDialog) {
        LogoCustomizationDialog(
            currentLogoBitmap = uiState.appLogoBitmap,
            onSubmitLogo = { password, processedLogo ->
                viewModel.updateAdminLogo(password, processedLogo)
            },
            onDismiss = { showLogoDialog = false }
        )
    }

    if (showAccountDialog) {
        AccountDialog(
            session = activeSession,
            onChangePassword = { currentPwd, newPwd ->
                viewModel.changeOwnPassword(currentPwd, newPwd)
            },
            onResetPasswordToDefault = {
                viewModel.resetOwnPasswordToDefault()
            },
            onLogout = {
                showAccountDialog = false
                viewModel.logout()
            },
            onDismiss = { showAccountDialog = false }
        )
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("header_logo_button")
                                        .clickable { showLogoDialog = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    HeaderLogoImage(
                                        customBitmap = uiState.appLogoBitmap,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(
                                                1.2.dp,
                                                kpiColors.goldAccent,
                                                RoundedCornerShape(10.dp)
                                            )
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(15.dp)
                                            .clip(CircleShape)
                                            .background(kpiColors.goldAccent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Tùy biến Logo",
                                            tint = kpiColors.headerBg,
                                            modifier = Modifier.size(10.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "Son Sales Pro",
                                        fontFamily = Montserrat,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        lineHeight = 25.sp,
                                        letterSpacing = (-0.3).sp,
                                        color = kpiColors.headerTitle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "by SON HAO HOA",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.1.sp
                                        ),
                                        color = kpiColors.headerSubtitle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        actions = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(end = 10.dp)
                            ) {
                                IconButton(
                                    onClick = { viewModel.refreshFromGoogleSheets(force = true) },
                                    enabled = !uiState.isSyncing,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("sync_refresh_button")
                                ) {
                                    if (uiState.isSyncing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = kpiColors.goldAccent,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Làm mới dữ liệu Google Sheets",
                                            tint = kpiColors.goldAccent
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showAccountDialog = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("account_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountCircle,
                                        contentDescription = "Tài khoản (${activeSession.username})",
                                        tint = kpiColors.goldAccent
                                    )
                                }
                                Surface(
                                    color = AbGraphite,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, kpiColors.goldAccent.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = "${uiState.orders.size} đơn",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFeatureSettings = TABULAR_NUMS_FEATURE
                                        ),
                                        color = kpiColors.goldAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = kpiColors.headerBg
                        )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(kpiColors.goldAccent)
                    )
                    if (uiState.isSyncing) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .testTag("sync_loading_bar"),
                            color = kpiColors.goldAccent,
                            trackColor = kpiColors.headerBg
                        )
                    }
                    if (uiState.syncError != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sync_error_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = uiState.syncError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TextButton(
                                    onClick = { viewModel.refreshFromGoogleSheets(force = true) },
                                    modifier = Modifier.testTag("sync_retry_button")
                                ) {
                                    Text(
                                        text = "Thử lại",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                IconButton(
                                    onClick = viewModel::dismissSyncError,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Đóng thông báo lỗi",
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        appNavTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = kpiColors.goldTint,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        appNavTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = kpiColors.goldTint,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_ORDER_ENTRY,
                        enterTransition = { EnterTransition.None },
                        exitTransition = { ExitTransition.None },
                        popEnterTransition = { EnterTransition.None },
                        popExitTransition = { ExitTransition.None },
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 900.dp)
                    ) {
                        composable(ROUTE_ORDER_ENTRY) {
                            val orderFormState by viewModel.orderFormState.collectAsStateWithLifecycle()
                            OrderEntryScreen(
                                uiState = uiState,
                                form = orderFormState,
                                onSelectCustomer = viewModel::selectCustomer,
                                onUpdateNvBanHang = viewModel::updateNvBanHang,
                                onUpdatePhanLoaiKh = viewModel::updatePhanLoaiKh,
                                onUpdateOrderDate = viewModel::updateOrderDate,
                                onUpdateSkuQtyText = viewModel::updateSkuQtyText,
                                onStepSkuQty = viewModel::stepSkuQty,
                                onToggleSkuNewOpening = viewModel::toggleSkuNewOpening,
                                onUpdateNewPoc = viewModel::updateNewPoc,
                                onUpdateDiaChiNewPoc = viewModel::updateDiaChiNewPoc,
                                onSaveOrder = viewModel::saveOrder,
                                onDismissSavedBanner = viewModel::clearSavedBanner,
                                onRetrySync = { viewModel.refreshFromGoogleSheets(force = true) }
                            )
                        }

                        composable(ROUTE_DASHBOARD) {
                            val repSortOption by viewModel.repSortOption.collectAsStateWithLifecycle()
                            MonthlyDashboardScreen(
                                uiState = uiState,
                                repSortOption = repSortOption,
                                onSelectRepSort = viewModel::setRepSortOption,
                                onShiftMonth = viewModel::shiftDashboardMonth
                            )
                        }

                        composable(ROUTE_THREE_MONTH_REPORT) {
                            ThreeMonthReportScreen(
                                uiState = uiState,
                                onSelectRep = viewModel::setReportRepFilter,
                                onSelectBusinessType = viewModel::setReportBusinessTypeFilter,
                                onToggleIncludeCurrent = viewModel::setReportIncludeCurrentMonth
                            )
                        }

                        composable(ROUTE_HISTORY) {
                            val historySearchQuery by viewModel.historySearchInput.collectAsStateWithLifecycle()
                            val customerSearchQuery by viewModel.customerSearchInput.collectAsStateWithLifecycle()
                            HistoryAndMasterScreen(
                                uiState = uiState,
                                historySearchQuery = historySearchQuery,
                                customerSearchQuery = customerSearchQuery,
                                onSetHistoryTimeFilter = viewModel::setHistoryTimeFilter,
                                onSetHistorySearchQuery = viewModel::setHistorySearchQuery,
                                onApplyHistoryAdvancedFilter = viewModel::applyHistoryAdvancedFilter,
                                onResetHistoryAdvancedFilter = viewModel::resetHistoryAdvancedFilter,
                                onSetCustomerSearchQuery = viewModel::setCustomerSearchQuery,
                                onSetCustomerFilterRep = viewModel::setCustomerFilterRep,
                                onSetCustomerFilterBusinessType = viewModel::setCustomerFilterBusinessType,
                                onQuickOrderCustomer = { customer ->
                                    viewModel.selectCustomer(customer)
                                    navigateToTab(ROUTE_ORDER_ENTRY)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderLogoImage(
    customBitmap: Bitmap?,
    modifier: Modifier = Modifier
) {
    if (customBitmap != null) {
        Image(
            bitmap = customBitmap.asImageBitmap(),
            contentDescription = "Logo Son Sales Pro",
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_art_clean),
            contentDescription = "Logo mặc định Son Sales Pro",
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

@Composable
private fun LogoCustomizationDialog(
    currentLogoBitmap: Bitmap?,
    onSubmitLogo: suspend (password: String, processedLogo: ProcessedLogo?) -> Result<Bitmap?>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val kpi = AbThemeColors.kpi
    val scope = rememberCoroutineScope()

    var pendingLogo by remember { mutableStateOf<ProcessedLogo?>(null) }
    var passwordInput by remember { mutableStateOf("") }
    var isProcessingImage by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun handlePickedUri(uri: Uri?) {
        if (uri == null) return
        isProcessingImage = true
        errorMessage = null
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    LogoStorage.processUriToLogo(context.applicationContext, uri)
                }
                when (result) {
                    is LogoDecodeResult.Success -> {
                        pendingLogo = result.logo
                        errorMessage = null
                    }
                    is LogoDecodeResult.Error -> {
                        errorMessage = result.reason
                    }
                }
            } catch (t: Throwable) {
                errorMessage = "Không thể xử lý ảnh: ${t.localizedMessage ?: t.javaClass.simpleName}"
            } finally {
                isProcessingImage = false
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        handlePickedUri(uri)
    }

    val getContentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        handlePickedUri(uri)
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Tùy biến Logo Header",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    HeaderLogoImage(
                        customBitmap = pendingLogo?.bitmap ?: currentLogoBitmap,
                        modifier = Modifier
                            .size(88.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(2.dp, kpi.goldAccent, RoundedCornerShape(16.dp))
                    )
                    if (isProcessingImage) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            color = kpi.goldAccent,
                            strokeWidth = 2.5.dp
                        )
                    }
                }

                if (pendingLogo != null) {
                    val kb = String.format(Locale.US, "%.1f", pendingLogo!!.byteSize / 1024.0)
                    Text(
                        text = "Xem trước 256×256px • $kb KB (đã nén tự động)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = TABULAR_NUMS_FEATURE
                        ),
                        color = kpi.standardCase
                    )
                } else {
                    Text(
                        text = "Chọn ảnh logo và xác thực mật khẩu Admin để đồng bộ toàn hệ thống.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedButton(
                    onClick = {
                        errorMessage = null
                        try {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        } catch (_: Exception) {
                            try {
                                getContentLauncher.launch("image/*")
                            } catch (e: Exception) {
                                errorMessage = "Thiết bị không hỗ trợ trình chọn ảnh: ${e.localizedMessage ?: "Lỗi hệ thống"}"
                            }
                        }
                    },
                    enabled = !isSubmitting && !isProcessingImage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_logo_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = kpi.standardCase
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (pendingLogo == null) "Chọn ảnh logo từ máy" else "Chọn ảnh khác")
                }

                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = {
                        passwordInput = it
                        errorMessage = null
                    },
                    label = { Text("Mật khẩu Admin *") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("logo_password_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                Button(
                    onClick = {
                        val toSave = pendingLogo
                        if (toSave == null) {
                            errorMessage = "Vui lòng chọn ảnh logo mới trước khi lưu."
                            return@Button
                        }
                        if (passwordInput.isBlank()) {
                            errorMessage = "Vui lòng nhập Mật khẩu Admin."
                            return@Button
                        }
                        isSubmitting = true
                        errorMessage = null
                        scope.launch {
                            val result = onSubmitLogo(passwordInput.trim(), toSave)
                            isSubmitting = false
                            result.onSuccess {
                                onDismiss()
                            }.onFailure { err ->
                                errorMessage = err.message
                                    ?: "Mật khẩu Admin không đúng hoặc lỗi đồng bộ."
                            }
                        }
                    },
                    enabled = !isSubmitting && !isProcessingImage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_system_logo_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.CloudUpload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (isSubmitting) {
                            "Đang đồng bộ..."
                        } else {
                            "Lưu & Áp dụng cho toàn hệ thống"
                        }
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (passwordInput.isBlank()) {
                            errorMessage = "Vui lòng nhập Mật khẩu Admin để đặt lại logo mặc định."
                            return@OutlinedButton
                        }
                        isSubmitting = true
                        errorMessage = null
                        scope.launch {
                            val result = onSubmitLogo(passwordInput.trim(), null)
                            isSubmitting = false
                            result.onSuccess {
                                onDismiss()
                            }.onFailure { err ->
                                errorMessage = err.message
                                    ?: "Mật khẩu Admin không đúng hoặc lỗi đồng bộ."
                            }
                        }
                    },
                    enabled = !isSubmitting && !isProcessingImage && (currentLogoBitmap != null || pendingLogo != null),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_logo_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Đặt lại logo mặc định")
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting
            ) {
                Text("Đóng")
            }
        }
    )
}
