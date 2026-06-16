package com.badmanners.murglar.lib.podcast.model

import com.badmanners.murglar.lib.core.model.node.NodeType
import com.badmanners.murglar.lib.core.model.track.BaseTrack
import com.badmanners.murglar.lib.core.model.track.source.Source
import com.badmanners.murglar.lib.core.utils.contract.Model

@Model
class PodcastEpisode(
    id: String,
    title: String,
    showName: String,
    author: String,
    durationMs: Long,
    smallCoverUrl: String?,
    sources: List<Source>,
    serviceUrl: String,
    val showId: String,
    val description: String,
    override val nodeType: String = NodeType.TRACK
) : BaseTrack(
    id               = id,
    title            = title,
    subtitle         = null,
    artistIds        = emptyList(),
    artistNames      = listOf(author),
    albumId          = showId,
    albumName        = showName,
    albumReleaseDate = null,
    indexInAlbum     = null,
    volumeNumber     = null,
    durationMs       = durationMs,
    genre            = "Podcast",
    explicit         = false,
    gain             = null,
    peak             = null,
    sources          = sources,
    mediaId          = id,
    smallCoverUrl    = smallCoverUrl,
    bigCoverUrl      = smallCoverUrl,
    serviceUrl       = serviceUrl
)
