package com.fahmusic.app.data

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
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
            .header("User-Agent", "Mozilla/5.0")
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

    suspend fun downloadTrack(
        context: Context,
        store: LocalStore,
        resolved: ResolvedStream,
        saveToPublicMusic: Boolean,
    ): Track = withContext(Dispatchers.IO) {
        val ext = resolved.ext.ifBlank { "m4a" }
        val target = File(store.offlineDir, "${resolved.track.id}.$ext")

        val req = Request.Builder()
            .url(resolved.streamUrl)
            .header("User-Agent", "Mozilla/5.0")
            .build()

        OkHttpDownloader.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Download failed (${resp.code})")
            val body = resp.body ?: error("Empty audio response")
            target.outputStream().use { out ->
                body.byteStream().copyTo(out)
            }
        }

        if (saveToPublicMusic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { copyToPublicMusic(context, target, resolved) }
        }

        resolved.track.copy(
            localPath = target.absolutePath,
            sizeBytes = target.length(),
        )
    }

    private fun copyToPublicMusic(context: Context, source: File, resolved: ResolvedStream) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val safeTitle = resolved.track.title
            .replace(Regex("""[\\/:*?"<>|]+"""), " ")
            .trim()
            .take(80)
            .ifBlank { resolved.track.id }

        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, "$safeTitle.${resolved.ext}")
            put(MediaStore.Audio.Media.MIME_TYPE, resolved.mimeType)
            put(MediaStore.Audio.Media.TITLE, resolved.track.title)
            put(MediaStore.Audio.Media.ARTIST, resolved.track.artist)
            put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/Fahmusic")
            put(MediaStore.Audio.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) ?: return
        resolver.openOutputStream(uri)?.use { out ->
            source.inputStream().use { it.copyTo(out) }
        }
        values.clear()
        values.put(MediaStore.Audio.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
    }
}
