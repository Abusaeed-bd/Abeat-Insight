plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

android {
    namespace = "com.abusaeed.rytmo"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.abusaeed.rytmo"
        minSdk = 28
        targetSdk = 36
        versionCode = 48
        versionName = "0.35.0"
        // Phones only; leaving out the emulator builds of the AI library keeps the app smaller.
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }

    // The build server keeps one key outside the repository, so a new build installs
    // over the old one.
    signingConfigs {
        getByName("debug") {
            val saved = rootProject.file("debug-key/debug.keystore")
            if (saved.exists()) storeFile = saved
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // Robolectric stands in for a phone, so these tests run on the build server.
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            // Robolectric fetches its copy of Android by itself; this names another place to get it from.
            all { test ->
                test.testLogging.showStandardStreams = true
                test.testLogging.exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
                System.getenv("ROBOLECTRIC_REPO")?.let { test.systemProperty("robolectric.dependency.repo.url", it) }
            }
        }
    }
}

dependencies {
    implementation(project(":domain"))

    implementation(platform("androidx.compose:compose-bom:2025.06.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    implementation("androidx.room:room-runtime:2.8.4")
    implementation("androidx.room:room-ktx:2.8.4")
    ksp("androidx.room:room-compiler:2.8.4")

    implementation("androidx.health.connect:connect-client:1.1.0")

    // Reading and reminding while the app is closed.
    implementation("androidx.work:work-runtime-ktx:2.10.2")

    // Knowing when a walk or ride starts, and following it.
    implementation("com.google.android.gms:play-services-location:21.3.0")

    // Handing the camera a place to put a photo.
    implementation("androidx.core:core-ktx:1.16.0")

    // The AI coach, which runs on the phone.
    implementation("com.google.ai.edge.litertlm:litertlm-android:0.20.0")

    // Sign in with Google.
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.15.1")
    testImplementation("androidx.test:core:1.6.1")
}
