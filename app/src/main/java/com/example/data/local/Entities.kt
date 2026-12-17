package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "master_kh",
    indices = [
        Index(value = ["ma_kh"]),
        Index(value = ["ten_m1"]),
        Index(value = ["ten_loai_hinh_kd"])
    ]
)
data class MasterCustomerEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    @ColumnInfo(name = "ma_m1") val maM1: String,
    @ColumnInfo(name = "ten_m1") val tenM1: String,
    @ColumnInfo(name = "ma_m2") val maM2: String,
    @ColumnInfo(name = "ten_m2") val tenM2: String,
    @ColumnInfo(name = "ma_kh") val maKh: String,
    @ColumnInfo(name = "ten_kh") val tenKh: String,
    @ColumnInfo(name = "dia_chi") val diaChi: String,
    @ColumnInfo(name = "phan_loai_kh") val phanLoaiKh: String,
    @ColumnInfo(name = "ten_loai_hinh_kd") val tenLoaiHinhKd: String,
    @ColumnInfo(name = "tuyen_ban_hang") val tuyenBanHang: String,
    @ColumnInfo(name = "ma_m3") val maM3: String = "",
    @ColumnInfo(name = "ten_m3") val tenM3: String = ""
)

/**
 * Chuẩn 29 cột cho bảng Sell_Out_History (lưu lịch sử từ tháng 04/2026) và hỗ trợ thêm M3.
 */
@Entity(
    tableName = "sell_out_history",
    indices = [
        Index(value = ["nam", "thang"]),
        Index(value = ["nv_ban_hang"]),
        Index(value = ["ma_kh"])
    ]
)
data class SellOutOrderEntity(
    @PrimaryKey
    @ColumnInfo(name = "stt") val stt: Int,
    @ColumnInfo(name = "ma_m1") val maM1: String,
    @ColumnInfo(name = "ten_m1") val tenM1: String,
    @ColumnInfo(name = "ma_m2") val maM2: String,
    @ColumnInfo(name = "ten_m2") val tenM2: String,
    @ColumnInfo(name = "ma_kh") val maKh: String,
    @ColumnInfo(name = "ten_kh") val tenKh: String,
    @ColumnInfo(name = "dia_chi") val diaChi: String,
    @ColumnInfo(name = "tuyen_ban_hang") val tuyenBanHang: String,
    @ColumnInfo(name = "bud330") val bud330: Int,
    @ColumnInfo(name = "bud250") val bud250: Int,
    @ColumnInfo(name = "ultra330") val ultra330: Int,
    @ColumnInfo(name = "co250") val co250: Int,
    @ColumnInfo(name = "bud_zero") val budZero: Int,
    @ColumnInfo(name = "ultra250") val ultra250: Int,
    @ColumnInfo(name = "phan_loai_kh") val phanLoaiKh: String,
    @ColumnInfo(name = "ten_loai_hinh_kd") val tenLoaiHinhKd: String = "",
    @ColumnInfo(name = "nv_ban_hang") val nvBanHang: String,
    @ColumnInfo(name = "ngay_ban_hang") val ngayBanHang: String, // yyyy-MM-dd
    @ColumnInfo(name = "thang") val thang: Int,
    @ColumnInfo(name = "nam") val nam: Int,
    @ColumnInfo(name = "new_poc") val newPoc: String,
    @ColumnInfo(name = "dia_chi_new_poc") val diaChiNewPoc: String,
    @ColumnInfo(name = "mo_moi_bud330") val moMoiBud330: Boolean,
    @ColumnInfo(name = "mo_moi_bud250") val moMoiBud250: Boolean,
    @ColumnInfo(name = "mo_moi_ultra330") val moMoiUltra330: Boolean,
    @ColumnInfo(name = "mo_moi_co250") val moMoiCo250: Boolean,
    @ColumnInfo(name = "mo_moi_bud_zero") val moMoiBudZero: Boolean,
    @ColumnInfo(name = "mo_moi_ultra250") val moMoiUltra250: Boolean,
    @ColumnInfo(name = "ma_m3") val maM3: String = "",
    @ColumnInfo(name = "ten_m3") val tenM3: String = ""
)
