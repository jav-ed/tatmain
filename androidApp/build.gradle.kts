import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.io.File
import java.net.URI
import quran.build.words.GeneratePhoneLabels

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(projects.shared)
    implementation(libs.kotlinx.serialization.json)
    // Reuse the existing engine version; Wi-Fi-only transfers bind its sockets/DNS to the selected Android network.
    implementation(libs.ktor.client.okhttp)
    implementation(libs.androidx.activity.compose)
    // Plays the recitations. The shared module only knows the AudioEngine interface.
    implementation(libs.androidx.media3.exoplayer)
    // The media session service: the notification, the lock screen and the headset buttons control the player, and it plays on with the app closed.
    implementation(libs.androidx.media3.session)
    implementation(libs.compose.foundation)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    // The SQLite driver of the reader's own data (the system's SQLite), see core/personal in the shared module.
    implementation(libs.sqldelight.android.driver)
    // The prayer times on the home screen, see widget/prayer. Glance draws the widget through WorkManager, which QuranApplication starts only when a widget asks for it.
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.work.runtime)
    // Only for the picture maker of the widget board (src/testDebug): Robolectric draws the board on the JVM, no emulator.
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}

// A numbered APK sorts above every preview of that version. A workflow rerun keeps the same number.
val releaseVersion = providers.gradleProperty("tatmain.version").get()
val developmentBuild = providers.gradleProperty("tatmain.devBuild").orNull?.let {
    check(it.matches(Regex("[1-9][0-9]{0,3}"))) { "tatmain.devBuild must be a workflow number from 1 to 9999, got '$it'" }
    it.toInt()
}
val appVersion = if (developmentBuild == null) releaseVersion else "$releaseVersion-dev.$developmentBuild"
val appVersionCode: Int = run {
    val parts = releaseVersion.split(".")
    check(parts.size == 3 && parts.all { it.matches(Regex("0|[1-9][0-9]?")) }) {
        "tatmain.version must be major.minor.patch with each part 0 to 99, got '$releaseVersion'"
    }
    val (major, minor, patch) = parts.map(String::toLong)
    val stable = (major * 10_000 + minor * 100 + patch) * 10_000
    val code = developmentBuild?.let { stable - 10_000 + it } ?: stable
    check(code in 1L..2_100_000_000L) { "Android version code $code for $appVersion is outside the Play range" }
    code.toInt()
}

// The application id, from the one source: tatmain.applicationId in gradle.properties. The scripts that drive a phone cannot read that file, so app_skills.toml keeps a copy (android.package);
// a copy that differs stops the build here, naming both files, so the two can never drift apart unseen.
val appId: String = providers.gradleProperty("tatmain.applicationId").get()
val mirroredAppId: String? = Regex("""(?m)^package\s*=\s*"([^"]+)"""")
    .find(providers.fileContents(rootProject.layout.projectDirectory.file("Project_Manag/Docs/Setup/App_Skills/app_skills.toml")).asText.get())?.groupValues?.get(1)
check(mirroredAppId == appId) { "app_skills.toml says android.package = $mirroredAppId but gradle.properties says tatmain.applicationId = $appId: make them the same (gradle.properties is the source)" }

// The release key: a decoded keystore file and its password and alias, set only by release_apk.sh and phone_build.sh.
val releaseKeystore = providers.environmentVariable("TATMAIN_KEYSTORE_FILE")
val releaseKeystorePassword = providers.environmentVariable("TATMAIN_KEYSTORE_PASSWORD")
val releaseKeyAlias = providers.environmentVariable("TATMAIN_KEY_ALIAS")

android {
    // The namespace is the Kotlin package of the code (com.example.quran) and is not the application id: that is tatmain.applicationId above. iosApp/Configuration/Config.xcconfig keeps the id for iOS.
    namespace = "com.example.quran"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = appId
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        // One place for the version: tatmain.version in gradle.properties (Project_Manag/Docs/Release/build_A_Release.md).
        versionName = appVersion
        versionCode = appVersionCode
        // Whether this is a test build (debug, releaseCheck): it shows the draft adhan timings for review, keeps the GitHub
        // update check quiet and can preview an update. A release build is never one. Until 2026-12-18 it also held the
        // password of the hosted files, which are public since.
        buildConfigField("boolean", "TEST_BUILD", "false")
        // Whether this build holds the duas file of the held assets (see localDuas below). Only the builds for our own phones do.
        buildConfigField("boolean", "LOCAL_DUAS", "false")
    }
    buildFeatures {
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    signingConfigs {
        // Empty until the environment holds the key; the check on preReleaseBuild below names what is missing.
        create("release") {
            releaseKeystore.orNull?.let { storeFile = file(it) }
            storePassword = releaseKeystorePassword.orNull
            keyPassword = releaseKeystorePassword.orNull
            keyAlias = releaseKeyAlias.orNull
        }
    }
    buildTypes {
        getByName("debug") {
            buildConfigField("boolean", "TEST_BUILD", "true")
            buildConfigField("boolean", "LOCAL_DUAS", "true")
        }
        // The shrunk build that readers get, on GitHub and on Play. Signed with our release key, which the build gets
        // from the environment (fnox, Code/Secrets/app_signing.toml) through Code/CI_CD/Steps/release_apk.sh.
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // The same shrunk build signed with the debug key, only to install it on a phone or emulator and see that
        // shrinking broke nothing. Never given to anyone: `assembleReleaseCheck`.
        create("releaseCheck") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
            // A test build like the debug one: it is for trying on a phone.
            buildConfigField("boolean", "TEST_BUILD", "true")
            buildConfigField("boolean", "LOCAL_DUAS", "true")
        }
    }
    // Robolectric needs the app's merged resources and manifest for the widget board pictures.
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}

