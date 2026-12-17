package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import com.example.data.local.AuthStorage
import com.example.data.local.KpiConfigStorage
import com.example.data.local.LogoStorage
import com.example.data.local.MasterCustomerDao
import com.example.data.local.MasterCustomerEntity
import com.example.data.local.MasterKhCsvParser
import com.example.data.local.ProcessedLogo
import com.example.data.local.SellOutHistoryDao
import com.example.data.local.SellOutOrderEntity
import com.example.data.remote.GoogleSheetsApiClient
import com.example.domain.AuthAccountInfo
import com.example.domain.AuthDefaults
import com.example.domain.KpiConfigRecord
import com.example.domain.PasswordValidator
import com.example.domain.SkuConversionRules
import com.example.domain.UserAuthRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.Locale

class SalesRepository(
    private val context: Context,
    private val masterCustomerDao: MasterCustomerDao,
    private val sellOutHistoryDao: SellOutHistoryDao,
    private val apiClient: GoogleSheetsApiClient = GoogleSheetsApiClient()
) {
    private val authStorage = AuthStorage(context)
    private val kpiConfigStorage = KpiConfigStorage(context)

    val allCustomers: Flow<List<MasterCustomerEntity>> = masterCustomerDao.observeAll()
    val allOrders: Flow<List<SellOutOrderEntity>> = sellOutHistoryDao.observeAll()

    private val _skuRules = MutableStateFlow(SkuConversionRules.DEFAULT)
    val skuRules: StateFlow<SkuConversionRules> = _skuRules.asStateFlow()

    private val _kpiConfigs = MutableStateFlow(kpiConfigStorage.loadConfigs())
    val kpiConfigs: StateFlow<List<KpiConfigRecord>> = _kpiConfigs.asStateFlow()

    private val _appLogoBitmap = MutableStateFlow(LogoStorage.loadCustomLogoBitmap(context))
    val appLogoBitmap: StateFlow<Bitmap?> = _appLogoBitmap.asStateFlow()

    private val _remoteAuthRecords = MutableStateFlow(authStorage.getRemoteRecords())
    val remoteAuthRecords: StateFlow<List<UserAuthRecord>> = _remoteAuthRecords.asStateFlow()

    private val _loggedInUsername = MutableStateFlow(authStorage.getAutoLoginUsername())
    val loggedInUsername: StateFlow<String?> = _loggedInUsername.asStateFlow()

    private val _rememberMe = MutableStateFlow(authStorage.isRememberMeEnabled())
    val rememberMe: StateFlow<Boolean> = _rememberMe.asStateFlow()

    private val _authRevision = MutableStateFlow(0)
    val authRevision: StateFlow<Int> = _authRevision.asStateFlow()

    fun getRememberedUsername(): String = authStorage.getRememberedUsername()
    fun getRememberedPassword(): String = authStorage.getRememberedPassword()
    fun isRememberMeSaved(): Boolean = authStorage.isRememberMeEnabled()

    fun isUsingDefaultPassword(username: String): Boolean {
        return authStorage.getPasswordForUser(username) == AuthDefaults.DEFAULT_PASSWORD
    }

    suspend fun syncFromGoogleSheets(): SkuConversionRules {
        return withContext(Dispatchers.IO) {
            val result = apiClient.fetchAllData()
            masterCustomerDao.replaceAll(result.customers)
            sellOutHistoryDao.replaceAll(result.orders)
            _skuRules.value = result.skuRules

            if (result.userAuthRecords.isNotEmpty()) {
                authStorage.mergeRemoteRecords(result.userAuthRecords)
                _remoteAuthRecords.value = result.userAuthRecords
                _authRevision.value = _authRevision.value + 1
            }

            if (result.hasKpiConfig) {
                kpiConfigStorage.saveConfigs(result.kpiConfigs)
                _kpiConfigs.value = result.kpiConfigs
            }

            val remoteLogo = result.appLogoBase64
            if (remoteLogo != null) {
                if (remoteLogo.isNotBlank()) {
                    val decoded = LogoStorage.applyRemoteLogoFromDataUrl(context, remoteLogo)
                    if (decoded != null) {
                        _appLogoBitmap.value = decoded
                    }
                } else {
                    LogoStorage.resetToDefaultLogo(context)
                    _appLogoBitmap.value = null
                }
            }

            result.skuRules
        }
    }

    fun authenticate(
        usernameInput: String,
        passwordInput: String,
        rememberMe: Boolean,
        directory: Map<String, AuthAccountInfo>
    ): Result<AuthAccountInfo> {
        val code = AuthDefaults.normalizeCode(usernameInput)
        if (code.isEmpty()) {
            return Result.failure(IllegalArgumentException("Vui lòng nhập Tên đăng nhập (Mã ABISF...)."))
        }
        val account = directory[code]
            ?: return Result.failure(
                IllegalArgumentException("Mã tài khoản $code không tồn tại trong hệ thống.")
            )

        val expectedPassword = authStorage.getPasswordForUser(code)
        if (passwordInput != expectedPassword) {
            return Result.failure(IllegalArgumentException("Mật khẩu không chính xác."))
        }

        authStorage.saveLoginSession(code, passwordInput, rememberMe)
        _rememberMe.value = rememberMe
        _loggedInUsername.value = code
        _authRevision.value = _authRevision.value + 1
        return Result.success(account)
    }

    suspend fun changePassword(
        username: String,
        currentPassword: String,
        newPassword: String,
        displayName: String,
        roleHint: String
    ): Result<String> {
        return withContext(Dispatchers.IO) {
            val code = AuthDefaults.normalizeCode(username)
            val stored = authStorage.getPasswordForUser(code)
            if (currentPassword != stored) {
                return@withContext Result.failure(
                    IllegalArgumentException("Mật khẩu hiện tại không đúng.")
                )
            }
            if (!PasswordValidator.validate(newPassword).isValid) {
                return@withContext Result.failure(
                    IllegalArgumentException("Mật khẩu mới chưa đáp ứng đủ quy tắc bảo mật.")
                )
            }

            authStorage.savePasswordForUser(code, newPassword)
            _authRevision.value = _authRevision.value + 1

            val syncedRemote = try {
                apiClient.postUserAuthUpdate(
                    action = "update_password",
                    username = code,
                    password = newPassword,
                    displayName = displayName,
                    roleHint = roleHint
                )
                true
            } catch (_: Exception) {
                false
            }

            val msg = if (syncedRemote) {
                "Đã đổi mật khẩu và đồng bộ lên User_Auth thành công."
            } else {
                "Đã lưu mật khẩu mới trên thiết bị (Apps Script chưa bật ghi User_Auth)."
            }
            Result.success(msg)
        }
    }

    suspend fun resetPasswordToDefault(
        username: String,
        displayName: String,
        roleHint: String
    ): Result<String> {
        return withContext(Dispatchers.IO) {
            val code = AuthDefaults.normalizeCode(username)
            val defaultPwd = AuthDefaults.DEFAULT_PASSWORD
            authStorage.savePasswordForUser(code, defaultPwd)
            _authRevision.value = _authRevision.value + 1

            val syncedRemote = try {
                apiClient.postUserAuthUpdate(
                    action = "reset_password",
                    username = code,
                    password = defaultPwd,
                    displayName = displayName,
                    roleHint = roleHint
                )
                true
            } catch (_: Exception) {
                false
            }

            val msg = if (syncedRemote) {
                "Đã đặt lại mật khẩu về mặc định $defaultPwd và đồng bộ User_Auth."
            } else {
                "Đã đặt lại mật khẩu về mặc định $defaultPwd trên thiết bị."
            }
            Result.success(msg)
        }
    }

    fun logout() {
        authStorage.clearSessionOnLogout()
        _loggedInUsername.value = null
        _rememberMe.value = authStorage.isRememberMeEnabled()
    }

    suspend fun updateAdminLogo(password: String, processedLogo: ProcessedLogo?): Bitmap? {
        return withContext(Dispatchers.IO) {
            apiClient.postUpdateLogo(
                password = password,
                logoBase64 = processedLogo?.dataUrl ?: ""
            )
            if (processedLogo != null) {
                LogoStorage.saveProcessedLogoLocally(context, processedLogo)
                _appLogoBitmap.value = processedLogo.bitmap
            } else {
                LogoStorage.resetToDefaultLogo(context)
                _appLogoBitmap.value = null
            }
            _appLogoBitmap.value
        }
    }

    suspend fun prepareOptimisticOrder(draft: NewOrderDraft): SellOutOrderEntity {
        return withContext(Dispatchers.IO) {
            val nextStt = sellOutHistoryDao.getMaxStt() + 1
            val entity = SellOutOrderEntity(
                stt = nextStt,
                maM1 = draft.maM1,
                tenM1 = draft.tenM1,
                maM2 = draft.maM2,
                tenM2 = draft.tenM2,
                maKh = draft.maKh,
                tenKh = draft.tenKh,
                diaChi = draft.diaChi,
                tuyenBanHang = draft.tuyenBanHang,
                bud330 = draft.bud330,
                bud250 = draft.bud250,
                ultra330 = draft.ultra330,
                co250 = draft.co250,
                budZero = draft.budZero,
                ultra250 = draft.ultra250,
                phanLoaiKh = draft.phanLoaiKh,
                tenLoaiHinhKd = draft.tenLoaiHinhKd,
                nvBanHang = draft.nvBanHang,
                ngayBanHang = draft.ngayBanHangIso,
                thang = draft.thang,
                nam = draft.nam,
                newPoc = draft.newPoc,
                diaChiNewPoc = draft.diaChiNewPoc,
                moMoiBud330 = draft.moMoiBud330,
                moMoiBud250 = draft.moMoiBud250,
                moMoiUltra330 = draft.moMoiUltra330,
                moMoiCo250 = draft.moMoiCo250,
                moMoiBudZero = draft.moMoiBudZero,
                moMoiUltra250 = draft.moMoiUltra250,
                maM3 = draft.maM3,
                tenM3 = draft.tenM3
            )
            sellOutHistoryDao.insert(entity)
            entity
        }
    }

    suspend fun syncOrderToRemote(optimisticEntity: SellOutOrderEntity): SellOutOrderEntity {
        return withContext(Dispatchers.IO) {
            try {
                val confirmedStt = apiClient.postNewOrder(optimisticEntity)
                if (confirmedStt != optimisticEntity.stt && confirmedStt > 0) {
                    val updated = optimisticEntity.copy(stt = confirmedStt)
                    sellOutHistoryDao.deleteByStt(optimisticEntity.stt)
                    sellOutHistoryDao.insert(updated)
                    updated
                } else {
                    optimisticEntity
                }
            } catch (e: Exception) {
                sellOutHistoryDao.deleteByStt(optimisticEntity.stt)
                throw e
            }
        }
    }

    suspend fun saveNewOrder(draft: NewOrderDraft): SellOutOrderEntity {
        val optimistic = prepareOptimisticOrder(draft)
        return syncOrderToRemote(optimistic)
    }

    suspend fun deleteOrder(stt: Int) {
        withContext(Dispatchers.IO) {
            sellOutHistoryDao.deleteByStt(stt)
        }
    }

    fun exportSellOutHistoryCsv(orders: List<SellOutOrderEntity>): String {
        return formatSellOutHistoryCsv(orders)
    }

    companion object {
        fun formatIsoDateToDisplay(iso: String): String {
            val parts = iso.split("-")
            return if (parts.size == 3) {
                String.format(Locale.US, "%s/%s/%s", parts[2], parts[1], parts[0])
            } else {
                iso
            }
        }

        fun formatSellOutHistoryCsv(orders: List<SellOutOrderEntity>): String {
            val sb = StringBuilder()
            sb.appendLine(
                "STT,Mã M1,Tên M1,Mã M2,Tên M2,Mã KH,Tên KH,Địa Chỉ,Tuyến bán hàng," +
                    "BUD330,BUD250,ULTRA330,CO250,BUD ZERO 0.0,ULTRA250,Phân loại KH," +
                    "Tên Loại hình KD,NV bán hàng,Ngày bán hàng,Tháng,Năm,New poc,Địa chỉ new poc," +
                    "Mở mới BUD330,Mở mới BUD250,Mở mới ULTRA330,Mở mới CO250," +
                    "Mở mới BUD ZERO 0.0,Mở mới ULTRA250"
            )
            for (o in orders.sortedBy { it.stt }) {
                val row = listOf(
                    o.stt.toString(),
                    csvEscape(o.maM1),
                    csvEscape(o.tenM1),
                    csvEscape(o.maM2),
                    csvEscape(o.tenM2),
                    csvEscape(o.maKh),
                    csvEscape(o.tenKh),
                    csvEscape(o.diaChi),
                    csvEscape(o.tuyenBanHang),
                    if (o.bud330 > 0) o.bud330.toString() else "",
                    if (o.bud250 > 0) o.bud250.toString() else "",
                    if (o.ultra330 > 0) o.ultra330.toString() else "",
                    if (o.co250 > 0) o.co250.toString() else "",
                    if (o.budZero > 0) o.budZero.toString() else "",
                    if (o.ultra250 > 0) o.ultra250.toString() else "",
                    csvEscape(o.phanLoaiKh),
                    csvEscape(o.tenLoaiHinhKd),
                    csvEscape(o.nvBanHang),
                    csvEscape(formatIsoDateToDisplay(o.ngayBanHang)),
                    o.thang.toString(),
                    o.nam.toString(),
                    csvEscape(o.newPoc),
                    csvEscape(o.diaChiNewPoc),
                    if (o.moMoiBud330) "1" else "",
                    if (o.moMoiBud250) "1" else "",
                    if (o.moMoiUltra330) "1" else "",
                    if (o.moMoiCo250) "1" else "",
                    if (o.moMoiBudZero) "1" else "",
                    if (o.moMoiUltra250) "1" else ""
                )
                sb.appendLine(row.joinToString(","))
            }
            return sb.toString()
        }

        /**
         * Đọc CSV Sell_Out_History hỗ trợ cả chuẩn mới 29 cột (có `Tên Loại hình KD`
         * sau `Phân loại KH`) lẫn chuẩn cũ 28 cột.
         */
        fun parseSellOutHistoryCsv(csvText: String): List<SellOutOrderEntity> {
            val lines = csvText.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.size <= 1) return emptyList()

            val header = MasterKhCsvParser.parseCsvLine(lines.first()).map { it.trim() }
            val hasTenLoaiHinhKd = header.any {
                it.equals("Tên Loại hình KD", ignoreCase = true) ||
                    it.equals("Tên Loại Hình KD", ignoreCase = true)
            }

            val result = mutableListOf<SellOutOrderEntity>()
            for (i in 1 until lines.size) {
                val cols = MasterKhCsvParser.parseCsvLine(lines[i])
                if (cols.size < 28) continue
                val is29Cols = cols.size >= 29 || hasTenLoaiHinhKd
                val shift = if (is29Cols) 1 else 0
                val stt = cols[0].trim().toIntOrNull() ?: continue
                result.add(
                    SellOutOrderEntity(
                        stt = stt,
                        maM1 = cols[1].trim(),
                        tenM1 = cols[2].trim(),
                        maM2 = cols[3].trim(),
                        tenM2 = cols[4].trim(),
                        maKh = cols[5].trim(),
                        tenKh = cols[6].trim(),
                        diaChi = cols[7].trim(),
                        tuyenBanHang = cols[8].trim(),
                        bud330 = cols[9].trim().toIntOrNull() ?: 0,
                        bud250 = cols[10].trim().toIntOrNull() ?: 0,
                        ultra330 = cols[11].trim().toIntOrNull() ?: 0,
                        co250 = cols[12].trim().toIntOrNull() ?: 0,
                        budZero = cols[13].trim().toIntOrNull() ?: 0,
                        ultra250 = cols[14].trim().toIntOrNull() ?: 0,
                        phanLoaiKh = cols[15].trim(),
                        tenLoaiHinhKd = if (is29Cols) cols[16].trim() else "",
                        nvBanHang = cols[16 + shift].trim(),
                        ngayBanHang = parseDisplayDateToIso(cols[17 + shift].trim()),
                        thang = cols[18 + shift].trim().toIntOrNull() ?: 0,
                        nam = cols[19 + shift].trim().toIntOrNull() ?: 0,
                        newPoc = cols[20 + shift].trim(),
                        diaChiNewPoc = cols[21 + shift].trim(),
                        moMoiBud330 = parseCsvBool(cols.getOrElse(22 + shift) { "" }),
                        moMoiBud250 = parseCsvBool(cols.getOrElse(23 + shift) { "" }),
                        moMoiUltra330 = parseCsvBool(cols.getOrElse(24 + shift) { "" }),
                        moMoiCo250 = parseCsvBool(cols.getOrElse(25 + shift) { "" }),
                        moMoiBudZero = parseCsvBool(cols.getOrElse(26 + shift) { "" }),
                        moMoiUltra250 = parseCsvBool(cols.getOrElse(27 + shift) { "" })
                    )
                )
            }
            return result
        }

        private fun parseDisplayDateToIso(raw: String): String {
            val parts = raw.split("/")
            return if (parts.size == 3) {
                "${parts[2].padStart(4, '0')}-${parts[1].padStart(2, '0')}-${parts[0].padStart(2, '0')}"
            } else {
                raw
            }
        }

        private fun parseCsvBool(raw: String): Boolean {
            val clean = raw.trim()
            return clean == "1" || clean.equals("true", ignoreCase = true)
        }

        private fun csvEscape(value: String): String {
            return if (value.contains(',') || value.contains('"') || value.contains('\n')) {
                "\"${value.replace("\"", "\"\"")}\""
            } else {
                value
            }
        }
    }
}

data class NewOrderDraft(
    val maM1: String,
    val tenM1: String,
    val maM2: String,
    val tenM2: String,
    val maKh: String,
    val tenKh: String,
    val diaChi: String,
    val tuyenBanHang: String,
    val bud330: Int,
    val bud250: Int,
    val ultra330: Int,
    val co250: Int,
    val budZero: Int,
    val ultra250: Int,
    val phanLoaiKh: String,
    val tenLoaiHinhKd: String = "",
    val nvBanHang: String,
    val ngayBanHangIso: String,
    val thang: Int,
    val nam: Int,
    val newPoc: String,
    val diaChiNewPoc: String,
    val moMoiBud330: Boolean,
    val moMoiBud250: Boolean,
    val moMoiUltra330: Boolean,
    val moMoiCo250: Boolean,
    val moMoiBudZero: Boolean,
    val moMoiUltra250: Boolean,
    val maM3: String = "",
    val tenM3: String = ""
)
