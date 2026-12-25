import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.nio.file.Files
import quran.build.ImportQuranAssets
import quran.build.GenerateReciterCatalogue
import quran.build.QuranAssetImports
import quran.build.testing.DownloadTestInputs
import quran.build.words.GenerateWords

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.sqldelight)
}

// The Quran assets are not in git. They live in a folder that the fetch scripts fill, and this task
// copies the ones the app uses into generated resources after proving each one against the tracked
// manifest. Details: Project_Manag/Docs/Architecture/asset_Import.md
val assetsDirectory = providers.gradleProperty("quran.assets.dir")
    .orElse(rootDir.parentFile.resolve("02_Quran_Resources").path)
// What other providers serve (recitations, the translations readers download, files held for study) is a working copy beside the repos, not part of the app.
// Only tests and the offscreen run read it. Project_Manag/Docs/Architecture/asset_Import.md
val providerCopiesDirectory = providers.gradleProperty("quran.providerCopies.dir")
    .orElse(rootDir.parentFile.resolve("04_Quran_Provider_Copies").path)
// The lists about the media (the records, the selections, the catalogues and the evidence) are tracked in the assets repo beside the files they describe,
// and the build reads them from there like the files. The reciter catalogue is the app's own and stays in this repo.
fun assetsList(relative: String) = layout.file(assetsDirectory.map { File(it, relative) })
fun assetsListDir(relative: String) = layout.dir(assetsDirectory.map { File(it, relative) })

val importQuranAssets = tasks.register<ImportQuranAssets>("importQuranAssets") {
    assetsDir.set(assetsDirectory)
    manifest.set(assetsList("Manifest/assets_manifest.json"))
    downloadCatalog.set(assetsList("Code/download_catalog.txt"))
    translationList.set(assetsList("Code/Translations/app_list.txt"))
    recitationCatalog.set(assetsList("Code/download_catalog_recitations.txt"))
    audioManifest.set(assetsList("Manifest/audio_manifest.json"))
    readingCatalog.set(assetsList("Code/download_catalog_reading.txt"))
    fontCatalog.set(assetsList("Code/Fonts/catalog.txt"))
    fontSelection.set(assetsList("Code/Fonts/selection.json"))
    adhanCatalog.set(assetsList("Code/Adhan/catalog.txt"))
    adhanSelection.set(assetsList("Code/Adhan/selection.json"))
    adhanEvidence.set(assetsListDir("Code/Adhan/Preparation/Reviews"))
    // Local development uses our Caddy simulation. A release needs the operator's own HTTPS publication origin.
    fontBaseUrl.set(providers.gradleProperty("quran.assets.fontBaseUrl").orElse("https://127.0.0.1:18470"))
    imports.putAll(QuranAssetImports.all)
    sourceFiles.from(QuranAssetImports.all.keys.map { File(assetsDirectory.get(), it) })
    outputDir.set(layout.buildDirectory.dir("generated/quranAssets"))
}

// One folder of resources for the app: what the importer makes from the Quran assets, and our own files that are tracked in git under src/commonMain/composeResources (the city
// list of the prayer times). A custom directory replaces the default one of its source set, so the default one is copied in beside the imported files.
val generateReciterCatalogue = tasks.register<GenerateReciterCatalogue>("generateReciterCatalogue") {
    heldAudio.set(assetsList("Manifest/audio_manifest.json"))
    selection.set(rootProject.layout.projectDirectory.file("Code/Development/Assets/Reciters/Catalogue/selection.json"))
    qudSelection.set(rootProject.layout.projectDirectory.file("Code/Development/Assets/Reciters/Qud/selection.json"))
    remoteEvidence.from(rootProject.fileTree("Code/Development/Assets/Reciters/Verified") { include("*.json") })
    kotlinDir.set(layout.buildDirectory.dir("generated/reciterCatalogue/kotlin"))
    resourcesDir.set(layout.buildDirectory.dir("generated/reciterCatalogue/resources"))
}

// The app's own words in every language, from the word files. Project_Manag/Docs/Languages/linker_Languages.md
val generateWords = tasks.register<GenerateWords>("generateWords") {
    wordsDir.set(layout.projectDirectory.dir("src/commonMain/words"))
    kotlinDir.set(layout.buildDirectory.dir("generated/words/kotlin"))
    resourcesDir.set(layout.buildDirectory.dir("generated/words/resources"))
    reportsDir.set(layout.buildDirectory.dir("reports/words"))
}

val appResources = tasks.register<Sync>("assembleAppResources") {
    from(importQuranAssets.map { it.outputDir })
    from(generateReciterCatalogue.map { it.resourcesDir })
    from(generateWords.map { it.resourcesDir })
    from(layout.projectDirectory.dir("src/commonMain/composeResources"))
    into(layout.buildDirectory.dir("generated/appResources"))
}

