import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

fun appVersionCode(name: String): Int {
    val m = Regex("""(\d{2})\.(\d{1,2})\.(\d{1,3})(?:-(alpha|beta|rc))?""").matchEntire(name)
        ?: error("Version '$name' must look like 26.10.1, 26.10.1-beta or 26.10.1-rc")
    val (yy, mm, n, stage) = m.destructured
    val rank = when (stage) { "alpha" -> 1; "beta" -> 2; "rc" -> 3; else -> 4 }
    return yy.toInt() * 10_000_000 + mm.toInt() * 100_000 + n.toInt() * 10 + rank
}

android {
    namespace = "com.draxilmotion.liftarm"
    compileSdk = 37

    val properties = Properties()
    val propertiesFile = project.rootProject.file("local.properties")
    if (propertiesFile.exists()) {
        properties.load(propertiesFile.inputStream())
    }
    val geminiApiKey = properties.getProperty("GEMINI_API_KEY") ?: ""
    val rebrickableApiKey = properties.getProperty("REBRICKABLE_API_KEY") ?: ""

    defaultConfig {
        applicationId = "com.draxilmotion.liftarm"
        minSdk = 24
        targetSdk = 37
        val appVersionName = "26.12.38-alpha"
        versionName = appVersionName
        versionCode = appVersionCode(appVersionName)

        buildConfigField("String", "GEMINI_API_KEY", "\"$geminiApiKey\"")
        buildConfigField("String", "REBRICKABLE_API_KEY", "\"$rebrickableApiKey\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.google.generativeai)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.coil.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.junit)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
