import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// Firebase 설정 파일(콘솔에서 내려받은 것)이 있을 때만 Firebase 플러그인을 켠다.
// 없으면 앱은 "Firebase 설정이 필요해요" 화면만 보여 준다. docs/FIREBASE_SETUP.md 참고.
if (file("google-services.json").exists()) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
} else {
    logger.warn("[task-dispenser] app/google-services.json 이 없어요. Firebase 없이 빌드합니다(설정 안내 화면만 나옴).")
}

android {
    namespace = "io.github.kost0806.taskdispenser.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.kost0806.taskdispenser"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "0.2.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }

    // JVM 단위 테스트에서 Firestore 오류 코드(enum 초기화가 android.util.SparseArray 를 씀)를 쓸 수 있게.
    // 주의: 이 설정은 모든 android.* 호출이 예외 대신 0·null·false 를 돌려주게 한다. Android API 에 기대는 코드는
    // 단위 테스트로 검증한 것으로 치지 말고 에뮬레이터(계측 테스트)로 확인한다.
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":core"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    debugImplementation(libs.compose.ui.tooling)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.googleid)
    implementation(libs.androidx.glance.appwidget)

    testImplementation(kotlin("test"))
}