// Compose 1.12.1 copies Android assets without deleting removed inputs. Clear only that task's declared generated output before its full copy,
// so a font/translation removed from the import map cannot survive in a warm APK. Source and original asset folders are never touched.
tasks.matching { it.name == "copyAndroidMainComposeResourcesToAndroidAssets" }.configureEach {
    val expected = layout.buildDirectory.dir("generated/assets/$name")
    doFirst {
        val target = outputs.files.singleFile
        check(target.absoluteFile == expected.get().asFile.absoluteFile && !Files.isSymbolicLink(target.toPath())) {
            "Compose Android asset output changed: $target; inspect the plugin before cleaning a generated directory"
        }
        check(!target.exists() || target.deleteRecursively()) { "Cannot clear obsolete generated Compose assets from $target" }
    }
}

compose.resources {
    // The generated files are reached from code through this class, for example Res.readBytes("files/...").
    packageOfResClass = "com.example.quran.resources"
    customDirectory(
        sourceSetName = "commonMain",
        directoryProvider = appResources.map { layout.buildDirectory.dir("generated/appResources").get() }
    )
}

kotlin {
    // The Apple targets are declared although Linux cannot build them: a Mac builds them
    // when Xcode calls the embedAndSignAppleFrameworkForXcode task.
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            // iosApp imports this exact name in Swift ("import Shared")
            baseName = "Shared"
            isStatic = true
        }
    }

    // Desktop target: a development tool for fast UI work with Compose Hot Reload, not a product.
    // See Project_Manag/Docs/Decisions/desktop_Target.md
    jvm {
        val testCompilation = compilations.getByName("test")
        val completeTestTask = tasks.named<Test>("jvmTest")
        // Both groups share the existing compilation; selecting one never depends on the full jvmTest task.
        for ((suffix, ui) in listOf("Fast" to false, "Ui" to true)) {
            tasks.register<Test>("jvm${suffix}Test") {
                group = "verification"
                description = if (ui) "Headless Compose UI tests." else "Non-UI JVM tests, including local data and download fixtures."
                dependsOn(testCompilation.compileAllTaskName)
                // Preserve KMP's complete runtime setup, including associated main outputs on configuration-cache reuse.
                val original = completeTestTask.get()
                testClassesDirs = original.testClassesDirs
                classpath = original.classpath
                javaLauncher.set(original.javaLauncher)
                useJUnit {
                    val category = "com.example.quran.testing.UiTests"
                    if (ui) includeCategories(category) else excludeCategories(category)
                }
            }
        }
        tasks.named("jvmUiTest") { mustRunAfter("jvmFastTest") }
        // This local HTTPS probe uses only the review process's temporary trust store.
        tasks.register<JavaExec>("brotliReview") {
            group = "verification"
            description = "Run Code/Development/Downloads/brotli_review.py to provide the local signed asset stage"
            dependsOn(testCompilation.compileTaskProvider)
            classpath = completeTestTask.get().classpath
            mainClass.set("com.example.quran.core.download.brotli.BrotliReviewKt")
            maxHeapSize = "256m"
            // Tooling and task discovery configure this task without running the HTTPS fixture.
            val review = listOf("port", "stage", "trust", "trustPassword").map { providers.gradleProperty("quran.review.$it") }
            doFirst {
                val (port, stage, trust, password) = review.map {
                    it.orNull ?: error("Start the local HTTPS fixture with uv run Code/Development/Downloads/brotli_review.py")
                }
                args(port, stage)
                systemProperty("javax.net.ssl.trustStore", trust)
                systemProperty("javax.net.ssl.trustStorePassword", password)
            }
        }
    }

    // AGP 9 forbids the Android application plugin in this module, so the app lives in :androidApp
    // and this module is an Android library (the `android {}` block of the KMP library plugin). Its namespace
    // must differ from the app's.
    android {
        namespace = "com.example.quran.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        // Compose resources (fonts and the imported Quran files) are packaged as Android resources.
        androidResources {
            enable = true
        }

        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
    }

    sourceSets {
        commonMain { kotlin.srcDir(generateReciterCatalogue.map { it.kotlinDir }) }
        commonMain { kotlin.srcDir(generateWords.map { it.kotlinDir }) }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.unstyled.dialog)
            implementation(libs.unstyled.field)
            implementation(libs.unstyled.slider)
            implementation(libs.unstyled.tabs)
            implementation(libs.androidx.datastore.preferences.core)
            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.androidx.lifecycle.viewmodel.navigation3)
            implementation(libs.androidx.navigation3.ui)
            implementation(libs.kotlinx.coroutines.core)
            // The reader's own data (saved ayahs, notes, highlights, collections) lives in SQLite, see Project_Manag/Docs/Decisions/local_Database.md
            implementation(libs.sqldelight.runtime)
            implementation(libs.sqldelight.coroutines)
            implementation(libs.kotlinx.serialization.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.xmlutil.core)
            // The reader downloads from the provider's own address, see Project_Manag/Docs/Decisions/downloads.md. The common code only
            // knows our FileFetcher, the engines below are the part each platform brings.
            implementation(libs.ktor.client.core)
            // The files of a download are read and written with Okio, which the DataStore and Ktor already bring; named here because the code uses it directly.
            implementation(libs.okio)
        }
        iosMain.dependencies {
            implementation(libs.sqldelight.native.driver)
            implementation(libs.ktor.client.darwin)
        }
        // The Brotli stream and signature verifier use Java APIs shared by Android and desktop.
        for (target in listOf(androidMain.get(), jvmMain.get())) {
            target.kotlin.srcDir("src/androidJvmMain/kotlin")
            target.dependencies { implementation(libs.brotli.decoder) }
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            // Virtual time, so the sleep timer can be run through in a test without waiting.
            implementation(libs.kotlinx.coroutines.test)
        }
        // The database of the desktop tool and of the tests, see createJvmPersonalData.
        jvmMain.dependencies {
            implementation(libs.sqldelight.sqlite.driver)
            implementation(libs.ktor.client.okhttp)
        }
        // The flow tests run the whole app headless (no window), see AppFlowTest.
        jvmTest.dependencies {
            implementation(libs.compose.ui.test)
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutines.swing)
        }
    }
}

