plugins {
    `kotlin-dsl`
}

group = "com.emm.mygame.ai.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}

gradlePlugin {
    plugins {
        register("structureChecks") {
            id = "mygame.ai.structure.checks"
            implementationClass = "com.emm.mygame.ai.buildlogic.StructureChecksConventionPlugin"
        }
    }
}
