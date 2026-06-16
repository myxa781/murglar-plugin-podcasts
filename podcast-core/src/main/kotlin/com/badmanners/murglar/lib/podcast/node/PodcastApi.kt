package com.badmanners.murglar.lib.podcast.node

import com.badmanners.murglar.lib.podcast.model.PodcastEpisode
import com.badmanners.murglar.lib.podcast.model.PodcastShow
import com.badmanners.murglar.lib.core.model.track.source.Bitrate
import com.badmanners.murglar.lib.core.model.track.source.Container
import com.badmanners.murglar.lib.core.model.track.source.Extension
import com.badmanners.murglar.lib.core.model.track.source.Source
import com.badmanners.murglar.lib.core.network.NetworkMiddleware
import com.badmanners.murglar.lib.core.network.NetworkRequest
import com.badmanners.murglar.lib.core.network.ResponseConverters

class PodcastApi(private val network: NetworkMiddleware) {

    companion object {
        private const val ITUNES  = "https://itunes.apple.com"
        private const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"
    }

    // ── HTTP ─────────────────────────────────────────────────────────────────

    suspend fun fetch(url: String): String {
        val req = NetworkRequest.Builder(url, "GET")
            .addHeader("User-Agent", UA)
            .addHeader("Accept", "application/json, text/xml, application/rss+xml")
            .build()
        return network.execute(req, ResponseConverters.asString()).result
    }

    // ── URL-хелперы ──────────────────────────────────────────────────────────

    // iTunes Search API — поиск подкастов
    fun searchUrl(query: String, limit: Int = 20): String {
        val enc = java.net.URLEncoder.encode(query, "UTF-8")
        return "$ITUNES/search?term=$enc&entity=podcast&limit=$limit"
    }

    // iTunes Top Podcasts RSS — топ по стране (JSON формат)
    // country: "us", "ru", "gb", "de" и т.д.
    fun topPodcastsUrl(country: String, limit: Int = 25) =
        "https://rss.applemarketingtools.com/api/v2/$country/podcasts/top/$limit/podcasts.json"

    // iTunes Lookup — получить feedUrl по ID подкаста
    fun lookupUrl(podcastId: String) =
        "$ITUNES/lookup?id=$podcastId&entity=podcast"

    // ── Парсинг iTunes Search/Lookup JSON ─────────────────────────────────────
    //
    // Ответ iTunes:
    // {
    //   "resultCount": N,
    //   "results": [
    //     {
    //       "trackId": 12345,
    //       "collectionName": "The Daily",
    //       "artistName": "The New York Times",
    //       "feedUrl": "https://feeds.simplecast.com/...",
    //       "artworkUrl600": "https://is1-ssl.mzstatic.com/...",
    //       "genres": ["News", "Podcasts"]
    //     }, ...
    //   ]
    // }

    suspend fun searchPodcasts(query: String): List<PodcastShow> =
        parseShowsFromItunes(fetch(searchUrl(query)))

    suspend fun fetchTopPodcasts(country: String): List<PodcastShow> =
        parseShowsFromTop(fetch(topPodcastsUrl(country)))

    suspend fun lookupPodcast(podcastId: String): PodcastShow? =
        parseShowsFromItunes(fetch(lookupUrl(podcastId))).firstOrNull()

    fun parseShowsFromItunes(json: String): List<PodcastShow> {
        val shows = mutableListOf<PodcastShow>()
        // Ищем массив results
        val resultsStart = json.indexOf("\"results\"")
        if (resultsStart < 0) return shows
        val arrStart = json.indexOf('[', resultsStart)
        if (arrStart < 0) return shows

        var pos = arrStart
        while (pos < json.length) {
            val objStart = json.indexOf('{', pos)
            if (objStart < 0) break
            val objEnd = findMatchingBrace(json, objStart)
            if (objEnd < 0) break
            val obj = json.substring(objStart, objEnd + 1)

            val id      = jsonStr(obj, "trackId")       ?: jsonStr(obj, "collectionId") ?: run { pos = objEnd + 1; continue }
            val name    = jsonStr(obj, "collectionName") ?: jsonStr(obj, "trackName") ?: run { pos = objEnd + 1; continue }
            val author  = jsonStr(obj, "artistName") ?: ""
            val feedUrl = jsonStr(obj, "feedUrl") ?: run { pos = objEnd + 1; continue }
            val artwork = jsonStr(obj, "artworkUrl600") ?: jsonStr(obj, "artworkUrl100")

            shows += PodcastShow(
                id           = id,
                name         = name,
                author       = author,
                feedUrl      = feedUrl,
                smallCoverUrl= artwork
            )
            pos = objEnd + 1
        }
        return shows
    }

