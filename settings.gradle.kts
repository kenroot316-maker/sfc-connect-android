pluginManagement {
    repositories {
        // Google-hosted mirror of Maven Central avoids depending on the repo.maven.apache.org DNS route.
        maven {
            name = "GoogleMavenCentralMirror"
            url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
        }
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // Prefer the Google-hosted Maven Central mirror; keep canonical repositories as fallback.
        maven {
            name = "GoogleMavenCentralMirror"
            url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
        }
        google()
        mavenCentral()
    }
}

rootProject.name = "SFCConnect"
include(":app")
