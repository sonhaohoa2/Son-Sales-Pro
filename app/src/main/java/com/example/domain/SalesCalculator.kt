package com.example.domain

import com.example.data.local.MasterCustomerEntity
import com.example.data.local.SellOutOrderEntity
import java.util.Locale

enum class SkuType(
    val label: String,
    val shortLabel: String,
    val is330ml: Boolean,
    val defaultFactor: Double
) {
    BUD330("BUD 330", "BUD 330", true, 1.0),
    BUD250("BUD 250", "BUD 250", false, 0.76),
    ULTRA330("ULTRA 330", "ULTRA 330", true, 1.0),
    CO250("CORONA 250", "CORONA 250", false, 0.76),
    BUD_ZERO("BUD ZERO 0.0", "BUD ZERO 0.0", true, 1.0),
    ULTRA250("ULTRA 250", "ULTRA 250", false, 0.76);

    companion object {
        fun fromCodeOrNull(raw: String): SkuType? {
            val normalized = raw.trim().uppercase(Locale.US)
                .replace(" ", "")
                .replace("_", "")
                .replace("-", "")
                .replace(".", "")
            return when (normalized) {
                "BUD330", "BUDWEISER330" -> BUD330
                "BUD250", "BUDWEISER250" -> BUD250
                "ULTRA330", "MICHELOBULTRA330" -> ULTRA330
                "CO250", "CORONA250", "CORONAEXTRA250" -> CO250
                "BUDZERO00", "BUDZERO", "BUD00" -> BUD_ZERO
                "ULTRA250", "MICHELOBULTRA250" -> ULTRA250
                else -> null
            }
        }
    }
}

data class SkuConversionRules(
    val factors: Map<SkuType, Double> = SkuType.entries.associateWith { it.defaultFactor }
) {
    fun factorFor(sku: SkuType): Double = factors[sku] ?: sku.defaultFactor

    val group330Factor: Double get() = factorFor(SkuType.BUD330)
    val group250Factor: Double get() = factorFor(SkuType.BUD250)

    companion object {
        val DEFAULT = SkuConversionRules()
    }
}

enum class CustomerClassification(val value: String, val displayLabel: String) {
    EXISTING("CŨ", "Khách hàng cũ"),
    NEW("NEW", "NEW (Mở mới POC)"),
    RETAIL("KHÁCH LẺ", "KHÁCH LẺ");

    companion object {
        val outsideMcpOptions = listOf(NEW, RETAIL)
    }
}

object BusinessTypes {
    const val ALL = "Tất cả"
    const val SEMI_RETAILER = "SEMI-RETAILER"
    const val LOCAL_MINIMART = "LOCAL MINIMART/CVS (KA TT)"
    const val REGULAR_TT = "REGULAR TT"

    val options = listOf(ALL, SEMI_RETAILER, LOCAL_MINIMART, REGULAR_TT)
}

data class SkuSummary(
    val sku: SkuType,
    val totalCases: Int,
    val newOpeningCount: Int,
    val disCount: Int
)

data class RepMonthlyStats(
    val repName: String,
    val totalPhysicalCases: Int,
    val totalStrCases: Double,
    val uniqueDisCount: Int,
    val newPocCount: Int,
    val orderCount: Int,
    val skuSummaries: Map<SkuType, SkuSummary>,
    val maM1: String = "",
    val dis3PlusCount: Int = 0,
    val targetVol: Int = 0,
    val targetDis: Int = 0
)

data class PeriodSummary(
    val month: Int,
    val year: Int,
    val label: String,
    val totalPhysicalCases: Int,
    val totalStrCases: Double,
    val uniqueDisCount: Int,
    val newPocCount: Int,
    val orderCount: Int,
    val skuSummaries: Map<SkuType, SkuSummary>,
    val repStats: List<RepMonthlyStats>,
    val dis3PlusCount: Int = 0,
    val targetVol: Int = 0,
    val targetDis: Int = 0,
    val weeklyProgress: List<WeeklyProgressItem> = emptyList()
)

data class HistoryFilterSummary(
    val filteredOrderCount: Int,
    val uniqueCustomerCount: Int,
    val totalPhysicalCases: Int,
    val totalStrCases: Double,
    val newPocCount: Int
)

object SalesCalculator {

