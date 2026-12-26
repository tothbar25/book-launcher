plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
android {
    namespace = "com.walhsys.foldduo"
    compileSdk = 36
    buildToolsVersion = "35.0.0"
    defaultConfig { applicationId = "com.walhsys.foldduo"; minSdk = 31; targetSdk = 36; versionCode = 219; versionName = "0.213.0" }
    // v196 (Step 5.1): the shared core is compiled INTO this
    // app from its single home outside this repo
    // (~/workspace/ecosystem/shared-core/kotlin — modules
    // intent-core + search-rank). Package id, signing and
    // install-over identity are untouched: the core is a
    // source set, not a separate app or a remote AAR
    // (EXTRACTION-PLAN §1.1). The core source is NOT part
    // of this repo (IP boundary, plan R8): a fresh clone of
    // the launcher alone will not build v196+ until the
    // core tree sits beside it at ../../ecosystem.
    sourceSets {
        getByName("main") {
            kotlin.srcDirs(
                "../../ecosystem/shared-core/kotlin/intent-core/src/main/kotlin",
                "../../ecosystem/shared-core/kotlin/search-rank/src/main/kotlin")
        }
    }
    // v54: debug signing key persisted in the project. The
    // environment-generated ~/.android/debug.keystore rotated
    // between build sessions (v49->v50 and v53->v54 certs differ),
    // which breaks install-over. From v54 the key is stable.
    signingConfigs {
        getByName("debug") {
            // Pinned keystore is not in git (see .gitignore). When it
            // is present (maintainer builds) sign with it so APKs
            // install over previous releases; when absent (fresh
            // clone) fall back to AGP's default debug keystore so
            // ./gradlew assembleDebug works out of the box. A
            // fallback-signed build will not install over a release
            // APK — uninstall first if switching.
            val pinnedKeystore = file("../signing/debug.keystore")
            if (pinnedKeystore.exists()) {
                storeFile = pinnedKeystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
        // v131: proper Play upload key. Play rejected the
        // debug-signed AAB, so the Play bundle is signed
        // with a dedicated upload keystore
        // (signing/upload.keystore, alias book-upload).
        // Credentials live only in signing/release.properties
        // (gitignored, chmod 600, never committed/printed).
        // When absent (fresh clone) playRelease is unsigned
        // rather than silently debug-signed.
        create("upload") {
            val propsFile = file("../signing/release.properties")
            if (propsFile.exists()) {
                // Parsed by hand: `java` is the Gradle java
                // extension here, so java.util.Properties
                // does not resolve in this script.
                val props = propsFile.readLines()
                    .mapNotNull { line ->
                        val i = line.indexOf('=')
                        if (i > 0) line.substring(0, i).trim() to
                            line.substring(i + 1).trim()
                        else null
                    }.toMap()
                storeFile = file("../signing/" +
                    props.getValue("storeFile"))
                storePassword = props.getValue("storePassword")
                keyAlias = props.getValue("keyAlias")
                keyPassword = props.getValue("keyPassword")
            }
        }
    }
    // v124 performance: ship the release build type
    // (non-debuggable, R8 shrink/optimise, resource
    // shrink) signed with the same pinned key, so it
    // still installs over v123. Fresh clones without
    // the pinned keystore get an unsigned release
    // (assembleDebug still works as before).
    // v131: two release-flavoured build types.
    //  - release: sideload/GitHub APK, pinned debug key,
    //    direct update over v130 and every build since v54.
    //  - playRelease: identical release settings
    //    (initWith release); bundlePlayRelease is the
    //    AAB for Play.
    // v214 (signing reconciliation, Dept: Release
    // verified): Play's registered upload key for
    // com.walhsys.foldduo IS the pinned key
    // (b0421d87…25abc) — proven by acceptance history:
    // Play accepted and published the pin-signed AABs
    // v131–v139, and Play only accepts the registered
    // upload key. The playRelease build type used to
    // OVERRIDE the inherited signing with the `upload`
    // config (signing/upload.keystore, cert
    // 7E:04:7E:DA…) — the wrong line: a
    // bundlePlayRelease AAB would have been rejected
    // by Play, or worse, split the channel identities.
    // The override is removed: playRelease now signs
    // EXACTLY like release (the pinned keystore via
    // the `debug` signing config, when present), so
    // the Play certificate EQUALS the sideload
    // certificate. The `upload` signing config above
    // is left defined but is no longer wired to any
    // build type. Verified by execution in the v214
    // HANDOVER (bundlePlayRelease AAB cert printed
    // before/after).
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile(
                "proguard-android-optimize.txt"),
                "proguard-rules.pro")
            if (file("../signing/debug.keystore").exists())
                signingConfig = signingConfigs.getByName("debug")
        }
        create("playRelease") {
            initWith(getByName("release"))
            matchingFallbacks += listOf("release")
            // v214: NO signing override — the
            // inherited pinned config stands
            // (see the note above).
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}
dependencies {
    val bom = platform("androidx.compose:compose-bom:2025.09.01")
    implementation(bom); androidTestImplementation(bom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.profileinstaller:profileinstaller:1.3.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    // v55 Buy the dev a coffee (Google Play Billing).
    implementation("com.android.billingclient:billing:9.2.1")
    testImplementation("junit:junit:4.13.2")
}
