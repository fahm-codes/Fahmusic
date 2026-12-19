package com.fahmusic.app.data

import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.util.concurrent.ConcurrentHashMap

class YouTubeRepository {

    // ponytail: in-memory TTL cache for resolved streams; URLs expire naturally after ~20m.
    private val streamCache = ConcurrentHashMap<String, ResolvedStream>()
    private val streamTtlMs = 20L * 60L * 1000L

    private val videoIdRegex = Regex("""(?:[?&]v=|youtu\.be/|/shorts/)([A-Za-z0-9_-]{11})""")
    private val cleanTitleRegex = Regex(
        """\s*[\(\[](?:official\s*(?:music\s*)?video|official\s*audio|lyric(?:s)?(?:\s*video)?|hd|4k|mv|full\s*video|audio)[\)\]]""",
        RegexOption.IGNORE_CASE,
    )
    private val lrcLineRegex = Regex("""\[(\d+):(\d+(?:\.\d+)?)\](.*)""")

    val radioStations = listOf(
        RadioStation("radio-bd-betar", "Bangladesh Betar", "Live Radio • Dhaka", "https://stream.zeno.fm/49e4y2f3h48uv", 0xFFFF6B6BL),
        RadioStation("radio-dhaka-fm", "Dhaka FM 90.4", "Live Radio • Bangla", "https://stream.zeno.fm/09w2a3f3h48uv", 0xFF2E77D0L),
        RadioStation("radio-bangla-hits", "Bangla Classic Hits", "24/7 Non-Stop Radio", "https://stream.zeno.fm/f3wvbbqmdg8uv", 0xFFE13300L),
        RadioStation("radio-lofi-chill", "Late Night Lo-Fi", "Chill Beats Radio", "https://streams.ilovemusic.de/iloveradio17.mp3", 0xFF8D67ABL),
    )

    val browseCategories = listOf(
        "Bangla Hits" to 0xFFE8115BL,
        "Band & Rock" to 0xFF148A08L,
        "Rabindra" to 0xFF8D67ABL,
        "Nazrul Geeti" to 0xFFBC5900L,
        "Lo-Fi Chill" to 0xFF509BF5L,
        "Hindi Hits" to 0xFFDC148CL,
        "Audiobooks" to 0xFF0284C7L,
        "Islamic" to 0xFF477D95L,
    )

    private val homeQueries = listOf(
        "Made For You" to "bangla hit songs audio",
        "Jump back in" to "bangla band classic songs",
        "Trending now" to "top viral songs audio",
        "Peaceful & Acoustic" to "rabindra sangeet acoustic",
    )

    suspend fun loadHomeSections(): List<HomeSection> = coroutineScope {
        homeQueries.map { (label, query) ->
            async(Dispatchers.IO) {
                val tracks = runCatching { searchTracks(query, 10) }.getOrDefault(emptyList())
                HomeSection(title = label, query = query, tracks = tracks)
            }
        }.awaitAll().filter { it.tracks.isNotEmpty() }
    }

    suspend fun loadAudiobooks(limit: Int = 16): List<Track> =
        runCatching { searchTracks("bangla audiobook golpo full audio", limit) }.getOrDefault(emptyList())

