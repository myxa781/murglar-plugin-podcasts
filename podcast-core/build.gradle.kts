plugins {
    alias(catalog.plugins.murglar.plugin.core)
}

murglarPlugin {
    id = "podcast"
    name = "Podcasts"
    version = catalog.versions.murglar.podcast.map(String::toInt)
    entryPointClass = "com.badmanners.murglar.lib.podcast.PodcastMurglar"
}
