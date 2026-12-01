plugins {
    `kotlin-dsl`
}

dependencies {
    implementation(
        "org.springframework.boot:spring-boot-gradle-plugin:" +
                libs.versions.spring.boot.get()
    )
}
