import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Release signing material is deliberately kept out of version control.
// See HANDOFF.md: losing keystore/ means the app can never be updated in place again.
val keystorePropertiesFile = rootProject.file("keystore/keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}
val hasReleaseSigning = keystorePropertiesFile.exists()

android {
    namespace = "com.timetrace.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.timetrace.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 51
        versionName = "0.9.9.4"
        buildConfigField("boolean", "GLASS_LAB", "false")

        vectorDrawables {
            useSupportLibrary = true
        }

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8 + resource shrinking; the extended icon set is the main thing this trims.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        val glassLab = create("glassLab") {
            initWith(getByName("release"))
            applicationIdSuffix = ".glasslab"
            versionNameSuffix = "-glass-lab"
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
            buildConfigField("boolean", "GLASS_LAB", "true")
        }
        create("editorPreview") {
            initWith(glassLab)
            applicationIdSuffix = ".editorpreview"
            versionNameSuffix = "-editor-preview-optimized"
            matchingFallbacks += "release"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
        // 设置 · 关于 reads BuildConfig.VERSION_NAME rather than a hard-coded string.
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        // Animations make Compose assertions race the clock; the runner turns them off.
        animationsDisabled = true
    }

    // room-testing 2.8.5 is compiled against kotlinx-serialization 1.8.1, but the app's own
    // dependency graph pins 1.7.3. Instrumentation tests run inside the app process and
    // share its classloader, so the test APK alone is not enough — MigrationTestHelper
    // dies with AbstractMethodError on GeneratedSerializer.typeParametersSerializers()
    // the moment it parses a schema. Forced for debug and device-test configurations only;
    // the release build is untouched.
    configurations.matching {
        it.name.contains("AndroidTest") || it.name.startsWith("debug")
    }.configureEach {
        resolutionStrategy {
            force("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")
            force("org.jetbrains.kotlinx:kotlinx-serialization-core:1.8.1")
        }
    }

    sourceSets {
        getByName("androidTest") {
            // Room's MigrationTestHelper reads the exported schemas out of assets, so the
            // device test can build a v1 database and actually run the migration.
            assets.srcDir(rootProject.file("core-data/schemas"))
        }
    }
}

dependencies {
    implementation(project(":core-data"))
    implementation(project(":core-ui"))
    implementation(project(":feature-note"))
    implementation(project(":feature-todo"))
    implementation(project(":feature-focus"))
    implementation(project(":feature-stats"))
    implementation(project(":feature-sync"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // On-device tests: Compose UI + Room migrations.
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.room.testing)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // Which direction a page move goes in is plain arithmetic, and getting it backwards is
    // the kind of mistake that only shows up as "the animation feels wrong" on a device.
    testImplementation(libs.junit)
}
