package com.example.domain

import com.example.data.local.MasterCustomerEntity
import com.example.data.local.MasterKhCsvParser
import com.example.data.local.SellOutOrderEntity
import java.text.Collator
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class KpiConfigRecord(
    val yyyymm: Int,
    val maM1: String = "",
    val tenM1: String = "",
    val maM2: String = "",
    val maM3: String = "",
    val targetVol: Int = 0,
    val targetDis: Int = 0,
    val w1Vol: Int = 0,
    val w2Vol: Int = 0,
    val w3Vol: Int = 0,
    val w4Vol: Int = 0,
    val w1Dis: Int = 0,
    val w2Dis: Int = 0,
    val w3Dis: Int = 0,
    val w4Dis: Int = 0
) {
    val resolvedTargetVol: Int
        get() = if (targetVol > 0) targetVol else (w1Vol + w2Vol + w3Vol + w4Vol)

    val resolvedTargetDis: Int
        get() = if (targetDis > 0) targetDis else (w1Dis + w2Dis + w3Dis + w4Dis)

    fun weekTargetVol(weekIndex: Int): Int = when (weekIndex) {
        1 -> w1Vol
        2 -> w2Vol
        3 -> w3Vol
        4 -> w4Vol
        else -> 0
    }

    fun weekTargetDis(weekIndex: Int): Int = when (weekIndex) {
        1 -> w1Dis
        2 -> w2Dis
        3 -> w3Dis
        4 -> w4Dis
        else -> 0
    }
}

data class WeekRange(
    val weekIndex: Int,
    val label: String,
    val startDay: Int,
    val endDay: Int,
    val month: Int
) {
    val dateRangeText: String
        get() = String.format(Locale.US, "%02d–%02d/%02d", startDay, endDay, month)
}

data class WeeklyProgressItem(
    val weekIndex: Int,
    val label: String,
    val dateRangeText: String,
    val volAct: Int,
    val volLe: Int,
    val volGap: Int,
    val volCumAct: Int,
    val volCumLe: Int,
    val volCumGap: Int,
    val disAct: Int,
    val disLe: Int,
    val disGap: Int,
    val disCumAct: Int,
    val disCumLe: Int,
    val disCumGap: Int
)

data class RepKpiTarget(
    val targetVol: Int = 0,
    val targetDis: Int = 0
)

data class DashboardKpiSnapshot(
    val targetVol: Int = 0,
    val targetDis: Int = 0,
    val weeklyProgress: List<WeeklyProgressItem> = emptyList(),
    val repTargetsByCode: Map<String, RepKpiTarget> = emptyMap(),
    val repTargetsByName: Map<String, RepKpiTarget> = emptyMap(),
    val repTargetsByFoldedName: Map<String, RepKpiTarget> = emptyMap()
) {
    fun targetForRep(maM1: String, repName: String): RepKpiTarget {
        val cleanCode = AuthDefaults.normalizeCode(maM1)
        if (cleanCode.isNotEmpty()) {
            repTargetsByCode[cleanCode]?.let { return it }
        }
        val normName = KpiCalculator.normalizeName(repName)
        if (normName.isNotEmpty()) {
            repTargetsByName[normName]?.let { return it }
            val folded = KpiCalculator.normalizeNameFolded(repName)
            repTargetsByFoldedName[folded]?.let { return it }
        }
        return RepKpiTarget()
    }
}

private data class RepHierarchyInfo(
    val maM1: String,
    val tenM1: String,
    val maM2: String,
    val maM3: String
)

object KpiCalculator {

    private val viLocale = Locale("vi", "VN")
    private val viCollator: Collator = Collator.getInstance(viLocale).apply {
        strength = Collator.PRIMARY
    }

    fun normalizeName(raw: String): String {
        return MasterKhCsvParser.normalizeRepName(raw)
    }

