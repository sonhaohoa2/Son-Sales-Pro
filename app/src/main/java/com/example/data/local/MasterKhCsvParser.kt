package com.example.data.local

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.Locale

object MasterKhCsvParser {
    private val viLocale = Locale("vi", "VN")

    fun parse(inputStream: InputStream): List<MasterCustomerEntity> {
        val result = mutableListOf<MasterCustomerEntity>()
        BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
            val rawLines = reader.readLines()
            if (rawLines.isEmpty()) return emptyList()

            // Skip header row
            for (i in 1 until rawLines.size) {
                val line = rawLines[i].trim()
                if (line.isEmpty()) continue
                val cols = parseCsvLine(line)
                if (cols.size < 6) continue

                val maM1 = cols.getOrElse(0) { "" }.trim()
                val rawTenM1 = cols.getOrElse(1) { "" }.trim()
                val tenM1 = normalizeRepName(rawTenM1)
                val maM2 = cols.getOrElse(2) { "" }.trim()
                val tenM2 = normalizeRepName(cols.getOrElse(3) { "" }.trim())
                val maKh = cols.getOrElse(4) { "" }.trim()
                val tenKh = cols.getOrElse(5) { "" }.trim()
                val diaChi = cols.getOrElse(6) { "" }.trim()
                val phanLoaiKh = cols.getOrElse(7) { "" }.trim()
                val tenLoaiHinhKd = cols.getOrElse(8) { "" }.trim()
                val tuyenBanHang = cols.getOrElse(9) { "" }.trim()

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
                        tuyenBanHang = tuyenBanHang
                    )
                )
            }
        }
        return result
    }

    fun normalizeRepName(name: String): String {
        val trimmed = name.trim().replace(Regex("\\s+"), " ")
        return if (trimmed.isEmpty()) "" else trimmed.uppercase(viLocale)
    }

    fun parseCsvLine(line: String): List<String> {
        val tokens = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    tokens.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        tokens.add(current.toString())
        return tokens
    }
}
