package com.example.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object NetworkDiagnostics {
    private val probeClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(3, TimeUnit.SECONDS)
            .writeTimeout(3, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .build()
    }

    fun hasValidatedInternet(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Distinguishes "no internet on device" vs "internet works, but Firestore endpoint is blocked/unreachable"
     * vs "Firestore HTTPS reachable, gRPC channel stalled or timed out".
     */
    suspend fun explainFirestoreFailure(context: Context, rawDetail: String? = null): String {
        val online = hasValidatedInternet(context)
        if (!online) {
            return "На телефоне нет подключения к интернету."
        }
        val probe = withContext(Dispatchers.IO) {
            try {
                val req = Request.Builder()
                    .url("https://firestore.googleapis.com/")
                    .head()
                    .build()
                probeClient.newCall(req).execute().use { resp ->
                    ProbeResult(reachable = true, detail = "HTTP ${resp.code}")
                }
            } catch (e: Exception) {
                ProbeResult(reachable = false, detail = e.javaClass.simpleName + ": " + (e.message ?: ""))
            }
        }
        val suffix = rawDetail?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
        return if (!probe.reachable) {
            "Интернет работает, но нет доступа к серверу базы (firestore.googleapis.com). " +
                "Похоже на блокировку провайдера, Private DNS или VPN — попробуйте другую сеть или VPN.$suffix"
        } else {
            "Интернет и сервер базы доступны, но соединение gRPC оборвалось или зависло. " +
                "Повторите попытку через пару секунд.$suffix"
        }
    }

    private data class ProbeResult(val reachable: Boolean, val detail: String)
}