    fun normalizeNameFolded(raw: String): String {
        val clean = raw.trim().replace(Regex("\\s+"), " ")
        if (clean.isEmpty()) return ""
        val nfd = Normalizer.normalize(clean, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace('đ', 'd')
            .replace('Đ', 'D')
        return nfd.uppercase(Locale.US)
    }

    fun sortRepNamesAlphabetically(names: Iterable<String>): List<String> {
        return names.asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sortedWith { a, b -> viCollator.compare(a, b) }
            .toList()
    }

    /**
     * Normalizes period values such as "12/2026", "2026-12", "T12/2026", "Tháng 12/2026",
     * numeric 202612, or Apps Script ISO date strings into canonical "YYYYMM" (e.g. "202612").
     * Returns "" if invalid.
     */
    fun normalizeMonthKey(raw: String, fallbackMonth: Int = 0, fallbackYear: Int = 0): String {
        val clean = raw.trim()
        if (clean.isNotEmpty()) {
            // Apps Script serialized Date object e.g. "2026-11-30T17:00:00.000Z"
            if (clean.length >= 19 && clean.contains("T")) {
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
                        val parsed = sdf.parse(clean)
                        if (parsed != null) {
                            val vnCal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Ho_Chi_Minh")).apply {
                                time = parsed
                            }
                            val y = vnCal.get(Calendar.YEAR)
                            val m = vnCal.get(Calendar.MONTH) + 1
                            if (y in 2000..2100 && m in 1..12) {
                                return String.format(Locale.US, "%04d%02d", y, m)
                            }
                        }
                    } catch (_: Exception) {
                    }
                }
            }

            // Strip trailing ".0" from numeric strings like "202612.0"
            val withoutDecimalZero = clean.replace(Regex("\\.0+$"), "")
            val nums = Regex("\\d+").findAll(withoutDecimalZero)
                .mapNotNull { it.value.toIntOrNull() }
                .toList()

