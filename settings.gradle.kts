pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = java.net.URI("https://jitpack.io") }
    }
}

rootProject.name = "AeFiles"
include(":app")
include(":core-data")
include(":core-ui")
include(":feature-local-files")
include(":feature-network-client")
include(":feature-network-server")
include(":feature-media-viewer")
include(":feature-archive")
include(":feature-storage-analyzer")
include(":feature-app-manager")
include(":tv")
