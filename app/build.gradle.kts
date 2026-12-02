import java.util.Base64
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.jetbrains.kotlin.android)
    kotlin("kapt")
    id("kotlin-parcelize")
    alias(libs.plugins.compose.compiler)
    id("com.google.dagger.hilt.android")
    id("com.google.gms.google-services")
    alias(libs.plugins.firebase.crashlytics)
}

// ── Bundled base URLs: kept plain in gradle/urls.properties, but injected into
// the build as XOR+base64 so the APK carries no plain-text host. ──
val bundledUrls = Properties().apply {
    val f = rootProject.file("gradle/urls.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

fun encodeUrl(value: String): String {
    val key = "k9X!rT2z"
    val bytes = value.toByteArray(Charsets.UTF_8)
    val out = ByteArray(bytes.size)
    for (i in bytes.indices) {
        out[i] = (bytes[i].toInt() xor key[i % key.length].code).toByte()
    }
    return Base64.getEncoder().encodeToString(out)
}

fun encodeUrlChecked(key: String): String {
    val value = bundledUrls.getProperty(key, "")
    require(value.startsWith("http")) {
        "gradle/urls.properties: '$key' missing or invalid — refusing to build an APK without a bootstrap URL"
    }
    return encodeUrl(value)
}

val primaryBaseEnc = encodeUrlChecked("primary.base")
val secondaryBaseEnc = encodeUrlChecked("secondary.base")

// When set (-ParmUniversal), splits are off and a single ARM-only universal APK is built
// (arm64-v8a + armeabi-v7a) — the "one APK for all phones" build.
val armUniversalBuild = project.hasProperty("armUniversal")

android {
    namespace = "com.movie.app.best"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.blazemovies.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        if (armUniversalBuild) {
            ndk {
                abiFilters += listOf("arm64-v8a", "armeabi-v7a")
            }
        }
    }

    // Per-ABI APKs (device + emulator) + the "real" all-ABI universal APK.
    // The ARM-only universal is an additional build via -ParmUniversal (see above).
    splits {
        abi {
            isEnable = !armUniversalBuild
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
            isUniversalApk = true
        }
    }

    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField("String", "BASE_URL_ENC", "\"$primaryBaseEnc\"")
            buildConfigField("String", "SECONDARY_BASE_ENC", "\"$secondaryBaseEnc\"")
            signingConfig = signingConfigs.getByName("debug")
        }
        debug {
            buildConfigField("String", "BASE_URL_ENC", "\"$primaryBaseEnc\"")
            buildConfigField("String", "SECONDARY_BASE_ENC", "\"$secondaryBaseEnc\"")
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    androidResources {
        noCompress += listOf("html", "js", "css")
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.15"
    }

    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf("-opt-in=androidx.compose.material3.ExperimentalMaterial3Api")
    }
}

configurations.all {
    resolutionStrategy {
        // Firebase's protolite-well-known-types ships the protobuf well-known types
        // (com.google.protobuf.DescriptorProtos, ...). protobuf-javalite 4.36+ bundles
        // the same classes → duplicate-class build failure. 4.26.1 is the proven 4.x
        // release that coexists with Firebase (build + Firestore runtime) while still
        // satisfying NewPipeExtractor's protobuf usage.
        force("com.google.protobuf:protobuf-javalite:4.26.1")
    }
}

dependencies {
    // Core Android dependencies
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    
    // Compose dependencies
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.accompanist.swiperefresh)
    
    // Navigation
    implementation(libs.androidx.navigation.compose)
    
    // Network
    implementation(libs.retrofit)
    implementation(libs.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.logging.interceptor)

    // Cloudflare bypass solver (on-device cf_clearance acquisition)
    implementation(libs.cflib)

    // On-device YouTube stream extraction (native direct-stream trailer player)
    implementation(libs.newpipe.extractor)

    // Java 8+ API desugaring (required by NewPipeExtractor on minSdk 24)
    coreLibraryDesugaring(libs.desugar.jdk.libs.nio)
    
    // Image loading
    implementation(libs.coil.compose)
    
    // Coroutines
    implementation(libs.kotlinx.coroutines.android)
    
    // ExoPlayer (Media3)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    implementation(libs.media3.exoplayer.hls)
    implementation(libs.media3.exoplayer.dash)
    implementation(libs.media3.session)
    implementation(libs.media3.datasource.okhttp)

    // LibVLC "Advance Decoder" engine (used for local/downloaded playback)
    implementation(libs.libvlc.all)
    implementation(libs.haze)
    implementation(libs.haze.materials)
    
    // Ketch Download Manager (WorkManager-based) — forked: granular downloadedBytes + speed every ~1s
    implementation("com.github.badman99dev:Ketch:2.0.6-blaze.5")
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    // Zip4j - ZIP extraction with progress monitoring
    implementation("net.lingala.zip4j:zip4j:2.11.5")
    
    // DI
    implementation(libs.hilt.android)
    kapt(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    
    // DataStore
    implementation(libs.androidx.datastore.preferences)
    
    // Google Sign-In
    implementation(libs.play.services.auth)

    // Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.config)
    implementation(libs.firebase.crashlytics)

    implementation(libs.lottie.compose)

    // ACRA Crash Reporting
    implementation(libs.acra.toast)
    implementation(libs.acra.dialog)
    implementation(libs.markdown)
    
    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}