plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.spring.boot)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":domain"))
    implementation(platform(libs.spring.boot.dependencies))
    implementation(libs.spring.boot)
    implementation(libs.spring.web)
    implementation(libs.jackson.databind)

    testImplementation(platform(libs.spring.boot.dependencies))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

springBoot {
    mainClass.set("com.emm.mygame.ai.AiApplicationKt")
}

tasks.bootJar {
    archiveFileName.set("myGame-ai.jar")
}

tasks.test {
    useJUnitPlatform()
    val datasets: File = rootProject.file("datasets")
    inputs.dir(datasets).withPropertyName("datasets").withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("mygame.ai.datasets", datasets.path)
}
