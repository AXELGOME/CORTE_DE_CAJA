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
        // --- AGREGA ESTA LÍNEA AQUÍ ABAJO: ---
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "CorteDeCajaApp"
include(":app")
 