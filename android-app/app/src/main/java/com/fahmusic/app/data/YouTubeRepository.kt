package com.fahmusic.app.data

import android.text.Html
import com.fahmusic.app.BuildConfig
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
    private val isoDurationRegex = Regex("""PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?""")
    private val cleanTitleRegex = Regex(
        """\s*[\(\[](?:official\s*(?:music\s*)?video|official\s*audio|lyric(?:s)?(?:\s*video)?|hd|4k|mv|full\s*video|audio)[\)\]]""",
        RegexOption.IGNORE_CASE,
    )
    private val negativeMusicKeywords = listOf(
        "cover", "live", "acoustic", "karaoke", "reaction", "unplugged",
        "mashup", "jukebox", "nonstop", "non-stop", "full album", "compilation",
        "playlist", "1 hour", "2 hour", "3 hour", "lesson", "grammar",
        "tutorial", "explained", "lecture", "syllabus", "class ", "chapter ",
        "byakoron", "ব্যাকরণ", "সমাস", "ক্লাস",
        "short film", "natok", "telefilm", "drama", "web series", "vlog", "prank",
    )
    private val lrcLineRegex = Regex("""\[(\d+):(\d+(?:\.\d+)?)\](.*)""")
    private val spotifyPlaylistUrlRegex = Regex("""^https://open\.spotify\.com/playlist/([A-Za-z0-9]+)(?:[/?#].*)?$""")
    private val spotifyTrackRowRegex = Regex("""<li\b[^>]*data-testid="tracklist-row-\d+"[^>]*>(.*?)</li>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val spotifyTitleRegex = Regex("""<h3\b[^>]*>(.*?)</h3>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val spotifyArtistRegex = Regex("""<h4\b[^>]*>(.*?)</h4>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val spotifyDurationRegex = Regex("""data-testid="duration-cell"[^>]*>(.*?)</div>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

    // Live FM stations removed — Radio tab now uses Spotify-style Auto-Generated Song/Artist Radio.
    val browseCategories = listOf(
        "Bangla Hits" to 0xFFE8115BL,
        "Global Top 50" to 0xFF148A08L,
        "Band & Rock" to 0xFF8D67ABL,
        "Hindi Romance" to 0xFFBC5900L,
        "Lo-Fi Chill" to 0xFF509BF5L,
        "Coke Studio" to 0xFFDC148CL,
        "Audiobooks" to 0xFF0284C7L,
        "Pop & R&B" to 0xFF477D95L,
    )

    private val regionalTrendingQueries = mapOf(
        AppRegion.BD to ("Trending in Bangladesh" to "bangla hit songs official audio"),
        AppRegion.IN to ("Trending in India" to "hindi bollywood hit songs official audio"),
        AppRegion.PK to ("Trending in Pakistan" to "pakistani pop coke studio official audio"),
        AppRegion.GB to ("Trending in UK" to "uk top hits official audio"),
        AppRegion.US to ("Trending in US" to "billboard hot 100 official audio"),
        AppRegion.CA to ("Trending in Canada" to "canada top hits official audio"),
        AppRegion.AU to ("Trending in Australia" to "australia top hits official audio"),
        AppRegion.AE to ("Trending in UAE" to "arabic english top hits official audio"),
        AppRegion.JP to ("Trending in Japan" to "j-pop top hits official audio"),
        AppRegion.KR to ("Trending in South Korea" to "k-pop top hits official audio"),
        AppRegion.GLOBAL to ("Global Top Hits" to "global top music hits official audio"),
    )

    private val tasteShelves = listOf(
        TasteShelf(
            title = "Bangla Bands & Indie",
            artists = listOf(
                "BAGDHARA", "Odd Signature", "Shunno", "Highway", "Aftermath Bangladesh",
                "Band Lalon", "Warfaze", "Shironamhin", "Ashes Bangladesh", "Level Five",
                "AvoidRafa", "Anupam Roy", "Rupam Islam", "Habib Wahid", "Minar Rahman",
                "Arnob", "Pritom Hasan",
            ),
            seedQueries = listOf(
                "Amar Kobita BAGDHARA official audio",
                "Sritir Chera Pata Odd Signature audio",
                "Warfaze official audio",
                "Shironamhin official audio",
                "Habib Wahid official audio",
                "Pritom Hasan official audio",
            ),
        ),
        TasteShelf(
            title = "Pakistani & Coke Studio",
            artists = listOf(
                "Murtaza Qizilbash", "Samar Jafri", "Abdul Hannan", "Kaavish", "Maanu",
                "Annural Khalid", "Ali Zafar", "Bayaan", "Atif Aslam", "Rahat Fateh Ali Khan",
                "Farhan Saeed", "Asim Azhar",
            ),
            seedQueries = listOf(
                "Jhol Coke Studio official audio",
                "Chalo Door Kahin Samar Jafri audio",
                "Bhool Murtaza Qizilbash audio",
                "Atif Aslam official audio",
                "Kaavish official audio",
            ),
        ),
        TasteShelf(
            title = "Hindi Romance & OSTs",
            artists = listOf(
                "Pritam", "Vishal Mishra", "Arijit Singh", "Navjot Ahuja", "Vishal-Shekhar",
                "Garvit-Priyansh", "Amaal Mallik", "Anuv Jain", "Faheem Abdullah",
            ),
            seedQueries = listOf(
                "Khat Navjot Ahuja audio",
                "Arijit Singh official audio",
                "Anuv Jain official audio",
                "Vishal Mishra official audio",
            ),
        ),
        TasteShelf(
            title = "Global Pop & Crossover",
            artists = listOf("The Weeknd", "Ariana Grande", "Billie Eilish", "Dua Lipa", "Bruno Mars", "Doja Cat"),
            seedQueries = listOf(
                "The Weeknd official audio",
                "Billie Eilish official audio",
                "Dua Lipa official audio",
                "Bruno Mars official audio",
            ),
        ),
    )

    suspend fun loadHomeSections(
        recentTracks: List<Track> = emptyList(),
        likedTracks: List<Track> = emptyList(),
        importedTracks: List<Track> = emptyList(),
        playCountsByTrack: Map<String, Int> = emptyMap(),
        region: AppRegion = AppRegion.BD,
        apiKey: String = "",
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

        val regional = regionalTrendingQueries[region] ?: regionalTrendingQueries[AppRegion.GLOBAL]!!
        val regionalJob = async(Dispatchers.IO) {
            val tracks = runSafeSearch(regional.second, 20, region, apiKey)
            HomeSection(title = regional.first, query = regional.second, tracks = tracks)
        }

        val shelfJobs = candidates.map { candidate ->
            val query = candidate.topArtist?.let { affinity ->
                val artistSeeds = candidate.shelf.seedQueries.filter {
                    it.contains(affinity.artist, ignoreCase = true)
                }
                if (artistSeeds.isEmpty()) {
                    "${affinity.artist} official audio"
                } else {
                    artistSeeds[Math.floorMod(dayIndex, artistSeeds.size)]
                }
            } ?: run {
                val offset = dayIndex + candidate.originalIndex
                candidate.shelf.seedQueries[Math.floorMod(offset, candidate.shelf.seedQueries.size)]
            }

            async(Dispatchers.IO) {
                val tracks = runSafeSearch(query, 20, region, apiKey)
                HomeSection(title = candidate.shelf.title, query = query, tracks = tracks)
            }
        }

        (listOf(regionalJob) + shelfJobs).awaitAll().filter { it.tracks.isNotEmpty() }
    }

    private suspend fun runSafeSearch(
        query: String,
        limit: Int,
        region: AppRegion,
        apiKey: String,
    ): List<Track> = try {
        searchTracks(query, limit, region = region, apiKey = apiKey, musicOnly = true)
    } catch (error: Exception) {
        if (error is CancellationException) throw error
        emptyList()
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

    suspend fun loadAudiobooks(limit: Int = 16, region: AppRegion = AppRegion.BD): List<Track> {
        val query = if (region == AppRegion.BD || region == AppRegion.IN) {
            "bangla audiobook golpo full audio"
        } else {
            "full audiobook classic story"
        }
        return runCatching {
            searchTracks(query, limit, region = region, musicOnly = false)
        }.getOrDefault(emptyList())
    }

    suspend fun searchTracks(
        query: String,
        limit: Int = 20,
        region: AppRegion = AppRegion.GLOBAL,
        apiKey: String = "",
        musicOnly: Boolean = true,
    ): List<Track> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty()) return@withContext emptyList()

        // 1. Primary: YouTube Music InnerTube SONGS filter (official studio/Topic releases, no API key needed)
        if (musicOnly) {
            val ytMusicHits = runCatching {
                InnerTubeClient.searchSongs(clean, limit * 2, region)
                    .filter(::isValidSingleMusicTrack)
                    .distinctBy { it.id }
                    .take(limit)
            }.getOrNull()
            if (!ytMusicHits.isNullOrEmpty()) return@withContext ytMusicHits
        }

        // 2. Secondary (optional): YouTube Data API v3 when user provides a key
        val effectiveKey = apiKey.trim().ifBlank { BuildConfig.YOUTUBE_API_KEY }
        if (musicOnly && effectiveKey.isNotBlank()) {
            val apiResults = runCatching {
                searchYouTubeDataApi(clean, limit, region, effectiveKey)
            }.getOrNull()
            if (!apiResults.isNullOrEmpty()) return@withContext apiResults
        }

        // 3. Fallback: NewPipeExtractor with strict single-track + negative keyword filtering
        val extractorQuery = if (musicOnly) {
            "$clean song -cover -live -acoustic -grammar -lesson"
        } else {
            clean
        }
        val qh = ServiceList.YouTube.searchQHFactory.fromQuery(extractorQuery)
        val info = SearchInfo.getInfo(ServiceList.YouTube, qh)
        info.relatedItems
            .filterIsInstance<StreamInfoItem>()
            .mapNotNull { it.toTrack() }
            .filter { !musicOnly || isValidSingleMusicTrack(it) }
            .distinctBy { it.id }
            .take(limit)
    }

    /** Official YouTube Music artist discography (`browseId` -> All Songs, Albums, Singles). */
    suspend fun getArtistDiscography(
        artistName: String,
        region: AppRegion = AppRegion.GLOBAL,
    ): List<HomeSection> = withContext(Dispatchers.IO) {
        val clean = artistName.trim()
        if (clean.isBlank()) return@withContext emptyList()
        val artist = InnerTubeClient.searchArtists(clean, limit = 1, region = region).firstOrNull()
        val discography = artist?.let { InnerTubeClient.browseArtist(it.browseId, region) }
        val resolvedName = discography?.name?.ifBlank { clean } ?: clean
        val thumb = discography?.thumbnailUrl.orEmpty()

        val allSongs = mutableListOf<Track>()
        val seen = mutableSetOf<String>()
        discography?.topSongs.orEmpty().forEach { t ->
            if (seen.add(t.id)) allSongs.add(t)
        }
        val extraSongs = runCatching {
            InnerTubeClient.searchSongs(clean, limit = 50, region = region)
                .filter(::isValidSingleMusicTrack)
        }.getOrDefault(emptyList())
        val matchKey = resolvedName.lowercase()
        extraSongs.forEach { t ->
            if (t.id !in seen && (t.artist.contains(matchKey, ignoreCase = true) || allSongs.isEmpty())) {
                seen.add(t.id)
                allSongs.add(t)
            }
        }

        listOfNotNull(
            allSongs.takeIf { it.isNotEmpty() }?.let {
                HomeSection("All Songs", resolvedName, it, thumb.ifBlank { it.first().thumbnailUrl })
            },
            discography?.albums?.takeIf { it.isNotEmpty() }?.let {
                HomeSection("Albums", resolvedName, it, thumb)
            },
            discography?.singles?.takeIf { it.isNotEmpty() }?.let {
                HomeSection("Singles", resolvedName, it, thumb)
            },
        )
    }

    /**
     * YouTube Data API v3 search strictly constrained to music videos
     * (`type=video`, `videoCategoryId=10`), plus negative keyword & single-track duration filtering.
     */
    private fun searchYouTubeDataApi(
        query: String,
        limit: Int,
        region: AppRegion,
        apiKey: String,
    ): List<Track> {
        val searchUrl = "https://www.googleapis.com/youtube/v3/search".toHttpUrl().newBuilder()
            .addQueryParameter("part", "snippet")
            .addQueryParameter("type", "video")
            .addQueryParameter("videoCategoryId", "10")
            .addQueryParameter("maxResults", minOf(limit * 2, 50).toString())
            .addQueryParameter("q", "$query -cover -live -acoustic")
            .apply {
                if (region != AppRegion.GLOBAL) {
                    addQueryParameter("regionCode", region.code)
                }
            }
            .addQueryParameter("key", apiKey)
            .build()

        val searchReq = Request.Builder().url(searchUrl).build()
        val rawItems = OkHttpDownloader.httpClient.newCall(searchReq).execute().use { resp ->
            if (!resp.isSuccessful) error("YouTube Data API error (${resp.code})")
            JsonParser.parseString(resp.body?.string().orEmpty()).asJsonObject
                .getAsJsonArray("items")
                ?: return emptyList()
        }

        val candidates = rawItems.mapNotNull { el ->
            val obj = el.asJsonObject
            val id = obj.getAsJsonObject("id")?.get("videoId")?.takeIf { !it.isJsonNull }?.asString ?: return@mapNotNull null
            val snippet = obj.getAsJsonObject("snippet") ?: return@mapNotNull null
            val title = snippet.get("title")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
            val channel = snippet.get("channelTitle")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
            val thumb = snippet.getAsJsonObject("thumbnails")
                ?.let { it.getAsJsonObject("high") ?: it.getAsJsonObject("medium") ?: it.getAsJsonObject("default") }
                ?.get("url")?.takeIf { !it.isJsonNull }?.asString
                ?: fallbackThumb(id)
            if (title.isBlank()) return@mapNotNull null
            Track(
                id = id,
                title = Html.fromHtml(title, Html.FROM_HTML_MODE_LEGACY).toString(),
                artist = cleanArtist(channel),
                durationSec = 0L,
                thumbnailUrl = thumb,
                sourceUrl = "https://www.youtube.com/watch?v=$id",
            )
        }
        if (candidates.isEmpty()) return emptyList()

        // Enrich durations from /videos to reject multi-song playlists/jukeboxes (>10 min)
        val durations = mutableMapOf<String, Long>()
        runCatching {
            val detailsUrl = "https://www.googleapis.com/youtube/v3/videos".toHttpUrl().newBuilder()
                .addQueryParameter("part", "contentDetails")
                .addQueryParameter("id", candidates.joinToString(",") { it.id })
                .addQueryParameter("key", apiKey)
                .build()
            OkHttpDownloader.httpClient.newCall(Request.Builder().url(detailsUrl).build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use
                val arr = JsonParser.parseString(resp.body?.string().orEmpty()).asJsonObject.getAsJsonArray("items")
                arr?.forEach { el ->
                    val o = el.asJsonObject
                    val vid = o.get("id")?.asString ?: return@forEach
                    val iso = o.getAsJsonObject("contentDetails")?.get("duration")?.asString.orEmpty()
                    durations[vid] = parseIsoDuration(iso)
                }
            }
        }

        return candidates
            .map { it.copy(durationSec = durations[it.id] ?: it.durationSec) }
            .filter { isValidSingleMusicTrack(it) }
            .distinctBy { it.id }
            .take(limit)
    }

    private fun isValidSingleMusicTrack(track: Track): Boolean {
        val lowerTitle = track.title.lowercase()
        val lowerArtist = track.artist.lowercase()
        if (negativeMusicKeywords.any { kw -> lowerTitle.contains(kw) }) return false
        if (lowerArtist.contains("education") || lowerArtist.contains("academy") || lowerArtist.contains("grammar")) {
            return false
        }
        // Single-track duration guard: reject teasers (<35s) and long playlists/mashups (>10m)
        if (track.durationSec in 1L..35L || track.durationSec > 600L) return false
        return true
    }

    private fun parseIsoDuration(iso: String): Long {
        val m = isoDurationRegex.matchEntire(iso) ?: return 0L
        val h = m.groupValues[1].toLongOrNull() ?: 0L
        val min = m.groupValues[2].toLongOrNull() ?: 0L
        val sec = m.groupValues[3].toLongOrNull() ?: 0L
        return h * 3600L + min * 60L + sec
    }

    suspend fun resolveStream(
        track: Track,
        forceRefresh: Boolean = false,
        skipInnerTube: Boolean = false,
    ): ResolvedStream =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            if (forceRefresh) {
                streamCache.remove(track.id)
            } else {
                streamCache[track.id]?.takeIf { it.expiresAtMs > now }?.let { return@withContext it }
            }

            val isSpotifyImported = track.id.startsWith("spotify_") && track.sourceUrl.isBlank()
            val sourceTrack = if (isSpotifyImported) {
                searchTracks("${track.title} ${track.artist} official audio", 1, musicOnly = true).firstOrNull()
                    ?: error("No playable match found for “${track.title}”.")
            } else {
                track
            }
            val url = sourceTrack.sourceUrl.ifBlank { "https://www.youtube.com/watch?v=${sourceTrack.id}" }

            // 1. Primary: direct audio-only stream via InnerTube `player` (`VISIONOS` + cached `visitorData`)
            if (!skipInnerTube) {
                val innerTubeStream = runCatching {
                    InnerTubeClient.resolveAudioStream(sourceTrack)
                }.getOrNull()
                if (innerTubeStream != null) {
                    val mergedTrack = if (isSpotifyImported) {
                        innerTubeStream.track.copy(
                            title = track.title,
                            artist = track.artist,
                            durationSec = if (track.durationSec > 0) track.durationSec else innerTubeStream.track.durationSec,
                            thumbnailUrl = track.thumbnailUrl.ifBlank { innerTubeStream.track.thumbnailUrl },
                        )
                    } else {
                        innerTubeStream.track
                    }
                    return@withContext innerTubeStream.copy(track = mergedTrack).also { streamCache[track.id] = it }
                }
            }

            // 2. Fallback: NewPipeExtractor (handles signature deciphering if required)
            val info = StreamInfo.getInfo(ServiceList.YouTube, url)
            val bestAudio = info.audioStreams
                .filter { !it.content.isNullOrBlank() }
                .sortedWith(
                    compareByDescending<org.schabi.newpipe.extractor.stream.AudioStream> {
                        val suffix = it.format?.suffix?.lowercase() ?: ""
                        when (suffix) {
                            "opus", "webm" -> 3
                            "m4a" -> 2
                            else -> 1
                        }
                    }.thenByDescending { it.averageBitrate },
                )
                .firstOrNull()
                ?: error("Audio stream not found.")

            val ext = bestAudio.format?.suffix?.lowercase()?.takeIf { it.isNotBlank() } ?: "m4a"
            val mime = bestAudio.format?.mimeType?.takeIf { it.isNotBlank() } ?: "audio/mp4"
            val codecName = when {
                ext == "webm" || ext == "opus" || mime.contains("opus", ignoreCase = true) -> "Opus"
                ext == "m4a" || mime.contains("mp4", ignoreCase = true) -> "AAC"
                else -> "Audio"
            }
            val kbps = bestAudio.averageBitrate.coerceAtLeast(0)
            val codecLabel = if (kbps > 0) "$codecName • ~$kbps kbps" else codecName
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
                bitrateKbps = kbps,
                codecLabel = codecLabel,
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
                .header("User-Agent", "Fahmusic-Android/1.1.4")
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

    suspend fun getRadioTracks(
        seed: Track,
        limit: Int = 15,
        region: AppRegion = AppRegion.BD,
        apiKey: String = "",
        mode: RadioMode = RadioMode.SONG,
        excludeIds: Set<String> = emptySet(),
    ): List<Track> = withContext(Dispatchers.IO) {
        val excluded = excludeIds + seed.id
        val collected = mutableListOf<Track>()
        val seen = mutableSetOf<String>()

        fun addUnique(items: List<Track>) {
            for (t in items) {
                if (t.id !in excluded && seen.add(t.id) && isValidSingleMusicTrack(t)) {
                    collected.add(t)
                    if (collected.size >= limit) return
                }
            }
        }

        // 1. For Artist Radio, resolve the artist's official YT Music `browseId` -> Top Songs first
        if (mode == RadioMode.ARTIST && seed.artist.isNotBlank()) {
            runCatching {
                val artist = InnerTubeClient.searchArtists(seed.artist, limit = 1, region = region).firstOrNull()
                if (artist != null) {
                    InnerTubeClient.browseArtist(artist.browseId, region)?.topSongs.orEmpty()
                } else {
                    emptyList()
                }
            }.getOrNull()?.let(::addUnique)
        }

        // 2. Primary: YouTube Music InnerTube `next` endpoint seeded by official videoId (`RDAMVM{id}`)
        val nextSeedId = when {
            seed.id.length == 11 && !seed.id.startsWith("spotify_") -> seed.id
            else -> collected.firstOrNull()?.id.orEmpty()
        }
        if (collected.size < limit && nextSeedId.length == 11) {
            runCatching {
                InnerTubeClient.nextTracks(nextSeedId, limit + 10, region, excluded)
            }.getOrNull()?.let(::addUnique)
        }
        // 2b. Second-hop seed expansion so Auto Radio & Up Next stay deeply populated (30-40 tracks)
        if (collected.size < limit && collected.size >= 3) {
            val hopSeedId = collected[2].id
            runCatching {
                InnerTubeClient.nextTracks(hopSeedId, limit + 10, region, excluded + seen)
            }.getOrNull()?.let(::addUnique)
        }

        // 3. Fallback: NewPipe relatedItems for Song Radio if InnerTube returned too few
        if (collected.size < limit && mode != RadioMode.ARTIST && seed.id.length == 11 && !seed.id.startsWith("spotify_")) {
            val url = seed.sourceUrl.ifBlank { "https://www.youtube.com/watch?v=${seed.id}" }
            runCatching {
                val info = StreamInfo.getInfo(ServiceList.YouTube, url)
                info.relatedItems
                    .filterIsInstance<StreamInfoItem>()
                    .mapNotNull { it.toTrack() }
            }.getOrNull()?.let(::addUnique)
        }

        // 4. Final fallback: filtered SONGS search so endless playback never stalls
        if (collected.size < limit) {
            val fallbackQuery = seed.artist.ifBlank { seed.title }
            runCatching {
                searchTracks(fallbackQuery, limit + 6, region = region, apiKey = apiKey, musicOnly = true)
            }.getOrNull()?.let(::addUnique)
        }

        collected.take(limit)
    }

    suspend fun loadWrappedEditorial2026(
        region: AppRegion = AppRegion.GLOBAL,
        apiKey: String = "",
    ): WrappedEditorial2026 = coroutineScope {
        val tracksJob = async(Dispatchers.IO) {
            runSafeSearch("top global songs 2026 official audio", 12, region, apiKey)
        }
        val artistsJob = async(Dispatchers.IO) {
            runSafeSearch("most popular music artists 2026 official audio", 12, region, apiKey)
        }
        val videosJob = async(Dispatchers.IO) {
            runSafeSearch("best official music video 2026", 12, region, apiKey)
        }
        WrappedEditorial2026(
            topTracksGlobal = tracksJob.await(),
            topArtistsGlobal = artistsJob.await(),
            bestVideos2026 = videosJob.await(),
        )
    }

    suspend fun fetchLyrics(track: Track): LyricsResult = withContext(Dispatchers.IO) {
        if (track.isLiveRadio) return@withContext LyricsResult(found = false)
        val cleanTitle = cleanLyricsQuery(track.title)
        val cleanArtist = cleanLyricsQuery(track.artist)
        if (cleanTitle.isBlank()) return@withContext LyricsResult(found = false)

        // 1. Exact match via LRCLIB /api/get (free, no auth, duration-aware for tight sync)
        if (cleanArtist.isNotBlank() && cleanArtist != "Unknown Artist") {
            val getUrl = "https://lrclib.net/api/get".toHttpUrl().newBuilder()
                .addQueryParameter("track_name", cleanTitle)
                .addQueryParameter("artist_name", cleanArtist)
                .apply {
                    if (track.durationSec > 0L) addQueryParameter("duration", track.durationSec.toString())
                }
                .build()
            val exactReq = Request.Builder()
                .url(getUrl)
                .header("User-Agent", "Fahmusic-Android/1.1.4 (https://github.com/fahm-codes/Fahmusic)")
                .build()
            val exactObj = runCatching {
                OkHttpDownloader.httpClient.newCall(exactReq).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val o = JsonParser.parseString(resp.body?.string().orEmpty()).asJsonObject
                    val synced = o.get("syncedLyrics")?.takeIf { !it.isJsonNull }?.asString
                    val plain = o.get("plainLyrics")?.takeIf { !it.isJsonNull }?.asString
                    if (!synced.isNullOrBlank() || !plain.isNullOrBlank()) o else null
                }
            }.getOrNull()
            if (exactObj != null) {
                return@withContext LyricsResult(
                    found = true,
                    synced = parseLrc(exactObj.get("syncedLyrics")?.takeIf { !it.isJsonNull }?.asString.orEmpty()),
                    plain = exactObj.get("plainLyrics")?.takeIf { !it.isJsonNull }?.asString.orEmpty(),
                )
            }
        }

        // 2. Fallback to /api/search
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
                .header("User-Agent", "Fahmusic-Android/1.1.4")
                .build()
            val parsed = runCatching {
                OkHttpDownloader.httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val raw = resp.body?.string() ?: return@use null
                    val arr = JsonParser.parseString(raw).asJsonArray
                    arr.mapNotNull { it.takeIf { e -> e.isJsonObject }?.asJsonObject }
                        .filter { o ->
                            val synced = o.get("syncedLyrics")?.takeIf { !it.isJsonNull }?.asString
                            val plain = o.get("plainLyrics")?.takeIf { !it.isJsonNull }?.asString
                            !synced.isNullOrBlank() || !plain.isNullOrBlank()
                        }
                        .minByOrNull { o ->
                            val hasSynced = !o.get("syncedLyrics")?.takeIf { !it.isJsonNull }?.asString.isNullOrBlank()
                            val d = o.get("duration")?.takeIf { !it.isJsonNull }?.runCatching { asDouble }?.getOrDefault(0.0) ?: 0.0
                            val diff = if (track.durationSec > 0L) kotlin.math.abs(d - track.durationSec.toDouble()) else 0.0
                            (if (hasSynced) 0.0 else 10_000.0) + diff
                        }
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

    /**
     * Fetches Spotify-style Song Credits:
     * 1. Primary: YouTube Music InnerTube `player` metadata & auto-generated description credits.
     * 2. Fallback: Free MusicBrainz API (no key) when writer/producer credits are missing.
     */
    suspend fun fetchSongCredits(
        track: Track,
        region: AppRegion = AppRegion.GLOBAL,
    ): SongCredits = withContext(Dispatchers.IO) {
        val base = runCatching { InnerTubeClient.fetchSongCredits(track, region) }
            .getOrNull()
            ?: SongCredits(
                performedBy = track.artist
                    .takeIf { it.isNotBlank() && !it.equals("Unknown Artist", ignoreCase = true) }
                    ?.let { listOf(it) } ?: emptyList(),
                album = track.album,
            )

        if (base.writtenBy.isNotEmpty() && base.producedBy.isNotEmpty()) {
            return@withContext base
        }

        val mb = runCatching { fetchMusicBrainzCredits(track) }.getOrNull()
            ?: return@withContext base

        val mergedSource = when {
            base.source.isNotBlank() && mb.source.isNotBlank() -> "${base.source} + ${mb.source}"
            mb.source.isNotBlank() -> mb.source
            else -> base.source
        }
        SongCredits(
            performedBy = if (base.performedBy.isNotEmpty()) base.performedBy else mb.performedBy,
            writtenBy = if (base.writtenBy.isNotEmpty()) base.writtenBy else mb.writtenBy,
            producedBy = if (base.producedBy.isNotEmpty()) base.producedBy else mb.producedBy,
            album = base.album.ifBlank { mb.album },
            releaseDate = base.releaseDate.ifBlank { mb.releaseDate },
            label = base.label.ifBlank { mb.label },
            source = mergedSource,
        )
    }

    private fun fetchMusicBrainzCredits(track: Track): SongCredits? {
        val cleanTitle = cleanLyricsQuery(track.title)
        val cleanArtist = cleanLyricsQuery(track.artist)
        if (cleanTitle.isBlank() || cleanArtist.isBlank() || cleanArtist.equals("Unknown Artist", ignoreCase = true)) {
            return null
        }
        val ua = "Fahmusic-Android/1.1.8 (https://github.com/fahm-codes/Fahmusic)"
        val searchUrl = "https://musicbrainz.org/ws/2/recording/".toHttpUrl().newBuilder()
            .addQueryParameter("query", "recording:\"$cleanTitle\" AND artist:\"$cleanArtist\"")
            .addQueryParameter("fmt", "json")
            .addQueryParameter("limit", "1")
            .build()
        val recId = OkHttpDownloader.httpClient.newCall(
            Request.Builder().url(searchUrl).header("User-Agent", ua).build(),
        ).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val recs = JsonParser.parseString(resp.body?.string().orEmpty()).asJsonObject.getAsJsonArray("recordings")
            recs?.firstOrNull()?.asJsonObject?.get("id")?.takeIf { !it.isJsonNull }?.asString
        } ?: return null

        val detailUrl = "https://musicbrainz.org/ws/2/recording/$recId".toHttpUrl().newBuilder()
            .addQueryParameter("inc", "artist-credits+releases+artist-rels+work-rels+labels")
            .addQueryParameter("fmt", "json")
            .build()
        val detail = OkHttpDownloader.httpClient.newCall(
            Request.Builder().url(detailUrl).header("User-Agent", ua).build(),
        ).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            JsonParser.parseString(resp.body?.string().orEmpty()).asJsonObject
        } ?: return null

        val performed = linkedSetOf<String>()
        val written = linkedSetOf<String>()
        val produced = linkedSetOf<String>()
        var album = ""
        var releaseDate = detail.get("first-release-date")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
        var label = ""

        detail.getAsJsonArray("artist-credit")?.forEach { el ->
            val obj = el.asJsonObject
            val nm = obj.get("name")?.takeIf { !it.isJsonNull }?.asString
                ?: obj.getAsJsonObject("artist")?.get("name")?.takeIf { !it.isJsonNull }?.asString
            if (!nm.isNullOrBlank()) performed.add(nm)
        }
        detail.getAsJsonArray("releases")?.firstOrNull()?.asJsonObject?.let { rel ->
            album = rel.get("title")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
            if (releaseDate.isBlank()) {
                releaseDate = rel.get("date")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
            }
            rel.getAsJsonArray("label-info")?.firstOrNull()?.asJsonObject
                ?.getAsJsonObject("label")?.get("name")?.takeIf { !it.isJsonNull }?.asString
                ?.let { label = it }
        }

        val workIds = mutableListOf<String>()
        detail.getAsJsonArray("relations")?.forEach { el ->
            val rel = el.asJsonObject
            val type = rel.get("type")?.takeIf { !it.isJsonNull }?.asString.orEmpty().lowercase()
            val targetType = rel.get("target-type")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
            if (targetType == "artist") {
                val nm = rel.getAsJsonObject("artist")?.get("name")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                if (nm.isNotBlank()) {
                    when {
                        type.contains("producer") -> produced.add(nm)
                        type.contains("composer") || type.contains("lyricist") || type.contains("writer") -> written.add(nm)
                        type.contains("vocal") || type.contains("instrument") || type.contains("performer") -> performed.add(nm)
                    }
                }
            } else if (targetType == "work") {
                rel.getAsJsonObject("work")?.get("id")?.takeIf { !it.isJsonNull }?.asString?.let(workIds::add)
            }
        }

        // Fetch writer/composer relations from the linked MusicBrainz Work when missing on Recording
        if (written.isEmpty() && workIds.isNotEmpty()) {
            val workUrl = "https://musicbrainz.org/ws/2/work/${workIds.first()}".toHttpUrl().newBuilder()
                .addQueryParameter("inc", "artist-rels")
                .addQueryParameter("fmt", "json")
                .build()
            runCatching {
                OkHttpDownloader.httpClient.newCall(
                    Request.Builder().url(workUrl).header("User-Agent", ua).build(),
                ).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val wObj = JsonParser.parseString(resp.body?.string().orEmpty()).asJsonObject
                    wObj.getAsJsonArray("relations")?.forEach { el ->
                        val rel = el.asJsonObject
                        val type = rel.get("type")?.takeIf { !it.isJsonNull }?.asString.orEmpty().lowercase()
                        val nm = rel.getAsJsonObject("artist")?.get("name")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                        if (nm.isNotBlank() && (type.contains("composer") || type.contains("lyricist") || type.contains("writer"))) {
                            written.add(nm)
                        }
                    }
                }
            }
        }

        val result = SongCredits(
            performedBy = performed.toList(),
            writtenBy = written.toList(),
            producedBy = produced.toList(),
            album = album,
            releaseDate = releaseDate,
            label = label,
            source = "MusicBrainz",
        )
        return if (result.hasAny()) result else null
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
        val tagRegex = Regex("""\[(\d+):(\d+(?:\.\d+)?)\]""")
        val offsetRegex = Regex("""\[offset:([+-]?\d+)\]""", RegexOption.IGNORE_CASE)
        var offsetMs = 0L
        val out = mutableListOf<LyricLine>()
        for (rawLine in lrc.lines()) {
            val parsedOffset = offsetRegex.find(rawLine)?.groupValues?.getOrNull(1)?.toLongOrNull()
            if (parsedOffset != null) {
                offsetMs = parsedOffset
                continue
            }
            val matches = tagRegex.findAll(rawLine).toList()
            if (matches.isEmpty()) continue
            val text = rawLine.replace(tagRegex, "").trim()
            if (text.isBlank()) continue
            for (m in matches) {
                val min = m.groupValues[1].toLongOrNull() ?: continue
                val sec = m.groupValues[2].toDoubleOrNull() ?: continue
                val timeMs = (min * 60_000L + (sec * 1000.0).toLong() + offsetMs).coerceAtLeast(0L)
                out.add(LyricLine(timeMs, text))
            }
        }
        return out.sortedBy { it.timeMs }
    }

    private fun fallbackThumb(videoId: String): String =
        "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
}