    fun isOutsideMcp(customer: MasterCustomerEntity): Boolean {
        return customer.maKh.isBlank() ||
            customer.tenKh.contains("NGOÀI MCP", ignoreCase = true)
    }

    fun resolveFixedMcpClassification(customer: MasterCustomerEntity): String {
        return customer.phanLoaiKh.trim().ifBlank { "CŨ" }
    }

    /**
     * Công thức DIS_Key:
     * - Nếu có Mã KH: "KH_" + Mã KH
     * - Nếu không có Mã KH nhưng có New poc: "POC_" + New poc + "_" + Địa chỉ new poc
     */
    fun computeDisKey(maKh: String, newPoc: String, diaChiNewPoc: String): String? {
        val cleanMaKh = maKh.trim()
        if (cleanMaKh.isNotEmpty()) {
            return "KH_$cleanMaKh"
        }
        val cleanPoc = newPoc.trim()
        if (cleanPoc.isNotEmpty()) {
            val cleanAddress = diaChiNewPoc.trim()
            return "POC_${cleanPoc}_$cleanAddress"
        }
        return null
    }

    fun physicalCases(order: SellOutOrderEntity): Int {
        return order.bud330 + order.ultra330 + order.budZero +
            order.bud250 + order.ultra250 + order.co250
    }

    /**
     * Tính STR quy đổi theo hệ số (mặc định 330ml = 1.0, 250ml = 0.76) bằng số học nguyên
     * để tránh hoàn toàn lỗi dấu thập phân theo vùng (comma vs dot).
     * Làm tròn 1 chữ số thập phân.
     */
    fun calculateStr(
        bud330: Int,
        ultra330: Int,
        budZero: Int,
        bud250: Int,
        ultra250: Int,
        co250: Int,
        rules: SkuConversionRules = SkuConversionRules.DEFAULT
    ): Double {
        val hundredths =
            bud330.toLong() * Math.round(rules.factorFor(SkuType.BUD330) * 100.0) +
                ultra330.toLong() * Math.round(rules.factorFor(SkuType.ULTRA330) * 100.0) +
                budZero.toLong() * Math.round(rules.factorFor(SkuType.BUD_ZERO) * 100.0) +
                bud250.toLong() * Math.round(rules.factorFor(SkuType.BUD250) * 100.0) +
                ultra250.toLong() * Math.round(rules.factorFor(SkuType.ULTRA250) * 100.0) +
                co250.toLong() * Math.round(rules.factorFor(SkuType.CO250) * 100.0)
        val tenths = (hundredths + 5L) / 10L
        return tenths / 10.0
    }

    fun calculateOrderStr(
        order: SellOutOrderEntity,
        rules: SkuConversionRules = SkuConversionRules.DEFAULT
    ): Double {
        return calculateStr(
            bud330 = order.bud330,
            ultra330 = order.ultra330,
            budZero = order.budZero,
            bud250 = order.bud250,
            ultra250 = order.ultra250,
            co250 = order.co250,
            rules = rules
        )
    }

    fun formatStr(value: Double): String {
        return String.format(Locale.US, "%.1f", value)
    }

    fun skuQty(order: SellOutOrderEntity, sku: SkuType): Int {
        return when (sku) {
            SkuType.BUD330 -> order.bud330
            SkuType.BUD250 -> order.bud250
            SkuType.ULTRA330 -> order.ultra330
            SkuType.CO250 -> order.co250
            SkuType.BUD_ZERO -> order.budZero
            SkuType.ULTRA250 -> order.ultra250
        }
    }

    fun isSkuNewOpening(order: SellOutOrderEntity, sku: SkuType): Boolean {
        return when (sku) {
            SkuType.BUD330 -> order.moMoiBud330
            SkuType.BUD250 -> order.moMoiBud250
            SkuType.ULTRA330 -> order.moMoiUltra330
            SkuType.CO250 -> order.moMoiCo250
            SkuType.BUD_ZERO -> order.moMoiBudZero
            SkuType.ULTRA250 -> order.moMoiUltra250
        }
    }

