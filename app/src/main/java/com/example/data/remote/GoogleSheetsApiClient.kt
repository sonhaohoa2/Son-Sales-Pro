package com.example.data.remote

import com.example.data.local.MasterCustomerEntity
import com.example.data.local.MasterKhCsvParser
import com.example.data.local.SellOutOrderEntity
import com.example.data.repository.SalesRepository
import com.example.domain.AuthDefaults
import com.example.domain.KpiCalculator
import com.example.domain.KpiConfigRecord
import com.example.domain.SkuConversionRules
import com.example.domain.SkuType
import com.example.domain.UserAuthRecord
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class GoogleSheetsSyncResult(
    val customers: List<MasterCustomerEntity>,
    val orders: List<SellOutOrderEntity>,
    val skuRules: SkuConversionRules,
    val appLogoBase64: String? = null,
    val userAuthRecords: List<UserAuthRecord> = emptyList(),
    val kpiConfigs: List<KpiConfigRecord> = emptyList(),
    val hasKpiConfig: Boolean = false
)

class GoogleSheetsApiException(message: String, cause: Throwable? = null) : IOException(message, cause)

class GoogleSheetsApiClient(
    private val client: OkHttpClient = defaultClient()
) {

    fun fetchAllData(apiUrl: String = API_URL): GoogleSheetsSyncResult {
        val request = Request.Builder()
            .url(apiUrl)
            .get()
            .header("Accept", "application/json")
            .header("Cache-Control", "no-cache")
            .build()

        val body = executeRequest(request)
        return parseSyncResponseJson(body)
    }

    fun postNewOrder(order: SellOutOrderEntity, apiUrl: String = API_URL): Int {
        val payload = buildOrderPayloadJson(order)
        val requestBody = payload.toString().toRequestBody(JSON_MEDIA_TYPE)
        val request = Request.Builder()
            .url(apiUrl)
            .post(requestBody)
            .header("Accept", "application/json")
            .build()

        val responseText = executeRequest(request)
        return parsePostOrderResponse(responseText, fallbackStt = order.stt)
    }

    fun postUpdateLogo(password: String, logoBase64: String, apiUrl: String = API_URL) {
        val payload = buildUpdateLogoPayloadJson(password = password, logoBase64 = logoBase64)
        val requestBody = payload.toString().toRequestBody(JSON_MEDIA_TYPE)
        val request = Request.Builder()
            .url(apiUrl)
            .post(requestBody)
            .header("Accept", "application/json")
            .build()

        val responseText = executeRequest(request)
        parseUpdateLogoResponse(responseText)
    }

    fun postUserAuthUpdate(
        action: String,
        username: String,
        password: String,
        displayName: String = "",
        roleHint: String = "",
        apiUrl: String = API_URL
    ) {
        val payload = buildUserAuthPayloadJson(
            action = action,
            username = username,
            password = password,
            displayName = displayName,
            roleHint = roleHint
        )
        val requestBody = payload.toString().toRequestBody(JSON_MEDIA_TYPE)
        val request = Request.Builder()
            .url(apiUrl)
            .post(requestBody)
            .header("Accept", "application/json")
            .build()

        val responseText = executeRequest(request)
        parseUserAuthResponse(responseText)
    }

    private fun executeRequest(request: Request): String {
        try {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw GoogleSheetsApiException(
                        "Lỗi máy chủ Google Sheets (HTTP ${response.code}). Vui lòng thử lại."
                    )
                }
                val trimmed = rawBody.trim()
                if (trimmed.isEmpty()) {
                    throw GoogleSheetsApiException("Google Sheets không trả về dữ liệu.")
                }
                if (trimmed.startsWith("<!DOCTYPE", ignoreCase = true) ||
                    trimmed.startsWith("<html", ignoreCase = true)
                ) {
                    throw GoogleSheetsApiException(
                        "Không truy cập được Apps Script Web App. Vui lòng kiểm tra quyền triển khai."
                    )
                }
                return trimmed
            }
        } catch (e: GoogleSheetsApiException) {
            throw e
        } catch (e: UnknownHostException) {
            throw GoogleSheetsApiException(
                "Mất kết nối mạng. Vui lòng kiểm tra Wi-Fi / 4G và thử lại.",
                e
            )
        } catch (e: SocketTimeoutException) {
            throw GoogleSheetsApiException(
                "Kết nối Google Sheets quá thời gian chờ. Vui lòng thử lại.",
                e
            )
        } catch (e: IOException) {
            throw GoogleSheetsApiException(
                "Không thể kết nối tới Google Sheets: ${e.localizedMessage ?: "Lỗi mạng"}",
                e
            )
        }
    }

    companion object {
        const val API_URL =
            "https://script.google.com/macros/s/AKfycbwZ_zJ5sgZ5js9UFMliX-dYN20Ap2_iaPlPK7Pt9Otmt5KTcE83-JIeq46qeeVRQJLzpQ/exec"

        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun defaultClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(25, TimeUnit.SECONDS)
                .readTimeout(35, TimeUnit.SECONDS)
                .writeTimeout(25, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()
        }

        fun skuPayloadValue(qty: Int): Any = if (qty > 0) qty else ""

        fun newOpeningPayloadValue(isNew: Boolean): Any = if (isNew) 1 else ""

        fun buildOrderPayloadJson(order: SellOutOrderEntity): JSONObject {
            return JSONObject().apply {
                put("STT", order.stt)
                put("Mã M1", order.maM1)
                put("Tên M1", order.tenM1)
                put("Mã M2", order.maM2)
                put("Tên M2", order.tenM2)
                put("Mã KH", order.maKh)
                put("Tên KH", order.tenKh)
                put("Địa Chỉ", order.diaChi)
                put("Tuyến bán hàng", order.tuyenBanHang)
                put("BUD330", skuPayloadValue(order.bud330))
                put("BUD250", skuPayloadValue(order.bud250))
                put("ULTRA330", skuPayloadValue(order.ultra330))
                put("CO250", skuPayloadValue(order.co250))
                put("BUD ZERO 0.0", skuPayloadValue(order.budZero))
                put("ULTRA250", skuPayloadValue(order.ultra250))
                put("Phân loại KH", order.phanLoaiKh)
                put("Tên Loại hình KD", order.tenLoaiHinhKd)
                put("NV bán hàng", order.nvBanHang)
                put("Ngày bán hàng", SalesRepository.formatIsoDateToDisplay(order.ngayBanHang))
                put("Tháng", order.thang)
                put("Năm", order.nam)
                put("New poc", order.newPoc)
                put("Địa chỉ new poc", order.diaChiNewPoc)
                put("Mở mới BUD330", newOpeningPayloadValue(order.moMoiBud330))
                put("Mở mới BUD250", newOpeningPayloadValue(order.moMoiBud250))
                put("Mở mới ULTRA330", newOpeningPayloadValue(order.moMoiUltra330))
                put("Mở mới CO250", newOpeningPayloadValue(order.moMoiCo250))
                put("Mở mới BUD ZERO 0.0", newOpeningPayloadValue(order.moMoiBudZero))
                put("Mở mới ULTRA250", newOpeningPayloadValue(order.moMoiUltra250))
                if (order.maM3.isNotBlank()) {
                    put("Mã M3", order.maM3)
                    put("Tên M3", order.tenM3)
                }
            }
        }

        fun parsePostOrderResponse(rawJson: String, fallbackStt: Int): Int {
            val trimmed = rawJson.trim()
            if (trimmed.equals("ok", ignoreCase = true) ||
                trimmed.equals("success", ignoreCase = true) ||
                trimmed.equals("true", ignoreCase = true)
            ) {
                return fallbackStt
            }
            val root = try {
                JSONObject(trimmed)
            } catch (e: Exception) {
                throw GoogleSheetsApiException("Phản hồi lưu đơn từ Google Sheets không hợp lệ.", e)
            }

            val status = root.optString("status", "").trim()
            val hasSuccessFalse = root.has("success") && !root.optBoolean("success", true)
            val hasOkFalse = root.has("ok") && !root.optBoolean("ok", true)
            val errorMsg = root.optString("error", "").ifBlank { root.optString("message", "") }.trim()

            if (status.equals("error", ignoreCase = true) || hasSuccessFalse || hasOkFalse) {
                throw GoogleSheetsApiException(
                    errorMsg.ifBlank { "Google Sheets từ chối lưu đơn hàng." }
                )
            }

            val returnedStt = root.optInt("stt", root.optInt("STT", 0))
            return if (returnedStt > 0) returnedStt else fallbackStt
        }

        fun buildUpdateLogoPayloadJson(password: String, logoBase64: String): JSONObject {
            return JSONObject().apply {
                put("action", "update_logo")
                put("password", password)
                put("logo_base64", logoBase64)
            }
        }

        fun parseUpdateLogoResponse(rawJson: String) {
            val trimmed = rawJson.trim()
            if (trimmed.equals("ok", ignoreCase = true) ||
                trimmed.equals("success", ignoreCase = true) ||
                trimmed.equals("true", ignoreCase = true)
            ) {
                return
            }
            val root = try {
                JSONObject(trimmed)
            } catch (e: Exception) {
                throw GoogleSheetsApiException("Phản hồi cập nhật logo không hợp lệ.", e)
            }

            val status = root.optString("status", "").trim()
            val hasSuccessFalse = root.has("success") && !root.optBoolean("success", true)
            val hasOkFalse = root.has("ok") && !root.optBoolean("ok", true)
            val errorMsg = root.optString("error", "").ifBlank { root.optString("message", "") }.trim()

            if (status.equals("error", ignoreCase = true) || hasSuccessFalse || hasOkFalse) {
                throw GoogleSheetsApiException(
                    errorMsg.ifBlank { "Mật khẩu Admin không đúng hoặc không thể cập nhật logo." }
                )
            }
        }

        fun parseSyncResponseJson(rawJson: String): GoogleSheetsSyncResult {
            val topObj = try {
                JSONObject(rawJson)
            } catch (e: Exception) {
                throw GoogleSheetsApiException("Dữ liệu Google Sheets trả về không phải JSON hợp lệ.", e)
            }

            val root = topObj.optJSONObject("data") ?: topObj

            val status = topObj.optString("status", "").trim()
            val hasSuccessFalse = topObj.has("success") && !topObj.optBoolean("success", true)
            if (status.equals("error", ignoreCase = true) || hasSuccessFalse) {
                val err = topObj.optString("error", topObj.optString("message", "")).trim()
                throw GoogleSheetsApiException(err.ifBlank { "Google Sheets trả về lỗi đồng bộ." })
            }

            val masterArray = root.findArray("master_kh", "masterKh", "Master_KH", "customers")
                ?: throw GoogleSheetsApiException("Thiếu dữ liệu master_kh từ Google Sheets.")
            val historyArray = root.findArray("sell_out_history", "sellOutHistory", "Sell_Out_History", "orders")
                ?: JSONArray()
            val rulesArray = root.findArray("config_sku_rules", "configSkuRules", "Config_SKU_Rules", "sku_rules", "skuRules")
                ?: JSONArray()
            val userAuthArray = root.findArray("user_auth", "userAuth", "User_Auth", "users", "accounts")
                ?: JSONArray()
            val kpiConfigArray = root.findArray("kpi_config", "KPI_Config", "kpiConfig", "kpi_targets", "kpiTargets")
                ?: topObj.findArray("kpi_config", "KPI_Config", "kpiConfig", "kpi_targets", "kpiTargets")

            val appLogoBase64 = when {
                root.has("app_logo") -> root.optString("app_logo", "").trim()
                topObj.has("app_logo") -> topObj.optString("app_logo", "").trim()
                root.has("appLogo") -> root.optString("appLogo", "").trim()
                topObj.has("appLogo") -> topObj.optString("appLogo", "").trim()
                else -> null
            }?.let { if (it.equals("null", ignoreCase = true)) "" else it }

            val customers = parseMasterCustomers(masterArray)
            val orders = parseSellOutOrders(historyArray)
            val skuRules = parseSkuConversionRules(rulesArray)
            val userAuthRecords = parseUserAuthRecords(userAuthArray)
            val kpiConfigs = if (kpiConfigArray != null) parseKpiConfigRecords(kpiConfigArray) else emptyList()

            return GoogleSheetsSyncResult(
                customers = customers,
                orders = orders,
                skuRules = skuRules,
                appLogoBase64 = appLogoBase64,
                userAuthRecords = userAuthRecords,
                kpiConfigs = kpiConfigs,
                hasKpiConfig = kpiConfigArray != null
            )
        }

        fun buildUserAuthPayloadJson(
            action: String,
            username: String,
            password: String,
            displayName: String = "",
            roleHint: String = ""
        ): JSONObject {
            return JSONObject().apply {
                put("action", action)
                put("sheet", "User_Auth")
                put("username", AuthDefaults.normalizeCode(username))
                put("password", password)
                put("mat_khau", password)
                put("Mật khẩu", password)
                put("Tài khoản", AuthDefaults.normalizeCode(username))
                if (displayName.isNotBlank()) put("display_name", displayName)
                if (roleHint.isNotBlank()) put("role", roleHint)
            }
        }

        fun parseUserAuthResponse(rawJson: String) {
            val trimmed = rawJson.trim()
            if (trimmed.equals("ok", ignoreCase = true) ||
                trimmed.equals("success", ignoreCase = true) ||
                trimmed.equals("true", ignoreCase = true)
            ) {
                return
            }
            val root = try {
                JSONObject(trimmed)
            } catch (e: Exception) {
                throw GoogleSheetsApiException("Phản hồi cập nhật mật khẩu không hợp lệ.", e)
            }
            val status = root.optString("status", "").trim()
            val hasSuccessFalse = root.has("success") && !root.optBoolean("success", true)
            val hasOkFalse = root.has("ok") && !root.optBoolean("ok", true)
            val errorMsg = root.optString("error", "").ifBlank { root.optString("message", "") }.trim()
            if (status.equals("error", ignoreCase = true) || hasSuccessFalse || hasOkFalse) {
                throw GoogleSheetsApiException(
                    errorMsg.ifBlank { "Không thể cập nhật mật khẩu lên Google Sheets." }
                )
            }
        }

        fun parseUserAuthRecords(array: JSONArray): List<UserAuthRecord> {
            val result = mutableListOf<UserAuthRecord>()
            for (i in 0 until array.length()) {
                val item = array.opt(i) ?: continue
                when (item) {
                    is JSONObject -> {
                        val username = AuthDefaults.normalizeCode(
                            item.findString(
                                "username", "tai_khoan", "Tài khoản", "ten_dang_nhap",
                                "Tên đăng nhập", "ma_nv", "Mã NV", "code", "id"
                            )
                        )
                        if (!AuthDefaults.isAbisfCode(username)) continue
                        val password = item.findString("password", "mat_khau", "Mật khẩu", "pass", "pwd")
                        val displayName = item.findString("display_name", "ten", "Tên", "ho_ten", "Họ tên", "name")
                        val roleHint = item.findString("role", "cap_bac", "Cấp bậc", "quyen", "Quyền")
                        val updatedAt = item.findString("updated_at", "ngay_cap_nhat", "Ngày cập nhật")
                        result.add(
                            UserAuthRecord(
                                username = username,
                                password = password,
                                displayName = displayName,
                                roleHint = roleHint,
                                updatedAt = updatedAt
                            )
                        )
                    }
                    is JSONArray -> {
                        if (item.length() < 2) continue
                        val firstCell = item.optCleanString(0)
                        val username = AuthDefaults.normalizeCode(firstCell)
                        if (!AuthDefaults.isAbisfCode(username)) continue
                        result.add(
                            UserAuthRecord(
                                username = username,
                                password = item.optCleanString(1),
                                displayName = item.optCleanString(2),
                                roleHint = item.optCleanString(3),
                                updatedAt = item.optCleanString(4)
                            )
                        )
                    }
                }
            }
            return result
        }

        fun parseKpiConfigRecords(array: JSONArray): List<KpiConfigRecord> {
            val result = mutableListOf<KpiConfigRecord>()
            var dynamicHeaderMap: Map<String, Int>? = null

            for (i in 0 until array.length()) {
                val item = array.opt(i) ?: continue
                when (item) {
                    is JSONObject -> {
                        val rawPeriod = item.findString(
                            "YYYYMM", "yyyymm", "Thang", "Tháng", "thang",
                            "Tháng năm", "Thang nam", "thang_nam",
                            "period", "month_year", "monthYear", "Month", "month"
                        )
                        val rawMonth = item.findInt("Tháng", "Thang", "thang", "month", "Month")
                        val rawYear = item.findInt("Năm", "Nam", "nam", "year", "Year")
                        val yyyymm = KpiCalculator.parseYyyymm(rawPeriod, rawMonth, rawYear)
                        if (yyyymm <= 0) continue

                        val maM1 = AuthDefaults.normalizeCode(
                            item.findString("Mã M1", "ma_m1", "maM1", "Mã NV", "ma_nv", "maNv", "M1")
                        )
                        val tenM1 = KpiCalculator.normalizeName(
                            item.findString(
                                "NV_ban_hang", "NV bán hàng", "nv_ban_hang", "nvBanHang", "NV Ban Hang",
                                "Tên M1", "ten_m1", "tenM1", "Ten_M1",
                                "Tên NV", "ten_nv", "tenNv", "Ten_NV", "NVBH", "Họ tên", "name", "rep"
                            )
                        )
                        val maM2 = AuthDefaults.normalizeCode(
                            item.findString("Mã M2", "ma_m2", "maM2", "M2")
                        )
                        val maM3 = AuthDefaults.normalizeCode(
                            item.findString("Mã M3", "ma_m3", "maM3", "M3")
                        )

                        val targetVol = item.findInt(
                            "Target_Vol", "target_vol", "Target Vol", "targetVol",
                            "LE_Vol", "le_vol", "LE Vol", "Vol_LE", "KPI_Vol"
                        ).coerceAtLeast(0)
                        val targetDis = item.findInt(
                            "Target_Dis", "target_dis", "Target_DIS", "Target Dis",
                            "targetDis", "LE_Dis", "le_dis", "LE DIS", "DIS_LE", "KPI_Dis"
                        ).coerceAtLeast(0)
                        val w1Vol = item.findInt("W1_Vol", "w1_vol", "W1 Vol", "w1Vol").coerceAtLeast(0)
                        val w2Vol = item.findInt("W2_Vol", "w2_vol", "W2 Vol", "w2Vol").coerceAtLeast(0)
                        val w3Vol = item.findInt("W3_Vol", "w3_vol", "W3 Vol", "w3Vol").coerceAtLeast(0)
                        val w4Vol = item.findInt("W4_Vol", "w4_vol", "W4 Vol", "w4Vol").coerceAtLeast(0)
                        val w1Dis = item.findInt("W1_Dis", "w1_dis", "W1_DIS", "W1 Dis", "w1Dis").coerceAtLeast(0)
                        val w2Dis = item.findInt("W2_Dis", "w2_dis", "W2_DIS", "W2 Dis", "w2Dis").coerceAtLeast(0)
                        val w3Dis = item.findInt("W3_Dis", "w3_dis", "W3_DIS", "W3 Dis", "w3Dis").coerceAtLeast(0)
                        val w4Dis = item.findInt("W4_Dis", "w4_dis", "W4_DIS", "W4 Dis", "w4Dis").coerceAtLeast(0)

                        result.add(
                            KpiConfigRecord(
                                yyyymm = yyyymm,
                                maM1 = maM1,
                                tenM1 = tenM1,
                                maM2 = maM2,
                                maM3 = maM3,
                                targetVol = targetVol,
                                targetDis = targetDis,
                                w1Vol = w1Vol,
                                w2Vol = w2Vol,
                                w3Vol = w3Vol,
                                w4Vol = w4Vol,
                                w1Dis = w1Dis,
                                w2Dis = w2Dis,
                                w3Dis = w3Dis,
                                w4Dis = w4Dis
                            )
                        )
                    }
                    is JSONArray -> {
                        if (item.length() < 4) continue
                        val rowHeaders = (0 until item.length()).map { normalizeKey(item.optCleanString(it)) }
                        if (i == 0 && (
                                rowHeaders.contains("yyyymm") ||
                                    rowHeaders.contains("thang") ||
                                    rowHeaders.contains("thangnam") ||
                                    rowHeaders.contains("targetvol") ||
                                    rowHeaders.contains("mam1") ||
                                    rowHeaders.contains("nvbanhang")
                                )
                        ) {
                            dynamicHeaderMap = rowHeaders.withIndex().associate { (idx, key) -> key to idx }
                            continue
                        }
                        val h = dynamicHeaderMap
                        val yyyymm = if (h != null) {
                            val idxPeriod = h["yyyymm"] ?: h["thangnam"] ?: h["thang"] ?: h["period"] ?: h["monthyear"]
                            val rawP = if (idxPeriod != null) item.optCleanString(idxPeriod) else ""
                            val m = h["thang"]?.let { item.optIntVal(it) } ?: 0
                            val y = (h["nam"] ?: h["year"])?.let { item.optIntVal(it) } ?: 0
                            KpiCalculator.parseYyyymm(rawP, m, y)
                        } else {
                            KpiCalculator.parseYyyymm(item.optCleanString(0))
                        }
                        if (yyyymm <= 0) continue

                        fun colStr(vararg keys: String, fallbackIdx: Int): String {
                            val idx = if (h != null) keys.firstNotNullOfOrNull { h[it] } else fallbackIdx
                            return if (idx != null) item.optCleanString(idx) else ""
                        }

                        fun colInt(vararg keys: String, fallbackIdx: Int): Int {
                            val idx = if (h != null) keys.firstNotNullOfOrNull { h[it] } else fallbackIdx
                            return if (idx != null) item.optIntVal(idx).coerceAtLeast(0) else 0
                        }

                        result.add(
                            KpiConfigRecord(
                                yyyymm = yyyymm,
                                maM1 = AuthDefaults.normalizeCode(colStr("mam1", "manv", "m1", fallbackIdx = 1)),
                                tenM1 = KpiCalculator.normalizeName(colStr("nvbanhang", "tenm1", "tennv", "nvbh", "name", fallbackIdx = 2)),
                                maM2 = AuthDefaults.normalizeCode(colStr("mam2", "m2", fallbackIdx = 13)),
                                maM3 = AuthDefaults.normalizeCode(colStr("mam3", "m3", fallbackIdx = 14)),
                                targetVol = colInt("targetvol", "levol", "kpivol", fallbackIdx = 3),
                                targetDis = colInt("targetdis", "ledis", "kpidis", fallbackIdx = 4),
                                w1Vol = colInt("w1vol", fallbackIdx = 5),
                                w2Vol = colInt("w2vol", fallbackIdx = 6),
                                w3Vol = colInt("w3vol", fallbackIdx = 7),
                                w4Vol = colInt("w4vol", fallbackIdx = 8),
                                w1Dis = colInt("w1dis", fallbackIdx = 9),
                                w2Dis = colInt("w2dis", fallbackIdx = 10),
                                w3Dis = colInt("w3dis", fallbackIdx = 11),
                                w4Dis = colInt("w4dis", fallbackIdx = 12)
                            )
                        )
                    }
                }
            }
            return result
        }

        private fun parseMasterCustomers(array: JSONArray): List<MasterCustomerEntity> {
            val result = mutableListOf<MasterCustomerEntity>()
            for (i in 0 until array.length()) {
                val item = array.opt(i) ?: continue
                when (item) {
                    is JSONObject -> {
                        val maM1 = item.findString("Mã M1", "ma_m1", "maM1")
                        val tenM1 = MasterKhCsvParser.normalizeRepName(
                            item.findString("Tên M1", "ten_m1", "tenM1")
                        )
                        val maM2 = item.findString("Mã M2", "ma_m2", "maM2")
                        val tenM2 = MasterKhCsvParser.normalizeRepName(
                            item.findString("Tên M2", "ten_m2", "tenM2")
                        )
                        val maKh = item.findString("Mã KH", "ma_kh", "maKh")
                        val tenKh = item.findString("Tên KH", "ten_kh", "tenKh")
                        val diaChi = item.findString("Địa Chỉ", "Địa chỉ", "dia_chi", "diaChi")
                        val phanLoaiKh = item.findString("Phân loại KH", "phan_loai_kh", "phanLoaiKh")
                        val tenLoaiHinhKd = item.findString(
                            "Tên Loại Hình KD",
                            "Tên Loại hình KD",
                            "ten_loai_hinh_kd",
                            "tenLoaiHinhKd"
                        )
                        val tuyenBanHang = item.findString(
                            "Tuyến bán hàng",
                            "tuyen_ban_hang",
                            "tuyenBanHang"
                        )
                        val maM3 = AuthDefaults.normalizeCode(
                            item.findString("Mã M3", "ma_m3", "maM3")
                        )
                        val tenM3 = MasterKhCsvParser.normalizeRepName(
                            item.findString("Tên M3", "ten_m3", "tenM3")
                        )
                        if (tenKh.isEmpty() && maKh.isEmpty()) continue
                        result.add(
                            MasterCustomerEntity(
                                maM1 = maM1,
                                tenM1 = tenM1,
                                maM2 = maM2,
                                tenM2 = tenM2,
                                maKh = maKh,
                                tenKh = tenKh,
                                diaChi = diaChi,
                                phanLoaiKh = phanLoaiKh,
                                tenLoaiHinhKd = tenLoaiHinhKd,
                                tuyenBanHang = tuyenBanHang,
                                maM3 = maM3,
                                tenM3 = tenM3
                            )
                        )
                    }
                    is JSONArray -> {
                        if (item.length() < 6) continue
                        val firstCell = item.optString(0, "").trim()
                        val sixthCell = item.optString(5, "").trim()
                        if (firstCell.equals("Mã M1", ignoreCase = true) ||
                            sixthCell.equals("Tên KH", ignoreCase = true)
                        ) {
                            continue
                        }
                        val maM1 = item.optCleanString(0)
                        val tenM1 = MasterKhCsvParser.normalizeRepName(item.optCleanString(1))
                        val maM2 = item.optCleanString(2)
                        val tenM2 = MasterKhCsvParser.normalizeRepName(item.optCleanString(3))
                        val maKh = item.optCleanString(4)
                        val tenKh = item.optCleanString(5)
                        val diaChi = item.optCleanString(6)
                        val phanLoaiKh = item.optCleanString(7)
                        val tenLoaiHinhKd = item.optCleanString(8)
                        val tuyenBanHang = item.optCleanString(9)
                        val maM3 = AuthDefaults.normalizeCode(item.optCleanString(10))
                        val tenM3 = MasterKhCsvParser.normalizeRepName(item.optCleanString(11))
                        if (tenKh.isEmpty() && maKh.isEmpty()) continue
                        result.add(
                            MasterCustomerEntity(
                                maM1 = maM1,
                                tenM1 = tenM1,
                                maM2 = maM2,
                                tenM2 = tenM2,
                                maKh = maKh,
                                tenKh = tenKh,
                                diaChi = diaChi,
                                phanLoaiKh = phanLoaiKh,
                                tenLoaiHinhKd = tenLoaiHinhKd,
                                tuyenBanHang = tuyenBanHang,
                                maM3 = maM3,
                                tenM3 = tenM3
                            )
                        )
                    }
                }
            }
            return result
        }

        private fun parseSellOutOrders(array: JSONArray): List<SellOutOrderEntity> {
            val result = mutableListOf<SellOutOrderEntity>()
            var syntheticStt = 1
            for (i in 0 until array.length()) {
                val item = array.opt(i) ?: continue
                when (item) {
                    is JSONObject -> {
                        val rawStt = item.findInt("STT", "stt")
                        val stt = if (rawStt > 0) rawStt else syntheticStt++
                        if (rawStt >= syntheticStt) syntheticStt = rawStt + 1

                        val rawDate = item.findString("Ngày bán hàng", "ngay_ban_hang", "ngayBanHang")
                        val rawMonth = item.findInt("Tháng", "thang")
                        val rawYear = item.findInt("Năm", "nam")
                        val isoDate = normalizeSheetDateToIso(rawDate)
                        val (resolvedMonth, resolvedYear) = resolveMonthYear(isoDate, rawMonth, rawYear)

                        val maKh = item.findString("Mã KH", "ma_kh", "maKh")
                        val tenKh = item.findString("Tên KH", "ten_kh", "tenKh")
                        val newPoc = item.findString("New poc", "new_poc", "newPoc")
                        val nvBanHang = MasterKhCsvParser.normalizeRepName(
                            item.findString("NV bán hàng", "nv_ban_hang", "nvBanHang")
                        )

                        val bud330 = item.findInt("BUD330", "BUD 330", "bud330")
                        val bud250 = item.findInt("BUD250", "BUD 250", "bud250")
                        val ultra330 = item.findInt("ULTRA330", "ULTRA 330", "ultra330")
                        val co250 = item.findInt("CO250", "CORONA 250", "CO 250", "co250")
                        val budZero = item.findInt("BUD ZERO 0.0", "BUD ZERO", "bud_zero", "budZero", "bud_zero_0_0")
                        val ultra250 = item.findInt("ULTRA250", "ULTRA 250", "ultra250")

                        if (tenKh.isEmpty() && maKh.isEmpty() && newPoc.isEmpty() &&
                            (bud330 + bud250 + ultra330 + co250 + budZero + ultra250) == 0
                        ) {
                            continue
                        }

                        result.add(
                            SellOutOrderEntity(
                                stt = stt,
                                maM1 = item.findString("Mã M1", "ma_m1", "maM1"),
                                tenM1 = MasterKhCsvParser.normalizeRepName(item.findString("Tên M1", "ten_m1", "tenM1")),
                                maM2 = item.findString("Mã M2", "ma_m2", "maM2"),
                                tenM2 = MasterKhCsvParser.normalizeRepName(item.findString("Tên M2", "ten_m2", "tenM2")),
                                maKh = maKh,
                                tenKh = tenKh,
                                diaChi = item.findString("Địa Chỉ", "Địa chỉ", "dia_chi", "diaChi"),
                                tuyenBanHang = item.findString("Tuyến bán hàng", "tuyen_ban_hang", "tuyenBanHang"),
                                bud330 = bud330,
                                bud250 = bud250,
                                ultra330 = ultra330,
                                co250 = co250,
                                budZero = budZero,
                                ultra250 = ultra250,
                                phanLoaiKh = item.findString("Phân loại KH", "phan_loai_kh", "phanLoaiKh"),
                                tenLoaiHinhKd = item.findString(
                                    "Tên Loại hình KD",
                                    "Tên Loại Hình KD",
                                    "ten_loai_hinh_kd",
                                    "tenLoaiHinhKd"
                                ),
                                nvBanHang = nvBanHang,
                                ngayBanHang = isoDate,
                                thang = resolvedMonth,
                                nam = resolvedYear,
                                newPoc = newPoc,
                                diaChiNewPoc = item.findString("Địa chỉ new poc", "dia_chi_new_poc", "diaChiNewPoc"),
                                moMoiBud330 = item.findBool("Mở mới BUD330", "mo_moi_bud330", "moMoiBud330"),
                                moMoiBud250 = item.findBool("Mở mới BUD250", "mo_moi_bud250", "moMoiBud250"),
                                moMoiUltra330 = item.findBool("Mở mới ULTRA330", "mo_moi_ultra330", "moMoiUltra330"),
                                moMoiCo250 = item.findBool("Mở mới CO250", "mo_moi_co250", "moMoiCo250"),
                                moMoiBudZero = item.findBool("Mở mới BUD ZERO 0.0", "mo_moi_bud_zero", "moMoiBudZero"),
                                moMoiUltra250 = item.findBool("Mở mới ULTRA250", "mo_moi_ultra250", "moMoiUltra250"),
                                maM3 = AuthDefaults.normalizeCode(item.findString("Mã M3", "ma_m3", "maM3")),
                                tenM3 = MasterKhCsvParser.normalizeRepName(item.findString("Tên M3", "ten_m3", "tenM3"))
                            )
                        )
                    }
                    is JSONArray -> {
                        if (item.length() < 18) continue
                        val firstCell = item.optString(0, "").trim()
                        if (firstCell.equals("STT", ignoreCase = true)) continue
                        val stt = item.optCleanString(0).toIntOrNull() ?: syntheticStt++
                        if (stt >= syntheticStt) syntheticStt = stt + 1

                        val is29Cols = item.length() >= 29
                        val shift = if (is29Cols) 1 else 0
                        val isoDate = normalizeSheetDateToIso(item.optCleanString(17 + shift))
                        val rawMonth = item.optCleanString(18 + shift).toDoubleOrNull()?.toInt() ?: 0
                        val rawYear = item.optCleanString(19 + shift).toDoubleOrNull()?.toInt() ?: 0
                        val (resolvedMonth, resolvedYear) = resolveMonthYear(isoDate, rawMonth, rawYear)

                        result.add(
                            SellOutOrderEntity(
                                stt = stt,
                                maM1 = item.optCleanString(1),
                                tenM1 = MasterKhCsvParser.normalizeRepName(item.optCleanString(2)),
                                maM2 = item.optCleanString(3),
                                tenM2 = MasterKhCsvParser.normalizeRepName(item.optCleanString(4)),
                                maKh = item.optCleanString(5),
                                tenKh = item.optCleanString(6),
                                diaChi = item.optCleanString(7),
                                tuyenBanHang = item.optCleanString(8),
                                bud330 = item.optIntVal(9),
                                bud250 = item.optIntVal(10),
                                ultra330 = item.optIntVal(11),
                                co250 = item.optIntVal(12),
                                budZero = item.optIntVal(13),
                                ultra250 = item.optIntVal(14),
                                phanLoaiKh = item.optCleanString(15),
                                tenLoaiHinhKd = if (is29Cols) item.optCleanString(16) else "",
                                nvBanHang = MasterKhCsvParser.normalizeRepName(item.optCleanString(16 + shift)),
                                ngayBanHang = isoDate,
                                thang = resolvedMonth,
                                nam = resolvedYear,
                                newPoc = item.optCleanString(20 + shift),
                                diaChiNewPoc = item.optCleanString(21 + shift),
                                moMoiBud330 = parseAnyBool(item.opt(22 + shift)),
                                moMoiBud250 = parseAnyBool(item.opt(23 + shift)),
                                moMoiUltra330 = parseAnyBool(item.opt(24 + shift)),
                                moMoiCo250 = parseAnyBool(item.opt(25 + shift)),
                                moMoiBudZero = parseAnyBool(item.opt(26 + shift)),
                                moMoiUltra250 = parseAnyBool(item.opt(27 + shift)),
                                maM3 = AuthDefaults.normalizeCode(item.optCleanString(29)),
                                tenM3 = MasterKhCsvParser.normalizeRepName(item.optCleanString(30))
                            )
                        )
                    }
                }
            }
            return result
        }

        fun parseSkuConversionRules(array: JSONArray): SkuConversionRules {
            val map = SkuType.entries.associateWith { it.defaultFactor }.toMutableMap()
            for (i in 0 until array.length()) {
                val item = array.opt(i) ?: continue
                when (item) {
                    is JSONObject -> {
                        val skuRaw = item.findString(
                            "sku", "SKU", "ma_sku", "Mã SKU", "ten_sku", "Tên SKU", "name", "code", "id"
                        )
                        val sku = SkuType.fromCodeOrNull(skuRaw) ?: continue
                        val factor = item.findDouble(
                            "he_so_quy_doi",
                            "Hệ số quy đổi",
                            "he_so",
                            "Hệ số",
                            "factor",
                            "str_factor",
                            "strFactor",
                            "conversion",
                            "rate",
                            "ratio",
                            "quy_doi",
                            "value"
                        )
                        if (factor != null && factor > 0.0 && factor <= 10.0) {
                            map[sku] = factor
                        }
                    }
                    is JSONArray -> {
                        if (item.length() < 2) continue
                        val sku = SkuType.fromCodeOrNull(item.optCleanString(0)) ?: continue
                        val factor = parseDecimal(item.optCleanString(1))
                        if (factor != null && factor > 0.0 && factor <= 10.0) {
                            map[sku] = factor
                        }
                    }
                }
            }
            return SkuConversionRules(map)
        }

        fun normalizeSheetDateToIso(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return ""

            // ISO timestamp e.g. 2026-04-15T17:00:00.000Z from Apps Script Date serialization
            if (trimmed.length >= 19 && trimmed.contains("T")) {
                val patterns = listOf(
                    "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                    "yyyy-MM-dd'T'HH:mm:ss'Z'",
                    "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
                    "yyyy-MM-dd'T'HH:mm:ssZ"
                )
                for (pattern in patterns) {
                    try {
                        val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                            timeZone = TimeZone.getTimeZone("UTC")
                        }
                        val parsed = sdf.parse(trimmed)
                        if (parsed != null) {
                            val vnOut = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
                            }
                            return vnOut.format(parsed)
                        }
                    } catch (_: Exception) {
                    }
                }
                val datePart = trimmed.substring(0, 10)
                if (Regex("\\d{4}-\\d{2}-\\d{2}").matches(datePart)) {
                    return datePart
                }
            }

            // Plain yyyy-MM-dd or yyyy/MM/dd
            if (Regex("\\d{4}[-/]\\d{1,2}[-/]\\d{1,2}").matches(trimmed)) {
                val parts = trimmed.split('-', '/')
                return String.format(
                    Locale.US,
                    "%04d-%02d-%02d",
                    parts[0].toInt(),
                    parts[1].toInt(),
                    parts[2].toInt()
                )
            }

            // dd/MM/yyyy or dd-MM-yyyy
            if (Regex("\\d{1,2}[/-]\\d{1,2}[/-]\\d{4}").matches(trimmed)) {
                val parts = trimmed.split('/', '-')
                val day = parts[0].toIntOrNull() ?: 1
                val month = parts[1].toIntOrNull() ?: 1
                val year = parts[2].toIntOrNull() ?: 2026
                return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
            }

            return trimmed
        }

        private fun resolveMonthYear(isoDate: String, rawMonth: Int, rawYear: Int): Pair<Int, Int> {
            if (rawMonth in 1..12 && rawYear >= 2000) {
                return rawMonth to rawYear
            }
            val parts = isoDate.split("-")
            if (parts.size == 3) {
                val y = parts[0].toIntOrNull() ?: 0
                val m = parts[1].toIntOrNull() ?: 0
                if (m in 1..12 && y >= 2000) {
                    return (if (rawMonth in 1..12) rawMonth else m) to
                        (if (rawYear >= 2000) rawYear else y)
                }
            }
            val cal = Calendar.getInstance()
            return (if (rawMonth in 1..12) rawMonth else cal.get(Calendar.MONTH) + 1) to
                (if (rawYear >= 2000) rawYear else cal.get(Calendar.YEAR))
        }

        private fun JSONObject.findArray(vararg candidates: String): JSONArray? {
            for (c in candidates) {
                optJSONArray(c)?.let { return it }
            }
            val normalizedTargets = candidates.map { normalizeKey(it) }.toSet()
            val keys = keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (normalizeKey(k) in normalizedTargets) {
                    optJSONArray(k)?.let { return it }
                }
            }
            return null
        }

        private fun JSONObject.findValue(vararg candidates: String): Any? {
            for (c in candidates) {
                if (has(c) && !isNull(c)) return opt(c)
            }
            val normalizedTargets = candidates.map { normalizeKey(it) }.toSet()
            val keys = keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (!isNull(k) && normalizeKey(k) in normalizedTargets) {
                    return opt(k)
                }
            }
            return null
        }

        private fun JSONObject.findString(vararg candidates: String): String {
            val v = findValue(*candidates) ?: return ""
            val str = v.toString().trim()
            return if (str.equals("null", ignoreCase = true)) "" else str
        }

        private fun JSONObject.findInt(vararg candidates: String): Int {
            val v = findValue(*candidates) ?: return 0
            return when (v) {
                is Number -> v.toInt()
                else -> v.toString().trim().replace(",", "").toDoubleOrNull()?.toInt() ?: 0
            }
        }

        private fun JSONObject.findDouble(vararg candidates: String): Double? {
            val v = findValue(*candidates) ?: return null
            return when (v) {
                is Number -> v.toDouble()
                else -> parseDecimal(v.toString())
            }
        }

        private fun JSONObject.findBool(vararg candidates: String): Boolean {
            return parseAnyBool(findValue(*candidates))
        }

        private fun parseAnyBool(value: Any?): Boolean {
            if (value == null || value == JSONObject.NULL) return false
            return when (value) {
                is Boolean -> value
                is Number -> value.toInt() != 0
                else -> {
                    val s = value.toString().trim().lowercase(Locale.US)
                    s == "1" || s == "true" || s == "x" || s == "yes" || s == "có" || s == "co"
                }
            }
        }

        private fun parseDecimal(raw: String): Double? {
            val clean = raw.trim().replace(",", ".")
            return clean.toDoubleOrNull()
        }

        private fun JSONArray.optCleanString(index: Int): String {
            if (index !in 0 until length()) return ""
            val v = opt(index)
            if (v == null || v == JSONObject.NULL) return ""
            val s = v.toString().trim()
            return if (s.equals("null", ignoreCase = true)) "" else s
        }

        private fun JSONArray.optIntVal(index: Int): Int {
            if (index !in 0 until length()) return 0
            val v = opt(index) ?: return 0
            return when (v) {
                is Number -> v.toInt()
                else -> v.toString().trim().replace(",", "").toDoubleOrNull()?.toInt() ?: 0
            }
        }

        private fun normalizeKey(key: String): String {
            val noAccent = Normalizer.normalize(key, Normalizer.Form.NFD)
                .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
                .replace('đ', 'd')
                .replace('Đ', 'D')
            return noAccent.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")
        }
    }
}
