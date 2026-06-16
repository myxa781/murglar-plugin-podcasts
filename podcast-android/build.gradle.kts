plugins {
    alias(catalog.plugins.murglar.plugin.android)
}

murglarAndroidPlugin {
    id = "podcast"
    name = "Podcasts"
    version = catalog.versions.murglar.podcast.map(String::toInt)
    entryPointClass = "com.badmanners.murglar.lib.podcast.PodcastMurglar"
}

dependencies {
    implementation(project(":podcast-core"))
}

android {
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}
