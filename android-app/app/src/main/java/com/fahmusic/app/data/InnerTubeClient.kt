package com.fahmusic.app.data

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * SimpMusic-inspired YouTube Music InnerTube API client.
 * Uses OkHttp + Gson already in the project (no API key and no extra dependencies required).
 */
internal object InnerTubeClient {

    enum class SearchFilter(val params: String) {
        SONGS("EgWKAQIIAWoKEAkQBRAKEAMQBA=="),
        ALBUMS("EgWKAQIYAWoKEAkQBRAKEAMQBA=="),
        ARTISTS("EgWKAQIgAWoKEAkQBRAKEAMQBA=="),
    }

    data class ArtistResult(
        val browseId: String,
        val name: String,
        val thumbnailUrl: String = "",
    )

    data class ArtistDiscography(
        val browseId: String,
        val name: String,
        val thumbnailUrl: String = "",
        val topSongs: List<Track> = emptyList(),
        val albums: List<Track> = emptyList(),
        val singles: List<Track> = emptyList(),
    )

    private const val YTM_API_BASE = "https://music.youtube.com/youtubei/v1"
    private const val YTM_ORIGIN = "https://music.youtube.com"
    private const val WEB_REMIX_VERSION = "1.20250115.01.00"
    private const val IOS_PLAYER_VERSION = "20.03.02"
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val durationRegex = Regex("""^\d{1,2}(:\d{2}){1,2}$""")

    private fun webRemixContext(region: AppRegion): JsonObject = JsonObject().apply {
        add("client", JsonObject().apply {
            addProperty("clientName", "WEB_REMIX")
            addProperty("clientVersion", WEB_REMIX_VERSION)
            addProperty("hl", "en")
            addProperty("gl", if (region == AppRegion.GLOBAL) "US" else region.code)
        })
    }

    private fun iosPlayerContext(region: AppRegion): JsonObject = JsonObject().apply {
        add("client", JsonObject().apply {
            addProperty("clientName", "IOS")
            addProperty("clientVersion", IOS_PLAYER_VERSION)
            addProperty("deviceModel", "iPhone16,2")
            addProperty("osName", "iPhone")
            addProperty("osVersion", "18.2.0.22C152")
            addProperty("hl", "en")
            addProperty("gl", if (region == AppRegion.GLOBAL) "US" else region.code)
        })
    }