            if (nums.size == 1) {
                val n = nums[0]
                if (n in 200001..210012) {
                    val y = n / 100
                    val m = n % 100
                    if (y in 2000..2100 && m in 1..12) {
                        return String.format(Locale.US, "%04d%02d", y, m)
                    }
                }
                if (n in 1..12 && fallbackYear in 2000..2100) {
                    return String.format(Locale.US, "%04d%02d", fallbackYear, n)
                }
            } else if (nums.size >= 2) {
                val a = nums[0]
                val b = nums[1]
                // Handles "12/2026", "T12/2026", "Tháng 12 năm 2026"
                if (a in 1..12 && b in 2000..2100) {
                    return String.format(Locale.US, "%04d%02d", b, a)
                }
                // Handles "2026-12", "2026/12", "2026-12-01"
                if (a in 2000..2100 && b in 1..12) {
                    return String.format(Locale.US, "%04d%02d", a, b)
                }
            }
        }
        if (fallbackMonth in 1..12 && fallbackYear in 2000..2100) {
            return String.format(Locale.US, "%04d%02d", fallbackYear, fallbackMonth)
        }
        return ""
    }

    fun parseYyyymm(rawPeriod: String, fallbackMonth: Int = 0, fallbackYear: Int = 0): Int {
        return normalizeMonthKey(rawPeriod, fallbackMonth, fallbackYear).toIntOrNull() ?: 0
    }

    /**
     * Splits a calendar month into exactly 4 weeks (W1..W4), ensuring W1 has at least 5 days
     * and absorbing any end-of-month days into W4 (no W5):
     * - firstDow = dayOfWeek of day 1 (0 = Sunday .. 6 = Saturday)
     * - firstSunday = ((7 - firstDow) % 7) + 1
     * - w1End = if (firstSunday < 5) firstSunday + 7 else firstSunday
     * - w2End = minOf(lastDay, w1End + 7)
     * - w3End = minOf(lastDay, w2End + 7)
     * - w4End = lastDay
     */
    fun computeMonthWeekRanges(month: Int, year: Int): List<WeekRange> {
        val safeMonth = month.coerceIn(1, 12)
        val safeYear = year.coerceAtLeast(2000)
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, safeYear)
            set(Calendar.MONTH, safeMonth - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val lastDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDow = cal.get(Calendar.DAY_OF_WEEK) - 1 // SUN=0 .. SAT=6
        val firstSunday = ((7 - firstDow) % 7) + 1
        val w1End = (if (firstSunday < 5) firstSunday + 7 else firstSunday).coerceAtMost(lastDay)
        val w2End = (w1End + 7).coerceAtMost(lastDay)
        val w3End = (w2End + 7).coerceAtMost(lastDay)
        val w4End = lastDay

        return listOf(
            WeekRange(1, "W1", 1, w1End, safeMonth),
            WeekRange(2, "W2", (w1End + 1).coerceAtMost(lastDay), w2End, safeMonth),
            WeekRange(3, "W3", (w2End + 1).coerceAtMost(lastDay), w3End, safeMonth),
            WeekRange(4, "W4", (w3End + 1).coerceAtMost(lastDay), w4End, safeMonth)
        )
    }

    /**
     * DIS 3+: Count unique non-blank `maKh` whose cumulative monthly physical cases >= 3.
     * Strictly excludes retail / uncoded orders where `maKh` is blank.
     */
    fun calculateDis3PlusCount(orders: List<SellOutOrderEntity>): Int {
        if (orders.isEmpty()) return 0
        val volumeByCustomer = HashMap<String, Int>()
        for (order in orders) {
            val cleanMaKh = order.maKh.trim().uppercase(Locale.US)
            if (cleanMaKh.isEmpty()) continue
            val cases = SalesCalculator.physicalCases(order)
            if (cases > 0) {
                volumeByCustomer[cleanMaKh] = (volumeByCustomer[cleanMaKh] ?: 0) + cases
            }
        }
        return volumeByCustomer.values.count { it >= 3 }
    }

    fun formatSignedGap(gap: Int): String {
        return if (gap >= 0) "+$gap" else "$gap"
    }

    fun buildMonthlyKpiSnapshot(
        month: Int,
        year: Int,
        scopedOrders: List<SellOutOrderEntity>,
        allKpiConfigs: List<KpiConfigRecord>,
        allCustomers: List<MasterCustomerEntity>,
        allOrders: List<SellOutOrderEntity>,
        session: AuthSession?
    ): DashboardKpiSnapshot {
        val targetMonthKey = String.format(Locale.US, "%04d%02d", year, month)
        val monthConfigs = allKpiConfigs.filter {
            it.yyyymm > 0 && String.format(Locale.US, "%06d", it.yyyymm) == targetMonthKey
        }

        val (byCode, byName, byFoldedName) = buildRepHierarchyMaps(allCustomers, allOrders)
        val enrichedConfigs = monthConfigs
            .filterNot { isSummaryPlaceholderRow(it) }
            .map { row -> enrichConfigRow(row, byCode, byName, byFoldedName) }

        val scopedConfigs = filterConfigsForSession(enrichedConfigs, session)

        var totalTargetVol = 0
        var totalTargetDis = 0
        val repTargetsByCode = HashMap<String, RepKpiTarget>()
        val repTargetsByName = HashMap<String, RepKpiTarget>()
        val repTargetsByFoldedName = HashMap<String, RepKpiTarget>()

        for (cfg in scopedConfigs) {
            val vol = cfg.resolvedTargetVol.coerceAtLeast(0)
            val dis = cfg.resolvedTargetDis.coerceAtLeast(0)
            totalTargetVol += vol
            totalTargetDis += dis

            val normCode = AuthDefaults.normalizeCode(cfg.maM1)
            if (AuthDefaults.isAbisfCode(normCode)) {
                val prev = repTargetsByCode[normCode] ?: RepKpiTarget()
                repTargetsByCode[normCode] = RepKpiTarget(
                    targetVol = prev.targetVol + vol,
                    targetDis = prev.targetDis + dis
                )
            }
            val normName = normalizeName(cfg.tenM1)
            if (normName.isNotEmpty()) {
                val prev = repTargetsByName[normName] ?: RepKpiTarget()
                repTargetsByName[normName] = RepKpiTarget(
                    targetVol = prev.targetVol + vol,
                    targetDis = prev.targetDis + dis
                )
                val folded = normalizeNameFolded(cfg.tenM1)
                if (folded.isNotEmpty()) {
                    val prevFolded = repTargetsByFoldedName[folded] ?: RepKpiTarget()
                    repTargetsByFoldedName[folded] = RepKpiTarget(
                        targetVol = prevFolded.targetVol + vol,
                        targetDis = prevFolded.targetDis + dis
                    )
                }
            }
        }

        val weekRanges = computeMonthWeekRanges(month = month, year = year)
        val ordersByWeek = Array(4) { mutableListOf<SellOutOrderEntity>() }

        for (order in scopedOrders) {
            val day = extractOrderDay(order.ngayBanHang)
            val weekIdx = if (day != null) {
                weekRanges.indexOfFirst { day in it.startDay..it.endDay }
                    .let { if (it >= 0) it else 3 }
            } else {
                0
            }
            ordersByWeek[weekIdx].add(order)
        }

        val weeklyProgress = mutableListOf<WeeklyProgressItem>()
        var volCumAct = 0
        var volCumLe = 0
        var disCumAct = 0
        var disCumLe = 0

        for (idx in 0 until 4) {
            val range = weekRanges[idx]
            val weekOrders = ordersByWeek[idx]

            var weekVolAct = 0
            val weekDisKeys = HashSet<String>()
            for (o in weekOrders) {
                val cases = SalesCalculator.physicalCases(o)
                weekVolAct += cases
                if (cases > 0) {
                    val key = SalesCalculator.computeDisKey(o.maKh, o.newPoc, o.diaChiNewPoc)
                    if (key != null) {
                        weekDisKeys.add(key)
                    }
                }
            }
            val weekDisAct = weekDisKeys.size
            val weekNum = range.weekIndex
            val weekVolLe = scopedConfigs.sumOf { it.weekTargetVol(weekNum).coerceAtLeast(0) }
            val weekDisLe = scopedConfigs.sumOf { it.weekTargetDis(weekNum).coerceAtLeast(0) }

            val weekVolGap = weekVolAct - weekVolLe
            val weekDisGap = weekDisAct - weekDisLe

            volCumAct += weekVolAct
            volCumLe += weekVolLe
            disCumAct += weekDisAct
            disCumLe += weekDisLe

            weeklyProgress.add(
                WeeklyProgressItem(
                    weekIndex = weekNum,
                    label = range.label,
                    dateRangeText = range.dateRangeText,
                    volAct = weekVolAct,
                    volLe = weekVolLe,
                    volGap = weekVolGap,
                    volCumAct = volCumAct,
                    volCumLe = volCumLe,
                    volCumGap = volCumAct - volCumLe,
                    disAct = weekDisAct,
                    disLe = weekDisLe,
                    disGap = weekDisGap,
                    disCumAct = disCumAct,
                    disCumLe = disCumLe,
                    disCumGap = disCumAct - disCumLe
                )
            )
        }

        return DashboardKpiSnapshot(
            targetVol = totalTargetVol,
            targetDis = totalTargetDis,
            weeklyProgress = weeklyProgress,
            repTargetsByCode = repTargetsByCode,
            repTargetsByName = repTargetsByName,
            repTargetsByFoldedName = repTargetsByFoldedName
        )
    }

    private fun extractOrderDay(isoDate: String): Int? {
        val parts = isoDate.trim().split("-")
        if (parts.size != 3) return null
        val d = parts[2].toIntOrNull() ?: return null
        return if (d in 1..31) d else null
    }

    private fun isSummaryPlaceholderRow(row: KpiConfigRecord): Boolean {
        val code = row.maM1.trim().uppercase(Locale.US)
        val name = row.tenM1.trim().uppercase(Locale.US)
        if (code == "TOTAL" || code == "TỔNG" || code == "TONG") return true
        if (code.isEmpty() && (name.contains("TỔNG") || name.contains("TOTAL") || name == "TEAM")) {
            return true
        }
        return false
    }

    private fun buildRepHierarchyMaps(
        customers: List<MasterCustomerEntity>,
        orders: List<SellOutOrderEntity>
    ): Triple<Map<String, RepHierarchyInfo>, Map<String, RepHierarchyInfo>, Map<String, RepHierarchyInfo>> {
        val byCode = HashMap<String, RepHierarchyInfo>()
        val byName = HashMap<String, RepHierarchyInfo>()
        val byFoldedName = HashMap<String, RepHierarchyInfo>()

        fun register(rawM1: String, rawTenM1: String, rawM2: String, rawM3: String) {
            val maM1 = AuthDefaults.normalizeCode(rawM1)
            val tenM1 = normalizeName(rawTenM1)
            val foldedM1 = normalizeNameFolded(rawTenM1)
            val maM2 = AuthDefaults.normalizeCode(rawM2)
            val maM3 = AuthDefaults.normalizeCode(rawM3)
            if (!AuthDefaults.isAbisfCode(maM1) && tenM1.isEmpty()) return

            if (AuthDefaults.isAbisfCode(maM1)) {
                val existing = byCode[maM1]
                val merged = RepHierarchyInfo(
                    maM1 = maM1,
                    tenM1 = tenM1.ifEmpty { existing?.tenM1.orEmpty() },
                    maM2 = maM2.ifEmpty { existing?.maM2.orEmpty() },
                    maM3 = maM3.ifEmpty { existing?.maM3.orEmpty() }
                )
                byCode[maM1] = merged
                if (merged.tenM1.isNotEmpty()) {
                    byName[merged.tenM1] = merged
                    byFoldedName[normalizeNameFolded(merged.tenM1)] = merged
                }
            } else if (tenM1.isNotEmpty()) {
                val existing = byName[tenM1]
                val merged = RepHierarchyInfo(
                    maM1 = existing?.maM1.orEmpty(),
                    tenM1 = tenM1,
                    maM2 = maM2.ifEmpty { existing?.maM2.orEmpty() },
                    maM3 = maM3.ifEmpty { existing?.maM3.orEmpty() }
                )
                byName[tenM1] = merged
                if (foldedM1.isNotEmpty()) {
                    byFoldedName[foldedM1] = merged
                }
            }
        }

        for (c in customers) {
            register(c.maM1, c.tenM1, c.maM2, c.maM3)
        }
        for (o in orders) {
            register(o.maM1, o.tenM1.ifBlank { o.nvBanHang }, o.maM2, o.maM3)
        }
        return Triple(byCode, byName, byFoldedName)
    }

    private fun enrichConfigRow(
        row: KpiConfigRecord,
        byCode: Map<String, RepHierarchyInfo>,
        byName: Map<String, RepHierarchyInfo>,
        byFoldedName: Map<String, RepHierarchyInfo>
    ): KpiConfigRecord {
        val normCode = AuthDefaults.normalizeCode(row.maM1)
        val normName = normalizeName(row.tenM1)
        val foldedName = normalizeNameFolded(row.tenM1)
        val lookup = (if (AuthDefaults.isAbisfCode(normCode)) byCode[normCode] else null)
            ?: (if (normName.isNotEmpty()) byName[normName] else null)
            ?: (if (foldedName.isNotEmpty()) byFoldedName[foldedName] else null)

        val resolvedM1 = if (AuthDefaults.isAbisfCode(normCode)) normCode else lookup?.maM1.orEmpty()
        val resolvedTenM1 = normName.ifEmpty { lookup?.tenM1.orEmpty() }
        val resolvedM2 = AuthDefaults.normalizeCode(row.maM2).ifEmpty { lookup?.maM2.orEmpty() }
        val resolvedM3 = AuthDefaults.normalizeCode(row.maM3).ifEmpty { lookup?.maM3.orEmpty() }

        return row.copy(
            maM1 = resolvedM1,
            tenM1 = resolvedTenM1,
            maM2 = resolvedM2,
            maM3 = resolvedM3
        )
    }

    private fun filterConfigsForSession(
        configs: List<KpiConfigRecord>,
        session: AuthSession?
    ): List<KpiConfigRecord> {
        if (session == null) return emptyList()
        val code = AuthDefaults.normalizeCode(session.username)
        val display = normalizeName(session.displayName)
        val displayFolded = normalizeNameFolded(session.displayName)
        return when (session.role) {
            UserRole.ADMIN -> configs
            UserRole.M3 -> configs.filter { AuthDefaults.normalizeCode(it.maM3) == code }
            UserRole.M2 -> configs.filter {
                AuthDefaults.normalizeCode(it.maM2) == code ||
                    AuthDefaults.normalizeCode(it.maM1) == code
            }
            UserRole.M1 -> configs.filter { cfg ->
                val rowM1 = AuthDefaults.normalizeCode(cfg.maM1)
                rowM1 == code || (display.isNotEmpty() &&
                    (normalizeName(cfg.tenM1) == display ||
                        (displayFolded.isNotEmpty() && normalizeNameFolded(cfg.tenM1) == displayFolded)))
            }
        }
    }
}
