plugins {
    `java-library`
    checkstyle
    alias(libs.plugins.spotless)
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(libs.versions.java.get()))
    }
}

dependencies {
    implementation(platform(libs.spring.boot.dependencies))
    implementation(libs.spring.context)
    implementation(libs.spring.tx)
}

spotless {
    java {
        googleJavaFormat(libs.versions.googleJavaFormat.get())
    }
}

checkstyle {
    toolVersion = libs.versions.checkstyle.get()
}