    fun buildBusinessTypeLookup(customers: List<MasterCustomerEntity>): Map<String, String> {
        val map = HashMap<String, String>(customers.size)
        for (c in customers) {
            val code = c.maKh.trim()
            val biz = c.tenLoaiHinhKd.trim()
            if (code.isNotEmpty() && biz.isNotEmpty()) {
                map[code] = biz
            }
        }
        return map
    }

    fun resolveOrderBusinessType(
        order: SellOutOrderEntity,
        businessTypeByMaKh: Map<String, String>
    ): String {
        val savedType = order.tenLoaiHinhKd.trim()
        if (savedType.isNotEmpty()) return savedType
        val code = order.maKh.trim()
        if (code.isEmpty()) return ""
        return businessTypeByMaKh[code].orEmpty()
    }

    fun aggregateOrders(
        orders: List<SellOutOrderEntity>,
        month: Int,
        year: Int,
        label: String = String.format(Locale.US, "%02d/%d", month, year),
        rules: SkuConversionRules = SkuConversionRules.DEFAULT
    ): PeriodSummary {
        val activeOrders = orders.filter { physicalCases(it) > 0 }
        val uniqueDisKeys = mutableSetOf<String>()
        val newPocKeys = mutableSetOf<String>()

        var sumBud330 = 0
        var sumBud250 = 0
        var sumUltra330 = 0
        var sumCo250 = 0
        var sumBudZero = 0
        var sumUltra250 = 0

        val skuDisSets = SkuType.entries.associateWith { mutableSetOf<String>() }
        val skuNewCounts = SkuType.entries.associateWith { 0 }.toMutableMap()

        for (order in orders) {
            val disKey = computeDisKey(order.maKh, order.newPoc, order.diaChiNewPoc)
            val totalCases = physicalCases(order)
            if (totalCases > 0 && disKey != null) {
                uniqueDisKeys.add(disKey)
            }
            if (order.phanLoaiKh.equals("NEW", ignoreCase = true)) {
                val pocIdentity = disKey ?: "STT_${order.stt}"
                newPocKeys.add(pocIdentity)
            }

            sumBud330 += order.bud330
            sumBud250 += order.bud250
            sumUltra330 += order.ultra330
            sumCo250 += order.co250
            sumBudZero += order.budZero
            sumUltra250 += order.ultra250

            for (sku in SkuType.entries) {
                val qty = skuQty(order, sku)
                if (qty > 0 && disKey != null) {
                    skuDisSets[sku]?.add(disKey)
                }
                if (isSkuNewOpening(order, sku)) {
                    skuNewCounts[sku] = (skuNewCounts[sku] ?: 0) + 1
                }
            }
        }

        val totalPhysical = sumBud330 + sumBud250 + sumUltra330 + sumCo250 + sumBudZero + sumUltra250
        val totalStr = calculateStr(
            bud330 = sumBud330,
            ultra330 = sumUltra330,
            budZero = sumBudZero,
            bud250 = sumBud250,
            ultra250 = sumUltra250,
            co250 = sumCo250,
            rules = rules
        )

        val skuTotals = mapOf(
            SkuType.BUD330 to sumBud330,
            SkuType.BUD250 to sumBud250,
            SkuType.ULTRA330 to sumUltra330,
            SkuType.CO250 to sumCo250,
            SkuType.BUD_ZERO to sumBudZero,
            SkuType.ULTRA250 to sumUltra250
        )

        val skuSummaries = SkuType.entries.associateWith { sku ->
            SkuSummary(
                sku = sku,
                totalCases = skuTotals[sku] ?: 0,
                newOpeningCount = skuNewCounts[sku] ?: 0,
                disCount = skuDisSets[sku]?.size ?: 0
            )
        }

        // Per-sales-rep breakdown (default sorted by Vol descending)
        val repGroups = orders.groupBy { it.nvBanHang.trim().ifEmpty { "Chưa gán NV" } }
        val repStats = repGroups.map { (repName, repOrders) ->
            aggregateRep(repName, repOrders, rules)
        }.sortedWith(
            compareByDescending<RepMonthlyStats> { it.totalPhysicalCases }
                .thenByDescending { it.uniqueDisCount }
                .thenByDescending { it.totalStrCases }
        )

        val dis3PlusCount = KpiCalculator.calculateDis3PlusCount(orders)

        return PeriodSummary(
            month = month,
            year = year,
            label = label,
            totalPhysicalCases = totalPhysical,
            totalStrCases = totalStr,
            uniqueDisCount = uniqueDisKeys.size,
            newPocCount = newPocKeys.size,
            orderCount = activeOrders.size,
            skuSummaries = skuSummaries,
            repStats = repStats,
            dis3PlusCount = dis3PlusCount
        )
    }

