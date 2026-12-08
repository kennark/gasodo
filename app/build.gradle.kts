plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.gasodoapp.gasodo"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.gasodoapp.gasodo"
        minSdk = 29
        targetSdk = 37

        // versionCode derived from current time
        val nowMillis = System.currentTimeMillis()
        val timestampVersionCode = (nowMillis / (60000)).toInt()
        versionCode = timestampVersionCode

        versionName = "1.2.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    sourceSets {
        // Makes the exported schema JSON files available to the instrumentation tests, which
        // MigrationTestHelper reads to recreate old database versions.
        getByName("androidTest").assets.directories.add("$projectDir/schemas")
    }

    buildTypes {
        release {
            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }

    // room-testing deserializes the exported schema JSON with kotlinx-serialization and pins
    // kotlinx-serialization-json 1.8.1, while savedstate brings in the kotlinx-serialization BOM
    // 1.7.3 that strictly pins kotlinx-serialization-core to 1.7.3. The skewed pair throws an
    // AbstractMethodError while loading a schema, so the core artifacts are aligned with the json
    // version on the instrumentation test classpath. The app itself uses neither artifact.
    configurations.configureEach {
        if (name.contains("AndroidTest")) {
            resolutionStrategy {
                force("org.jetbrains.kotlinx:kotlinx-serialization-core:1.8.1")
                force("org.jetbrains.kotlinx:kotlinx-serialization-core-jvm:1.8.1")
            }
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.paging.compose)
    implementation(libs.androidx.paging.runtime)

    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.room.paging)
    ksp(libs.androidx.room.compiler)

    // Hilt
    implementation(libs.google.hilt.android)
    implementation(libs.google.hilt.navigation.compose)
    ksp(libs.google.hilt.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.google.truth)
    testImplementation(libs.mockk)

    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.test.core.ktx)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.google.truth)
    debugImplementation(libs.androidx.compose.ui.tooling)
}