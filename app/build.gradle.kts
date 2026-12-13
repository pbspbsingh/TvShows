plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ktlint)
}

android {
    namespace = "com.pbs.tvshows"
    // Coil 3.7 / Compose 1.13 require Android API 37.1+; use the 37.2 platform.
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "com.pbs.tvshows"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }

    signingConfigs {
        create("release") {
            val password = providers.gradleProperty("tvShowsReleaseStorePassword").getOrElse("")
            storeFile = gradle.gradleUserHomeDir.resolve("tvshows-release.p12")
            storeType = "PKCS12"
            keyAlias = "tvshows"
            storePassword = password
            keyPassword = password
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        // java.time (LocalDate etc.) on minSdk 24-25.
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    packaging {
        // AndroidX ships this library already stripped for every bundled ABI.
        jniLibs.keepDebugSymbols += "**/libandroidx.graphics.path.so"
    }

    lint {
        warningsAsErrors = true
        // Version upgrades are reviewed separately from source and resource defects.
        disable += setOf("AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable")
    }
}

kotlin {
    compilerOptions {
        allWarningsAsErrors.set(true)
    }
}

ktlint {
    version.set(libs.versions.ktlint)
}

tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.add("-Werror")
}

tasks.named("check") {
    dependsOn(":ktlintCheck", "lintDebug")
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    testImplementation(libs.junit)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)

    // Compose (versions managed by the BOM)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.core)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    // Lifecycle & navigation
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.navigation.compose)

    // Hilt
    implementation(libs.hilt.android)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    ksp(libs.hilt.compiler)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Media playback
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.exoplayer.hls)
    implementation(libs.media3.ui)
    implementation(libs.media3.datasource.okhttp)

    // java.time backport (catalog scraper uses LocalDate)
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    // Images
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    // Network (Cloudflare DoH via DnsOverHttps)
    implementation(libs.okhttp)
    implementation(libs.okhttp.dnsoverhttps)

    // HTML parsing (catalog scrapers)
    implementation(libs.jsoup)
}