// The duas file (Project_Manag/Docs/Dua/plan.md) is copied from the held assets into the debug and releaseCheck builds only. The list of duas is not cleared by its provider yet, so a
// release build has neither the file nor the flag until Project_Manag/Live_Working/open_Issues.md ("Duas need the providers' yes") is closed. Make the file with
// Quran_Resources, Code/Duas/fetch_quran_com.py and import_duas.py.
abstract class CopyLocalDuas : DefaultTask() {
    // Optional on purpose: a missing file is reported by the action below with what to run, not with Gradle's general message.
    @get:InputFiles
    @get:Optional
    abstract val source: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun copy() {
        val file = source.singleFile
        check(file.isFile) { "The debug and releaseCheck builds carry the duas file, but $file is missing: run fetch_quran_com.py and import_duas.py in Code/Duas of Quran_Resources first" }
        file.copyTo(outputDir.get().file("duas.json").asFile, overwrite = true)
    }
}

val duasFile = providers.gradleProperty("quran.assets.dir")
    .orElse(rootDir.parentFile.resolve("02_Quran_Resources").path)
    .map { file("$it/Duas/duas.json") }
val copyLocalDuas = tasks.register<CopyLocalDuas>("copyLocalDuas") {
    source.from(duasFile)
    outputDir.set(layout.buildDirectory.dir("generated/localDuas/assets"))
}
// What the launcher and the settings of the phone show of us, in every language of the word files. Project_Manag/Docs/Languages/linker_Languages.md
val generatePhoneLabels = tasks.register<GeneratePhoneLabels>("generatePhoneLabels") {
    wordsDir.set(rootProject.layout.projectDirectory.dir("shared/src/commonMain/words"))
    outputDir.set(layout.buildDirectory.dir("generated/phoneLabels/res"))
}
androidComponents {
    onVariants { variant ->
        variant.sources.res?.addGeneratedSourceDirectory(generatePhoneLabels, GeneratePhoneLabels::outputDir)
        if (variant.buildType in setOf("debug", "releaseCheck")) variant.sources.assets?.addGeneratedSourceDirectory(copyLocalDuas, CopyLocalDuas::outputDir)
    }
}

val releaseFontBase = providers.gradleProperty("quran.assets.fontBaseUrl")
tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    // Local copies of the providers: a task action that reads the build script's own values or calls its file()
    // cannot be stored in the configuration cache, and the release build fails on that before it starts.
    val keystore = releaseKeystore
    val password = releaseKeystorePassword
    val alias = releaseKeyAlias
    val fontBase = releaseFontBase
    doFirst {
        val missing = listOf(keystore, password, alias).zip(listOf("TATMAIN_KEYSTORE_FILE", "TATMAIN_KEYSTORE_PASSWORD", "TATMAIN_KEY_ALIAS"))
            .filter { (value, _) -> value.orNull.isNullOrBlank() }.map { it.second }
        check(missing.isEmpty()) { "A release build is signed with our release key, but $missing is not set. Build it with Code/CI_CD/Steps/release_apk.sh (Project_Manag/Docs/Release/build_A_Release.md)." }
        check(File(keystore.get()).isFile) { "TATMAIN_KEYSTORE_FILE names no file: ${keystore.get()}" }
        val base = fontBase.orNull
        check(!base.isNullOrBlank()) { "A production release requires -Pquran.assets.fontBaseUrl with our own HTTPS asset service. Local Caddy defaults are for debug/releaseCheck only." }
        val uri = URI(base)
        check(uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.host !in setOf("localhost", "127.0.0.1", "::1", "[::1]")) {
            "A production release needs our deployed HTTPS font service, not a loopback simulation: $base"
        }
    }
}

// The widget board pictures (src/testDebug WidgetBoardPictures): widget_pictures.py passes the folder, themes, text sizes and parts as Gradle properties,
// and they reach the test JVM as system properties. When pictures are asked for, the task always runs, so a picture is never skipped as up to date.
val widgetBoardProperties = listOf("widgetBoard.out", "widgetBoard.themes", "widgetBoard.scales", "widgetBoard.parts")
// Robolectric would download Android itself (220 MB) from inside the test JVM; tests never go online, so Gradle fetches it like any library
// and Robolectric runs offline from that folder. A wrong pair of versions fails at once, naming the jar it looked for.
val robolectricSdk: Configuration = configurations.create("robolectricSdk") { isCanBeConsumed = false; isTransitive = false }
dependencies { robolectricSdk(libs.robolectric.android.all) }
tasks.withType<Test>().configureEach {
    val sdkJars: FileCollection = robolectricSdk
    inputs.files(sdkJars).withPropertyName("robolectricSdk")
    systemProperty("robolectric.offline", "true")
    jvmArgumentProviders.add(CommandLineArgumentProvider { listOf("-Drobolectric.dependency.dir=${sdkJars.singleFile.parentFile}") })
    widgetBoardProperties.forEach { name -> providers.gradleProperty(name).orNull?.let { systemProperty(name, it) } }
    if (providers.gradleProperty("widgetBoard.out").isPresent) outputs.upToDateWhen { false }
    // Robolectric draws through Android's hardware renderer, which alone clips the widget's rounded corners.
    systemProperty("robolectric.pixelCopyRenderMode", "hardware")
}
