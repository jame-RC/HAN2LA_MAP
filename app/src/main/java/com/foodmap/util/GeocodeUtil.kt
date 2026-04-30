package com.foodmap.util

import android.util.Log
import com.foodmap.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL

private const val TAG = "GeocodeUtil"

data class GeocodeResult(
    val district: String,
    val address: String
)

object GeocodeUtil {

    suspend fun reverseGeocode(lat: Double, lon: Double): GeocodeResult? {
        Log.d(TAG, "reverseGeocode: lat=$lat, lon=$lon")
        return withContext(Dispatchers.IO) {
            try {
                // AMap REST API: lon,lat order (not lat,lon)
                val url = "https://restapi.amap.com/v3/geocode/regeo?key=${BuildConfig.AMAP_KEY}&location=$lon,$lat&extensions=base"
                Log.d(TAG, "Request: $url")
                val response = URL(url).readText()
                Log.d(TAG, "Response: $response")

                val json = JSONObject(response)
                if (json.optString("status") == "1") {
                    val regeocode = json.getJSONObject("regeocode")
                    val addressComponent = regeocode.getJSONObject("addressComponent")
                    val district = addressComponent.optString("district", "")
                    val formattedAddress = regeocode.optString("formatted_address", "")
                    Log.d(TAG, "district='$district', address='$formattedAddress'")
                    val resolved = resolveDistrict(district)
                    Log.d(TAG, "resolved='$resolved'")
                    GeocodeResult(resolved, formattedAddress)
                } else {
                    Log.w(TAG, "API error: ${json.optString("info")}")
                    null
                }
            } catch (e: Exception) {
                Log.e(TAG, "reverseGeocode failed", e)
                null
            }
        }
    }

    private fun resolveDistrict(rawDistrict: String): String {
        if (rawDistrict.isBlank()) return ""
        var trimmed = rawDistrict.trim()
        if (trimmed.startsWith("北京市")) {
            trimmed = trimmed.removePrefix("北京市")
        }
        if (trimmed in DISTRICTS) return trimmed
        val withSuffix = if (trimmed.endsWith("区")) trimmed else trimmed + "区"
        if (withSuffix in DISTRICTS) return withSuffix
        for (d in DISTRICTS) {
            if (trimmed.contains(d.removeSuffix("区"))) return d
        }
        return trimmed
    }

    private val DISTRICTS = setOf(
        "东城区", "西城区", "朝阳区", "海淀区",
        "丰台区", "石景山区", "通州区", "大兴区",
        "房山区", "门头沟区", "昌平区", "顺义区",
        "平谷区", "怀柔区", "密云区", "延庆区"
    )
}
