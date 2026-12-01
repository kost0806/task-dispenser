import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// 앱(Android, JVM)과 봇 웹(브라우저 JS)이 같이 쓰는 규칙 코드:
// 데이터 모델, 점수(Dispenser), 뽑기(Gacha), 한 줄 분류(QuickCapture), 시각 해석·표시, Firestore 문서 모양.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    jvm {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    js(IR) {
        moduleName = "td-core"
        // 봇 웹(Vite)이 ES 모듈로 가져다 쓴다: core/build/dist/js/productionLibrary
        browser {
            testTask { enabled = false }
        }
        nodejs()
        binaries.library()
        useEsModules()
        generateTypeScriptDefinitions()
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.serialization.json)
            api(libs.kotlinx.datetime)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
