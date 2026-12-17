package com.example

import com.example.data.local.LogoStorage
import com.example.data.local.MasterCustomerEntity
import com.example.data.local.MasterKhCsvParser
import com.example.data.local.SellOutOrderEntity
import com.example.data.remote.GoogleSheetsApiClient
import com.example.data.repository.SalesRepository
import com.example.domain.AuthDefaults
import com.example.domain.AuthScopeHelper
import com.example.domain.AuthSession
import com.example.domain.BusinessTypes
import com.example.domain.KpiCalculator
import com.example.domain.KpiConfigRecord
import com.example.domain.PasswordValidator
import com.example.domain.SalesCalculator
import com.example.domain.SkuConversionRules
import com.example.domain.SkuType
import com.example.domain.UserAuthRecord
import com.example.domain.UserRole
import com.example.ui.HistoryAdvancedFilter
import com.example.ui.HistoryTimeFilter
import com.example.ui.OrderFormState
import com.example.ui.SalesViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class SalesCalculatorTest {

    @Test
    fun `calculateStr converts 250ml by 0_76 and rounds to 1 decimal without locale multiplication bug`() {
        // 10 cases of 330ml (= 10.0) + 5 cases of 250ml (= 5 * 0.76 = 3.8) -> 13.8
        val str1 = SalesCalculator.calculateStr(
            bud330 = 6,
            ultra330 = 3,
            budZero = 1,
            bud250 = 2,
            ultra250 = 2,
            co250 = 1
        )
        assertEquals(13.8, str1, 0.001)

        // 0 cases of 330ml + 2 cases of 250ml (= 1.52) -> rounded 1.5
        val str2 = SalesCalculator.calculateStr(0, 0, 0, 1, 1, 0)
        assertEquals(1.5, str2, 0.001)

        // 0 cases of 330ml + 1 case of 250ml (= 0.76) -> rounded 0.8
        val str3 = SalesCalculator.calculateStr(0, 0, 0, 0, 0, 1)
        assertEquals(0.8, str3, 0.001)
    }

    @Test
    fun `computeDisKey follows KH_ and POC_ rules`() {
        assertEquals(
            "KH_P000035097",
            SalesCalculator.computeDisKey("P000035097", "New Shop", "123 ABC")
        )
        assertEquals(
            "POC_CH Minh Anh_120 Cau Giay",
            SalesCalculator.computeDisKey("", "CH Minh Anh", "120 Cau Giay")
        )
        assertNull(SalesCalculator.computeDisKey("", "", "120 Cau Giay"))
    }

    @Test
    fun `aggregateOrders computes physical cases, STR, DIS, and NEW POC accurately`() {
        val orders = listOf(
            SellOutOrderEntity(
                stt = 1,
                maM1 = "ABISF00662",
                tenM1 = "TRẦN ĐĂNG PHƯƠNG",
                maM2 = "ABISF00084",
                tenM2 = "HOÀNG VĂN SƠN",
                maKh = "P000035097",
                tenKh = "CH TH THẮNG NGA",
                diaChi = "123 Đường Chiến Thắng",
                tuyenBanHang = "Thứ 3",
                bud330 = 10,
                bud250 = 5,
                ultra330 = 0,
                co250 = 0,
                budZero = 0,
                ultra250 = 0,
                phanLoaiKh = "CŨ",
                nvBanHang = "TRẦN ĐĂNG PHƯƠNG",
                ngayBanHang = "2026-12-10",
                thang = 12,
                nam = 2026,
                newPoc = "",
                diaChiNewPoc = "",
                moMoiBud330 = false,
                moMoiBud250 = false,
                moMoiUltra330 = false,
                moMoiCo250 = false,
                moMoiBudZero = false,
                moMoiUltra250 = false
            ),
            SellOutOrderEntity(
                stt = 2,
                maM1 = "ABISF00662",
                tenM1 = "TRẦN ĐĂNG PHƯƠNG",
                maM2 = "ABISF00084",
                tenM2 = "HOÀNG VĂN SƠN",
                maKh = "P000035097", // same KH -> DIS should stay 1 for BUD330 & overall
                tenKh = "CH TH THẮNG NGA",
                diaChi = "123 Đường Chiến Thắng",
                tuyenBanHang = "Thứ 3",
                bud330 = 2,
                bud250 = 0,
                ultra330 = 4,
                co250 = 0,
                budZero = 0,
                ultra250 = 0,
                phanLoaiKh = "CŨ",
                nvBanHang = "TRẦN ĐĂNG PHƯƠNG",
                ngayBanHang = "2026-12-12",
                thang = 12,
                nam = 2026,
                newPoc = "",
                diaChiNewPoc = "",
                moMoiBud330 = false,
                moMoiBud250 = false,
                moMoiUltra330 = true,
                moMoiCo250 = false,
                moMoiBudZero = false,
                moMoiUltra250 = false
            ),
            SellOutOrderEntity(
                stt = 3,
                maM1 = "ABISF00650",
                tenM1 = "ĐỖ ĐÌNH BẢO",
                maM2 = "ABISF00084",
                tenM2 = "HOÀNG VĂN SƠN",
                maKh = "",
                tenKh = "BẢO NGOÀI MCP",
                diaChi = "Bắc Từ Liêm, Hà Nội",
                tuyenBanHang = "ALL DAY",
                bud330 = 0,
                bud250 = 0,
                ultra330 = 0,
                co250 = 10,
                budZero = 0,
                ultra250 = 0,
                phanLoaiKh = "NEW",
                nvBanHang = "ĐỖ ĐÌNH BẢO",
                ngayBanHang = "2026-12-14",
                thang = 12,
                nam = 2026,
                newPoc = "Tạp Hóa Hưng Thịnh",
                diaChiNewPoc = "22 Cổ Nhuế",
                moMoiBud330 = false,
                moMoiBud250 = false,
                moMoiUltra330 = false,
                moMoiCo250 = true,
                moMoiBudZero = false,
                moMoiUltra250 = false
            )
        )

        val summary = SalesCalculator.aggregateOrders(orders, 12, 2026)
        assertEquals(31, summary.totalPhysicalCases) // 15 + 6 + 10
        // 330ml total = 10+2+4 = 16; 250ml total = 5+10 = 15 -> 16 + 15*0.76 = 16 + 11.4 = 27.4
        assertEquals(27.4, summary.totalStrCases, 0.001)
        assertEquals(2, summary.uniqueDisCount) // KH_P000035097 and POC_Tạp Hóa Hưng Thịnh_22 Cổ Nhuế
        assertEquals(1, summary.newPocCount)
        assertEquals(1, summary.skuSummaries[SkuType.BUD330]?.disCount)
        assertEquals(12, summary.skuSummaries[SkuType.BUD330]?.totalCases)
        assertEquals(1, summary.skuSummaries[SkuType.ULTRA330]?.newOpeningCount)
        assertEquals(1, summary.skuSummaries[SkuType.CO250]?.newOpeningCount)
    }

    @Test
    fun `csv parser handles quoted addresses and normalizes rep casing`() {
        val sampleCsv = """
            Mã M1,Tên M1,Mã M2,Tên M2,Mã KH,Tên KH,Địa Chỉ,Phân loại KH,Tên Loại Hình KD,Tuyến bán hàng
            ABISF00650,Đỗ Đình Bảo,ABISF00084,HOÀNG VĂN SƠN,P000035373,CH BÁCH HOÁ,"Số 51, Xuân Đỉnh, Hà Nội",,REGULAR TT,Thứ 2
            ABISF00139,LÊ VĂN LÂM,ABISF00084,HOÀNG VĂN SƠN,,LÂM NGOÀI MCP,"Gia Lâm, Hà Nội",,,ALL DAY
        """.trimIndent()

        val parsed = MasterKhCsvParser.parse(ByteArrayInputStream(sampleCsv.toByteArray()))
        assertEquals(2, parsed.size)
        assertEquals("ĐỖ ĐÌNH BẢO", parsed[0].tenM1)
        assertEquals("Số 51, Xuân Đỉnh, Hà Nội", parsed[0].diaChi)
        assertEquals(BusinessTypes.REGULAR_TT, parsed[0].tenLoaiHinhKd)
        assertEquals("", parsed[1].maKh)
        assertEquals("ALL DAY", parsed[1].tuyenBanHang)
    }

    @Test
    fun `business type lookup and recentThreeMonths work across year boundary`() {
        val customers = listOf(
            MasterCustomerEntity(
                id = 1,
                maM1 = "M1",
                tenM1 = "REP A",
                maM2 = "M2",
                tenM2 = "SƠN",
                maKh = "KH01",
                tenKh = "Shop A",
                diaChi = "Addr A",
                phanLoaiKh = "CŨ",
                tenLoaiHinhKd = BusinessTypes.SEMI_RETAILER,
                tuyenBanHang = "T2"
            ),
            MasterCustomerEntity(
                id = 2,
                maM1 = "M1",
                tenM1 = "REP A",
                maM2 = "M2",
                tenM2 = "SƠN",
                maKh = "KH02",
                tenKh = "Shop B",
                diaChi = "Addr B",
                phanLoaiKh = "CŨ",
                tenLoaiHinhKd = BusinessTypes.LOCAL_MINIMART,
                tuyenBanHang = "T3"
            )
        )
        val lookup = SalesCalculator.buildBusinessTypeLookup(customers)
        assertEquals(BusinessTypes.SEMI_RETAILER, lookup["KH01"])
        assertEquals(BusinessTypes.LOCAL_MINIMART, lookup["KH02"])

        val previousThree = SalesCalculator.recentThreeMonths(anchorMonth = 2, anchorYear = 2026, includeAnchor = false)
        assertEquals(listOf(1 to 2026, 12 to 2025, 11 to 2025), previousThree)
    }

    @Test
    fun `exportSellOutHistoryCsv writes exact 29 columns and parses both 29 and 28 cols`() {
        val order = SellOutOrderEntity(
            stt = 5,
            maM1 = "ABISF00662",
            tenM1 = "TRẦN ĐĂNG PHƯƠNG",
            maM2 = "ABISF00084",
            tenM2 = "HOÀNG VĂN SƠN",
            maKh = "P000035097",
            tenKh = "CH TH THẮNG NGA",
            diaChi = "Số 10, Hà Nội",
            tuyenBanHang = "Thứ 3",
            bud330 = 3,
            bud250 = 2,
            ultra330 = 1,
            co250 = 0,
            budZero = 4,
            ultra250 = 5,
            phanLoaiKh = "GOLD TT",
            tenLoaiHinhKd = BusinessTypes.REGULAR_TT,
            nvBanHang = "TRẦN ĐĂNG PHƯƠNG",
            ngayBanHang = "2026-12-14",
            thang = 12,
            nam = 2026,
            newPoc = "",
            diaChiNewPoc = "",
            moMoiBud330 = true,
            moMoiBud250 = false,
            moMoiUltra330 = false,
            moMoiCo250 = false,
            moMoiBudZero = false,
            moMoiUltra250 = false
        )
        val csvText = SalesRepository.formatSellOutHistoryCsv(listOf(order))
        val csv = csvText.trim().lines()
        assertEquals(2, csv.size)
        val headers = csv[0].split(",")
        assertEquals(29, headers.size)
        assertEquals("STT", headers[0])
        assertEquals("Phân loại KH", headers[15])
        assertEquals("Tên Loại hình KD", headers[16])
        assertEquals("NV bán hàng", headers[17])
        assertEquals("Mở mới ULTRA250", headers[28])
        assertEquals(true, csv[1].contains("14/12/2026"))
        assertEquals(true, csv[1].contains("\"Số 10, Hà Nội\""))
        assertEquals(true, csv[1].contains("GOLD TT,${BusinessTypes.REGULAR_TT},TRẦN ĐĂNG PHƯƠNG"))
        // Verify unentered SKU (co250=0) and unchecked Mở mới flags emit "" instead of 0
        assertEquals(true, csv[1].contains(",3,2,1,,4,5,"))
        assertEquals(true, csv[1].endsWith(",1,,,,,"))

        // Round-trip 29-column parse with blank "" SKU & Mở mới cells
        val reparsed = SalesRepository.parseSellOutHistoryCsv(csvText)
        assertEquals(1, reparsed.size)
        assertEquals("GOLD TT", reparsed[0].phanLoaiKh)
        assertEquals(BusinessTypes.REGULAR_TT, reparsed[0].tenLoaiHinhKd)
        assertEquals("TRẦN ĐĂNG PHƯƠNG", reparsed[0].nvBanHang)
        assertEquals("2026-12-14", reparsed[0].ngayBanHang)
        assertEquals(0, reparsed[0].co250)
        assertEquals(true, reparsed[0].moMoiBud330)
        assertEquals(false, reparsed[0].moMoiBud250)

        // Legacy 28-column CSV parse backwards compatibility
        val legacy28 = """
            STT,Mã M1,Tên M1,Mã M2,Tên M2,Mã KH,Tên KH,Địa Chỉ,Tuyến bán hàng,BUD330,BUD250,ULTRA330,CO250,BUD ZERO 0.0,ULTRA250,Phân loại KH,NV bán hàng,Ngày bán hàng,Tháng,Năm,New poc,Địa chỉ new poc,Mở mới BUD330,Mở mới BUD250,Mở mới ULTRA330,Mở mới CO250,Mở mới BUD ZERO 0.0,Mở mới ULTRA250
            9,M1,REP A,M2,SƠN,KH01,Shop A,Addr A,T2,1,0,0,0,0,0,BASE TT,REP A,01/12/2026,12,2026,,,1,0,0,0,0,0
        """.trimIndent()
        val parsedLegacy = SalesRepository.parseSellOutHistoryCsv(legacy28)
        assertEquals(1, parsedLegacy.size)
        assertEquals("BASE TT", parsedLegacy[0].phanLoaiKh)
        assertEquals("", parsedLegacy[0].tenLoaiHinhKd)
        assertEquals("REP A", parsedLegacy[0].nvBanHang)
    }

    @Test
    fun `isOutsideMcp and resolveFixedMcpClassification never mix Phan loai KH with Ten Loai hinh KD`() {
        val outside = MasterCustomerEntity(
            id = 1,
            maM1 = "ABISF00650",
            tenM1 = "ĐỖ ĐÌNH BẢO",
            maM2 = "ABISF00084",
            tenM2 = "HOÀNG VĂN SƠN",
            maKh = "",
            tenKh = "BẢO NGOÀI MCP",
            diaChi = "Hà Nội",
            phanLoaiKh = "",
            tenLoaiHinhKd = "",
            tuyenBanHang = "ALL DAY"
        )
        val inMcpWithPhanLoai = MasterCustomerEntity(
            id = 2,
            maM1 = "ABISF00650",
            tenM1 = "ĐỖ ĐÌNH BẢO",
            maM2 = "ABISF00084",
            tenM2 = "HOÀNG VĂN SƠN",
            maKh = "P00001",
            tenKh = "CH A",
            diaChi = "Hà Nội",
            phanLoaiKh = "GOLD TT",
            tenLoaiHinhKd = BusinessTypes.REGULAR_TT,
            tuyenBanHang = "Thứ 2"
        )
        val inMcpBlankPhanLoai = inMcpWithPhanLoai.copy(
            id = 3,
            phanLoaiKh = "",
            tenLoaiHinhKd = BusinessTypes.SEMI_RETAILER
        )

        assertEquals(true, SalesCalculator.isOutsideMcp(outside))
        assertEquals(false, SalesCalculator.isOutsideMcp(inMcpWithPhanLoai))
        assertEquals("GOLD TT", SalesCalculator.resolveFixedMcpClassification(inMcpWithPhanLoai))
        // Must NOT fall back to tenLoaiHinhKd (SEMI-RETAILER)
        assertEquals("CŨ", SalesCalculator.resolveFixedMcpClassification(inMcpBlankPhanLoai))
    }

    @Test
    fun `resolveOrderBusinessType prefers stored tenLoaiHinhKd then falls back to Master_KH`() {
        val lookup = mapOf("KH01" to BusinessTypes.LOCAL_MINIMART)
        val orderWithSavedType = SellOutOrderEntity(
            stt = 1, maM1 = "M1", tenM1 = "REP", maM2 = "M2", tenM2 = "SƠN",
            maKh = "KH01", tenKh = "Shop", diaChi = "HN", tuyenBanHang = "T2",
            bud330 = 1, bud250 = 0, ultra330 = 0, co250 = 0, budZero = 0, ultra250 = 0,
            phanLoaiKh = "BASE TT", tenLoaiHinhKd = BusinessTypes.REGULAR_TT,
            nvBanHang = "REP", ngayBanHang = "2026-12-14", thang = 12, nam = 2026,
            newPoc = "", diaChiNewPoc = "",
            moMoiBud330 = false, moMoiBud250 = false, moMoiUltra330 = false,
            moMoiCo250 = false, moMoiBudZero = false, moMoiUltra250 = false
        )
        val legacyOrderWithoutSavedType = orderWithSavedType.copy(stt = 2, tenLoaiHinhKd = "")

        assertEquals(
            BusinessTypes.REGULAR_TT,
            SalesCalculator.resolveOrderBusinessType(orderWithSavedType, lookup)
        )
        assertEquals(
            BusinessTypes.LOCAL_MINIMART,
            SalesCalculator.resolveOrderBusinessType(legacyOrderWithoutSavedType, lookup)
        )
    }

    @Test
    fun `logo admin pin, jpeg quality schedule, and full SKU labels match specifications`() {
        assertEquals(true, LogoStorage.verifyPassword("3979"))
        assertEquals(false, LogoStorage.verifyPassword("1234"))
        assertEquals(listOf(80, 65, 50), LogoStorage.JPEG_COMPRESSION_QUALITIES)
        assertEquals(256, LogoStorage.TARGET_LOGO_SIZE_PX)
        assertEquals(35_000, LogoStorage.MAX_DATA_URL_BYTES)
        assertEquals("BUD ZERO 0.0", SkuType.BUD_ZERO.label)
        assertEquals("BUD ZERO 0.0", SkuType.BUD_ZERO.shortLabel)
        assertEquals("CORONA 250", SkuType.CO250.label)
    }

    @Test
    fun `SkuConversionRules applies custom factors and defaults to 1_0 and 0_76`() {
        assertEquals(SkuType.BUD_ZERO, SkuType.fromCodeOrNull("BUD ZERO 0.0"))
        assertEquals(SkuType.CO250, SkuType.fromCodeOrNull("CORONA 250"))
        assertEquals(1.0, SkuConversionRules.DEFAULT.group330Factor, 0.001)
        assertEquals(0.76, SkuConversionRules.DEFAULT.group250Factor, 0.001)

        val customRules = SkuConversionRules(
            mapOf(
                SkuType.BUD330 to 1.0,
                SkuType.ULTRA330 to 1.0,
                SkuType.BUD_ZERO to 1.0,
                SkuType.BUD250 to 0.80,
                SkuType.ULTRA250 to 0.80,
                SkuType.CO250 to 0.80
            )
        )
        val customStr = SalesCalculator.calculateStr(
            bud330 = 5,
            ultra330 = 0,
            budZero = 0,
            bud250 = 5,
            ultra250 = 0,
            co250 = 0,
            rules = customRules
        )
        assertEquals(9.0, customStr, 0.001)
    }

    @Test
    fun `normalizeSheetDateToIso handles Apps Script UTC timestamps and ddMMyyyy dates`() {
        assertEquals(
            "2026-04-15",
            GoogleSheetsApiClient.normalizeSheetDateToIso("2026-04-14T17:00:00.000Z")
        )
        assertEquals(
            "2026-12-14",
            GoogleSheetsApiClient.normalizeSheetDateToIso("14/12/2026")
        )
        assertEquals(
            "2026-05-01",
            GoogleSheetsApiClient.normalizeSheetDateToIso("2026-5-1")
        )
        assertEquals(5, GoogleSheetsApiClient.skuPayloadValue(5))
        assertEquals("", GoogleSheetsApiClient.skuPayloadValue(0))
        assertEquals("", GoogleSheetsApiClient.skuPayloadValue(-1))
        assertEquals(1, GoogleSheetsApiClient.newOpeningPayloadValue(true))
        assertEquals("", GoogleSheetsApiClient.newOpeningPayloadValue(false))
    }

    @Test
    fun `filterHistoryOrders supports multi-select and summarizeFilteredHistory computes all 5 metrics accurately`() {
        val baseOrder = SellOutOrderEntity(
            stt = 1,
            maM1 = "M1",
            tenM1 = "LÊ VĂN LÂM",
            maM2 = "M2",
            tenM2 = "SƠN",
            maKh = "KH01",
            tenKh = "Shop Alpha",
            diaChi = "HN",
            tuyenBanHang = "T2",
            bud330 = 5,
            bud250 = 10, // should be excluded when filtering ONLY BUD330
            ultra330 = 0,
            co250 = 0,
            budZero = 0,
            ultra250 = 0,
            phanLoaiKh = "BASE TT",
            tenLoaiHinhKd = BusinessTypes.REGULAR_TT,
            nvBanHang = "LÊ VĂN LÂM",
            ngayBanHang = "2026-11-15",
            thang = 11,
            nam = 2026,
            newPoc = "",
            diaChiNewPoc = "",
            moMoiBud330 = false,
            moMoiBud250 = false,
            moMoiUltra330 = false,
            moMoiCo250 = false,
            moMoiBudZero = false,
            moMoiUltra250 = false
        )
        val orders = listOf(
            // STT 1: KH01, Nov 2026
            baseOrder,
            // STT 2: KH02, Dec 2026, ULTRA330=4, GOLD TT
            baseOrder.copy(
                stt = 2,
                maKh = "KH02",
                tenKh = "Shop Beta",
                bud330 = 0,
                bud250 = 0,
                ultra330 = 4,
                phanLoaiKh = "GOLD TT",
                tenLoaiHinhKd = BusinessTypes.LOCAL_MINIMART,
                nvBanHang = "ĐỖ ĐÌNH BẢO",
                ngayBanHang = "2026-12-05",
                thang = 12,
                nam = 2026
            ),
            // STT 3: New POC "Quan A" (empty Ma KH) - first order
            baseOrder.copy(
                stt = 3,
                maKh = "",
                tenKh = "LÂM NGOÀI MCP",
                bud330 = 3,
                bud250 = 10,
                ultra330 = 2,
                phanLoaiKh = "NEW",
                tenLoaiHinhKd = BusinessTypes.SEMI_RETAILER,
                nvBanHang = "LÊ VĂN LÂM",
                ngayBanHang = "2026-12-10",
                thang = 12,
                nam = 2026,
                newPoc = "Quan A",
                diaChiNewPoc = "10 Cau Giay"
            ),
            // STT 4: Same New POC "Quan A" -> should NOT increment Ma KH or New poc count twice!
            baseOrder.copy(
                stt = 4,
                maKh = "",
                tenKh = "LÂM NGOÀI MCP",
                bud330 = 1,
                bud250 = 0,
                ultra330 = 0,
                phanLoaiKh = "NEW",
                tenLoaiHinhKd = BusinessTypes.SEMI_RETAILER,
                nvBanHang = "LÊ VĂN LÂM",
                ngayBanHang = "2026-12-11",
                thang = 12,
                nam = 2026,
                newPoc = "Quan A",
                diaChiNewPoc = "10 Cau Giay"
            ),
            // STT 5: Unidentified retail customer (blank maKh + blank newPoc) -> ignored in Ma KH
            baseOrder.copy(
                stt = 5,
                maKh = "",
                tenKh = "LÂM NGOÀI MCP",
                bud330 = 2,
                bud250 = 0,
                ultra330 = 0,
                phanLoaiKh = "KHÁCH LẺ",
                tenLoaiHinhKd = BusinessTypes.REGULAR_TT,
                nvBanHang = "LÊ VĂN LÂM",
                ngayBanHang = "2026-12-12",
                thang = 12,
                nam = 2026,
                newPoc = "",
                diaChiNewPoc = ""
            )
        )

        // 1) Custom date range overrides CURRENT_MONTH
        val byDate = SalesViewModel.filterHistoryOrders(
            orders = orders,
            timeFilter = HistoryTimeFilter.CURRENT_MONTH,
            searchQuery = "",
            advanced = HistoryAdvancedFilter(fromDateIso = "2026-11-01", toDateIso = "2026-11-30"),
            businessLookup = emptyMap(),
            currentMonth = 12,
            currentYear = 2026
        )
        assertEquals(listOf(1), byDate.map { it.stt })

        // 2) Multi-select: (BUD330 OR ULTRA330) + (GOLD TT OR NEW) + (LOCAL_MINIMART OR SEMI_RETAILER)
        val advMulti = HistoryAdvancedFilter(
            selectedSkus = setOf(SkuType.BUD330, SkuType.ULTRA330),
            selectedClassifications = setOf("GOLD TT", "NEW"),
            selectedBusinessTypes = setOf(BusinessTypes.LOCAL_MINIMART, BusinessTypes.SEMI_RETAILER)
        )
        assertEquals(3, advMulti.activeCount)
        val byMulti = SalesViewModel.filterHistoryOrders(
            orders = orders,
            timeFilter = HistoryTimeFilter.ALL,
            searchQuery = "",
            advanced = advMulti,
            businessLookup = emptyMap(),
            currentMonth = 12,
            currentYear = 2026
        )
        assertEquals(listOf(2, 3, 4), byMulti.map { it.stt })

        // Verify scoped SKU summary on [2, 3, 4]:
        // STT 2: ULTRA330=4; STT 3: BUD330=3 + ULTRA330=2 (bud250=10 EXCLUDED!); STT 4: BUD330=1
        // Total phys = 4 + 3 + 2 + 1 = 10; STR = 10.0; Unique Ma KH = 2 (KH_KH02, POC_quan a_10 cau giay); New poc = 1
        val scopedSummary = SalesCalculator.summarizeFilteredHistory(
            orders = byMulti,
            selectedSkus = advMulti.selectedSkus
        )
        assertEquals(3, scopedSummary.filteredOrderCount)
        assertEquals(2, scopedSummary.uniqueCustomerCount)
        assertEquals(10, scopedSummary.totalPhysicalCases)
        assertEquals(10.0, scopedSummary.totalStrCases, 0.001)
        assertEquals(1, scopedSummary.newPocCount)

        // 3) Full CURRENT_MONTH summary without SKU filter (orders 2, 3, 4, 5):
        // Ma KH = KH02 + Quan A = 2 (STT 5 retail ignored); Phys = 4 + (3+10+2) + 1 + 2 = 22
        // STR = 4*1.0 + (3+2+1+2)*1.0 + 10*0.76 = 12 + 7.6 = 19.6; New poc = 1
        val currentMonthOrders = SalesViewModel.filterHistoryOrders(
            orders = orders,
            timeFilter = HistoryTimeFilter.CURRENT_MONTH,
            searchQuery = "",
            advanced = HistoryAdvancedFilter(),
            businessLookup = emptyMap(),
            currentMonth = 12,
            currentYear = 2026
        )
        assertEquals(listOf(2, 3, 4, 5), currentMonthOrders.map { it.stt })
        val fullSummary = SalesCalculator.summarizeFilteredHistory(orders = currentMonthOrders)
        assertEquals(4, fullSummary.filteredOrderCount)
        assertEquals(2, fullSummary.uniqueCustomerCount)
        assertEquals(22, fullSummary.totalPhysicalCases)
        assertEquals(19.6, fullSummary.totalStrCases, 0.001)
        assertEquals(1, fullSummary.newPocCount)
    }

    @Test
    fun `PasswordValidator enforces 8 chars, uppercase, lowercase, digit, and special char`() {
        assertEquals("1!zxcvbnml", AuthDefaults.DEFAULT_PASSWORD)
        // Default password lacks uppercase
        val defaultCheck = PasswordValidator.validate(AuthDefaults.DEFAULT_PASSWORD)
        assertFalse(defaultCheck.isValid)
        assertTrue(defaultCheck.hasMinLength)
        assertFalse(defaultCheck.hasUppercase)
        assertTrue(defaultCheck.hasLowercase)
        assertTrue(defaultCheck.hasDigit)
        assertTrue(defaultCheck.hasSpecialChar)

        assertFalse(PasswordValidator.validate("Ab1!xyz").isValid) // 7 chars
        assertFalse(PasswordValidator.validate("abcdefgh1!").isValid) // no upper
        assertFalse(PasswordValidator.validate("ABCDEFGH1!").isValid) // no lower
        assertFalse(PasswordValidator.validate("Abcdefgh!").isValid) // no digit
        assertFalse(PasswordValidator.validate("Abcdefg12").isValid) // no special
        assertTrue(PasswordValidator.validate("SonSales@2026").isValid)
    }

    @Test
    fun `AuthScopeHelper extracts ABISF accounts and enforces M1, M2, M3, and Admin scoping`() {
        val customers = listOf(
            MasterCustomerEntity(
                id = 1,
                maM1 = "abisf00650",
                tenM1 = "ĐỖ ĐÌNH BẢO",
                maM2 = "ABISF00084",
                tenM2 = "HOÀNG VĂN SƠN",
                maKh = "KH01",
                tenKh = "Shop 1",
                diaChi = "HN",
                phanLoaiKh = "GOLD TT",
                tenLoaiHinhKd = BusinessTypes.REGULAR_TT,
                tuyenBanHang = "T2",
                maM3 = "ABISF00900",
                tenM3 = "NGUYỄN QUẢN LÝ M3"
            ),
            MasterCustomerEntity(
                id = 2,
                maM1 = "ABISF00662",
                tenM1 = "TRẦN ĐĂNG PHƯƠNG",
                maM2 = "ABISF00500",
                tenM2 = "TRƯỞNG NHÓM M2",
                maKh = "KH02",
                tenKh = "Shop 2",
                diaChi = "HN",
                phanLoaiKh = "BASE TT",
                tenLoaiHinhKd = BusinessTypes.REGULAR_TT,
                tuyenBanHang = "T3",
                maM3 = "ABISF00900",
                tenM3 = "NGUYỄN QUẢN LÝ M3"
            ),
            MasterCustomerEntity(
                id = 3,
                maM1 = "ABISF00777",
                tenM1 = "LÊ VĂN C",
                maM2 = "ABISF00501",
                tenM2 = "M2 KHÁC",
                maKh = "KH03",
                tenKh = "Shop 3",
                diaChi = "HP",
                phanLoaiKh = "SEMI",
                tenLoaiHinhKd = BusinessTypes.SEMI_RETAILER,
                tuyenBanHang = "T4",
                maM3 = "ABISF00901",
                tenM3 = "M3 KHÁC"
            )
        )

        val dir = AuthScopeHelper.buildAccountDirectory(
            customers = customers,
            orders = emptyList(),
            remoteAuthRecords = listOf(UserAuthRecord("ABISF00084", "Secret@1"))
        )

        assertEquals(UserRole.ADMIN, dir["ABISF00084"]?.role)
        assertEquals(UserRole.M3, dir["ABISF00900"]?.role)
        assertEquals(UserRole.M2, dir["ABISF00500"]?.role)
        assertEquals(UserRole.M1, dir["ABISF00650"]?.role)
        assertEquals("ĐỖ ĐÌNH BẢO", dir["ABISF00650"]?.displayName)

        // Admin sees all 3
        val adminScope = AuthScopeHelper.filterCustomersForSession(
            customers,
            AuthSession("ABISF00084", "HOÀNG VĂN SƠN", UserRole.ADMIN, false, true)
        )
        assertEquals(listOf("KH01", "KH02", "KH03"), adminScope.map { it.maKh })

        // M3 (ABISF00900) sees KH01 + KH02
        val m3Scope = AuthScopeHelper.filterCustomersForSession(
            customers,
            AuthSession("ABISF00900", "NGUYỄN QUẢN LÝ M3", UserRole.M3, true, false)
        )
        assertEquals(listOf("KH01", "KH02"), m3Scope.map { it.maKh })

        // M2 (ABISF00500) sees KH02 only
        val m2Scope = AuthScopeHelper.filterCustomersForSession(
            customers,
            AuthSession("ABISF00500", "TRƯỞNG NHÓM M2", UserRole.M2, true, false)
        )
        assertEquals(listOf("KH02"), m2Scope.map { it.maKh })

        // M1 (ABISF00650) sees KH01 only
        val m1Scope = AuthScopeHelper.filterCustomersForSession(
            customers,
            AuthSession("ABISF00650", "ĐỖ ĐÌNH BẢO", UserRole.M1, true, false)
        )
        assertEquals(listOf("KH01"), m1Scope.map { it.maKh })
    }

    @Test
    fun `validateOrderForm strictly blocks Mo moi SKU when SKU quantity is zero or empty`() {
        val baseForm = OrderFormState(
            nvBanHang = "ĐỖ ĐÌNH BẢO",
            phanLoaiKh = "BASE TT",
            bud330Text = "5",
            bud250Text = "",
            moMoiBud250 = true
        )
        assertEquals(
            "SKU BUD 250 chưa nhập số lượng bán nên không thể tích Mở mới",
            SalesViewModel.validateOrderForm(baseForm)
        )

        val newPocWithoutNewSku = OrderFormState(
            nvBanHang = "ĐỖ ĐÌNH BẢO",
            phanLoaiKh = "NEW",
            newPoc = "Tạp hóa mới",
            diaChiNewPoc = "100 Xuân Đỉnh",
            bud330Text = "3",
            moMoiBud330 = false
        )
        assertEquals(
            "Chọn mở mới ít nhất 1 SKU.",
            SalesViewModel.validateOrderForm(newPocWithoutNewSku)
        )

        val validNewPoc = newPocWithoutNewSku.copy(moMoiBud330 = true)
        assertNull(SalesViewModel.validateOrderForm(validNewPoc))
    }

    @Test
    fun `computeMonthWeekRanges merges 1-2 odd start days into W1 and absorbs end-month days into W4`() {
        // Aug 2026 starts on Saturday (Aug 1 = Sat, Aug 2 = Sun -> 2 odd days -> merge into next week -> W1 ends Aug 9)
        val aug2026 = KpiCalculator.computeMonthWeekRanges(month = 8, year = 2026)
        assertEquals(4, aug2026.size)
        assertEquals(1 to 9, aug2026[0].startDay to aug2026[0].endDay)
        assertEquals(10 to 16, aug2026[1].startDay to aug2026[1].endDay)
        assertEquals(17 to 23, aug2026[2].startDay to aug2026[2].endDay)
        assertEquals(24 to 31, aug2026[3].startDay to aug2026[3].endDay)

        // Nov 2026 starts on Sunday (Nov 1 = Sun -> 1 odd day -> merge into next week -> W1 ends Nov 8)
        val nov2026 = KpiCalculator.computeMonthWeekRanges(month = 11, year = 2026)
        assertEquals(1 to 8, nov2026[0].startDay to nov2026[0].endDay)
        assertEquals(9 to 15, nov2026[1].startDay to nov2026[1].endDay)
        assertEquals(16 to 22, nov2026[2].startDay to nov2026[2].endDay)
        assertEquals(23 to 30, nov2026[3].startDay to nov2026[3].endDay)

        // Dec 2026 starts on Tuesday (Dec 1..Dec 6 = 6 days -> W1 ends Dec 6; W4 absorbs 21..31)
        val dec2026 = KpiCalculator.computeMonthWeekRanges(month = 12, year = 2026)
        assertEquals(1 to 6, dec2026[0].startDay to dec2026[0].endDay)
        assertEquals(7 to 13, dec2026[1].startDay to dec2026[1].endDay)
        assertEquals(14 to 20, dec2026[2].startDay to dec2026[2].endDay)
        assertEquals(21 to 31, dec2026[3].startDay to dec2026[3].endDay)

        // Oct 2026 starts on Thursday (firstSunday = 4 < 5 -> w1End = 4 + 7 = 11; 01-11, 12-18, 19-25, 26-31)
        val oct2026 = KpiCalculator.computeMonthWeekRanges(month = 10, year = 2026)
        assertEquals(1 to 11, oct2026[0].startDay to oct2026[0].endDay)
        assertEquals(12 to 18, oct2026[1].startDay to oct2026[1].endDay)
        assertEquals(19 to 25, oct2026[2].startDay to oct2026[2].endDay)
        assertEquals(26 to 31, oct2026[3].startDay to oct2026[3].endDay)

        // Jan 2027 starts on Friday (firstSunday = 3 < 5 -> w1End = 3 + 7 = 10; 01-10, 11-17, 18-24, 25-31)
        val jan2027 = KpiCalculator.computeMonthWeekRanges(month = 1, year = 2027)
        assertEquals(1 to 10, jan2027[0].startDay to jan2027[0].endDay)
        assertEquals(11 to 17, jan2027[1].startDay to jan2027[1].endDay)
        assertEquals(18 to 24, jan2027[2].startDay to jan2027[2].endDay)
        assertEquals(25 to 31, jan2027[3].startDay to jan2027[3].endDay)
    }

    @Test
    fun `calculateDis3PlusCount sums cumulative monthly physical cases per Ma KH and excludes retail`() {
        val base = SellOutOrderEntity(
            stt = 1, maM1 = "ABISF00650", tenM1 = "ĐỖ ĐÌNH BẢO",
            maM2 = "ABISF00084", tenM2 = "HOÀNG VĂN SƠN",
            maKh = "KH001", tenKh = "CH A", diaChi = "HN", tuyenBanHang = "T2",
            bud330 = 0, bud250 = 1, ultra330 = 0, co250 = 0, budZero = 0, ultra250 = 0,
            phanLoaiKh = "GOLD TT", tenLoaiHinhKd = BusinessTypes.REGULAR_TT,
            nvBanHang = "ĐỖ ĐÌNH BẢO", ngayBanHang = "2026-12-02", thang = 12, nam = 2026,
            newPoc = "", diaChiNewPoc = "",
            moMoiBud330 = false, moMoiBud250 = false, moMoiUltra330 = false,
            moMoiCo250 = false, moMoiBudZero = false, moMoiUltra250 = false
        )
        val orders = listOf(
            // KH001: 3 orders of 1 case 250ml = 3 physical cases total -> counts as 1 DIS 3+
            base,
            base.copy(stt = 2, ngayBanHang = "2026-12-08", bud250 = 0, ultra250 = 1),
            base.copy(stt = 3, ngayBanHang = "2026-12-15", bud250 = 0, co250 = 1),
            // KH002: 2 cases total -> NOT DIS 3+
            base.copy(stt = 4, maKh = "KH002", bud330 = 2, bud250 = 0),
            // Retail / no Ma KH with 10 cases -> EXCLUDED from DIS 3+
            base.copy(stt = 5, maKh = "", phanLoaiKh = "KHÁCH LẺ", bud330 = 10, bud250 = 0),
            // New POC without Ma KH with 5 cases -> EXCLUDED from DIS 3+ because no Ma KH
            base.copy(stt = 6, maKh = "", phanLoaiKh = "NEW", newPoc = "Shop Moi", bud330 = 5, bud250 = 0)
        )

        assertEquals(1, KpiCalculator.calculateDis3PlusCount(orders))
    }

    @Test
    fun `buildMonthlyKpiSnapshot computes weekly ACT LE Gap, cumulative Gap, and M1 vs Admin scoping`() {
        assertEquals(202612, KpiCalculator.parseYyyymm("202612"))
        assertEquals(202612, KpiCalculator.parseYyyymm("12/2026"))
        assertEquals(202612, KpiCalculator.parseYyyymm("", fallbackMonth = 12, fallbackYear = 2026))

        val customers = listOf(
            MasterCustomerEntity(
                id = 1, maM1 = "ABISF00650", tenM1 = "ĐỖ ĐÌNH BẢO",
                maM2 = "ABISF00084", tenM2 = "HOÀNG VĂN SƠN",
                maKh = "KH01", tenKh = "CH 1", diaChi = "HN",
                phanLoaiKh = "GOLD TT", tenLoaiHinhKd = BusinessTypes.REGULAR_TT, tuyenBanHang = "T2"
            ),
            MasterCustomerEntity(
                id = 2, maM1 = "ABISF00139", tenM1 = "LÊ VĂN LÂM",
                maM2 = "ABISF00084", tenM2 = "HOÀNG VĂN SƠN",
                maKh = "KH02", tenKh = "CH 2", diaChi = "HN",
                phanLoaiKh = "BASE TT", tenLoaiHinhKd = BusinessTypes.REGULAR_TT, tuyenBanHang = "T3"
            )
        )

        val kpis = listOf(
            KpiConfigRecord(
                yyyymm = 202612,
                maM1 = "ABISF00650",
                tenM1 = "ĐỖ ĐÌNH BẢO",
                targetVol = 100,
                targetDis = 20,
                w1Vol = 25, w2Vol = 25, w3Vol = 25, w4Vol = 25,
                w1Dis = 5, w2Dis = 5, w3Dis = 5, w4Dis = 5
            ),
            KpiConfigRecord(
                yyyymm = 202612,
                maM1 = "ABISF00139",
                tenM1 = "LÊ VĂN LÂM",
                targetVol = 200,
                targetDis = 40,
                w1Vol = 50, w2Vol = 50, w3Vol = 50, w4Vol = 50,
                w1Dis = 10, w2Dis = 10, w3Dis = 10, w4Dis = 10
            ),
            // Different month should be ignored
            KpiConfigRecord(yyyymm = 202611, maM1 = "ABISF00650", targetVol = 999)
        )

        val baoOrders = listOf(
            SellOutOrderEntity(
                stt = 1, maM1 = "ABISF00650", tenM1 = "ĐỖ ĐÌNH BẢO",
                maM2 = "ABISF00084", tenM2 = "HOÀNG VĂN SƠN",
                maKh = "KH01", tenKh = "CH 1", diaChi = "HN", tuyenBanHang = "T2",
                bud330 = 30, bud250 = 0, ultra330 = 0, co250 = 0, budZero = 0, ultra250 = 0,
                phanLoaiKh = "GOLD TT", tenLoaiHinhKd = BusinessTypes.REGULAR_TT,
                nvBanHang = "ĐỖ ĐÌNH BẢO", ngayBanHang = "2026-12-03", thang = 12, nam = 2026,
                newPoc = "", diaChiNewPoc = "",
                moMoiBud330 = false, moMoiBud250 = false, moMoiUltra330 = false,
                moMoiCo250 = false, moMoiBudZero = false, moMoiUltra250 = false
            ),
            SellOutOrderEntity(
                stt = 2, maM1 = "ABISF00650", tenM1 = "ĐỖ ĐÌNH BẢO",
                maM2 = "ABISF00084", tenM2 = "HOÀNG VĂN SƠN",
                maKh = "KH09", tenKh = "CH 9", diaChi = "HN", tuyenBanHang = "T2",
                bud330 = 15, bud250 = 0, ultra330 = 0, co250 = 0, budZero = 0, ultra250 = 0,
                phanLoaiKh = "BASE TT", tenLoaiHinhKd = BusinessTypes.REGULAR_TT,
                nvBanHang = "ĐỖ ĐÌNH BẢO", ngayBanHang = "2026-12-10", thang = 12, nam = 2026,
                newPoc = "", diaChiNewPoc = "",
                moMoiBud330 = false, moMoiBud250 = false, moMoiUltra330 = false,
                moMoiCo250 = false, moMoiBudZero = false, moMoiUltra250 = false
            )
        )

        // M1 session sees only Bảo's KPI (LE=100, DIS=20)
        val m1Session = AuthSession("ABISF00650", "ĐỖ ĐÌNH BẢO", UserRole.M1, false, true)
        val m1Snapshot = KpiCalculator.buildMonthlyKpiSnapshot(
            month = 12, year = 2026,
            scopedOrders = baoOrders,
            allKpiConfigs = kpis,
            allCustomers = customers,
            allOrders = baoOrders,
            session = m1Session
        )
        assertEquals(100, m1Snapshot.targetVol)
        assertEquals(20, m1Snapshot.targetDis)
        assertEquals(4, m1Snapshot.weeklyProgress.size)
        // W1 (Dec 1-6): ACT=30, LE=25 -> weekGap=+5, cumGap=+5
        assertEquals(30, m1Snapshot.weeklyProgress[0].volAct)
        assertEquals(25, m1Snapshot.weeklyProgress[0].volLe)
        assertEquals(5, m1Snapshot.weeklyProgress[0].volGap)
        assertEquals(5, m1Snapshot.weeklyProgress[0].volCumGap)
        // W2 (Dec 7-13): ACT=15, LE=25 -> weekGap=-10, cumGap=5-10=-5
        assertEquals(15, m1Snapshot.weeklyProgress[1].volAct)
        assertEquals(-10, m1Snapshot.weeklyProgress[1].volGap)
        assertEquals(-5, m1Snapshot.weeklyProgress[1].volCumGap)

        // Admin session sums Bảo + Lâm (LE=300, DIS=60) and maps per-rep targets
        val adminSession = AuthSession("ABISF00084", "HOÀNG VĂN SƠN", UserRole.ADMIN, false, true)
        val adminSnapshot = KpiCalculator.buildMonthlyKpiSnapshot(
            month = 12, year = 2026,
            scopedOrders = baoOrders,
            allKpiConfigs = kpis,
            allCustomers = customers,
            allOrders = baoOrders,
            session = adminSession
        )
        assertEquals(300, adminSnapshot.targetVol)
        assertEquals(60, adminSnapshot.targetDis)
        assertEquals(200, adminSnapshot.targetForRep("ABISF00139", "LÊ VĂN LÂM").targetVol)
        assertEquals(20, adminSnapshot.targetForRep("ABISF00650", "ĐỖ ĐÌNH BẢO").targetDis)
    }

    @Test
    fun `normalizeMonthKey and parseYyyymm handle all sheet date formats and fix LE equals 0`() {
        assertEquals("202612", KpiCalculator.normalizeMonthKey("12/2026"))
        assertEquals("202612", KpiCalculator.normalizeMonthKey("2026-12"))
        assertEquals("202612", KpiCalculator.normalizeMonthKey("T12/2026"))
        assertEquals("202612", KpiCalculator.normalizeMonthKey("Tháng 12/2026"))
        assertEquals("202612", KpiCalculator.normalizeMonthKey("202612"))
        // UTC timestamp representing 2026-12-01 00:00 in Asia/Ho_Chi_Minh (+07:00)
        assertEquals("202612", KpiCalculator.normalizeMonthKey("2026-11-30T17:00:00.000Z"))
        assertEquals(202612, KpiCalculator.parseYyyymm("T12/2026"))
        assertEquals(202604, KpiCalculator.parseYyyymm("2026-04"))
    }

    @Test
    fun `sortRepNamesAlphabetically sorts Vietnamese sales rep names A to Z with trim and deduplication`() {
        val raw = listOf(
            "  TRẦN ĐĂNG PHƯƠNG ",
            "ĐỖ ĐÌNH BẢO",
            "DƯƠNG VĂN AN",
            "LÊ VĂN LÂM",
            "ĐỖ ĐÌNH BẢO",
            "AN NGUYỄN",
            ""
        )
        val sorted = KpiCalculator.sortRepNamesAlphabetically(raw)
        assertEquals(
            listOf(
                "AN NGUYỄN",
                "DƯƠNG VĂN AN",
                "ĐỖ ĐÌNH BẢO",
                "LÊ VĂN LÂM",
                "TRẦN ĐĂNG PHƯƠNG"
            ),
            sorted
        )
    }

    @Test
    fun `buildMonthlyKpiSnapshot matches NV_ban_hang when maM1 is blank in kpi_config`() {
        val customers = listOf(
            MasterCustomerEntity(
                id = 1, maM1 = "ABISF00650", tenM1 = "ĐỖ ĐÌNH BẢO",
                maM2 = "ABISF00084", tenM2 = "HOÀNG VĂN SƠN",
                maKh = "KH01", tenKh = "CH 1", diaChi = "HN",
                phanLoaiKh = "GOLD TT", tenLoaiHinhKd = BusinessTypes.REGULAR_TT, tuyenBanHang = "T2"
            )
        )
        // KPI row from Google Sheets only has NV_ban_hang with extra whitespace & mixed case, maM1 empty
        val kpis = listOf(
            KpiConfigRecord(
                yyyymm = KpiCalculator.parseYyyymm("12/2026"),
                maM1 = "",
                tenM1 = "  đỗ   đình bảo ",
                targetVol = 150,
                targetDis = 30,
                w1Vol = 40, w2Vol = 40, w3Vol = 40, w4Vol = 30,
                w1Dis = 8, w2Dis = 8, w3Dis = 7, w4Dis = 7
            )
        )
        val m1Session = AuthSession("ABISF00650", "ĐỖ ĐÌNH BẢO", UserRole.M1, false, true)
        val snapshot = KpiCalculator.buildMonthlyKpiSnapshot(
            month = 12,
            year = 2026,
            scopedOrders = emptyList(),
            allKpiConfigs = kpis,
            allCustomers = customers,
            allOrders = emptyList(),
            session = m1Session
        )
        assertEquals(150, snapshot.targetVol)
        assertEquals(30, snapshot.targetDis)
        assertEquals(40, snapshot.weeklyProgress[0].volLe)
        assertEquals(30, snapshot.weeklyProgress[3].volLe)
        assertEquals(150, snapshot.targetForRep("ABISF00650", "ĐỖ ĐÌNH BẢO").targetVol)
    }
}
