package com.ahsan.cyberlab.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Local-first analysis history.
 * Stored as a JSON file in the app's private internal storage.
 * No uploads, no cloud sync, no account. History can be cleared by the user.
 */
class HistoryStore(context: Context) {

    private val file = File(context.filesDir, "analysis_history.json")

    data class HistoryEntry(
        val id: Long,
        val timestamp: String,
        val module: String,
        val title: String,
        val summary: String,
        val riskLevel: String,
        val riskScore: Int
    )

    fun add(module: String, title: String, summary: String, riskLevel: String, riskScore: Int) {
        val entries = loadAll().toMutableList()
        entries.add(
            0, HistoryEntry(
                id = System.currentTimeMillis(),
                timestamp = com.ahsan.cyberlab.core.ForensicsLab.nowIso(),
                module = module, title = title, summary = summary,
                riskLevel = riskLevel, riskScore = riskScore
            )
        )
        save(entries.take(500))
    }

    fun loadAll(): List<HistoryEntry> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                HistoryEntry(
                    id = o.optLong("id"),
                    timestamp = o.optString("timestamp"),
                    module = o.optString("module"),
                    title = o.optString("title"),
                    summary = o.optString("summary"),
                    riskLevel = o.optString("riskLevel"),
                    riskScore = o.optInt("riskScore")
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun search(query: String): List<HistoryEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return loadAll()
        return loadAll().filter {
            it.title.lowercase().contains(q) || it.summary.lowercase().contains(q) ||
                it.module.lowercase().contains(q) || it.riskLevel.lowercase().contains(q)
        }
    }

    fun clear() {
        if (file.exists()) file.delete()
    }

    private fun save(entries: List<HistoryEntry>) {
        val arr = JSONArray()
        for (e in entries) {
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("timestamp", e.timestamp)
                    .put("module", e.module)
                    .put("title", e.title)
                    .put("summary", e.summary)
                    .put("riskLevel", e.riskLevel)
                    .put("riskScore", e.riskScore)
            )
        }
        file.writeText(arr.toString())
    }
}
