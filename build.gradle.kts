plugins {
    kotlin("jvm") version "2.5.0"
    application
    id("dev.monosoul.jooq-docker") version "9.0.14"
}

repositories {
    mavenCentral()
}

val ktorVersion = "3.6.3"

dependencies {
    implementation("io.ktor:ktor-server-netty:$ktorVersion")
    implementation("ch.qos.logback:logback-classic:1.6.10")
    implementation("com.zaxxer:HikariCP:7.1.0")
    runtimeOnly("org.postgresql:postgresql:42.7.15")
    implementation("org.flywaydb:flyway-core:13.15.0")
    runtimeOnly("org.flywaydb:flyway-database-postgresql:13.15.0")

    implementation("org.jooq:jooq:3.21.10")
    jooqCodegen("org.postgresql:postgresql:42.7.15")

    testImplementation(kotlin("test"))
    testImplementation("io.ktor:ktor-server-test-host:$ktorVersion")
    testImplementation("org.testcontainers:testcontainers-postgresql:2.0.5")
}

kotlin {
    jvmToolchain(21)
}

application {
    mainClass = "seatlock.ApplicationKt"
}

// Generates jOOQ classes from the migrations, applied to a throwaway PostgreSQL container.
jooq {
    withContainer {
        image {
            name = "postgres:16"
        }
    }
}

tasks {
    generateJooqClasses {
        basePackageName.set("seatlock.db")
        migrationLocations.setFromFilesystem("src/main/resources/db/migration")
    }
}

tasks.test {
    useJUnitPlatform()
}
