plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "pt.ipt.tpsi.quizarena"
    compileSdk = 37

    defaultConfig {
        applicationId = "pt.ipt.tpsi.quizarena"
        // Android 8.0 (Oreo). Ver justificação no README.md.
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        // SÓ PARA TESTES NO EMULADOR: setas que simulam a inclinação. O enunciado proíbe setas na
        // interface, por isso ficam desligadas a menos que se compile com -PsetasTeste=true
        // (ou setasTeste=true no gradle.properties). Nunca ligar na versão entregue.
        buildConfigField("boolean", "SETAS_TESTE", (findProperty("setasTeste") == "true").toString())
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
}
