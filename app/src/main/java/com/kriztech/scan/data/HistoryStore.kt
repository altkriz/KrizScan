package com.kriztech.scan.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class DocRecord(
    val id: Long,
    val title: String,
    val timestamp: Long,
    val pageCount: Int,
    val format: String,
    val pdfUri: String?,
    val jpgUris: List<String>,
    val searchText: String = "",
    val folder: String = "Work",
    val sizeBytes: Long = 0L,
    val dpi: Int = 300
)

class HistoryStore(context: Context) {

    private val file = File(context.filesDir, "documents.json")
    private val foldersFile = File(context.filesDir, "folders.json")

    companion object {
        val DEFAULT_FOLDERS = listOf("Work", "Personal", "Receipts", "ID Cards", "Tax")
    }

    fun loadFolders(): List<String> {
        return try {
            if (!foldersFile.exists()) return DEFAULT_FOLDERS
            val arr = JSONArray(foldersFile.readText())
            val out = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val s = arr.optString(i).trim()
                if (s.isNotEmpty() && !out.contains(s)) out.add(s)
            }
            if (out.isEmpty()) DEFAULT_FOLDERS else out
        } catch (_: Exception) {
            DEFAULT_FOLDERS
        }
    }

    fun addFolder(name: String): List<String> {
        val trimmed = name.trim()
        val current = loadFolders().toMutableList()
        if (trimmed.isNotEmpty() && current.none { it.equals(trimmed, ignoreCase = true) }) {
            current.add(trimmed)
            saveFolders(current)
        }
        return current
    }

    private fun saveFolders(list: List<String>) {
        runCatching {
            foldersFile.writeText(JSONArray(list).toString())
        }
    }

    fun load(): MutableList<DocRecord> {
        val list = mutableListOf<DocRecord>()
        try {
            if (!file.exists()) return list
            val arr = JSONArray(file.readText())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val pages = mutableListOf<String>()
                val pa = o.optJSONArray("jpgUris")
                if (pa != null) {
                    for (j in 0 until pa.length()) pages.add(pa.getString(j))
                }
                list.add(
                    DocRecord(
                        id = o.getLong("id"),
                        title = o.getString("title"),
                        timestamp = o.getLong("timestamp"),
                        pageCount = o.getInt("pageCount"),
                        format = o.getString("format"),
                        pdfUri = if (o.has("pdfUri") && !o.isNull("pdfUri")) o.getString("pdfUri") else null,
                        jpgUris = pages,
                        searchText = o.optString("searchText", ""),
                        folder = o.optString("folder", "Work").ifBlank { "Work" },
                        sizeBytes = o.optLong("sizeBytes", 0L),
                        dpi = o.optInt("dpi", 300)
                    )
                )
            }
        } catch (_: Exception) {
        }
        return list
    }

    fun add(rec: DocRecord) {
        val l = load()
        l.add(0, rec)
        save(l)
    }

    fun delete(id: Long) {
        save(load().filter { it.id != id })
    }

    fun updateFolder(id: Long, folder: String) {
        save(load().map { if (it.id == id) it.copy(folder = folder) else it })
    }

    fun rename(id: Long, newTitle: String) {
        save(load().map { if (it.id == id) it.copy(title = newTitle) else it })
    }

    fun updateSearchText(id: Long, ocrText: String) {
        save(load().map { if (it.id == id) it.copy(searchText = ocrText) else it })
    }

    private fun save(list: List<DocRecord>) {
        try {
            val arr = JSONArray()
            for (r in list) {
                arr.put(
                    JSONObject().apply {
                        put("id", r.id)
                        put("title", r.title)
                        put("timestamp", r.timestamp)
                        put("pageCount", r.pageCount)
                        put("format", r.format)
                        put("pdfUri", r.pdfUri)
                        put("jpgUris", JSONArray(r.jpgUris))
                        put("searchText", r.searchText)
                        put("folder", r.folder)
                        put("sizeBytes", r.sizeBytes)
                        put("dpi", r.dpi)
                    }
                )
            }
            file.writeText(arr.toString())
        } catch (_: Exception) {
        }
    }
}
