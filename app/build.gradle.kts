plugins {
    alias(libs.plugins.android)
    alias(libs.plugins.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room)
}

android {
    namespace = "com.alarmup.app"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.alarmup.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

room { schemaDirectory("$projectDir/schemas") }

dependencies {
    implementation(libs.media3)
    implementation(platform(libs.bom))
    implementation(libs.core)
    implementation(libs.activity)
    implementation(libs.navigation)
    implementation(libs.lifecycle)
    implementation(libs.viewmodel)
    implementation(libs.ui)
    implementation(libs.foundation)
    implementation(libs.material3)
    implementation(libs.preview)
    implementation(libs.icons)
    implementation(libs.room)
    implementation(libs.datastore)
    implementation(libs.hilt)
    implementation(libs.coroutines)
    ksp(libs.roomcompiler)
    ksp(libs.hiltcompiler)
    debugImplementation(libs.tooling)
    debugImplementation(libs.uimanifest)
    testImplementation(libs.junit)
    testImplementation(libs.coroutinestest)
    androidTestImplementation(platform(libs.bom))
    androidTestImplementation(libs.androidjunit)
    androidTestImplementation(libs.runner)
    androidTestImplementation(libs.uitest)
    androidTestImplementation(libs.roomtest)
    androidTestImplementation(libs.coroutinestest)
}
