import org.gradle.api.artifacts.VersionCatalogsExtension

plugins {
    java
}

val catalog = extensions
    .getByType<VersionCatalogsExtension>()
    .named("libs")

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

dependencies {
    implementation(
        platform(
            catalog.findLibrary("spring-boot-bom").get()
        )
    )

    testImplementation(
        catalog.findBundle("testing").get()
    )

    testRuntimeOnly(
        catalog.findLibrary("junit-platform-launcher").get()
    )
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"

    options.compilerArgs.add("-parameters")
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()

    testLogging {
        events("failed", "skipped")
    }
}
