pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // sherpa-onnx Maven'da yayımlanmıyor; geliştiricisinin Hugging Face deposundan alınır.
        exclusiveContent {
            forRepository {
                ivy("https://huggingface.co/csukuangfj2/sherpa-onnx-libs/resolve/d0196cb80ed922ce67b6a56838c71962abd19a47/android/aar") {
                    patternLayout { artifact("[artifact]-[revision].[ext]") }
                    metadataSources { artifact() }
                }
            }
            filter { includeModule("com.k2fsa", "sherpa-onnx") }
        }
    }
}
rootProject.name = "turkce-dinle"
include(":app")
