package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.random.Random

object BengaliUtils {
    private val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    private val bnMonths = mapOf(
        1 to "জানুয়ারি",
        2 to "ফেব্রুয়ারি",
        3 to "মার্চ",
        4 to "এপ্রিল",
        5 to "মে",
        6 to "জুন",
        7 to "জুলাই",
        8 to "আগস্ট",
        9 to "সেপ্টেম্বর",
        10 to "অক্টোবর",
        11 to "নভেম্বর",
        12 to "ডিসেম্বর"
    )

    fun toBanglaDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') sb.append(bnDigits[ch - '0'])
            else sb.append(ch)
        }
        return sb.toString()
    }

    fun toBanglaDigits(number: Int): String = toBanglaDigits(number.toString())
    fun toBanglaDigits(number: Long): String = toBanglaDigits(number.toString())

    fun formatBanglaDateFromIso(isoDate: String): String {
        val parts = isoDate.split("-")
        if (parts.size != 3) return toBanglaDigits(isoDate)
        val year = parts[0]
        val monthNum = parts[1].toIntOrNull() ?: return toBanglaDigits(isoDate)
        val dayNum = parts[2].toIntOrNull() ?: return toBanglaDigits(isoDate)
        val monthName = bnMonths[monthNum] ?: parts[1]
        return "${toBanglaDigits(dayNum)} $monthName ${toBanglaDigits(year)}"
    }

    fun todayIso(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun formatTimestampBn(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val str = sdf.format(Date(millis))
        val datePart = str.substringBefore(" ")
        val timePart = str.substringAfter(" ")
        return "${formatBanglaDateFromIso(datePart)} • ${toBanglaDigits(timePart)}"
    }

    fun formatBdt(amount: Long): String {
        if (amount <= 0L) return "প্রযোজ্য নয়"
        val formatted = formatIndianGrouping(amount.toString())
        return "৳ ${toBanglaDigits(formatted)}"
    }

    private fun formatIndianGrouping(numStr: String): String {
        if (numStr.length <= 3) return numStr
        val lastThree = numStr.takeLast(3)
        val rest = numStr.dropLast(3)
        val grouped = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$grouped,$lastThree"
    }

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun buildVerificationHash(trackingNumber: String, mobileLast4: String): String =
        sha256Hex("${trackingNumber.trim().uppercase(Locale.US)}:${mobileLast4.trim()}")

    fun generateTrackingNumber(): String {
        val year = SimpleDateFormat("yyyy", Locale.US).format(Date())
        val code = Random.nextInt(100000, 999999)
        return "RK-$year-$code"
    }

    fun isValidBangladeshMobile(raw: String): Boolean {
        val cleaned = raw.replace(Regex("[^0-9+]"), "")
        val normalized = when {
            cleaned.startsWith("+88") -> cleaned.removePrefix("+88")
            cleaned.startsWith("88") -> cleaned.removePrefix("88")
            else -> cleaned
        }
        return normalized.matches(Regex("^01[3-9][0-9]{8}$"))
    }

    fun isValidIsoDate(raw: String): Boolean {
        if (!raw.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) return false
        val parts = raw.split("-")
        val month = parts[1].toIntOrNull() ?: return false
        val day = parts[2].toIntOrNull() ?: return false
        return month in 1..12 && day in 1..31
    }

    fun queryDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Compresses a picked photo into a small JPEG Base64 string safe for Firestore document limits (<= ~240 KB chars).
     */
    fun compressImageToBase64(context: Context, uri: Uri, maxDim: Int = 720, quality: Int = 68): String? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            val largest = max(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (largest / sampleSize > maxDim * 2) sampleSize *= 2

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val original = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            val ratio = if (max(original.width, original.height) > maxDim) {
                maxDim.toFloat() / max(original.width, original.height).toFloat()
            } else 1f
            val scaled = if (ratio < 1f) {
                Bitmap.createScaledBitmap(
                    original,
                    (original.width * ratio).toInt().coerceAtLeast(1),
                    (original.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else original

            val out = ByteArrayOutputStream()
            var q = quality
            scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
            while (out.size() > 160_000 && q > 35) {
                out.reset()
                q -= 10
                scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
            }
            if (scaled != original) scaled.recycle()
            original.recycle()
            val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (encoded.length <= 260_000) encoded else null
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBase64Bitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    fun normalizeDigitsToAscii(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = bnDigits.indexOf(ch)
            if (idx >= 0) sb.append(('0' + idx))
            else sb.append(ch)
        }
        return sb.toString()
    }
}