    suspend fun searchTracks(query: String, limit: Int = 20): List<Track> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isEmpty()) return@withContext emptyList()
            val qh = ServiceList.YouTube.searchQHFactory.fromQuery(clean)
            val info = SearchInfo.getInfo(ServiceList.YouTube, qh)
            info.relatedItems
                .filterIsInstance<StreamInfoItem>()
                .mapNotNull { it.toTrack() }
                .distinctBy { it.id }
                .take(limit)
        }

    suspend fun resolveStream(track: Track, forceRefresh: Boolean = false): ResolvedStream =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            if (!forceRefresh) {
                streamCache[track.id]?.takeIf { it.expiresAtMs > now }?.let { return@withContext it }
            }

            val url = track.sourceUrl.ifBlank { "https://www.youtube.com/watch?v=${track.id}" }
            val info = StreamInfo.getInfo(ServiceList.YouTube, url)
            val bestAudio = info.audioStreams
                .filter { !it.content.isNullOrBlank() }
                .sortedWith(
                    compareByDescending<org.schabi.newpipe.extractor.stream.AudioStream> {
                        val suffix = it.format?.suffix?.lowercase() ?: ""
                        when (suffix) {
                            "m4a" -> 3
                            "opus", "webm" -> 2
                            else -> 1
                        }
                    }.thenByDescending { it.averageBitrate },
                )
                .firstOrNull()
                ?: error("Audio stream not found.")

            val ext = bestAudio.format?.suffix?.lowercase()?.takeIf { it.isNotBlank() } ?: "m4a"
            val mime = bestAudio.format?.mimeType?.takeIf { it.isNotBlank() } ?: "audio/mp4"
            val thumb = info.thumbnails.lastOrNull()?.url ?: track.thumbnailUrl.ifBlank { fallbackThumb(track.id) }
            val enrichedTrack = track.copy(
                title = info.name.ifBlank { track.title },
                artist = cleanArtist(info.uploaderName.ifBlank { track.artist }),
                durationSec = if (info.duration > 0) info.duration else track.durationSec,
                thumbnailUrl = thumb,
                sourceUrl = url,
            )

            ResolvedStream(
                track = enrichedTrack,
                streamUrl = bestAudio.content,
                ext = ext,
                mimeType = mime,
                expiresAtMs = now + streamTtlMs,
            ).also { streamCache[track.id] = it }
        }

    suspend fun getRadioTracks(seed: Track, limit: Int = 15): List<Track> =
        withContext(Dispatchers.IO) {
            if (seed.isLiveRadio) return@withContext emptyList()
            val url = seed.sourceUrl.ifBlank { "https://www.youtube.com/watch?v=${seed.id}" }
            val related = runCatching {
                val info = StreamInfo.getInfo(ServiceList.YouTube, url)
                info.relatedItems
                    .filterIsInstance<StreamInfoItem>()
                    .mapNotNull { it.toTrack() }
                    .filter { it.id != seed.id }
            }.getOrDefault(emptyList())

            if (related.isNotEmpty()) {
                return@withContext related.distinctBy { it.id }.take(limit)
            }

            runCatching {
                searchTracks("${seed.artist} ${seed.title} song", limit + 4)
                    .filter { it.id != seed.id }
                    .take(limit)
            }.getOrDefault(emptyList())
        }

    suspend fun fetchLyrics(track: Track): LyricsResult = withContext(Dispatchers.IO) {
        if (track.isLiveRadio) return@withContext LyricsResult(found = false)
        val cleanTitle = cleanLyricsQuery(track.title)
        val cleanArtist = cleanLyricsQuery(track.artist)
        if (cleanTitle.isBlank()) return@withContext LyricsResult(found = false)

        val candidates = listOf(
            "https://lrclib.net/api/search".toHttpUrl().newBuilder()
                .addQueryParameter("track_name", cleanTitle)
                .apply {
                    if (cleanArtist.isNotBlank() && cleanArtist != "Unknown Artist") {
                        addQueryParameter("artist_name", cleanArtist)
                    }
                }
                .build(),
            "https://lrclib.net/api/search".toHttpUrl().newBuilder()
                .addQueryParameter("q", cleanTitle)
                .build(),
        )

        for (httpUrl in candidates) {
            val req = Request.Builder()
                .url(httpUrl)
                .header("User-Agent", "Fahmusic-Android/1.0")
                .build()
            val parsed = runCatching {
                OkHttpDownloader.httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val raw = resp.body?.string() ?: return@use null
                    val arr = JsonParser.parseString(raw).asJsonArray
                    arr.firstOrNull { el ->
                        val o = el.asJsonObject
                        val synced = o.get("syncedLyrics")?.takeIf { !it.isJsonNull }?.asString
                        val plain = o.get("plainLyrics")?.takeIf { !it.isJsonNull }?.asString
                        !synced.isNullOrBlank() || !plain.isNullOrBlank()
                    }?.asJsonObject
                }
            }.getOrNull()

            if (parsed != null) {
                val syncedRaw = parsed.get("syncedLyrics")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                val plainRaw = parsed.get("plainLyrics")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                return@withContext LyricsResult(
                    found = true,
                    synced = parseLrc(syncedRaw),
                    plain = plainRaw,
                )
            }
        }
        LyricsResult(found = false)
    }

    private fun StreamInfoItem.toTrack(): Track? {
        val id = extractVideoId(url) ?: return null
        val cleanName = name?.trim().orEmpty()
        if (cleanName.isBlank()) return null
        val thumb = thumbnails.lastOrNull()?.url?.takeIf { it.isNotBlank() } ?: fallbackThumb(id)
        return Track(
            id = id,
            title = cleanName,
            artist = cleanArtist(uploaderName ?: "Unknown Artist"),
            durationSec = if (duration > 0) duration else 0L,
            thumbnailUrl = thumb,
            sourceUrl = "https://www.youtube.com/watch?v=$id",
        )
    }

    private fun extractVideoId(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return videoIdRegex.find(url)?.groupValues?.getOrNull(1)
    }

    private fun cleanArtist(raw: String): String =
        raw.replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "").trim()
            .ifBlank { "Unknown Artist" }

    private fun cleanLyricsQuery(raw: String): String =
        raw.replace(cleanTitleRegex, "")
            .replace(Regex("""\s*\|.*$"""), "")
            .replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
            .trim()

    private fun parseLrc(lrc: String): List<LyricLine> {
        if (lrc.isBlank()) return emptyList()
        return lrc.lines().mapNotNull { line ->
            val m = lrcLineRegex.find(line) ?: return@mapNotNull null
            val min = m.groupValues[1].toLongOrNull() ?: return@mapNotNull null
            val sec = m.groupValues[2].toDoubleOrNull() ?: return@mapNotNull null
            val text = m.groupValues[3].trim()
            if (text.isBlank()) null else LyricLine((min * 60_000L + (sec * 1000.0).toLong()), text)
        }
    }

    private fun fallbackThumb(videoId: String): String =
        "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
}
