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
        // core 의 JS 빌드(봇 웹용)가 쓰는 Node.js·Yarn 내려받는 곳. 루트 build.gradle.kts 에서 프로젝트 저장소 추가를 끈다.
        ivy("https://nodejs.org/dist/") {
            name = "Node.js"
            patternLayout { artifact("v[revision]/[artifact](-v[revision]-[classifier]).[ext]") }
            metadataSources { artifact() }
            content { includeModule("org.nodejs", "node") }
        }
        ivy("https://github.com/yarnpkg/yarn/releases/download/") {
            name = "Yarn"
            patternLayout { artifact("v[revision]/[artifact](-v[revision]).[ext]") }
            metadataSources { artifact() }
            content { includeModule("com.yarnpkg", "yarn") }
        }
    }
}

rootProject.name = "task-dispenser"

include(":core")

// Android 앱은 Android SDK가 있을 때만 포함한다. SDK 가 없는 곳에서도 core(앱·봇 웹 공용 규칙)는 빌드·테스트된다.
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
