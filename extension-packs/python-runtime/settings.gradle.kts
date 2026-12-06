pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
        maven("https://chaquo.com/maven")
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google { content { excludeGroup("com.wkwt.app") } }
        mavenCentral { content { excludeGroup("com.wkwt.app") } }
        val apiRepository = providers.gradleProperty("wkwtPythonApiRepo")
            .orElse(System.getenv("WKWT_PYTHON_API_REPO") ?: "")
        if (apiRepository.isPresent && apiRepository.get().isNotBlank()) {
            maven {
                name = "WkwtPythonApi"
                url = uri(apiRepository.get())
                content { includeGroup("com.wkwt.app") }
            }
        }
    }
    versionCatalogs {
        create("libs") { from(files("../../gradle/libs.versions.toml")) }
    }
}

rootProject.name = "wkwt-python-runtime"
include(":runtime")
