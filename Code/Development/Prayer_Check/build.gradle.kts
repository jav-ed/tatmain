// Scratch JVM project that compiles the commonMain sources of the Adhan library (Repos/adhan-kotlin, MIT) and prints
// its times, so they can be compared with Aladhan's, and our own port of it (see Equivalence.kt). It is a check, not part of the app. See accuracy_Test.md in
// Project_Manag/Docs/Investigation/Libraries/Azan for how to run it.
plugins {
    kotlin("jvm") version "2.4.21"
    application
}
repositories { mavenCentral() }
dependencies { implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.8.0") }
kotlin {
    sourceSets.main {
        kotlin.srcDir(rootDir.resolve("../../../Repos/adhan-kotlin/adhan/src/commonMain/kotlin"))
        // Our own port of it (core/prayer) and the date type it uses, compiled beside the original so Equivalence.kt can compare the two.
        kotlin.srcDir(rootDir.resolve("../../../shared/src/commonMain/kotlin/com/example/quran/core/prayer"))
        kotlin.srcDir(rootDir.resolve("../../../shared/src/commonMain/kotlin/com/example/quran/core/time"))
    }
}
application { mainClass.set("EvalKt") }