    private fun post(endpoint: String, body: JsonObject, isIosPlayer: Boolean = false): JsonObject? {
        val url = "$YTM_API_BASE/$endpoint?prettyPrint=false"
        val userAgent = if (isIosPlayer) {
            "com.google.ios.youtube/$IOS_PLAYER_VERSION (iPhone16,2; U; CPU iOS 18_2_0 like Mac OS X)"
        } else {
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36"
        }
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Origin", YTM_ORIGIN)
            .header("Referer", "$YTM_ORIGIN/")
            .header("X-YouTube-Client-Name", if (isIosPlayer) "5" else "67")
            .header("X-YouTube-Client-Version", if (isIosPlayer) IOS_PLAYER_VERSION else WEB_REMIX_VERSION)
            .post(body.toString().toRequestBody(jsonMediaType))
            .build()
        return runCatching {
            OkHttpDownloader.httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) null else JsonParser.parseString(raw).asJsonObject
            }
        }.getOrNull()
    }

    /** Strictly filtered YouTube Music search (`SONGS`, `ALBUMS`, or `ARTISTS`). */
    fun searchSongs(
        query: String,
        limit: Int = 20,
        region: AppRegion = AppRegion.GLOBAL,
    ): List<Track> {
        val payload = JsonObject().apply {
            add("context", webRemixContext(region))
            addProperty("query", query)
            addProperty("params", SearchFilter.SONGS.params)
        }
        val root = post("search", payload) ?: return emptyList()
        val items = mutableListOf<JsonObject>()
        collectObjects(root, "musicResponsiveListItemRenderer", items)
        return items
            .mapNotNull(::parseResponsiveTrack)
            .distinctBy { it.id }
            .take(limit)
    }

    /** Finds an artist's official YouTube Music `browseId` (`UC...`). */
    fun searchArtists(
        query: String,
        limit: Int = 5,
        region: AppRegion = AppRegion.GLOBAL,
    ): List<ArtistResult> {
        val payload = JsonObject().apply {
            add("context", webRemixContext(region))
            addProperty("query", query)
            addProperty("params", SearchFilter.ARTISTS.params)
        }
        val root = post("search", payload) ?: return emptyList()
        val items = mutableListOf<JsonObject>()
        collectObjects(root, "musicResponsiveListItemRenderer", items)
        return items
            .mapNotNull { renderer ->
                val browseId = renderer
                    .obj("navigationEndpoint")
                    ?.obj("browseEndpoint")
                    ?.str("browseId")
                    ?.takeIf { it.startsWith("UC") }
                    ?: return@mapNotNull null
                val name = extractRunsText(
                    renderer.arr("flexColumns")
                        ?.getOrNull(0)?.asJsonObject
                        ?.obj("musicResponsiveListItemFlexColumnRenderer")
                        ?.obj("text"),
                ) ?: return@mapNotNull null
                ArtistResult(
                    browseId = browseId,
                    name = name,
                    thumbnailUrl = extractBestThumbnail(renderer.obj("thumbnail")),
                )
            }
            .distinctBy { it.browseId }
            .take(limit)
    }

    /** Official artist discography via `browse` endpoint (Top Songs, Albums, Singles). */
    fun browseArtist(
        browseId: String,
        region: AppRegion = AppRegion.GLOBAL,
    ): ArtistDiscography? {
        if (browseId.isBlank()) return null
        val payload = JsonObject().apply {
            add("context", webRemixContext(region))
            addProperty("browseId", browseId)
        }
        val root = post("browse", payload) ?: return null
        val header = root.obj("header")?.obj("musicImmersiveHeaderRenderer")
            ?: root.obj("header")?.obj("musicVisualHeaderRenderer")
        val name = extractRunsText(header?.obj("title")) ?: ""
        val thumb = extractBestThumbnail(header?.obj("thumbnail"))

        val topSongs = mutableListOf<Track>()
        val albums = mutableListOf<Track>()
        val singles = mutableListOf<Track>()

        val shelves = mutableListOf<JsonObject>()
        collectObjects(root, "musicShelfRenderer", shelves)
        shelves.forEach { shelf ->
            val rows = mutableListOf<JsonObject>()
            collectObjects(shelf, "musicResponsiveListItemRenderer", rows)
            rows.mapNotNull(::parseResponsiveTrack).forEach { track ->
                topSongs.add(if (track.artist.isBlank() && name.isNotBlank()) track.copy(artist = name) else track)
            }
        }

        val carousels = mutableListOf<JsonObject>()
        collectObjects(root, "musicCarouselShelfRenderer", carousels)
        carousels.forEach { carousel ->
            val title = extractRunsText(
                carousel.obj("header")
                    ?.obj("musicCarouselShelfBasicHeaderRenderer")
                    ?.obj("title"),
            ).orEmpty().lowercase()
            val cards = mutableListOf<JsonObject>()
            collectObjects(carousel, "musicTwoRowItemRenderer", cards)
            val parsed = cards.mapNotNull { parseTwoRowItem(it, name) }
            when {
                title.contains("album") -> albums.addAll(parsed)
                title.contains("single") || title.contains("ep") -> singles.addAll(parsed)
                title.contains("song") -> topSongs.addAll(parsed.filter { it.id.length == 11 })
            }
        }

        if (name.isBlank() && topSongs.isEmpty() && albums.isEmpty() && singles.isEmpty()) return null
        return ArtistDiscography(
            browseId = browseId,
            name = name.ifBlank { "Artist" },
            thumbnailUrl = thumb,
            topSongs = topSongs.distinctBy { it.id },
            albums = albums.distinctBy { it.id },
            singles = singles.distinctBy { it.id },
        )
    }

    /** Official-only Up Next / Autoplay Radio queue seeded by `videoId` via InnerTube `next`. */
    fun nextTracks(
        videoId: String,
        limit: Int = 18,
        region: AppRegion = AppRegion.GLOBAL,
        excludeIds: Set<String> = emptySet(),
    ): List<Track> {
        if (videoId.length != 11) return emptyList()
        val payload = JsonObject().apply {
            add("context", webRemixContext(region))
            addProperty("videoId", videoId)
            addProperty("playlistId", "RDAMVM$videoId")
            addProperty("isAudioOnly", true)
            addProperty("enablePersistentPlaylistPanel", true)
        }
        val root = post("next", payload) ?: return emptyList()
        val panels = mutableListOf<JsonObject>()
        collectObjects(root, "playlistPanelVideoRenderer", panels)
        val excluded = excludeIds + videoId
        return panels
            .mapNotNull(::parsePanelTrack)
            .filter { it.id !in excluded }
            .distinctBy { it.id }
            .take(limit)
    }

    /** Direct audio-only stream resolution via InnerTube `player` (`IOS` client, no cipher). */
    fun resolveAudioStream(
        track: Track,
        region: AppRegion = AppRegion.GLOBAL,
    ): ResolvedStream? {
        if (track.id.length != 11) return null
        val payload = JsonObject().apply {
            add("context", iosPlayerContext(region))
            addProperty("videoId", track.id)
            addProperty("contentCheckOk", true)
            addProperty("racyCheckOk", true)
        }
        val root = post("player", payload, isIosPlayer = true) ?: return null
        val status = root.obj("playabilityStatus")?.str("status")
        if (status != null && !status.equals("OK", ignoreCase = true)) return null

        val formats = root.obj("streamingData")?.arr("adaptiveFormats") ?: return null
        val best = formats
            .mapNotNull { it.takeIf(JsonElement::isJsonObject)?.asJsonObject }
            .filter { obj ->
                val mime = obj.str("mimeType").orEmpty()
                val directUrl = obj.str("url")
                mime.startsWith("audio/") && !directUrl.isNullOrBlank()
            }
            .sortedWith(
                compareByDescending<JsonObject> { obj ->
                    val mime = obj.str("mimeType").orEmpty().lowercase()
                    when {
                        mime.contains("audio/mp4") -> 3
                        mime.contains("audio/webm") || mime.contains("opus") -> 2
                        else -> 1
                    }
                }.thenByDescending { it.long("bitrate") ?: 0L },
            )
            .firstOrNull() ?: return null

        val streamUrl = best.str("url") ?: return null
        val rawMime = best.str("mimeType").orEmpty().substringBefore(";").trim().ifBlank { "audio/mp4" }
        val ext = when {
            rawMime.contains("webm") -> "webm"
            rawMime.contains("mp4") || rawMime.contains("m4a") -> "m4a"
            rawMime.contains("mpeg") -> "mp3"
            else -> "m4a"
        }
        val details = root.obj("videoDetails")
        val enriched = track.copy(
            title = details?.str("title")?.takeIf { it.isNotBlank() } ?: track.title,
            artist = details?.str("author")?.let(::cleanTopic)?.takeIf { it.isNotBlank() } ?: track.artist,
            durationSec = details?.str("lengthSeconds")?.toLongOrNull() ?: track.durationSec,
            thumbnailUrl = track.thumbnailUrl.ifBlank { extractBestThumbnail(details?.obj("thumbnail")) },
            sourceUrl = "https://www.youtube.com/watch?v=${track.id}",
        )
        return ResolvedStream(
            track = enriched,
            streamUrl = streamUrl,
            ext = ext,
            mimeType = rawMime,
            expiresAtMs = System.currentTimeMillis() + 20L * 60L * 1000L,
        )
    }

    // ---------- JSON parsers ----------

    private fun parseResponsiveTrack(renderer: JsonObject): Track? {
        val vid = renderer.obj("playlistItemData")?.str("videoId")
            ?: renderer.obj("overlay")
                ?.obj("musicItemThumbnailOverlayRenderer")
                ?.obj("content")
                ?.obj("musicPlayButtonRenderer")
                ?.obj("playNavigationEndpoint")
                ?.obj("watchEndpoint")
                ?.str("videoId")
            ?: return null
        if (vid.length != 11) return null

        val flex = renderer.arr("flexColumns") ?: return null
        val title = extractRunsText(
            flex.getOrNull(0)?.asJsonObject
                ?.obj("musicResponsiveListItemFlexColumnRenderer")
                ?.obj("text"),
        )?.trim().orEmpty()
        if (title.isBlank()) return null

        val metaRuns = flex.getOrNull(1)?.asJsonObject
            ?.obj("musicResponsiveListItemFlexColumnRenderer")
            ?.obj("text")
            ?.arr("runs")
        val parts = metaRuns?.mapNotNull { run ->
            run.takeIf(JsonElement::isJsonObject)?.asJsonObject?.str("text")?.trim()
        }?.filter { it.isNotBlank() && it != "•" && it != "·" && it != "," }.orEmpty()

        val durationText = parts.lastOrNull { durationRegex.matches(it) }
        val nonDuration = parts.filterNot {
            durationRegex.matches(it) ||
                it.equals("Song", ignoreCase = true) ||
                it.equals("Video", ignoreCase = true) ||
                it.equals("Single", ignoreCase = true) ||
                it.endsWith("plays", ignoreCase = true) ||
                it.endsWith("views", ignoreCase = true)
        }
        val artist = cleanTopic(nonDuration.firstOrNull().orEmpty()).ifBlank { "Unknown Artist" }
        val album = nonDuration.getOrNull(1).orEmpty()

        return Track(
            id = vid,
            title = title,
            artist = artist,
            album = album,
            durationSec = parseClock(durationText),
            thumbnailUrl = extractBestThumbnail(renderer.obj("thumbnail")).ifBlank {
                "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
            },
            sourceUrl = "https://www.youtube.com/watch?v=$vid",
        )
    }

    private fun parseTwoRowItem(renderer: JsonObject, fallbackArtist: String): Track? {
        val nav = renderer.obj("navigationEndpoint")
        val vid = nav?.obj("watchEndpoint")?.str("videoId")
        val browseId = nav?.obj("browseEndpoint")?.str("browseId")
        val id = vid ?: browseId ?: return null
        val title = extractRunsText(renderer.obj("title")) ?: return null
        val sub = extractRunsText(renderer.obj("subtitle")).orEmpty()
        return Track(
            id = id,
            title = title,
            artist = fallbackArtist.ifBlank { cleanTopic(sub) }.ifBlank { "Unknown Artist" },
            album = if (vid == null) title else sub,
            durationSec = 0L,
            thumbnailUrl = extractBestThumbnail(renderer.obj("thumbnailRenderer")),
            sourceUrl = if (vid != null) "https://www.youtube.com/watch?v=$vid" else "",
        )
    }

    private fun parsePanelTrack(renderer: JsonObject): Track? {
        val vid = renderer.str("videoId") ?: return null
        if (vid.length != 11) return null
        val title = extractRunsText(renderer.obj("title")) ?: return null
        val artist = cleanTopic(extractRunsText(renderer.obj("shortBylineText")).orEmpty())
            .ifBlank { "Unknown Artist" }
        val dur = parseClock(extractRunsText(renderer.obj("lengthText")))
        return Track(
            id = vid,
            title = title,
            artist = artist,
            durationSec = dur,
            thumbnailUrl = extractBestThumbnail(renderer.obj("thumbnail")).ifBlank {
                "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
            },
            sourceUrl = "https://www.youtube.com/watch?v=$vid",
        )
    }

    private fun collectObjects(el: JsonElement?, targetKey: String, out: MutableList<JsonObject>) {
        if (el == null || el.isJsonNull) return
        when {
            el.isJsonObject -> {
                val obj = el.asJsonObject
                if (obj.has(targetKey) && obj.get(targetKey).isJsonObject) {
                    out.add(obj.getAsJsonObject(targetKey))
                }
                for ((_, v) in obj.entrySet()) {
                    collectObjects(v, targetKey, out)
                }
            }
            el.isJsonArray -> {
                for (item in el.asJsonArray) {
                    collectObjects(item, targetKey, out)
                }
            }
        }
    }

    private fun extractRunsText(obj: JsonObject?): String? {
        if (obj == null) return null
        obj.str("simpleText")?.let { return it }
        val runs = obj.arr("runs") ?: return null
        val joined = runs.mapNotNull { it.takeIf(JsonElement::isJsonObject)?.asJsonObject?.str("text") }
            .joinToString("")
            .trim()
        return joined.ifBlank { null }
    }

    private fun extractBestThumbnail(thumbContainer: JsonObject?): String {
        if (thumbContainer == null) return ""
        val arr = thumbContainer.obj("musicThumbnailRenderer")?.obj("thumbnail")?.arr("thumbnails")
            ?: thumbContainer.arr("thumbnails")
            ?: return ""
        return arr.mapNotNull { it.takeIf(JsonElement::isJsonObject)?.asJsonObject?.str("url") }
            .lastOrNull()
            .orEmpty()
    }

    private fun cleanTopic(raw: String): String =
        raw.replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
            .substringBefore(" • ")
            .trim()

    private fun parseClock(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val parts = raw.split(':').mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60L + parts[1]
            3 -> parts[0] * 3600L + parts[1] * 60L + parts[2]
            else -> 0L
        }
    }

    private fun JsonObject.obj(key: String): JsonObject? =
        get(key)?.takeIf { it.isJsonObject }?.asJsonObject

    private fun JsonObject.arr(key: String): JsonArray? =
        get(key)?.takeIf { it.isJsonArray }?.asJsonArray

    private fun JsonObject.str(key: String): String? =
        get(key)?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString

    private fun JsonObject.long(key: String): Long? =
        get(key)?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.runCatching { asLong }?.getOrNull()

    private fun JsonArray.getOrNull(index: Int): JsonElement? =
        if (index in 0 until size()) get(index) else null
}
