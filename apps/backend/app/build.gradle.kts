plugins {
    java
    checkstyle
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spotless)
}

if (providers.gradleProperty("nativeImage").isPresent) {
    apply(plugin = libs.plugins.graalvm.native.get().pluginId)
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(libs.versions.java.get()))
    }
}

dependencies {
    implementation(project(":core"))
    implementation(platform(libs.spring.boot.dependencies))
    implementation(libs.postgresql)
    implementation(libs.spring.boot.starter.data.jpa)
    implementation(libs.spring.boot.starter.mail)
    implementation(libs.spring.boot.starter.security)
    implementation(libs.spring.boot.starter.validation)
    implementation(libs.spring.boot.starter.webmvc)
    runtimeOnly(libs.bouncycastle.provider)

    testImplementation(testFixtures(project(":core")))
    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.spring.boot.starter.webmvc.test)
    testImplementation(libs.spring.tx)
    testImplementation(libs.testcontainers.postgresql)
    testImplementation(libs.flyway.core)
    testRuntimeOnly(libs.flyway.database.postgresql)
    testImplementation(libs.archunit)
    testImplementation(libs.checkstyle)
    testRuntimeOnly(libs.junit.platform.launcher)
}

spotless {
    java {
        targetExclude("src/main/java/com/emm/mygame/backend/account/mail/infrastructure/catalog/MailMessages.java")
        googleJavaFormat(libs.versions.googleJavaFormat.get())
    }
}

checkstyle {
    toolVersion = libs.versions.checkstyle.get()
}

tasks.bootJar {
    archiveFileName.set("myGame-backend.jar")
}

tasks.test {
    environment = environment - setOf("SMTP_URL", "MAIL_FROM", "WEB_URL", "AI_SERVICE_URL", "AI_SERVICE_TOKEN")
    useJUnitPlatform()
    maxHeapSize = "768m"
    jvmArgs("-XX:+ExitOnOutOfMemoryError")
    systemProperty("org.apache.juli.logging.UserDataHelper.CONFIG", "INFO_ALL")
    inputs.file(rootProject.file("config/checkstyle/checkstyle.xml"))
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
