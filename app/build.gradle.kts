import java.util.Properties
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

val versionPropsFile = rootProject.file("version.properties")
val versionPropsPath = versionPropsFile.absolutePath
val versionProps = Properties()
if (versionPropsFile.exists()) {
    versionPropsFile.inputStream().use { versionProps.load(it) }
}

var majorVal = (versionProps.getProperty("MAJOR") ?: "0").toInt()
var minorVal = (versionProps.getProperty("MINOR") ?: "0").toInt()
var patchVal = (versionProps.getProperty("PATCH") ?: "0").toInt()
var buildVal = (versionProps.getProperty("BUILD") ?: "0").toInt()
val lastMajorVal = (versionProps.getProperty("LAST_MAJOR") ?: majorVal.toString()).toInt()
val lastMinorVal = (versionProps.getProperty("LAST_MINOR") ?: minorVal.toString()).toInt()

val isBuildingTask = gradle.startParameter.taskNames.any {
    it.contains("assemble") || it.contains("bundle") || it.contains("install")
}

// CI override: when -PversionBuild=<n> is passed (e.g. the git commit count via
// `git rev-list --count HEAD`), it becomes the authoritative BUILD/versionCode.
// This guarantees a strictly-increasing versionCode for Play uploads without
// relying on the committed version.properties value. When the property is absent
// the original local auto-increment behaviour is preserved untouched.
val versionBuildOverride = project.findProperty("versionBuild")?.toString()?.trim()?.toIntOrNull()

if (versionBuildOverride != null) {
    buildVal = versionBuildOverride
    if (majorVal != lastMajorVal || minorVal != lastMinorVal) {
        patchVal = 0
    }
} else if (isBuildingTask) {
    buildVal++
    if (majorVal != lastMajorVal || minorVal != lastMinorVal) {
        patchVal = 0
    } else {
        patchVal++
    }
}

// Optional explicit versionName override (e.g. -PversionName=1.10.2.999); when
// absent the name is derived from the components below.
val versionNameOverride = project.findProperty("versionName")?.toString()?.trim()?.takeIf { it.isNotEmpty() }

val finalBuild = buildVal
val finalPatch = patchVal
val finalMajor = majorVal
val finalMinor = minorVal
val finalVersionName = versionNameOverride ?: "$finalMajor.$finalMinor.$finalPatch.$finalBuild"
// Only write the computed values back into version.properties for ordinary local
// builds. When CI supplies -PversionBuild we must NOT persist its commit-count
// number into the tracked file (it would clobber the local sequence on the next
// commit). The override is ephemeral and lives only for that build.
val finalIsBuilding = isBuildingTask && versionBuildOverride == null

// Play release override: the central Play workflow passes the upload's versionCode as
// -PversionCodeOverride (it also passes -PversionBuild twice, and the last, smaller value
// wins). When present, it is the versionCode, so every upload outranks the one before.
val versionCodeOverride = project.findProperty("versionCodeOverride")?.toString()?.trim()?.toIntOrNull()

// Task to write back the updated properties
tasks.register("updateVersionProperties") {
    val path = versionPropsPath
    val b = finalBuild
    val p = finalPatch
    val maj = finalMajor
    val min = finalMinor
    val vn = finalVersionName
    val shouldRun = finalIsBuilding

    doLast {
        if (shouldRun) {
            val properties = Properties()
            val f = File(path)
            if (f.exists()) {
                FileInputStream(f).use { properties.load(it) }
            }
            properties.setProperty("BUILD", b.toString())
            properties.setProperty("PATCH", p.toString())
            properties.setProperty("LAST_MAJOR", maj.toString())
            properties.setProperty("LAST_MINOR", min.toString())
            properties.setProperty("versionCode", b.toString())
            properties.setProperty("versionName", vn)
            FileOutputStream(f).use { properties.store(it, "Automated Version Update") }
        }
    }
}

// Ensure the update happens on every relevant build
tasks.matching { it.name.contains("assemble") || it.name.contains("bundle") || it.name.contains("install") }.all {
    dependsOn("updateVersionProperties")
}

