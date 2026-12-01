plugins {
    id("atlas.spring-service")
}

dependencies {
    implementation(project(":libraries:atlas-common"))
    implementation(libs.spring.boot.starter.web)
    implementation(libs.spring.boot.starter.validation)

    testImplementation(libs.spring.boot.starter.test)
}