    // Apple Marketing Tools Top JSON:
    // { "feed": { "results": [ { "id":"...", "name":"...", "artistName":"...", "artworkUrl100":"..." }, ... ] } }
    fun parseShowsFromTop(json: String): List<PodcastShow> {
        val shows = mutableListOf<PodcastShow>()
        val feedStart = json.indexOf("\"results\"")
        if (feedStart < 0) return shows
        val arrStart = json.indexOf('[', feedStart)
        if (arrStart < 0) return shows

        var pos = arrStart
        while (pos < json.length) {
            val objStart = json.indexOf('{', pos)
            if (objStart < 0) break
            val objEnd = findMatchingBrace(json, objStart)
            if (objEnd < 0) break
            val obj = json.substring(objStart, objEnd + 1)

            val id     = jsonStr(obj, "id")         ?: run { pos = objEnd + 1; continue }
            val name   = jsonStr(obj, "name")       ?: run { pos = objEnd + 1; continue }
            val author = jsonStr(obj, "artistName") ?: ""
            val art    = jsonStr(obj, "artworkUrl100")
                ?.replace("100x100", "600x600")

            // Для топа нет feedUrl — нужен отдельный lookup
            // Сохраняем ID, feedUrl будет получен при открытии шоу
            shows += PodcastShow(
                id            = id,
                name          = name,
                author        = author,
                feedUrl       = "",   // будет получен через lookupPodcast(id)
                smallCoverUrl = art
            )
            pos = objEnd + 1
        }
        return shows
    }

    // ── Парсинг RSS фида ──────────────────────────────────────────────────────
    //
    // RSS структура:
    // <rss>
    //   <channel>
    //     <title>Название шоу</title>
    //     <itunes:author>Автор</itunes:author>
    //     <image><url>https://...</url></image>
    //     <item>
    //       <title>Эпизод 1</title>
    //       <enclosure url="https://...mp3" type="audio/mpeg" length="..."/>
    //       <itunes:duration>3600</itunes:duration>
    //       <description>Описание...</description>
    //       <guid>unique-id</guid>
    //     </item>
    //   </channel>
    // </rss>

    suspend fun fetchEpisodes(show: PodcastShow): List<PodcastEpisode> {
        val feedUrl = if (show.feedUrl.isNotBlank()) show.feedUrl
                      else lookupPodcast(show.id)?.feedUrl ?: return emptyList()
        return parseRss(fetch(feedUrl), show)
    }

