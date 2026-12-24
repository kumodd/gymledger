package com.gymledger.app.data.media

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Local disk cache for CC0 exercise demonstration MP4 clips.
 * Once downloaded on first view (~300–600 KB each), clips play 100% offline forever.
 * Never transmits any workout or user data.
 */
object ExerciseVideoCache {
    private const val CACHE_DIR_NAME = "exercise_videos"
    private const val TIMEOUT_MS = 6_000

    private fun hasNetwork(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun cacheDir(context: Context): File {
        return File(context.filesDir, CACHE_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
    }

    fun getCachedFile(context: Context, fileName: String): File? {
        val file = File(cacheDir(context), fileName)
        return if (file.exists() && file.length() > 1024L) file else null
    }

    suspend fun getOrDownload(context: Context, fileName: String): File? =
        withContext(Dispatchers.IO) {
            getCachedFile(context, fileName)?.let { return@withContext it }
            if (!hasNetwork(context)) return@withContext null

            val target = File(cacheDir(context), fileName)
            val tmp = File(cacheDir(context), "$fileName.tmp")
            var conn: HttpURLConnection? = null
            try {
                val url = URL(ExerciseVideoCatalog.remoteUrlFor(fileName))
                conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    instanceFollowRedirects = true
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "GymLedger-Android/1.0")
                }
                if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                    tmp.delete()
                    return@withContext null
                }
                conn.inputStream.use { input ->
                    tmp.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                if (tmp.exists() && tmp.length() > 1024L) {
                    if (target.exists()) target.delete()
                    if (tmp.renameTo(target)) {
                        return@withContext target
                    }
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                    return@withContext target
                } else {
                    tmp.delete()
                    null
                }
            } catch (_: Exception) {
                tmp.delete()
                null
            } finally {
                conn?.disconnect()
            }
        }
}
