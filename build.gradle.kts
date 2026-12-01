plugins {
    java
    id("net.fabricmc.fabric-loom") version "1.18.2" apply false
    id("net.neoforged.moddev") version "2.0.148" apply false
}

val buildNumber = providers.gradleProperty("build_number").get()
val releaseChannel = providers.gradleProperty("release_channel").get()
val archiveBuildSuffix = if (releaseChannel == "release") "" else "-$buildNumber"
val minecraftVersion = providers.gradleProperty("minecraft_version").get()
val loaderArchiveBaseName = providers.gradleProperty("archives_base_name").get()
val loaders = listOf("fabric", "neoforge")

allprojects {
    apply(plugin = "java")
    group = rootProject.property("maven_group") as String
    version = rootProject.property("mod_version") as String

    repositories {
        mavenCentral()
        maven("https://maven.fabricmc.net/") {
            content { includeGroupByRegex("net\\.fabricmc(\\..*)?") }
        }
    }

    java {
        toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(25)
    }
}

subprojects {
    if (name in loaders) {
        sourceSets.main {
            java.srcDir(rootProject.file("common/src/main/java"))
            resources.srcDir(rootProject.file("common/src/main/resources"))
        }

        tasks.processResources {
            inputs.property("version", project.version.toString())
            filesMatching(listOf("fabric.mod.json", "META-INF/neoforge.mods.toml")) {
                expand("version" to project.version.toString())
            }
        }

        tasks.jar {
            val fileVersion = project.version.toString().substringBefore('+')
            archiveFileName.set("$loaderArchiveBaseName-$minecraftVersion-${project.name}-$releaseChannel-$fileVersion$archiveBuildSuffix.jar")
            from(rootProject.file("LICENSE"))
            from(rootProject.file("docs/PORT-NOTICE.txt"))
        }
    }
}

val copyLoaderJarsToResult = tasks.register<Sync>("copyLoaderJarsToResult") {
    group = "build"
    description = "Copies the Fabric and NeoForge jars into build/result."
    into(layout.buildDirectory.dir("result"))
    loaders.forEach { loader ->
        from(project(":$loader").tasks.named<Jar>("jar"))
    }
}

tasks.build {
    dependsOn(":common:test", copyLoaderJarsToResult)
}
