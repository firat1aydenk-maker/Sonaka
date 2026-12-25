package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class DeviceTelemetry(
    val deviceModel: String,
    val deviceBrand: String,
    val androidVersion: String,
    val appVersion: String,
    val networkType: String,
    val locale: String,
    val ipAddress: String
)

object DeviceInfoCollector {

    @Volatile
    private var cachedIp: String? = null

    fun collectSync(context: Context): DeviceTelemetry {
        val manufacturer = Build.MANUFACTURER.orEmpty()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        val model = Build.MODEL.orEmpty().trim()
        val combinedModel = if (model.startsWith(manufacturer, ignoreCase = true)) {
            model
        } else {
            "$manufacturer $model".trim()
        }.ifBlank { "Android Cihaz" }.take(100)

        return DeviceTelemetry(
            deviceModel = combinedModel,
            deviceBrand = Build.BRAND.orEmpty().take(60),
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})".take(60),
            appVersion = BuildConfig.VERSION_NAME.take(32),
            networkType = resolveNetworkType(context),
            locale = Locale.getDefault().toLanguageTag().take(24),
            ipAddress = cachedIp ?: "Alınıyor..."
        )
    }

    suspend fun collectWithPublicIp(context: Context): DeviceTelemetry = withContext(Dispatchers.IO) {
        val base = collectSync(context)
        val ip = cachedIp ?: fetchPublicIpSafe().also { resolved ->
            if (resolved != "Bilinmiyor") cachedIp = resolved
        }
        base.copy(ipAddress = ip.take(64))
    }

    private fun resolveNetworkType(context: Context): String {
        return try {
            val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return "Bilinmiyor"
            val network = cm.activeNetwork ?: return "Çevrimdışı"
            val caps = cm.getNetworkCapabilities(network) ?: return "Çevrimdışı"
            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobil Veri"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
                else -> "Diğer"
            }
        } catch (_: Exception) {
            "Bilinmiyor"
        }
    }

    private fun fetchPublicIpSafe(): String {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL("https://api.ipify.org?format=json")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_000
                readTimeout = 5_000
                setRequestProperty("Accept", "application/json")
            }
            if (connection.responseCode in 200..299) {
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                JSONObject(body).optString("ip").trim().ifBlank { "Bilinmiyor" }
            } else {
                "Bilinmiyor"
            }
        } catch (_: Exception) {
            "Bilinmiyor"
        } finally {
            connection?.disconnect()
        }
    }
}
