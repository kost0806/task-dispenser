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
    }
}

rootProject.name = "task-dispenser"

include(":core")
include(":server")

// Android 앱은 Android SDK가 있을 때만 포함한다.
// 서버만 배포/빌드하는 환경(SDK 없음)에서도 `./gradlew :server:run` 이 동작하도록 하기 위함.
// 강제로 빼려면: ./gradlew -PskipAndroid=true ...
val localProps = File(rootDir, "local.properties")
val hasAndroidSdk = System.getenv("ANDROID_HOME") != null ||
    System.getenv("ANDROID_SDK_ROOT") != null ||
    (localProps.exists() && localProps.readText().contains("sdk.dir"))
val skipAndroid = providers.gradleProperty("skipAndroid").orNull == "true"

if (hasAndroidSdk && !skipAndroid) {
    include(":app")
} else {
    println("[task-dispenser] Android SDK 없음(또는 skipAndroid=true) → :app 모듈 제외하고 빌드합니다.")
}
