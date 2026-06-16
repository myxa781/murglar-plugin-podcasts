package com.badmanners.murglar.lib.podcast.node

import com.badmanners.murglar.lib.podcast.PodcastMurglar
import com.badmanners.murglar.lib.podcast.localization.PodcastMessages
import com.badmanners.murglar.lib.podcast.model.PodcastCategory
import com.badmanners.murglar.lib.podcast.model.PodcastCountry
import com.badmanners.murglar.lib.podcast.model.PodcastEpisode
import com.badmanners.murglar.lib.podcast.model.PodcastShow
import com.badmanners.murglar.lib.core.model.node.NamedPath
import com.badmanners.murglar.lib.core.model.node.NodeParameters.PagingType.NON_PAGEABLE
import com.badmanners.murglar.lib.core.model.node.NodeType
import com.badmanners.murglar.lib.core.model.node.Path
import com.badmanners.murglar.lib.core.node.BaseNodeResolver
import com.badmanners.murglar.lib.core.node.MappedEntity
import com.badmanners.murglar.lib.core.node.Root
import com.badmanners.murglar.lib.core.node.Search
import com.badmanners.murglar.lib.core.node.Track

class PodcastNodeResolver(
    murglar: PodcastMurglar,
    messages: PodcastMessages
) : BaseNodeResolver<PodcastMurglar, PodcastMessages>(murglar, messages) {

    private val api get() = murglar.api

    override val configurations = listOf(

        // ── Топ глобальный (США) ──────────────────────────────────────────────
        Root(
            pattern = "topGlobal",
            name = messages::podcastTopGlobal,
            paging = NON_PAGEABLE,
            hasSubdirectories = true,
            isOwn = false,
            contentNodeType = NodeType.ARTIST,
            nodeContentSupplier = { p, _, _ ->
                api.fetchTopPodcasts("us")
                    .map { it.convertShow(showPath(it, p)) }
            }
        ),

        // ── По странам ────────────────────────────────────────────────────────
        Root(
            pattern = "countries",
            name = messages::podcastCountries,
            paging = NON_PAGEABLE,
            hasSubdirectories = true,
            isOwn = false,
            contentNodeType = NodeType.ARTIST,
            nodeContentSupplier = { p, _, _ ->
                staticCountries().map { it.convertCountry(countryPath(p, it)) }
            }
        ),

        // ── Топ по стране ─────────────────────────────────────────────────────
        MappedEntity(
            pattern = "countries/country-<code>",
            paging = NON_PAGEABLE,
            hasSubdirectories = true,
            type = NodeType.ARTIST,
            contentNodeType = NodeType.ARTIST,
            relatedPaths = { emptyList<NamedPath>() },
            like = null,
            nodeSupplier = { p, params ->
                val code = params["code"]!!
                val c = staticCountries().find { it.code == code }
                    ?: PodcastCountry(code, code, code, "🌐")
                c.convertCountry(p)
            },
            nodeContentSupplier = { p, _, params ->
                val code = params["code"]!!
                api.fetchTopPodcasts(code)
                    .map { it.convertShow(showPath(it, p)) }
            }
        ),

        // ── Категории ─────────────────────────────────────────────────────────
        Root(
            pattern = "categories",
            name = messages::podcastCategories,
            paging = NON_PAGEABLE,
            hasSubdirectories = true,
            isOwn = false,
            contentNodeType = NodeType.ARTIST,
            nodeContentSupplier = { p, _, _ ->
                staticCategories().map { it.convertCategory(categoryPath(p, it)) }
            }
        ),

        // ── Подкасты в категории ──────────────────────────────────────────────
        MappedEntity(
            pattern = "categories/cat-<catId>",
            paging = NON_PAGEABLE,
            hasSubdirectories = true,
            type = NodeType.ARTIST,
            contentNodeType = NodeType.ARTIST,
            relatedPaths = { emptyList<NamedPath>() },
            like = null,
            nodeSupplier = { p, params ->
                val catId = params["catId"]!!
                val cat = staticCategories().find { it.id == catId }
                    ?: PodcastCategory(catId, catId, catId)
                cat.convertCategory(p)
            },
            nodeContentSupplier = { p, _, params ->
                val catId = params["catId"]!!
                val cat = staticCategories().find { it.id == catId }
                    ?: PodcastCategory(catId, catId, catId)
                api.searchPodcasts(cat.query)
                    .map { it.convertShow(showPath(it, p)) }
            }
        ),

        // ── Поиск ─────────────────────────────────────────────────────────────
        Search(
            pattern = "search",
            name = messages::podcastSearch,
            hasSubdirectories = true,
            contentNodeType = NodeType.ARTIST,
            nodeContentSupplier = { p, _, params ->
                val q = params.getQuery().ifEmpty { return@Search emptyList() }
                api.searchPodcasts(q)
                    .map { it.convertShow(showPath(it, p)) }
            }
        ),

        // ── Эпизоды шоу ───────────────────────────────────────────────────────
        MappedEntity(
            pattern = "*/show-<showId>",
            paging = NON_PAGEABLE,
            hasSubdirectories = true,
            type = NodeType.ARTIST,
            contentNodeType = NodeType.TRACK,
            relatedPaths = { emptyList<NamedPath>() },
            like = null,
            nodeSupplier = { p, params ->
                val showId = params["showId"]!!
                val show = api.lookupPodcast(showId)
                    ?: PodcastShow(showId, showId, "", "", null)
                show.convertShow(p)
            },
            nodeContentSupplier = { p, _, params ->
                val showId = params["showId"]!!
                val show = api.lookupPodcast(showId)
                    ?: PodcastShow(showId, showId, "", "", null)
                api.fetchEpisodes(show)
                    .map { ep -> ep.convertEpisode(episodePath(p, ep)) }
            }
        ),

        // ── Трек ──────────────────────────────────────────────────────────────
        Track(
            pattern = "*/ep-<episodeId>",
            relatedPaths = { emptyList<NamedPath>() },
            nodeSupplier = { p, params ->
                val episodeId = params["episodeId"]!!
                val showId    = episodeId.substringBeforeLast("_")
                val show      = api.lookupPodcast(showId)
                    ?: PodcastShow(showId, showId, "", "", null)
                val episodes  = api.fetchEpisodes(show)
                (episodes.firstOrNull { it.id == episodeId }
                    ?: episodes.first()).convertEpisode(p)
            }
        )
    )

    override suspend fun getTracksByMediaIds(mediaIds: List<String>): List<PodcastEpisode> =
        emptyList()

    // ── Статические данные ────────────────────────────────────────────────────

    private fun staticCountries() = listOf(
        PodcastCountry("us",  "США",          "us",  "🇺🇸"),
        PodcastCountry("ru",  "Россия",        "ru",  "🇷🇺"),
        PodcastCountry("gb",  "Великобритания","gb",  "🇬🇧"),
        PodcastCountry("de",  "Германия",      "de",  "🇩🇪"),
        PodcastCountry("fr",  "Франция",       "fr",  "🇫🇷"),
        PodcastCountry("ua",  "Украина",       "ua",  "🇺🇦"),
        PodcastCountry("pl",  "Польша",        "pl",  "🇵🇱"),
        PodcastCountry("es",  "Испания",       "es",  "🇪🇸"),
        PodcastCountry("it",  "Италия",        "it",  "🇮🇹"),
        PodcastCountry("br",  "Бразилия",      "br",  "🇧🇷"),
        PodcastCountry("jp",  "Япония",        "jp",  "🇯🇵"),
        PodcastCountry("kr",  "Корея",         "kr",  "🇰🇷"),
        PodcastCountry("au",  "Австралия",     "au",  "🇦🇺"),
        PodcastCountry("ca",  "Канада",        "ca",  "🇨🇦"),
        PodcastCountry("in",  "Индия",         "in",  "🇮🇳"),
        PodcastCountry("cn",  "Китай",         "cn",  "🇨🇳"),
        PodcastCountry("se",  "Швеция",        "se",  "🇸🇪"),
        PodcastCountry("nl",  "Нидерланды",    "nl",  "🇳🇱"),
        PodcastCountry("mx",  "Мексика",       "mx",  "🇲🇽"),
        PodcastCountry("tr",  "Турция",        "tr",  "🇹🇷"),
    )

    private fun staticCategories() = listOf(
        PodcastCategory("1301", "🎤  Интервью",          "interview podcast"),
        PodcastCategory("1303", "😂  Комедия",           "comedy podcast"),
        PodcastCategory("1304", "📖  Образование",       "education podcast"),
        PodcastCategory("1305", "🎭  Искусство",         "arts culture podcast"),
        PodcastCategory("1307", "👶  Для детей",         "kids family podcast"),
        PodcastCategory("1311", "📰  Новости",           "news podcast"),
        PodcastCategory("1314", "🎵  Музыка",            "music podcast"),
        PodcastCategory("1315", "💡  Наука",             "science podcast"),
        PodcastCategory("1316", "💻  Технологии",        "technology podcast"),
        PodcastCategory("1318", "💼  Бизнес",            "business podcast"),
        PodcastCategory("1321", "❤️  Здоровье",          "health wellness podcast"),
        PodcastCategory("1323", "🔮  Общество",          "society culture podcast"),
        PodcastCategory("1324", "🏈  Спорт",             "sports podcast"),
        PodcastCategory("1325", "🔍  Настоящий детектив","true crime podcast"),
        PodcastCategory("1488", "📜  История",           "history podcast"),
        PodcastCategory("1520", "💬  Политика",          "politics podcast"),
        PodcastCategory("1527", "💰  Финансы",           "finance investing podcast"),
        PodcastCategory("1528", "🔬  Психология",        "psychology podcast"),
        PodcastCategory("1529", "✈️  Путешествия",       "travel podcast"),
        PodcastCategory("1530", "🎮  Игры",              "gaming podcast"),
    )

    // ── Path helpers ─────────────────────────────────────────────────────────

    private fun showPath(show: PodcastShow, parent: Path): Path =
        parent.child("show-${show.id}")

    private fun countryPath(parent: Path, c: PodcastCountry): Path =
        parent.child("country-${c.code}")

    private fun categoryPath(parent: Path, c: PodcastCategory): Path =
        parent.child("cat-${c.id}")

    private fun episodePath(parent: Path, ep: PodcastEpisode): Path =
        parent.child("ep-${ep.id}")

    private fun showPathFn(p: Path, @Suppress("UNUSED_PARAMETER") s: PodcastShow): Path = p
    private fun PodcastShow.convertShow(p: Path) = convert(::showPathFn, p)

    private fun countryPathFn(p: Path, @Suppress("UNUSED_PARAMETER") c: PodcastCountry): Path = p
    private fun PodcastCountry.convertCountry(p: Path) = convert(::countryPathFn, p)

    private fun categoryPathFn(p: Path, @Suppress("UNUSED_PARAMETER") c: PodcastCategory): Path = p
    private fun PodcastCategory.convertCategory(p: Path) = convert(::categoryPathFn, p)

    private fun epPathFn(p: Path, @Suppress("UNUSED_PARAMETER") e: PodcastEpisode): Path = p
    private fun PodcastEpisode.convertEpisode(p: Path) = convert(::epPathFn, p)
}
