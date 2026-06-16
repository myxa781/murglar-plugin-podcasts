package com.badmanners.murglar.lib.podcast.model

import com.badmanners.murglar.lib.core.model.artist.BaseArtist
import com.badmanners.murglar.lib.core.utils.contract.Model

@Model
class PodcastShow(
    id: String,
    name: String,
    val author: String,
    val feedUrl: String,
    smallCoverUrl: String?,
) : BaseArtist(
    id            = id,
    name          = name,
    smallCoverUrl = smallCoverUrl,
    bigCoverUrl   = smallCoverUrl,
    serviceUrl    = "https://podcasts.apple.com/podcast/id$id"
)