    private fun aggregateRep(
        repName: String,
        orders: List<SellOutOrderEntity>,
        rules: SkuConversionRules = SkuConversionRules.DEFAULT
    ): RepMonthlyStats {
        val uniqueDisKeys = mutableSetOf<String>()
        val newPocKeys = mutableSetOf<String>()

        var sumBud330 = 0
        var sumBud250 = 0
        var sumUltra330 = 0
        var sumCo250 = 0
        var sumBudZero = 0
        var sumUltra250 = 0

        val skuDisSets = SkuType.entries.associateWith { mutableSetOf<String>() }
        val skuNewCounts = SkuType.entries.associateWith { 0 }.toMutableMap()

        for (order in orders) {
            val disKey = computeDisKey(order.maKh, order.newPoc, order.diaChiNewPoc)
            if (physicalCases(order) > 0 && disKey != null) {
                uniqueDisKeys.add(disKey)
            }
            if (order.phanLoaiKh.equals("NEW", ignoreCase = true)) {
                newPocKeys.add(disKey ?: "STT_${order.stt}")
            }

            sumBud330 += order.bud330
            sumBud250 += order.bud250
            sumUltra330 += order.ultra330
            sumCo250 += order.co250
            sumBudZero += order.budZero
            sumUltra250 += order.ultra250

            for (sku in SkuType.entries) {
                if (skuQty(order, sku) > 0 && disKey != null) {
                    skuDisSets[sku]?.add(disKey)
                }
                if (isSkuNewOpening(order, sku)) {
                    skuNewCounts[sku] = (skuNewCounts[sku] ?: 0) + 1
                }
            }
        }

        val totalPhysical = sumBud330 + sumBud250 + sumUltra330 + sumCo250 + sumBudZero + sumUltra250
        val totalStr = calculateStr(
            bud330 = sumBud330,
            ultra330 = sumUltra330,
            budZero = sumBudZero,
            bud250 = sumBud250,
            ultra250 = sumUltra250,
            co250 = sumCo250,
            rules = rules
        )

        val skuTotals = mapOf(
            SkuType.BUD330 to sumBud330,
            SkuType.BUD250 to sumBud250,
            SkuType.ULTRA330 to sumUltra330,
            SkuType.CO250 to sumCo250,
            SkuType.BUD_ZERO to sumBudZero,
            SkuType.ULTRA250 to sumUltra250
        )

        val skuSummaries = SkuType.entries.associateWith { sku ->
            SkuSummary(
                sku = sku,
                totalCases = skuTotals[sku] ?: 0,
                newOpeningCount = skuNewCounts[sku] ?: 0,
                disCount = skuDisSets[sku]?.size ?: 0
            )
        }

        val dominantMaM1 = orders.asSequence()
            .map { AuthDefaults.normalizeCode(it.maM1) }
            .firstOrNull { AuthDefaults.isAbisfCode(it) }
            .orEmpty()
        val repDis3Plus = KpiCalculator.calculateDis3PlusCount(orders)

        return RepMonthlyStats(
            repName = repName,
            totalPhysicalCases = totalPhysical,
            totalStrCases = totalStr,
            uniqueDisCount = uniqueDisKeys.size,
            newPocCount = newPocKeys.size,
            orderCount = orders.count { physicalCases(it) > 0 },
            skuSummaries = skuSummaries,
            maM1 = dominantMaM1,
            dis3PlusCount = repDis3Plus
        )
    }

    fun recentThreeMonths(anchorMonth: Int, anchorYear: Int, includeAnchor: Boolean): List<Pair<Int, Int>> {
        val startOffset = if (includeAnchor) 0 else 1
        return (startOffset until startOffset + 3).map { offset ->
            shiftMonth(anchorMonth, anchorYear, -offset)
        }
    }

    fun shiftMonth(month: Int, year: Int, delta: Int): Pair<Int, Int> {
        val totalMonths = year * 12 + (month - 1) + delta
        val newYear = Math.floorDiv(totalMonths, 12)
        val newMonth = Math.floorMod(totalMonths, 12) + 1
        return newMonth to newYear
    }

