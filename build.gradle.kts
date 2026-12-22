@file:Suppress("AvoidDuplicateDependencies")

plugins {
    id("java-library")
    id("com.gradleup.shadow") version "9.6.1"
    id("xyz.jpenilla.run-paper") version "3.2.0"
}

val paperApiVersion = "26.4.1.build.+"
val placeholderApiVersion = "2.12.3"
val javaVersion = 25

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.extendedclip.com/releases/")
}

dependencies {
    // Server-provided dependencies
    compileOnly("io.papermc.paper:paper-api:$paperApiVersion")
    compileOnly("me.clip:placeholderapi:$placeholderApiVersion")

    // Bundled dependencies
    implementation("org.bstats:bstats-bukkit:3.2.1")
    implementation("dev.kwlew:kgui:1.0.0")

    // Testing
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("io.papermc.paper:paper-api:$paperApiVersion")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(javaVersion))
    }
}

tasks {
    withType<JavaCompile>().configureEach {
        options.release.set(javaVersion)
        options.encoding = "UTF-8"
    }

    jar {
        enabled = false
    }

    shadowJar {
        archiveClassifier.set("")

        relocate("org.bstats", "dev.kwlew.playtime.lib.bstats")
        relocate("dev.kwlew.kgui", "dev.kwlew.playtime.lib.kgui")
    }

    assemble {
        dependsOn(shadowJar)
    }

    test {
        useJUnitPlatform()
    }

    runServer {
        val paperVersion = providers.gradleProperty("paperVersion")
            .orElse("26.4.1")
            .get()

        minecraftVersion(paperVersion)

        runDirectory.set(
            layout.projectDirectory.dir("run/$paperVersion")
        )

        jvmArgs(
            "-Xms2G",
            "-Xmx2G",
            "-Dcom.mojang.eula.agree=true"
        )

        downloadPlugins {
            hangar("PlaceholderAPI", placeholderApiVersion)
        }
    }

    processResources {
        val props = mapOf(
            "version" to project.version.toString(),
            "description" to (project.description ?: "")
        )

        inputs.properties(props)
        filteringCharset = "UTF-8"

        filesMatching("plugin.yml") {
            expand(props)
        }
    }
}