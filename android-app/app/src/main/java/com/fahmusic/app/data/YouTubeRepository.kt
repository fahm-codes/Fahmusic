package com.fahmusic.app.data

import android.text.Html
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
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

    private data class TasteShelf(
        val title: String,
        val artists: List<String>,
        val seedQueries: List<String>,
    )

    private data class ArtistAffinity(
        val artist: String,
        val score: Double,
    )

    private data class ShelfCandidate(
        val originalIndex: Int,
        val shelf: TasteShelf,
        val topArtist: ArtistAffinity?,
        val score: Double,
    )

    // ponytail: in-memory TTL cache for resolved streams; URLs expire naturally after ~20m.
    private val streamCache = ConcurrentHashMap<String, ResolvedStream>()
    private val streamTtlMs = 20L * 60L * 1000L

    private val videoIdRegex = Regex("""(?:[?&]v=|youtu\.be/|/shorts/)([A-Za-z0-9_-]{11})""")
    private val cleanTitleRegex = Regex(
        """\s*[\(\[](?:official\s*(?:music\s*)?video|official\s*audio|lyric(?:s)?(?:\s*video)?|hd|4k|mv|full\s*video|audio)[\)\]]""",
        RegexOption.IGNORE_CASE,
    )
    private val lrcLineRegex = Regex("""\[(\d+):(\d+(?:\.\d+)?)\](.*)""")
    private val spotifyPlaylistUrlRegex = Regex("""^https://open\.spotify\.com/playlist/([A-Za-z0-9]+)(?:[/?#].*)?$""")
    private val spotifyTrackRowRegex = Regex("""<li\b[^>]*data-testid="tracklist-row-\d+"[^>]*>(.*?)</li>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val spotifyTitleRegex = Regex("""<h3\b[^>]*>(.*?)</h3>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val spotifyArtistRegex = Regex("""<h4\b[^>]*>(.*?)</h4>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val spotifyDurationRegex = Regex("""data-testid="duration-cell"[^>]*>(.*?)</div>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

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

    private val tasteShelves = listOf(
        TasteShelf(
            title = "Bangla Bands & Indie",
            artists = listOf(
                "BAGDHARA", "Odd Signature", "Shunno", "Highway", "Aftermath Bangladesh",
                "Band Lalon", "Warfaze", "Shironamhin", "Ashes Bangladesh", "Level Five",
                "AvoidRafa", "Anupam Roy", "Rupam Islam", "Lagnajita Chakraborty",
                "Habib Wahid", "Minar Rahman", "Arnob", "Anweshaa", "Sanjoy",
                "Pritom Hasan", "Shibu", "Shitom Ahmed", "Angel Noor",
            ),
            seedQueries = listOf(
                "Amar Kobita BAGDHARA",
                "Sritir Chera Pata Odd Signature",
                "Pochish Bochhor BAGDHARA",
                "Shotto BAGDHARA",
                "Bangla Pop",
                "Hot Hits Bangladesh",
                "BAGDHARA Mix",
                "BAGDHARA Radio",
                "Band Lalon Radio",
                "Odd Signature Radio",
                "Highway Radio",
                "Anupam Roy Radio",
                "Habib Wahid Radio",
                "This Is Highway",
            ),
        ),
        TasteShelf(
            title = "Pakistani & Coke Studio",
            artists = listOf(
                "Murtaza Qizilbash", "Samar Jafri", "Abdul Hannan", "Kaavish", "Maanu",
                "Annural Khalid", "Ali Zafar", "Quratulain Balouch", "Bayaan", "Atif Aslam",
                "Rahat Fateh Ali Khan", "Farhan Saeed", "Nusrat Fateh Ali Khan", "Shilpa Rao",
                "Nabeel Shaukat", "Zain Zohaib", "aleemrk", "Nehaal Naseem", "The Rish",
                "Ahmad Hassan", "Asim Azhar",
            ),
            seedQueries = listOf(
                "Bhool Murtaza Qizilbash",
                "Chalo Door Kahin Samar Jafri",
                "Khasara Murtaza Qizilbash",
                "Jhol Coke Studio",
                "Coke Studio Season 10 Episode 03",
                "Best of: Coke Studio",
                "Murtaza Qizilbash Mix",
                "Murtaza Qizilbash Radio",
                "Samar Jafri Mix",
                "Ahmad Hassan Mix",
                "This Is Murtaza Qizilbash",
                "This Is Ali Zafar",
                "Punjabi Sauce",
                "New Pakistani Pop",
                "South Asian Sufi",
            ),
        ),
        TasteShelf(
            title = "Hindi Romance & OSTs",
            artists = listOf(
                "Pritam", "Vishal Mishra", "Arijit Singh", "Navjot Ahuja", "Vishal-Shekhar",
                "Garvit-Priyansh", "Amaal Mallik", "Anuv Jain", "Faheem Abdullah",
                "Ram Sampath", "Rekha Bhardwaj", "MYNK", "Havi",
            ),
            seedQueries = listOf(
                "Khat Navjot Ahuja",
                "Aankhein Garvit-Priyansh",
                "Ek Naya Dil",
                "Mera Yaara",
                "Tu Mera Sukoon Hai",
                "Ek Villain",
                "Paap",
                "Best of Romance: Atif Aslam",
                "Romantic - Hindi radio station",
                "Chai & Chill",
                "Musafir Cafe Songs",
            ),
        ),
        TasteShelf(
            title = "Crossover",
            artists = listOf("The Weeknd", "Ariana Grande", "Future", "Doja Cat"),
            seedQueries = listOf(
                "The Weeknd Radio",
                "The Weeknd",
                "Ariana Grande",
                "Future",
                "Doja Cat",
            ),
        ),
    )

    suspend fun loadHomeSections(
        recentTracks: List<Track> = emptyList(),
        likedTracks: List<Track> = emptyList(),
        importedTracks: List<Track> = emptyList(),
        playCountsByTrack: Map<String, Int> = emptyMap(),
    ): List<HomeSection> = coroutineScope {
        val candidates = tasteShelves.mapIndexed { index, shelf ->
            val affinities = shelf.artists.mapNotNull { artist ->
                artistAffinity(artist, recentTracks, likedTracks, importedTracks, playCountsByTrack)
            }
            ShelfCandidate(
                originalIndex = index,
                shelf = shelf,
                topArtist = affinities.maxByOrNull { it.score },
                score = affinities.sumOf { it.score },
            )
        }.sortedWith(compareByDescending<ShelfCandidate> { it.score }.thenBy { it.originalIndex })
        val dayIndex = (System.currentTimeMillis() / 86_400_000L).toInt()

        candidates.map { candidate ->
            val query = candidate.topArtist?.let { affinity ->
                val artistSeeds = candidate.shelf.seedQueries.filter {
                    it.contains(affinity.artist, ignoreCase = true)
                }
                if (artistSeeds.isEmpty()) {
                    "${affinity.artist} songs"
                } else {
                    artistSeeds[Math.floorMod(dayIndex, artistSeeds.size)]
                }
            } ?: run {
                val offset = dayIndex + candidate.originalIndex
                candidate.shelf.seedQueries[Math.floorMod(offset, candidate.shelf.seedQueries.size)]
            }

            async(Dispatchers.IO) {
                val tracks = try {
                    searchTracks(query, 10)
                } catch (error: Exception) {
                    if (error is CancellationException) throw error
                    emptyList()
                }
                HomeSection(
                    title = candidate.shelf.title,
                    query = query,
                    tracks = tracks,
                )
            }
        }.awaitAll().filter { it.tracks.isNotEmpty() }
    }

    private fun artistAffinity(
        artist: String,
        recentTracks: List<Track>,
        likedTracks: List<Track>,
        importedTracks: List<Track>,
        playCountsByTrack: Map<String, Int>,
    ): ArtistAffinity? {
        var score = 0.0
        val recentCount = recentTracks.size.coerceAtLeast(1)
        recentTracks.forEachIndexed { index, track ->
            if (trackMatchesArtist(track, artist)) {
                val recency = 2.5 * (recentCount - index).toDouble() / recentCount
                val repeatWeight = (playCountsByTrack[track.id] ?: 0).coerceAtMost(10) * 0.4
                score += recency + repeatWeight
            }
        }
        likedTracks.filter { trackMatchesArtist(it, artist) }.forEach { track ->
            val repeatWeight = (playCountsByTrack[track.id] ?: 0).coerceAtMost(10) * 0.4
            score += 4.0 + repeatWeight
        }
        importedTracks.filter { trackMatchesArtist(it, artist) }.forEach { track ->
            val repeatWeight = (playCountsByTrack[track.id] ?: 0).coerceAtMost(10) * 0.4
            score += 2.0 + repeatWeight
        }
        return if (score > 0) ArtistAffinity(artist, score) else null
    }

    private fun trackMatchesArtist(track: Track, artist: String): Boolean =
        "${track.artist} ${track.title} ${track.album}".contains(artist, ignoreCase = true)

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

            val isSpotifyImported = track.id.startsWith("spotify_") && track.sourceUrl.isBlank()
            val sourceTrack = if (isSpotifyImported) {
                searchTracks("${track.title} ${track.artist} audio", 1).firstOrNull()
                    ?: error("No playable match found for “${track.title}”.")
            } else {
                track
            }
            val url = sourceTrack.sourceUrl.ifBlank { "https://www.youtube.com/watch?v=${sourceTrack.id}" }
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
            val thumb = track.thumbnailUrl.ifBlank {
                info.thumbnails.lastOrNull()?.url ?: fallbackThumb(track.id)
            }
            val enrichedTrack = track.copy(
                title = if (isSpotifyImported) track.title else info.name.ifBlank { track.title },
                artist = if (isSpotifyImported) track.artist else cleanArtist(info.uploaderName.ifBlank { track.artist }),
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

    suspend fun importSpotifyPlaylist(link: String): ImportedSpotifyPlaylist =
        withContext(Dispatchers.IO) {
            val playlistId = spotifyPlaylistUrlRegex.matchEntire(link.trim())?.groupValues?.getOrNull(1)
                ?: error("Paste a public Spotify playlist URL.")
            val canonicalUrl = "https://open.spotify.com/playlist/$playlistId"
            val metadataUrl = "https://open.spotify.com/oembed".toHttpUrl().newBuilder()
                .addQueryParameter("url", canonicalUrl)
                .build()
            val metadataRequest = Request.Builder()
                .url(metadataUrl)
                .header("User-Agent", "Fahmusic-Android/1.0")
                .build()
            val metadata = OkHttpDownloader.httpClient.newCall(metadataRequest).execute().use { response ->
                if (!response.isSuccessful) error("Spotify could not load this playlist (${response.code}).")
                JsonParser.parseString(response.body?.string().orEmpty()).asJsonObject
            }
            val name = metadata.get("title")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
            val coverUrl = metadata.get("thumbnail_url")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
            if (name.isBlank()) error("Spotify did not return playlist details.")

            val embedRequest = Request.Builder()
                .url("https://open.spotify.com/embed/playlist/$playlistId")
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/131.0 Mobile Safari/537.36")
                .build()
            val html = OkHttpDownloader.httpClient.newCall(embedRequest).execute().use { response ->
                if (!response.isSuccessful) error("Could not read the public Spotify playlist (${response.code}).")
                response.body?.string().orEmpty()
            }
            val tracks = spotifyTrackRowRegex.findAll(html)
                .mapIndexedNotNull { index, match ->
                    val row = match.groupValues[1]
                    val title = spotifyTitleRegex.find(row)?.groupValues?.getOrNull(1)?.let(::decodeSpotifyText).orEmpty()
                    val artist = spotifyArtistRegex.find(row)?.groupValues?.getOrNull(1)?.let(::decodeSpotifyText).orEmpty()
                    val duration = spotifyDurationRegex.find(row)?.groupValues?.getOrNull(1)?.let(::decodeSpotifyText).orEmpty()
                    if (title.isBlank() || artist.isBlank()) return@mapIndexedNotNull null
                    Track(
                        id = "spotify_${playlistId}_$index",
                        title = title,
                        artist = artist,
                        album = "",
                        durationSec = parseDuration(duration),
                        thumbnailUrl = coverUrl,
                    )
                }
                .take(200)
                .toList()
            if (tracks.isEmpty()) error("Spotify returned no public track listing for this playlist.")
            ImportedSpotifyPlaylist(playlistId, name, coverUrl, tracks)
        }

    private fun decodeSpotifyText(raw: String): String =
        Html.fromHtml(raw.replace(Regex("<[^>]+>"), ""), Html.FROM_HTML_MODE_LEGACY)
            .toString()
            .replace('\u00a0', ' ')
            .trim()

    private fun parseDuration(raw: String): Long {
        val parts = raw.split(':').mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60L + parts[1]
            3 -> parts[0] * 3600L + parts[1] * 60L + parts[2]
            else -> 0L
        }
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
