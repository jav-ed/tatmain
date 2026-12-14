plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

android {
    namespace = "com.javedab.motionlab"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    defaultConfig {
        applicationId = "com.javedab.motionlab"
        minSdk = 26
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
        ndk { abiFilters += "arm64-v8a" }
    }
    buildFeatures { compose = true }
    sourceSets["main"].assets.directories.add("build/art")
}

dependencies {
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.foundation)
    implementation("io.github.alexzhirkevich:compottie:2.3.3")
    implementation("app.rive:rive-android:11.17.2")
    implementation("com.google.android.filament:filament-utils-android:1.81.2")
    implementation("com.google.android.filament:gltfio-android:1.81.2")
    implementation("com.google.android.filament:filament-android:1.81.2")
}

// Never package a comparison whose artwork is missing after a clean.
val verifyMotionArt = tasks.register("verifyMotionArt") {
    val art = layout.buildDirectory.dir("art")
    doLast {
        for (name in listOf("canvas.json", "dawn.lottie", "dawn.riv", "journal.glb")) {
            val file = art.get().file(name).asFile
            check(file.isFile && file.length() > 0) {
                "Missing or empty scene $file. Run bash Code/Development/Design/MotionLab/generate.sh from the repository root."
            }
        }
    }
}
tasks.named("preBuild") { dependsOn(verifyMotionArt) }
