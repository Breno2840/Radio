package com.breno2840.radio

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

class RadioCatalogRepository(context: Context) {
    private val preferences = context.getSharedPreferences("radio_catalog", Context.MODE_PRIVATE)

    suspend fun load(): List<RadioStation> = withContext(Dispatchers.IO) {
        try {
            val connection = (URL(CATALOG_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10000
                readTimeout = 12000
                setRequestProperty("Accept", "application/json")
            }
            val body = try {
                if (connection.responseCode !in 200..299) error("HTTP ${connection.responseCode}")
                connection.inputStream.bufferedReader().use { it.readText() }
            } finally {
                connection.disconnect()
            }
            val stations = parse(JSONArray(body))
            if (stations.isEmpty()) error("Catálogo vazio")
            preferences.edit().putString("catalog_json", body).apply()
            stations
        } catch (error: Exception) {
            val cached = preferences.getString("catalog_json", null) ?: throw error
            val stations = parse(JSONArray(cached))
            if (stations.isEmpty()) throw error
            stations
        }
    }

    private fun parse(json: JSONArray): List<RadioStation> =
        (0 until json.length()).mapNotNull { index ->
            val item = json.optJSONObject(index) ?: return@mapNotNull null
            val stream = item.optString("streamUrl")
            if (stream.isBlank() || !stream.startsWith("https://")) return@mapNotNull null
            RadioStation(
                id = item.optString("id"),
                name = item.optString("name"),
                description = item.optString("description"),
                coverUrl = item.optString("coverUrl"),
                streamUrl = stream,
                category = item.optString("category"),
                sortOrder = item.optInt("sortOrder"),
            ).takeIf { it.id.isNotBlank() && it.name.isNotBlank() }
        }.sortedBy { it.sortOrder }

    companion object {
        const val CATALOG_URL = "https://radio-api.mandy2a2839.workers.dev/v1/stations"
    }
}
