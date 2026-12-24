plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(projects.shared)

    implementation(compose.desktop.currentOs)
    // Provides the Swing dispatcher that Compose Desktop needs for Dispatchers.Main
    implementation(libs.kotlinx.coroutines.swing)
    // Decodes the mp3 recitations on the desktop (the phones use their own players)
    implementation(libs.jlayer)
    // The offscreen tool provides the view model owner that a window would normally provide, and drives
    // the app with the Compose test library (find by text, tap, type, scroll, capture), no window needed.
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.compose.ui.test)
    // The scripted network of the offscreen download pictures writes the files the way the app does.
    implementation(libs.okio)
    // The local hosting probe closes its own client; the app and its production transport policy stay unchanged.
    implementation(libs.ktor.client.core)
}

// The offscreen driver and the typography comparison install from the same verified local files.
val previewAssets = providers.gradleProperty("quran.assets.dir").orElse(rootDir.parentFile.resolve("02_Quran_Resources").path)
val previewCopies = providers.gradleProperty("quran.providerCopies.dir").orElse(rootDir.parentFile.resolve("04_Quran_Provider_Copies").path)

// Runs the app with no window and no real input and takes pictures (see offscreen/Offscreen.kt). Used through
// .agents/skills/app-skills/Code/Preview/offscreen.py, which passes the script file with --args.
tasks.register<JavaExec>("offscreen") {
    group = "verification"
    description = "Runs the app offscreen: tap, type, scroll and take pictures, with no window"
    mainClass.set("com.example.quran.offscreen.OffscreenKt")
    classpath = sourceSets["main"].runtimeClasspath
    maxHeapSize = "512m"
    systemProperty("java.awt.headless", "true")
    systemProperty("quran.aladhan.samples", rootDir.resolve("Scratch/Audit/Adhan_AlAdhan").path)
    // The scripted network of the download pictures serves our own copy of the files, and reads the catalog the build ships.
    val assetsDir = previewAssets.get()
    systemProperty("quran.assets.dir", assetsDir)
    systemProperty("quran.providerCopies.dir", previewCopies.get())
    systemProperty("quran.catalog", File(assetsDir, "Code/download_catalog.txt").path)
    systemProperty("quran.translations.list", File(assetsDir, "Code/Translations/app_list.txt").path)
    systemProperty("quran.recitation.catalog", File(assetsDir, "Code/download_catalog_recitations.txt").path)
    systemProperty("quran.font.catalog", File(assetsDir, "Code/Fonts/catalog.txt").path)
    providers.gradleProperty("quran.preview.fontTrustStore").orNull?.let { trust ->
        // Only this headless JVM trusts the disposable local asset-service certificate. No OS/JDK trust store is changed.
        systemProperty("javax.net.ssl.trustStore", trust)
        systemProperty("javax.net.ssl.trustStoreType", "PKCS12")
        systemProperty("javax.net.ssl.trustStorePassword", "local-preview")
    }
}

compose.desktop {
    application {
        mainClass = "com.example.quran.MainKt"
    }
}

// Only the comparison needs Unstyled's button and switch. The app supplies its own on Foundation.
val comparison = sourceSets.create("comparison")
configurations[comparison.implementationConfigurationName].extendsFrom(configurations["implementation"])
dependencies {
    val scope = comparison.implementationConfigurationName
    add(scope, sourceSets["main"].output)
    add(scope, libs.unstyled.tabs)
    listOf("toggle-switch", "button").forEach { control ->
        add(scope, "com.composables:composeunstyled-$control:${libs.versions.compose.unstyled.get()}")
    }
}

tasks.register<JavaExec>("compareControls") {
    group = "application"
    description = "Compare Tatmain and Compose Unstyled in an interactive desktop window"
    classpath = comparison.runtimeClasspath
    mainClass.set("com.example.quran.comparison.ComparisonKt")
    systemProperty("quran.assets.dir", previewAssets.get())
    systemProperty("quran.providerCopies.dir", previewCopies.get())
}

tasks.register<JavaExec>("renderTextSizes") {
    group = "verification"
    description = "Compare the current text sizes and the ruler with the same verified reading preview"
    classpath = comparison.runtimeClasspath
    mainClass.set("com.example.quran.comparison.RenderSizesKt")
    systemProperty("quran.assets.dir", previewAssets.get())
    systemProperty("quran.providerCopies.dir", previewCopies.get())
    systemProperty("java.awt.headless", "true")
    maxHeapSize = "512m"
    args(rootDir.resolve("Scratch/Screenshots/Compose_Unstyled").absolutePath)
}

tasks.register<JavaExec>("renderControls") {
    group = "verification"
    description = "Render both versions and exercise their controls without opening a window"
    classpath = comparison.runtimeClasspath
    mainClass.set("com.example.quran.comparison.RenderKt")
    systemProperty("java.awt.headless", "true")
    maxHeapSize = "512m"
    args(rootDir.resolve("Scratch/Screenshots/Compose_Unstyled").absolutePath)
}

// Reusable attribution metadata only. Original assets and a device's installed translation list are never exported.
tasks.register<JavaExec>("exportCredits") {
    group = "documentation"
    description = "Export the shared provider/asset credit inventory, without UI or network"
    mainClass.set("com.example.quran.credits.ExportCreditsKt")
    classpath = sourceSets["main"].runtimeClasspath
    maxHeapSize = "256m"
    val output = providers.gradleProperty("quran.credits.output")
    doFirst {
        check(output.isPresent) { "Credit export needs -Pquran.credits.output=/path/to/credits.json; use Code/Development/Credits/export_inventory.py" }
        args(output.get())
    }
}

// Development-only, synthetic loopback HTTP. It uses the real common fetcher without opening UI or relaxing PackFile's HTTPS rule.
tasks.register<JavaExec>("assetTransferProbe") {
    group = "verification"
    description = "Inspect an interrupted/resumed synthetic transfer from the local asset server"
    mainClass.set("com.example.quran.transfer.TransferProbeKt")
    classpath = sourceSets["main"].runtimeClasspath
    maxHeapSize = "256m"
    args(providers.gradleProperty("quran.probe.url").get(), providers.gradleProperty("quran.probe.bytes").get(),
        providers.gradleProperty("quran.probe.sha256").get(), providers.gradleProperty("quran.probe.output").get())
}

// Production catalogue profiling stays in the development JVM; it never enters an Android/iOS binary.
tasks.register<JavaExec>("profileRecitationCatalogue") {
    group = "verification"
    description = "Measure catalogue parsing and empty-install download registration without UI or network"
    mainClass.set("com.example.quran.downloads.CatalogueProfileKt")
    classpath = sourceSets["main"].runtimeClasspath
    maxHeapSize = "512m"
    args(providers.gradleProperty("quran.downloadProfile.metadata").get(), providers.gradleProperty("quran.downloadProfile.output").get(),
        providers.gradleProperty("quran.downloadProfile.samples").get())
}
