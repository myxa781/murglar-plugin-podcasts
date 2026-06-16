package com.badmanners.murglar.lib.podcast.model

import com.badmanners.murglar.lib.core.model.artist.BaseArtist
import com.badmanners.murglar.lib.core.utils.contract.Model

@Model
class PodcastCategory(
    id: String,
    name: String,
    val query: String,
) : BaseArtist(
    id            = id,
    name          = name,
    smallCoverUrl = null,
    bigCoverUrl   = null,
    serviceUrl    = "https://podcasts.apple.com/genre/id$id"
)