plugins {
    alias(libs.plugins.android.application)
    // alias(libs.plugins.kotlin.android) // Removed for AGP 9.0 built-in Kotlin
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

android {
    namespace = "com.hereliesaz.cuedetat"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.hereliesaz.cuedetat"
        // Optional key for Google-hosted ARCore APIs (Geospatial / Cloud Anchors).
        // The central release runner supplies ARCORE_API_KEY to Gradle when available.
        // Ordinary ARCore tracking, planes, anchors and depth work with an empty value.
        manifestPlaceholders["arcoreApiKey"] =
            providers.environmentVariable("ARCORE_API_KEY").orNull?.trim().orEmpty()
        // Meta Wearables DAT application ID, from the Meta developer console. Read from the
        // META_APP_ID Gradle property / environment variable, then local.properties
        // (meta_app_id=…). Empty when unset: the SDK then has no registered app ID.
        val localProps = Properties().apply {
            val f = rootProject.file("local.properties")
            if (f.exists()) f.inputStream().use { load(it) }
        }
        manifestPlaceholders["metaAppId"] =
            (providers.gradleProperty("META_APP_ID").orNull
                ?: providers.environmentVariable("META_APP_ID").orNull
                ?: localProps.getProperty("meta_app_id"))?.trim().orEmpty()
        // Training-capture relay (ml/capture-relay). Empty: frames stay on the phone. Set with
        // -PcaptureRelayUrl=https://… or the CAPTURE_RELAY_URL environment variable (CI secret).
        val captureRelayUrl = providers.gradleProperty("captureRelayUrl").orNull
            ?: providers.environmentVariable("CAPTURE_RELAY_URL").orNull ?: ""
        buildConfigField("String", "CAPTURE_RELAY_URL", "\"$captureRelayUrl\"")
        minSdk = 29
        targetSdk = 37
        
        versionCode = versionCodeOverride ?: finalBuild
        versionName = finalVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        // 16KB-page Android is 64-bit only. The 32-bit ABIs (armeabi-v7a,
        // x86) ship 4KB-aligned prebuilt .so files and would fail the Play
        // Console 16KB-page compatibility check. x86_64 is also dropped
        // because TFLite 2.17.0's libtensorflowlite_jni.so is 4KB-aligned on
        // x86_64; the next TFLite drop is the LiteRT rebrand and that
        // migration is out of scope here. Real devices that support 16KB
        // pages are arm64-v8a; Play has required 64-bit support since 2019.
        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }

    // One build for every channel (Play and GitHub Releases). The TFLite master model and the
    // Expert-AR code are compiled straight into the app: split installs were a second code path
    // that failed on real installs (ARCore's native library invisible to the process). Both
    // still live in their old module directories, which are now plain source folders.
    sourceSets {
        getByName("main") {
            assets.srcDir(rootProject.file("feature_mlmodel/src/main/assets"))
            java.srcDir(rootProject.file("feature_expert_ar/src/main/java"))
            // AGP 9's built-in Kotlin compiles Kotlin source dirs; register the folder there too.
            // Without it the Expert-AR .kt files were silently left out of release builds
            // (ClassNotFoundException: ArControllerImpl on device).
            kotlin.srcDir(rootProject.file("feature_expert_ar/src/main/java"))
        }
    }

    signingConfigs {
        create("release") {
            val ksPath = providers.gradleProperty("KEYSTORE_PATH").orNull ?: System.getenv("KEYSTORE_PATH")
            val ksPassword = providers.gradleProperty("KEYSTORE_PASSWORD").orNull ?: System.getenv("KEYSTORE_PASSWORD")
            val ksAlias = providers.gradleProperty("KEY_ALIAS").orNull ?: System.getenv("KEY_ALIAS")
            val ksKeyPassword = providers.gradleProperty("KEY_PASSWORD").orNull ?: System.getenv("KEY_PASSWORD")

            if (ksPath != null) {
                storeFile = file(ksPath)
                storePassword = ksPassword
                keyAlias = ksAlias
                keyPassword = ksKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            // Local Myriad backend (emulator loopback) — paired with the cleartext exception
            // in src/debug/res/xml/network_security_config.xml.
            buildConfigField("String", "MYRIAD_BASE_URL", "\"http://10.0.2.2:8000/\"")
        }
        release {
            // No silent debug-key fallback for a release artifact: a debug-signed "release"
            // published to GitHub cannot update a Play/release-signed install (signature
            // mismatch). Fail only when a release artifact is actually being produced, so debug
            // builds and `testReleaseUnitTest` (android-ci.yml) still work without a keystore.
            // `-Pandroid.injected.signing.store.file` (AGP's command-line signing, used by the
            // workflows) also satisfies the check, since AGP applies it over this config.
            val releaseConfig = signingConfigs.getByName("release")
            val injectedSigning = providers.gradleProperty("android.injected.signing.store.file").isPresent
            val releaseArtifactRequested = gradle.startParameter.taskNames.any { task ->
                val name = task.substringAfterLast(':')
                name in setOf("assemble", "bundle", "build") ||
                    Regex("^(assemble|bundle|install|package|sign|publish)\\w*Release\\w*$").matches(name)
            }
            if (releaseConfig.storeFile != null) {
                signingConfig = releaseConfig
            } else if (releaseArtifactRequested && !injectedSigning) {
                throw GradleException(
                    "Release build requested but KEYSTORE_PATH is not set (Gradle property or " +
                        "environment variable). Refusing to sign a release with the debug key."
                )
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // MYRIAD_BASE_URL is currently read by nothing in app/src (no Myriad client exists);
            // the field is kept so a future client has a per-build-type URL. Override with
            // -PmyriadBaseUrl=https://….
            val myriadUrl = providers.gradleProperty("myriadBaseUrl").orNull ?: ""
            buildConfigField("String", "MYRIAD_BASE_URL", "\"$myriadUrl\"")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    
    testOptions {
        unitTests {
            isReturnDefaultValues = true
            // AGP 9.5.0's GenerateComposePreviewRunfilesTask needs compiled Android resources and
            // fails project configuration ("Compose Preview failed for ':app'") when they are
            // excluded from unit tests, which took every Gradle task down, not just the tests.
            isIncludeAndroidResources = true
        }
    }
    
    buildFeatures {
        compose = true
        mlModelBinding = true
        buildConfig = true
    }
    androidResources {
        noCompress += "tflite"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        jniLibs {
            useLegacyPackaging = false
            pickFirsts += "**/libc++_shared.so"
        }
    }
    ndkVersion = "29.0.14206865"
}


// ---------------------------------------------------------------------------
// :wear companion module wiring.
//
// The legacy `dependencies { wearApp project(":wear") }` DSL (which embedded a
// Wear 1.x "unbundled" APK inside the phone APK's resources for automatic push
// install) no longer exists in this project's AGP version — the `wearApp`
// configuration is not registered by AGP 9.2.1 (confirmed: declaring it fails
// with "Configuration with name 'wearApp' not found", and no such configuration
// name appears anywhere in the AGP 9.2.1 jar). This tracks upstream AGP/Wear OS
// guidance: standalone Wear OS 3+ apps like :wear (minSdk 30, its own
// applicationId) are no longer packaged *inside* the phone APK/AAB by Gradle at
// all. Instead they're uploaded as a separate artifact under the *same* Play
// Console app listing (Play Console → App bundle explorer → Wear release
// track), and Play associates/pushes the watch app to the paired device based
// on the shared package name + signing key — see
// https://developer.android.com/training/wearables/apps/creating#embed-app-in-phone-app-module
// for the pattern this superseded.
//
// Because there's no Gradle dependency to declare, it's easy for the watch
// module to silently bit-rot unbuilt and unnoticed. To prevent that, make sure
// :wear is at least compiled/assembled every time this app is assembled or
// bundled, so a broken watch app fails the phone app's build too instead of
// going unnoticed until a manual Play upload.
tasks.matching { it.name.startsWith("assemble") || it.name.startsWith("bundle") }.configureEach {
    dependsOn(":wear:assembleDebug")
}


dependencies {
    // Bouncy Castle is pulled in transitively. The resolutionStrategy below
    // (configurations.all) force-upgrades it at resolution time, but Dependabot
    // parses build files statically and does not evaluate that dynamic override,
    // so it keeps flagging the vulnerable transitive versions (CVE-2026-5598 and
    // the older bcpkix/LDAP-injection advisories). These explicit constraints
    // pin the patched 1.86 in a form static analysis recognizes, so the alerts
    // resolve. Keep the version in sync with libs.versions.bouncycastle.
    constraints {
        val bcVersion = libs.versions.bouncycastle.get()
        implementation("org.bouncycastle:bcprov-jdk18on:$bcVersion")
        implementation("org.bouncycastle:bcpkix-jdk18on:$bcVersion")
        implementation("org.bouncycastle:bcutil-jdk18on:$bcVersion")
        implementation("org.bouncycastle:bctls-jdk18on:$bcVersion")
    }

    implementation(libs.androidx.datastore.preferences)

    // The metric core. Pure Kotlin Multiplatform: units, table geometry,
    // ball physics, the aim solver and the projection. No Android types cross
    // this boundary in either direction.
    implementation(project(":core:units"))
    implementation(project(":core:geometry"))
    implementation(project(":core:physics"))
    implementation(project(":core:projection"))
    implementation(project(":core:aim"))
    implementation(project(":core:advisor"))
    implementation(project(":core:state"))

    // Core & Jetpack
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.play.services)
    // Detect updates offered to this Google Play account/track; do not sideload a Play install.
    implementation(libs.play.app.update)
    implementation("com.github.HereLiesAz.AzNavRail:aznavrail-updates-compat:e7f970f591f14ec9fa332da2ee2408a1d2fbcaa4")
    implementation("com.github.HereLiesAz.AzNavRail:aznavrail-updates-play-compat:e7f970f591f14ec9fa332da2ee2408a1d2fbcaa4")

    // Compose
        implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.material)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    // Hilt
    implementation(libs.hilt.android)
    implementation(libs.tensorflow.lite.metadata)
    implementation(libs.tensorflow.lite.support)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    // CameraX
    implementation(libs.bundles.camera)

    // Networking
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.aznavrail)

    // Location
    implementation(libs.play.services.location)

    // Computer Vision
    implementation(libs.mlkit.detection)
    implementation(libs.opencv)

    // ARCore, for the Expert-AR sources compiled in from feature_expert_ar (see sourceSets).
    implementation(libs.arcore)

    // TFLite — pocket detection model
    implementation(libs.tensorflow.lite)
    // GPU delegate — offloads FP16 inference to the GPU when the device supports it,
    // with a CPU/NNAPI fallback handled in MergedTFLiteDetector.
    implementation(libs.tensorflow.lite.gpu)
    implementation(libs.tensorflow.lite.gpu.api)

    // Meta Wearables DAT. Served only from a credentialed GitHub Packages registry, so every
    // build (CI included) needs those credentials. The mock device is debug tooling and stays
    // off the release classpath.
    implementation(libs.mwdat.core)
    implementation(libs.mwdat.camera)
    debugImplementation(libs.mwdat.mockdevice)

    // Wear OS Data Layer
    implementation(libs.play.services.wearable)


    // Physics
    // implementation(libs.google.liquidfun)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
        debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    // implementation("cljsjs:liquidfun:1.1.0-0")

    constraints {
        implementation(libs.guava) {
            because("Transitive dependency vulnerability")
        }
    }
}

configurations.all {
    resolutionStrategy.eachDependency {
        if (requested.group == "io.netty") {
            useVersion(libs.versions.netty.get())
            because("Transitive dependency vulnerabilities in testing/grpc")
        }
        if (requested.group == "org.bouncycastle") {
            useVersion(libs.versions.bouncycastle.get())
            because("Force-upgrade Bouncy Castle modules to fix vulnerabilities and ensure version alignment")
        }
    }
}