sqldelight {
    databases {
        create("PersonalDatabase") {
            packageName.set("com.example.quran.core.personal.db")
            // Every change of a table after the first release is a numbered migration file next to the .sq files, and the build checks
            // that the migrations lead to the same tables as the .sq files say. The snapshot of each released version is in databases/.
            // Until the first release the tables may still change, then the snapshot is made again: ./gradlew :shared:generateCommonMainPersonalDatabaseSchema
            schemaOutputDirectory.set(file("src/commonMain/sqldelight/databases"))
            verifyMigrations.set(true)
        }
    }
}

// Tests that read the real Quran files get the assets folder from here, never from a hard-coded path.
tasks.withType<Test>().configureEach {
    // Compose uses native memory as well as heap; keep test forks sequential and bounded.
    maxParallelForks = 1
    maxHeapSize = "512m"
    systemProperty("quran.assets.dir", assetsDirectory.get())
    inputs.dir(File(assetsDirectory.get(), "Timings/Adhan")).withPropertyName("adhanTimingFixtures")
    inputs.dir(File(assetsDirectory.get(), "Images/Adhan/Hosted/adhan/backgrounds"))
        .withPropertyName("adhanBackgroundFixtures").withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("quran.providerCopies.dir", providerCopiesDirectory.get())
    // ArabicFold/ArabicSearch also compare the unbundled simple script directly.
    inputs.files(QuranAssetImports.all.keys.map { File(assetsDirectory.get(), it) })
        .withPropertyName("directImportedAssets").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.files(File(providerCopiesDirectory.get(), "Text/Tanzil/quran-simple.txt"))
        .withPropertyName("directProviderCopies").withPathSensitivity(PathSensitivity.RELATIVE)
    val fontFixtures = providers.fileContents(assetsList("Code/Fonts/catalog.txt")).asText
        .zip(assetsDirectory) { text, root -> text.lineSequence().filter { it.isNotEmpty() }.map { File(root, it.split('|')[2]) }.toList() }
    inputs.files(fontFixtures).withPropertyName("optionalFontFixtureBytes").withPathSensitivity(PathSensitivity.RELATIVE)

    val downloadInputs = providers.of(DownloadTestInputs::class) {
        parameters.assetsDirectory.set(layout.dir(assetsDirectory.map(::File)))
        parameters.providerCopiesDirectory.set(layout.dir(providerCopiesDirectory.map(::File)))
        parameters.translations.set(assetsList("Code/download_catalog.txt"))
        parameters.recitations.set(assetsList("Code/download_catalog_recitations.txt"))
        // Only the non-UI catalogue tests inspect the sizes of the whole collection.
        parameters.inspectSizes.set(name != "jvmUiTest")
    }
    inputs.files(downloadInputs.map { it.contentFiles })
        .withPropertyName("downloadFixtureBytes").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.property("downloadFixtureSizes", downloadInputs.map { it.sizeInventory })
    inputs.files(
        File(assetsDirectory.get(), "Code/download_catalog.txt"),
        File(assetsDirectory.get(), "Code/Translations/app_list.txt"),
        File(assetsDirectory.get(), "Code/download_catalog_reading.txt"),
        File(assetsDirectory.get(), "Code/download_catalog_recitations.txt"),
        rootProject.file("androidApp/src/main/AndroidManifest.xml"),
        rootProject.file("androidApp/src/main/res/xml/backup_rules.xml"),
        rootProject.file("androidApp/src/main/res/xml/data_extraction_rules.xml"),
        file("src/commonMain/composeResources/files/places/cities.tsv"),
    ).withPropertyName("directRepositoryFixtures").withPathSensitivity(PathSensitivity.RELATIVE)
    // Privacy and icon-use assertions inspect source text, including comments that compilation may ignore.
    inputs.files(fileTree("src/commonMain/kotlin") { include("**/*.kt") })
        .withPropertyName("inspectedKotlinSources").withPathSensitivity(PathSensitivity.RELATIVE)
    // `-Pquran.icons.png=/some/file.png` makes LucideIconsTest write a contact sheet of all icons there, to look at them.
    providers.gradleProperty("quran.icons.png").orNull?.let {
        systemProperty("quran.icons.png", it)
        if (name != "jvmFastTest") outputs.file(it).withPropertyName("iconContactSheet")
    }
}
