package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.FileOutputStream
import kotlin.math.max

data class ProcessedLogo(
    val bitmap: Bitmap,
    val dataUrl: String,
    val byteSize: Int
)

sealed class LogoDecodeResult {
    data class Success(val logo: ProcessedLogo) : LogoDecodeResult()
    data class Error(val reason: String) : LogoDecodeResult()
}

object LogoStorage {
    private const val PREFS_NAME = "son_sales_pro_prefs"
    private const val KEY_HAS_CUSTOM_LOGO = "has_custom_logo"
    private const val KEY_CACHED_LOGO_DATA_URL = "cached_logo_data_url"
    private const val LOGO_FILE_NAME = "custom_header_logo.png"

    const val TARGET_LOGO_SIZE_PX = 256
    const val MAX_DATA_URL_BYTES = 35_000
    const val ADMIN_LOGO_PIN = "3979"
    val JPEG_COMPRESSION_QUALITIES = listOf(80, 65, 50)

    fun verifyPassword(input: String): Boolean {
        return input.trim() == ADMIN_LOGO_PIN
    }

    fun loadCustomLogoBitmap(context: Context): Bitmap? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_HAS_CUSTOM_LOGO, false)) {
            return null
        }
        val file = File(context.filesDir, LOGO_FILE_NAME)
        if (file.exists()) {
            val fromFile = runCatching {
                BitmapFactory.decodeFile(file.absolutePath)
            }.getOrNull()
            if (fromFile != null) return fromFile
        }
        val cachedDataUrl = prefs.getString(KEY_CACHED_LOGO_DATA_URL, null)
        if (!cachedDataUrl.isNullOrBlank()) {
            return decodeDataUrlToBitmap(cachedDataUrl)
        }
        return null
    }

    /**
     * Đọc ảnh từ URI không phụ thuộc ImageDecoder (dùng BitmapFactory đa luồng fallback + EXIF),
     * vẽ căn giữa/phủ đều khung vuông 256x256 và nén JPEG chất lượng 80 -> 65 -> 50 dưới 35KB.
     */
    fun processUriToLogo(context: Context, uri: Uri): LogoDecodeResult {
        val (rawBytes, readError) = readUriBytesWithReason(context, uri)
        if (rawBytes == null || rawBytes.isEmpty()) {
            return LogoDecodeResult.Error(
                readError ?: "Không thể đọc tệp ảnh từ bộ nhớ thiết bị."
            )
        }

        val mimeType = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        val decodedBitmap = when (val decodeResult = decodeBytesWithBitmapFactory(rawBytes, mimeType)) {
            is BitmapDecodeOutcome.Decoded -> decodeResult.bitmap
            is BitmapDecodeOutcome.Failed -> return LogoDecodeResult.Error(decodeResult.reason)
        }

        val orientedBitmap = applyExifOrientationIfNeeded(decodedBitmap, rawBytes)
        if (orientedBitmap !== decodedBitmap && !decodedBitmap.isRecycled) {
            decodedBitmap.recycle()
        }

        val square256 = renderSquareLogo256(orientedBitmap)
        if (square256 !== orientedBitmap && !orientedBitmap.isRecycled) {
            orientedBitmap.recycle()
        }

        val dataUrl = compressLogoUnderLimit(square256)
        return LogoDecodeResult.Success(
            ProcessedLogo(
                bitmap = square256,
                dataUrl = dataUrl,
                byteSize = dataUrl.length
            )
        )
    }

    fun saveProcessedLogoLocally(context: Context, processed: ProcessedLogo) {
        saveBitmapToCache(context, processed.bitmap, processed.dataUrl)
    }

    fun applyRemoteLogoFromDataUrl(context: Context, rawDataUrl: String): Bitmap? {
        val trimmed = rawDataUrl.trim()
        if (trimmed.isEmpty()) {
            resetToDefaultLogo(context)
            return null
        }
        val decoded = decodeDataUrlToBitmap(trimmed) ?: return null
        val square256 = if (decoded.width == TARGET_LOGO_SIZE_PX && decoded.height == TARGET_LOGO_SIZE_PX) {
            decoded
        } else {
            renderSquareLogo256(decoded).also {
                if (it !== decoded && !decoded.isRecycled) decoded.recycle()
            }
        }
        saveBitmapToCache(context, square256, trimmed)
        return square256
    }

    fun decodeDataUrlToBitmap(dataUrlOrBase64: String): Bitmap? {
        val trimmed = dataUrlOrBase64.trim()
        if (trimmed.isEmpty()) return null
        val base64Part = if (trimmed.contains(",")) {
            trimmed.substringAfter(",")
        } else {
            trimmed
        }.trim()
        return runCatching {
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    fun resetToDefaultLogo(context: Context) {
        val file = File(context.filesDir, LOGO_FILE_NAME)
        if (file.exists()) {
            file.delete()
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HAS_CUSTOM_LOGO, false)
            .remove(KEY_CACHED_LOGO_DATA_URL)
            .apply()
    }

    private fun saveBitmapToCache(context: Context, bitmap: Bitmap, dataUrl: String) {
        val targetFile = File(context.filesDir, LOGO_FILE_NAME)
        runCatching {
            FileOutputStream(targetFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HAS_CUSTOM_LOGO, true)
            .putString(KEY_CACHED_LOGO_DATA_URL, dataUrl)
            .apply()
    }

    private sealed class BitmapDecodeOutcome {
        data class Decoded(val bitmap: Bitmap) : BitmapDecodeOutcome()
        data class Failed(val reason: String) : BitmapDecodeOutcome()
    }

    private fun decodeBytesWithBitmapFactory(rawBytes: ByteArray, mimeType: String?): BitmapDecodeOutcome {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            val mimeLabel = mimeType?.takeIf { it.isNotBlank() }
            val reason = if (mimeLabel != null && !mimeLabel.startsWith("image/", ignoreCase = true)) {
                "Tệp đã chọn không phải định dạng ảnh ($mimeLabel)."
            } else if (mimeLabel != null) {
                "Không thể đọc ảnh ($mimeLabel): tệp bị hỏng hoặc định dạng chưa được hỗ trợ."
            } else {
                "Tệp bị hỏng hoặc không phải định dạng ảnh hợp lệ."
            }
            return BitmapDecodeOutcome.Failed(reason)
        }

        var sampleSize = 1
        while (bounds.outWidth / sampleSize > 1024 || bounds.outHeight / sampleSize > 1024) {
            sampleSize *= 2
        }

        val attempts = listOf(
            sampleSize to Bitmap.Config.ARGB_8888,
            (sampleSize * 2) to Bitmap.Config.RGB_565,
            (sampleSize * 4) to Bitmap.Config.RGB_565
        )
        var lastOom = false
        for ((inSample, config) in attempts) {
            val opts = BitmapFactory.Options().apply {
                inSampleSize = inSample.coerceAtLeast(1)
                inPreferredConfig = config
            }
            try {
                val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts)
                if (decoded != null) {
                    return BitmapDecodeOutcome.Decoded(decoded)
                }
            } catch (_: OutOfMemoryError) {
                lastOom = true
            }
        }

        val reason = if (lastOom) {
            "Ảnh có độ phân giải quá lớn gây tràn bộ nhớ thiết bị."
        } else {
            "Không thể giải mã dữ liệu ảnh (tệp có thể bị lỗi cấu trúc)."
        }
        return BitmapDecodeOutcome.Failed(reason)
    }

    private fun readUriBytesWithReason(context: Context, uri: Uri): Pair<ByteArray?, String?> {
        val resolver = context.contentResolver
        var lastError: Throwable? = null

        // Method 1: openInputStream
        try {
            resolver.openInputStream(uri)?.use { stream ->
                val bytes = stream.readBytes()
                if (bytes.isNotEmpty()) return bytes to null
            }
        } catch (t: Throwable) {
            lastError = t
        }

        // Method 2: openFileDescriptor
        try {
            resolver.openFileDescriptor(uri, "r")?.use { pfd ->
                FileInputStream(pfd.fileDescriptor).use { fis ->
                    val bytes = fis.readBytes()
                    if (bytes.isNotEmpty()) return bytes to null
                }
            }
        } catch (t: Throwable) {
            if (lastError == null) lastError = t
        }

        // Method 3: openTypedAssetFileDescriptor (handles virtual/cloud photo providers)
        try {
            resolver.openTypedAssetFileDescriptor(uri, "image/*", null)?.use { afd ->
                afd.createInputStream().use { stream ->
                    val bytes = stream.readBytes()
                    if (bytes.isNotEmpty()) return bytes to null
                }
            }
        } catch (t: Throwable) {
            if (lastError == null) lastError = t
        }

        val reason = when (lastError) {
            is SecurityException -> "Không có quyền đọc tệp ảnh từ thư viện nguồn."
            is FileNotFoundException -> "Không tìm thấy tệp ảnh đã chọn (có thể đã bị xóa hoặc chưa tải về)."
            is OutOfMemoryError -> "Dung lượng tệp ảnh quá lớn để nạp vào bộ nhớ."
            null -> "Tệp ảnh trống (0 byte) hoặc không thể truy cập."
            else -> "Lỗi đọc tệp ảnh: ${lastError.localizedMessage ?: lastError.javaClass.simpleName}"
        }
        return null to reason
    }

    private fun applyExifOrientationIfNeeded(bitmap: Bitmap, rawBytes: ByteArray): Bitmap {
        val orientation = runCatching {
            ByteArrayInputStream(rawBytes).use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }

        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }

    /**
     * Căn giữa & phủ đều khung vuông 256x256px (center-crop) trên nền trắng sạch.
     */
    internal fun renderSquareLogo256(source: Bitmap): Bitmap {
        val size = TARGET_LOGO_SIZE_PX
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val srcW = source.width.coerceAtLeast(1).toFloat()
        val srcH = source.height.coerceAtLeast(1).toFloat()
        val scale = max(size / srcW, size / srcH)
        val drawW = srcW * scale
        val drawH = srcH * scale
        val left = (size - drawW) / 2f
        val top = (size - drawH) / 2f
        val destRect = RectF(left, top, left + drawW, top + drawH)

        canvas.drawBitmap(source, null, destRect, paint)
        return output
    }

    /**
     * Xuất JPEG base64 chất lượng 0.8 (80), tự động hạ xuống 0.65 (65) rồi 0.5 (50)
     * nếu dung lượng vẫn vượt quá 35KB.
     */
    internal fun compressLogoUnderLimit(squareBitmap: Bitmap): String {
        val opaque = Bitmap.createBitmap(squareBitmap.width, squareBitmap.height, Bitmap.Config.RGB_565)
        val canvas = Canvas(opaque)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(
            squareBitmap,
            0f,
            0f,
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        )

        try {
            var lastDataUrl = ""
            for (q in JPEG_COMPRESSION_QUALITIES) {
                val jpegStream = ByteArrayOutputStream()
                opaque.compress(Bitmap.CompressFormat.JPEG, q, jpegStream)
                val dataUrl = "data:image/jpeg;base64," +
                    Base64.encodeToString(jpegStream.toByteArray(), Base64.NO_WRAP)
                lastDataUrl = dataUrl
                if (dataUrl.length <= MAX_DATA_URL_BYTES || q == JPEG_COMPRESSION_QUALITIES.last()) {
                    return dataUrl
                }
            }
            return lastDataUrl
        } finally {
            if (!opaque.isRecycled) {
                opaque.recycle()
            }
        }
    }
}
