package com.programmer.assistant.network

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

data class RepoFile(val path: String, val size: Long, val sha: String)
data class FileContent(val path: String, val content: String, val sha: String)

class RepoReader(private val client: OkHttpClient, private val owner: String, private val repo: String, private val token: String) {

    private fun authorizedRequest(url: String): Request {
        return Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Accept", "application/vnd.github+json")
            .build()
    }

    suspend fun fetchTree(): List<RepoFile> = withContext(Dispatchers.IO) {
        val url = "https://api.github.com/repos/$owner/$repo/git/trees/main?recursive=1"
        val request = authorizedRequest(url)
        val response = client.newCall(request).execute()
        val body = response.body?.string() ?: return@withContext emptyList()
        if (!response.isSuccessful) return@withContext emptyList()

        val json = JSONObject(body)
        val tree = json.optJSONArray("tree") ?: JSONArray()
        val list = mutableListOf<RepoFile>()
        for (i in 0 until tree.length()) {
            val obj = tree.getJSONObject(i)
            if (obj.optString("type") == "blob") {
                list.add(
                    RepoFile(
                        path = obj.optString("path"),
                        size = obj.optLong("size", 0),
                        sha = obj.optString("sha")
                    )
                )
            }
        }
        list
    }

    suspend fun fetchFileContent(path: String): FileContent? = withContext(Dispatchers.IO) {
        val url = "https://api.github.com/repos/$owner/$repo/contents/$path"
        val request = authorizedRequest(url)
        val response = client.newCall(request).execute()
        val body = response.body?.string() ?: return@withContext null
        if (!response.isSuccessful) return@withContext null

        val json = JSONObject(body)
        val encoded = json.optString("content", "").replace("\n", "")
        val sha = json.optString("sha", "")
        val decodedBytes = Base64.decode(encoded, Base64.DEFAULT)
        FileContent(path = path, content = String(decodedBytes, Charsets.UTF_8), sha = sha)
    }

    suspend fun fetchMultipleFiles(paths: List<String>): List<FileContent> = withContext(Dispatchers.IO) {
        paths.map { path ->
            async { fetchFileContent(path) }
        }.awaitAll().filterNotNull()
    }

    fun extractBuildFailureReason(log: String): String {
        val lines = log.lines()
        val result = StringBuilder()
        var capturing = false

        for (line in lines) {
            if (line.contains("What went wrong:")) {
                capturing = true
                result.append(line).append("\n")
                continue
            }
            if (capturing) {
                if (line.contains("Try:")) {
                    result.append(line).append("\n")
                    break
                }
                result.append(line).append("\n")
            }
        }

        if (result.isEmpty()) {
            for (line in lines) {
                if (line.contains("ERROR") || line.contains("AAPT")) {
                    result.append(line).append("\n")
                }
            }
        }

        return if (result.isNotEmpty()) result.toString().trim() else "لم يتم العثور على سبب محدد للفشل."
    }
}