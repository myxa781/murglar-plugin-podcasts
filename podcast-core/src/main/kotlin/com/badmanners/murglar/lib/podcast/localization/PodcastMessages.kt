package com.badmanners.murglar.lib.podcast.localization

import com.badmanners.murglar.lib.core.localization.DefaultMessages
import com.badmanners.murglar.lib.core.localization.Messages
import com.badmanners.murglar.lib.core.localization.RussianMessages

interface PodcastMessages : Messages {
    val podcastTopGlobal: String
    val podcastCountries: String
    val podcastCategories: String
    val podcastSearch: String
    val podcastNoTags: String
}

object PodcastDefaultMessages : DefaultMessages(), PodcastMessages {
    override val serviceName          = "Podcasts"
    override val podcastTopGlobal     = "Top Global"
    override val podcastCountries     = "By Country"
    override val podcastCategories    = "Categories"
    override val podcastSearch        = "Search"
    override val podcastNoTags        = "Tags are not supported"
}

object PodcastRussianMessages : RussianMessages(), PodcastMessages {
    override val serviceName          = "Подкасты"
    override val podcastTopGlobal     = "Топ глобальный"
    override val podcastCountries     = "По странам"
    override val podcastCategories    = "Категории"
    override val podcastSearch        = "Поиск"
    override val podcastNoTags        = "Теги не поддерживаются"
}
