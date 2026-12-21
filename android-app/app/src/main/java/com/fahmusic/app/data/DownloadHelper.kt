package com.fahmusic.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File

object DownloadHelper {

    suspend fun cacheTrack(
        store: LocalStore,
        resolved: ResolvedStream,
    ): Track = withContext(Dispatchers.IO) {
        val target = store.cacheFileFor(resolved.track.id)
        val temp = File(target.parentFile, "${target.name}.part")
        val req = Request.Builder()
            .url(resolved.streamUrl)
            .header("User-Agent", InnerTubeClient.PLAYER_USER_AGENT)
            .build()
        try {
            OkHttpDownloader.httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Cache request failed (${resp.code})")
                val body = resp.body ?: error("Empty audio response")
                temp.outputStream().use { out -> body.byteStream().copyTo(out) }
            }
            if (target.exists() && !target.delete()) error("Could not replace the old stream cache.")
            if (!temp.renameTo(target)) error("Could not save stream cache.")
        } finally {
            if (temp.exists()) temp.delete()
        }
        resolved.track.copy(localPath = target.absolutePath, sizeBytes = target.length())
    }

    /**
     * Saves downloaded audio strictly to internal private app storage (`filesDir/offline_audio`)
     * so tracks never appear in the device file manager or public Music library.
     */
    @Suppress("UNUSED_PARAMETER")
    suspend fun downloadTrack(
        context: Context,
        store: LocalStore,
        resolved: ResolvedStream,
        saveToPublicMusic: Boolean = false,
    ): Track = withContext(Dispatchers.IO) {
        val ext = resolved.ext.ifBlank { "m4a" }
        val target = File(store.offlineDir, "${resolved.track.id}.$ext")
        val temp = File(store.offlineDir, "${resolved.track.id}.$ext.part")

        val req = Request.Builder()
            .url(resolved.streamUrl)
            .header("User-Agent", InnerTubeClient.PLAYER_USER_AGENT)
            .build()

        try {
            OkHttpDownloader.httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Download failed (${resp.code})")
                val body = resp.body ?: error("Empty audio response")
                temp.outputStream().use { out ->
                    body.byteStream().copyTo(out)
                }
            }
            if (target.exists() && !target.delete()) error("Could not replace existing download.")
            if (!temp.renameTo(target)) error("Could not finalize private download.")
        } finally {
            if (temp.exists()) temp.delete()
        }

        resolved.track.copy(
            localPath = target.absolutePath,
            sizeBytes = target.length(),
        )
    }
}
