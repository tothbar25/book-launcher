plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
android {
    namespace = "com.walhsys.foldduo"
    compileSdk = 36
    buildToolsVersion = "35.0.0"
    defaultConfig { applicationId = "com.walhsys.foldduo"; minSdk = 31; targetSdk = 36; versionCode = 245; versionName = "0.239.0" }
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
                "../../ecosystem/shared-core/kotlin/search-rank/src/main/kotlin",
                // v216 (Intent Search Step 2): the
                // intent-search module, consumed as
                // shipped from its single home — same
                // source-set pattern as the modules
                // above, no fork.
                "../../ecosystem/shared-core/kotlin/intent-search/src/main/kotlin",
                // v222 (Commission 2, Block A Step 0): the
                // profile-sync module (Brick A) — the fourth
                // module on the same source-set pattern. The
                // Launcher's own sync implementation is
                // deleted step by step in this build; the
                // production sync path becomes this module.
                "../../ecosystem/shared-core/kotlin/profile-sync/src/main/kotlin",
                // v228 (S-SYNC): the rendezvous module
                // (RendezvousCore) — the DHT pointer-board
                // finding layer, consumed on the same
                // source-set pattern. Finding only: no
                // ingest, no merge, no sync authority.
                "../../ecosystem/shared-core/kotlin/rendezvous/src/main/kotlin",
                // v228 (S-CORE-CONSUME): the security-core
                // module (SecurityCore, core 0.11.0 §A) —
                // caller/family verification, the receiver
                // door pattern, key-custody policy and the
                // BookCrypto surface, consumed on the same
                // pattern. (BookCrypto delegates to
                // RendezvousCore's Ed25519, hence both.)
                "../../ecosystem/shared-core/kotlin/security-core/src/main/kotlin",
                // v238 (S-CORE-0200): the weather
                // module (WeatherCore, core 0.20.0) —
                // the seventh module on the same
                // source-set pattern. Pure contract
                // (provider shape, rounding door,
                // disclosure, fetch plan, parsing,
                // outlook); the OS side (fetch,
                // cache, toggle UI) is the app's
                // WeatherAdapter.kt.
                "../../ecosystem/shared-core/kotlin/weather/src/main/kotlin")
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
        // THIS is Play's registered upload key:
        //   SHA1   2F:05:63:FF:69:6A:9C:B6:AA:BE:F0:FD:
        //          B0:A9:83:6F:E4:FA:C4:69
        //   SHA256 7E:04:7E:DA:AF:EB:32:10:6C:D3:B9:D3:
        //          EB:23:28:1A:B9:B0:97:EC:5D:F2:70:7C:
        //          1E:1C:71:E3:83:14:0B:46
        // (7E:04… is the SHA-256 OF THIS CERT — not a
        // third key. See the two-channel note above
        // buildTypes; the v214 addendum in HANDOVER.md
        // records how the algorithms were once confused.)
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
    // TWO-CHANNEL SIGNING — the durable truth
    // (corrected 26 Dec 2026 after Play REJECTED the
    // v214 bundlePlayRelease AAB; see the v214
    // signing-correction addendum in HANDOVER.md):
    //  - release (sideload APK): the PIN —
    //    signing/debug.keystore, SHA1 85:F2:4F:72…,
    //    SHA256 B0:42:1D:87…25abc. Correct for
    //    sideload artefacts ONLY; Play rejects it.
    //  - playRelease (Play AAB): the UPLOAD key —
    //    signing/upload.keystore (alias book-upload),
    //    Play's registered upload key, SHA1
    //    2F:05:63:FF…C4:69, SHA256 7E:04:7E:DA…0B:46.
    //    The shipped Play AABs v131–v139 were signed
    //    with THIS key (verifiable on the artefacts).
    // The v214 "reconciliation" wired playRelease to
    // the pin on a false inference: the 7E:04… value
    // flagged in v213's HANDOVER is the upload cert's
    // SHA-256, while Play states its expectation as a
    // SHA1 (2F:05…) — the same certificate, two hash
    // algorithms, mistaken for two different keys.
    // Play's rejection of the v214 AAB (expected SHA1
    // 2F:05:63:FF…, got 85:F2:4F:72…) settled it.
    // NEVER unify these channels: each key signs only
    // its own channel's artefacts.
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
            // Play channel: sign with the TRUE upload
            // key (the `upload` config), NOT the pin
            // inherited from release — see the
            // two-channel note above. When the upload
            // credentials are absent (fresh clone) the
            // bundle is left unsigned rather than
            // silently pin-signed.
            if (file("../signing/release.properties").exists())
                signingConfig =
                    signingConfigs.getByName("upload")
            else
                signingConfig = null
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