    /**
     * Tổng hợp 5 chỉ số khung màu vàng của Tab Lịch sử theo đúng bộ lọc đang áp dụng:
     * 1) Tổng số đơn lọc
     * 2) Tổng số Mã KH (KH_<Mã KH>, hoặc POC_<New poc>_<Địa chỉ new poc> nếu Mã KH rỗng; bỏ qua nếu trống cả 2)
     * 3) Thùng tự nhiên (chỉ tính các SKU đang lọc nếu selectedSkus khác rỗng)
     * 4) Thùng tiêu chuẩn (chỉ tính các SKU đang lọc nếu selectedSkus khác rỗng, làm tròn 1 số thập phân)
     * 5) Tổng số New poc (New poc có dữ liệu hoặc Phân loại KH == NEW, khử trùng theo New poc + Địa chỉ new poc)
     */
    fun summarizeFilteredHistory(
        orders: List<SellOutOrderEntity>,
        selectedSkus: Set<SkuType> = emptySet(),
        rules: SkuConversionRules = SkuConversionRules.DEFAULT
    ): HistoryFilterSummary {
        val activeSkus = if (selectedSkus.isEmpty()) SkuType.entries else selectedSkus.toList()
        val uniqueCustomerKeys = mutableSetOf<String>()
        val newPocKeys = mutableSetOf<String>()

        var sumBud330 = 0
        var sumBud250 = 0
        var sumUltra330 = 0
        var sumCo250 = 0
        var sumBudZero = 0
        var sumUltra250 = 0

        for (order in orders) {
            val cleanMaKh = order.maKh.trim()
            val cleanPoc = order.newPoc.trim()
            val cleanPocAddr = order.diaChiNewPoc.trim()

            // 2) Tổng số Mã KH
            val customerKey = when {
                cleanMaKh.isNotEmpty() -> "KH_${cleanMaKh.uppercase(Locale.US)}"
                cleanPoc.isNotEmpty() -> "POC_${cleanPoc.lowercase(Locale.US)}_${cleanPocAddr.lowercase(Locale.US)}"
                else -> null
            }
            if (customerKey != null) {
                uniqueCustomerKeys.add(customerKey)
            }

            // 3 & 4) Scoped SKU volumes
            if (SkuType.BUD330 in activeSkus) sumBud330 += order.bud330
            if (SkuType.BUD250 in activeSkus) sumBud250 += order.bud250
            if (SkuType.ULTRA330 in activeSkus) sumUltra330 += order.ultra330
            if (SkuType.CO250 in activeSkus) sumCo250 += order.co250
            if (SkuType.BUD_ZERO in activeSkus) sumBudZero += order.budZero
            if (SkuType.ULTRA250 in activeSkus) sumUltra250 += order.ultra250

            // 5) Tổng số New poc
            val isNewPoc = cleanPoc.isNotEmpty() ||
                order.phanLoaiKh.trim().equals("NEW", ignoreCase = true)
            if (isNewPoc) {
                val pocKey = when {
                    cleanPoc.isNotEmpty() ->
                        "POC_${cleanPoc.lowercase(Locale.US)}_${cleanPocAddr.lowercase(Locale.US)}"
                    cleanMaKh.isNotEmpty() ->
                        "KH_${cleanMaKh.uppercase(Locale.US)}"
                    else ->
                        "STT_${order.stt}"
                }
                newPocKeys.add(pocKey)
            }
        }

        val totalPhysical = sumBud330 + sumBud250 + sumUltra330 + sumCo250 + sumBudZero + sumUltra250
        val totalStr = calculateStr(
            bud330 = sumBud330,
            ultra330 = sumUltra330,
            budZero = sumBudZero,
            bud250 = sumBud250,
            ultra250 = sumUltra250,
            co250 = sumCo250,
            rules = rules
        )

        return HistoryFilterSummary(
            filteredOrderCount = orders.size,
            uniqueCustomerCount = uniqueCustomerKeys.size,
            totalPhysicalCases = totalPhysical,
            totalStrCases = totalStr,
            newPocCount = newPocKeys.size
        )
    }
}
