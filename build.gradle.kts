plugins {
    java
    id("com.github.johnrengelman.shadow") version "8.1.1"
}

group = "com.gmail.badfalcon610"
version = "2.0"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.3-R0.1-SNAPSHOT")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

tasks {
    compileJava {
        options.encoding = "UTF-8"
    }

    processResources {
        filteringCharset = "UTF-8"
        filesMatching("plugin.yml") {
            expand(
                "version" to project.version
            )
        }
    }

    shadowJar {
        archiveClassifier.set("")
        archiveFileName.set("FrozenFight-${project.version}.jar")
    }

    build {
        dependsOn(shadowJar)
    }
}