    fun parseRss(xml: String, show: PodcastShow): List<PodcastEpisode> {
        val episodes = mutableListOf<PodcastEpisode>()

        // Обложка шоу из RSS (если нет от iTunes)
        val showCover = show.smallCoverUrl
            ?: xmlTag(xml, "url")?.trim()

        // Ищем все <item> блоки
        var pos = 0
        while (pos < xml.length) {
            val itemStart = xml.indexOf("<item>", pos).takeIf { it >= 0 }
                ?: xml.indexOf("<item ", pos).takeIf { it >= 0 }
                ?: break
            val itemEnd = xml.indexOf("</item>", itemStart)
            if (itemEnd < 0) break
            val item = xml.substring(itemStart, itemEnd + 7)

            // title
            val title = xmlTag(item, "title")?.trim()?.let { unescapeXml(it) }
                ?: run { pos = itemEnd + 7; continue }

            // enclosure — прямая ссылка на MP3
            val mp3Url = Regex("""<enclosure[^>]+url="([^"]+)"[^>]*type="audio[^"]*"""", RegexOption.IGNORE_CASE)
                .find(item)?.groupValues?.get(1)
                ?: Regex("""<enclosure[^>]+url="([^"]+\.mp3[^"]*)"""", RegexOption.IGNORE_CASE)
                    .find(item)?.groupValues?.get(1)
                ?: run { pos = itemEnd + 7; continue }

            // guid как ID
            val guid = xmlTag(item, "guid")?.trim()
                ?: mp3Url.hashCode().toString()
            val episodeId = "${show.id}_${guid.hashCode()}"

            // длительность: <itunes:duration>3600</itunes:duration> или "1:00:00"
            val durStr = xmlTag(item, "itunes:duration")?.trim() ?: "0"
            val durationMs = parseDuration(durStr)

            // обложка эпизода
            val epCover = Regex("""<itunes:image[^>]+href="([^"]+)"""", RegexOption.IGNORE_CASE)
                .find(item)?.groupValues?.get(1) ?: showCover

            // описание
            val desc = xmlTag(item, "itunes:summary")
                ?: xmlTag(item, "description")
                ?: ""

            episodes += PodcastEpisode(
                id            = episodeId,
                title         = title,
                showName      = show.name,
                author        = show.author,
                durationMs    = durationMs,
                smallCoverUrl = epCover,
                sources       = listOf(makeSource(episodeId, mp3Url)),
                serviceUrl    = mp3Url,
                showId        = show.id,
                description   = unescapeXml(desc).trim()
            )
            pos = itemEnd + 7
        }
        return episodes
    }

    // ── Source ────────────────────────────────────────────────────────────────

    fun makeSource(id: String, url: String) = Source(
        id        = id,
        url       = url,
        tag       = "MP3",
        extension = Extension.MP3,
        container = Container.PROGRESSIVE,
        bitrate   = Bitrate.B_128
    )

    // ── JSON/XML хелперы ──────────────────────────────────────────────────────

    fun jsonStr(obj: String, key: String): String? {
        val search = "\"$key\":"
        val pos = obj.indexOf(search)
        if (pos < 0) return null
        var i = pos + search.length
        while (i < obj.length && obj[i] == ' ') i++
        if (i >= obj.length) return null
        if (obj[i] == '"') {
            val sb = StringBuilder()
            i++
            while (i < obj.length) {
                val c = obj[i]
                if (c == '\\' && i + 1 < obj.length) {
                    when (val n = obj[i+1]) {
                        '"'  -> { sb.append('"');  i += 2 }
                        '\\' -> { sb.append('\\'); i += 2 }
                        '/'  -> { sb.append('/');  i += 2 }
                        'n'  -> { sb.append('\n'); i += 2 }
                        'u'  -> {
                            if (i+5 < obj.length) {
                                try { sb.append(obj.substring(i+2, i+6).toInt(16).toChar()) }
                                catch (_: Exception) {}
                                i += 6
                            } else { sb.append(n); i += 2 }
                        }
                        else -> { sb.append(n); i += 2 }
                    }
                } else if (c == '"') break
                else { sb.append(c); i++ }
            }
            return sb.toString().ifBlank { null }
        }
        val end = obj.indexOfFirst(i) { it == ',' || it == '}' || it == ']' }
        val raw = obj.substring(i, if (end < 0) obj.length else end).trim()
        return if (raw == "null" || raw.isBlank()) null else raw
    }

    private fun xmlTag(xml: String, tag: String): String? {
        val open  = "<$tag>"
        val close = "</$tag>"
        val start = xml.indexOf(open)
        if (start < 0) return null
        val end = xml.indexOf(close, start + open.length)
        if (end < 0) return null
        return xml.substring(start + open.length, end)
            .replace(Regex("<\\!\\[CDATA\\[(.*)]]>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))) { it.groupValues[1] }
    }

    private fun unescapeXml(s: String) = s
        .replace("&amp;",  "&")
        .replace("&lt;",   "<")
        .replace("&gt;",   ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace(Regex("<[^>]+>"), "")

    private fun parseDuration(s: String): Long {
        val parts = s.trim().split(":").mapNotNull { it.trim().toLongOrNull() }
        return when (parts.size) {
            3    -> (parts[0] * 3600 + parts[1] * 60 + parts[2]) * 1000L
            2    -> (parts[0] * 60 + parts[1]) * 1000L
            1    -> parts[0] * 1000L
            else -> 0L
        }
    }

    private fun findMatchingBrace(s: String, start: Int): Int {
        var depth = 0; var inStr = false; var esc = false
        for (i in start until s.length) {
            val c = s[i]
            if (esc) { esc = false; continue }
            if (c == '\\') { esc = true; continue }
            if (c == '"') { inStr = !inStr; continue }
            if (inStr) continue
            when (c) { '{' -> depth++; '}' -> { depth--; if (depth == 0) return i } }
        }
        return -1
    }

    private fun String.indexOfFirst(fromIndex: Int, predicate: (Char) -> Boolean): Int {
        for (i in fromIndex until length) if (predicate(this[i])) return i
        return -1
    }
}
