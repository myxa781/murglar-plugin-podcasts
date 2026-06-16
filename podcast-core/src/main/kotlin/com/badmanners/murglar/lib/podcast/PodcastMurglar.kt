package com.badmanners.murglar.lib.podcast

import com.badmanners.murglar.lib.podcast.localization.PodcastDefaultMessages
import com.badmanners.murglar.lib.podcast.localization.PodcastMessages
import com.badmanners.murglar.lib.podcast.localization.PodcastRussianMessages
import com.badmanners.murglar.lib.podcast.login.PodcastLoginResolver
import com.badmanners.murglar.lib.podcast.model.PodcastEpisode
import com.badmanners.murglar.lib.podcast.node.PodcastApi
import com.badmanners.murglar.lib.podcast.node.PodcastNodeResolver
import com.badmanners.murglar.lib.core.localization.DefaultMessages
import com.badmanners.murglar.lib.core.localization.MessageException
import com.badmanners.murglar.lib.core.localization.RussianMessages
import com.badmanners.murglar.lib.core.log.LoggerMiddleware
import com.badmanners.murglar.lib.core.model.node.Node
import com.badmanners.murglar.lib.core.model.track.source.Bitrate
import com.badmanners.murglar.lib.core.model.track.source.Extension
import com.badmanners.murglar.lib.core.network.NetworkMiddleware
import com.badmanners.murglar.lib.core.notification.NotificationMiddleware
import com.badmanners.murglar.lib.core.preference.PreferenceMiddleware
import com.badmanners.murglar.lib.core.service.BaseMurglar

class PodcastMurglar(
    id: String,
    preferences: PreferenceMiddleware,
    network: NetworkMiddleware,
    notifications: NotificationMiddleware,
    logger: LoggerMiddleware
) : BaseMurglar<PodcastEpisode, PodcastMessages>(
    id, MESSAGES, preferences, network, notifications, logger
) {
    companion object {
        val MESSAGES = mapOf(
            DefaultMessages.DEFAULT to PodcastDefaultMessages,
            RussianMessages.RUSSIAN to PodcastRussianMessages
        )
    }

    override val possibleFormats = listOf(Extension.MP3 to Bitrate.B_128)
    override val loginResolver   = PodcastLoginResolver()
    val api                      = PodcastApi(network)
    override val nodeResolver    = PodcastNodeResolver(this, messages)

    override suspend fun resolveSourceForUrl(
        track: PodcastEpisode,
        source: com.badmanners.murglar.lib.core.model.track.source.Source
    ) = source

    override suspend fun getTags(track: PodcastEpisode, parent: Node?) =
        throw MessageException(messages.podcastNoTags)

    override suspend fun getTracksByMediaIds(mediaIds: List<String>): List<PodcastEpisode> =
        emptyList()
}
