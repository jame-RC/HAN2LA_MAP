package com.foodmap.util

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import java.io.File

data class GeoInfo(
    val latitude: Double,
    val longitude: Double,
    val hasLocation: Boolean
)

object ExifUtil {
    private const val TAG = "ExifUtil"

    fun extractGeo(context: Context, uri: Uri): GeoInfo {
        Log.i(TAG, "=== extractGeo START === uri=$uri")
        return try {
            // Copy to local file first for reliable EXIF reading
            val localFile = copyToCache(context, uri)
            if (localFile == null) {
                Log.e(TAG, "Failed to copy file to cache")
                return GeoInfo(0.0, 0.0, false)
            }

            Log.i(TAG, "File copied to cache: ${localFile.absolutePath}, size=${localFile.length()}")

            val exif = ExifInterface(localFile.absolutePath)
            val latLong = FloatArray(2)
            val hasGps = exif.getLatLong(latLong)

            if (hasGps) {
                Log.i(TAG, "GPS FOUND: lat=${latLong[0]}, lon=${latLong[1]}")
                localFile.delete()
                return GeoInfo(latLong[0].toDouble(), latLong[1].toDouble(), true)
            }

            // Dump all GPS-related attributes
            val gpsTags = listOf(
                ExifInterface.TAG_GPS_LATITUDE,
                ExifInterface.TAG_GPS_LATITUDE_REF,
                ExifInterface.TAG_GPS_LONGITUDE,
                ExifInterface.TAG_GPS_LONGITUDE_REF,
                ExifInterface.TAG_GPS_ALTITUDE,
                ExifInterface.TAG_GPS_ALTITUDE_REF,
                ExifInterface.TAG_GPS_PROCESSING_METHOD,
                ExifInterface.TAG_DATETIME,
                ExifInterface.TAG_DATETIME_DIGITIZED,
                ExifInterface.TAG_MAKE,
                ExifInterface.TAG_MODEL,
                ExifInterface.TAG_IMAGE_LENGTH,
                ExifInterface.TAG_IMAGE_WIDTH
            )
            gpsTags.forEach { tag ->
                val value = exif.getAttribute(tag)
                if (value != null) {
                    Log.i(TAG, "EXIF $tag = $value")
                }
            }

            Log.w(TAG, "NO GPS in photo. Photo was taken WITHOUT location recording enabled.")
            localFile.delete()
            GeoInfo(0.0, 0.0, false)
        } catch (e: Exception) {
            Log.e(TAG, "EXIF extraction crashed", e)
            GeoInfo(0.0, 0.0, false)
        }
    }

    private fun copyToCache(context: Context, uri: Uri): File? {
        return try {
            val ext = guessExtension(context, uri)
            val tmpFile = File(context.cacheDir, "photo_${System.currentTimeMillis()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                tmpFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            if (tmpFile.length() > 0) tmpFile else null
        } catch (e: Exception) {
            Log.e(TAG, "copyToCache failed", e)
            null
        }
    }

    private fun guessExtension(context: Context, uri: Uri): String {
        val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
        return when {
            mime.contains("png") -> "png"
            mime.contains("webp") -> "webp"
            mime.contains("heic") -> "heic"
            mime.contains("heif") -> "heif"
            else -> "jpg"
        }
    }

    fun isInBeijing(lat: Double, lon: Double): Boolean {
        return lat in 39.4..41.1 && lon in 115.4..117.5
    }
}
