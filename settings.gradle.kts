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
        // Flutter Goals module, built with `flutter build aar` in goals_module/
        maven {
            url = uri("goals_module/build/host/outputs/repo")
            content { includeGroup("com.example.goals_module") }
        }
        // Flutter engine
        maven {
            url = uri("https://storage.googleapis.com/download.flutter.io")
            content { includeGroup("io.flutter") }
        }
    }
}

if (!file("goals_module/build/host/outputs/repo").exists()) {
    logger.warn(
        "The Flutter Goals module is not built yet. " +
            "Run `flutter build aar --no-profile` in goals_module/ first."
    )
}

rootProject.name = "MobileFinance"
include(":app")
 