plugins {
    id("atlas.java-service")
    id("org.springframework.boot")
}

tasks.named<Jar>("jar") {
    enabled = false
}
