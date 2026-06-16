package com.badmanners.murglar.lib.podcast.model

import com.badmanners.murglar.lib.core.model.artist.BaseArtist
import com.badmanners.murglar.lib.core.utils.contract.Model

@Model
class PodcastCountry(
    id: String,
    name: String,
    val code: String,
    val flag: String,
) : BaseArtist(
    id            = id,
    name          = "$flag $name",
    smallCoverUrl = null,
    bigCoverUrl   = null,
    serviceUrl    = "https://podcasts.apple.com/$code"
)
