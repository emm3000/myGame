package com.emm.mygame.buildlogic

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

internal fun Project.configureKotlinAndroid(commonExtension: CommonExtension) {
    commonExtension.compileSdk = COMPILE_SDK
    commonExtension.compileSdkMinor = COMPILE_SDK_MINOR
    commonExtension.defaultConfig.minSdk = MIN_SDK
    commonExtension.compileOptions.sourceCompatibility = JAVA_VERSION
    commonExtension.compileOptions.targetCompatibility = JAVA_VERSION
    commonExtension.lint.checkTestSources = false
    commonExtension.lint.warningsAsErrors = true
    commonExtension.lint.disable += setOf(
        "Typos",
        "AndroidGradlePluginVersion",
        "NewerVersionAvailable",
        "AppBundleLocaleChanges",
        "GradleDependency",
        "MissingApplicationIcon",
    )

    tasks.withType<KotlinJvmCompile>().configureEach {
        compilerOptions.jvmTarget.set(JVM_TARGET)
        compilerOptions.allWarningsAsErrors.set(true)
    }
}
