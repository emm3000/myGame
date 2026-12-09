plugins {
    id("mygame.android.compose")
    alias(libs.plugins.roborazzi)
}

android {
    testOptions.unitTests.isIncludeAndroidResources = true
}

roborazzi {
    outputDir.set(file("src/test/screenshots"))
}

tasks.withType<Test>().configureEach {
    val roborazziIntermediateDir: Provider<Directory> = layout.buildDirectory.dir("intermediates/roborazzi")
    doFirst("dropRoborazziCopiesOfDeletedGoldens") {
        roborazziIntermediateDir.get().asFile.deleteRecursively()
    }
}

dependencies {
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
