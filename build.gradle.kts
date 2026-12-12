import groovy.json.JsonSlurper
import org.gradle.jvm.toolchain.JavaLanguageVersion
import java.io.File
import java.net.URI
import java.security.MessageDigest

plugins {
    java
    application
}

group = "dev.tenacity"
version = "5.1"

repositories {
    mavenCentral()

    maven {
        name = "MinecraftLibraries"
        url = uri("https://libraries.minecraft.net/")
        content {
            includeGroup("com.mojang")
            includeGroup("com.paulscode")
            includeGroup("net.java.jinput")
            includeGroup("net.java.jutils")
            includeGroup("oshi-project")
            includeGroup("org.lwjgl.lwjgl")
            includeGroup("tv.twitch")
        }
    }

    maven {
        name = "ViaVersion"
        url = uri("https://repo.viaversion.com/")
        content {
            includeGroup("com.viaversion")
        }
    }

    maven {
        name = "JitPack"
        url = uri("https://jitpack.io")
        content {
            includeGroupByRegex("com\\.github\\..*")
        }
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(8))
    }
}

application {
    mainClass.set("Start")
}

dependencies {
    implementation("org.lwjgl.lwjgl:lwjgl:2.9.4-nightly-20150209")
    implementation("org.lwjgl.lwjgl:lwjgl_util:2.9.4-nightly-20150209")
    runtimeOnly("net.java.jinput:jinput:2.0.5")
    implementation("net.java.jutils:jutils:1.0.0")
    implementation("com.mojang:authlib:1.5.21")
    implementation("com.paulscode:codecjorbis:20101023")
    implementation("com.paulscode:codecwav:20101023")
    implementation("com.paulscode:libraryjavasound:20101123")
    implementation("com.paulscode:librarylwjglopenal:20100824")
    implementation("com.paulscode:soundsystem:20120107")
    implementation("oshi-project:oshi-core:1.1")
    implementation("net.sf.jopt-simple:jopt-simple:5.0.4")
    implementation("io.netty:netty-all:4.1.67.Final")

    implementation("com.google.guava:guava:30.1.1-jre")
    implementation("com.google.guava:failureaccess:1.0.1")
    implementation("com.google.code.gson:gson:2.9.0")
    implementation("org.apache.logging.log4j:log4j-api:2.18.0")
    implementation("org.apache.logging.log4j:log4j-core:2.18.0")
    implementation("commons-codec:commons-codec:1.15")
    implementation("commons-io:commons-io:2.11.0")
    implementation("org.apache.commons:commons-lang3:3.12.0")
    implementation("org.apache.commons:commons-compress:1.21")
    implementation("commons-logging:commons-logging:1.2")
    implementation("org.apache.httpcomponents:httpclient:4.5.13")
    implementation("org.apache.httpcomponents:httpcore:4.4.14")
    implementation("org.apache.httpcomponents.client5:httpclient5:5.0.3")
    implementation("org.apache.httpcomponents.client5:httpclient5-cache:5.0.3")
    implementation("org.apache.httpcomponents.core5:httpcore5:5.0.2")
    implementation("com.fasterxml.jackson.core:jackson-databind:2.11.2")
    implementation("com.fasterxml.jackson.core:jackson-core:2.11.2")
    implementation("com.fasterxml.jackson.core:jackson-annotations:2.11.2")
    implementation("com.fasterxml.jackson.dataformat:jackson-dataformat-xml:2.13.3")
    implementation("org.yaml:snakeyaml:1.32")
    implementation("com.neovisionaries:nv-i18n:1.27")
    implementation("org.slf4j:slf4j-api:1.7.30")
    runtimeOnly("org.slf4j:slf4j-nop:2.0.1")

    implementation("org.java-websocket:Java-WebSocket:1.5.3")
    implementation("me.xdrop:fuzzywuzzy:1.4.0")
    implementation("se.michaelthelin.spotify:spotify-web-api-java:6.5.4")
    implementation("com.github.JnCrMx:discord-game-sdk4j:0.5.4")
    implementation("com.viaversion:viaversion:4.4.2")
    implementation("com.viaversion:viabackwards:4.4.2")
    implementation("com.viaversion:viarewind-core:2.0.3-SNAPSHOT")

    compileOnly("org.projectlombok:lombok:1.18.24")
    annotationProcessor("org.projectlombok:lombok:1.18.24")

    compileOnly(files("libs/IntentGuard-Annotations-1.0.jar"))
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.processResources {
    from("assets") {
        into("assets")
    }
}

val nativesPlatform = providers.gradleProperty("targetOs").getOrElse(
    when {
        System.getProperty("os.name").lowercase().contains("win") -> "windows"
        System.getProperty("os.name").lowercase().contains("mac") -> "osx"
        else -> "linux"
    }
)

val natives = configurations.create("natives") {
    isCanBeConsumed = false
    isCanBeResolved = true
}

dependencies {
    natives("org.lwjgl.lwjgl:lwjgl-platform:2.9.4-nightly-20150209:natives-$nativesPlatform")
    natives("net.java.jinput:jinput-platform:2.0.5:natives-$nativesPlatform")
}

val nativesDir = layout.buildDirectory.dir("natives")

val extractNatives = tasks.register<Sync>("extractNatives") {
    from(natives.elements.map { elements -> elements.map { zipTree(it.asFile) } })
    into(nativesDir)
}

val mcVersion = "1.8.9"
val mcAssetsDir = gradle.gradleUserHomeDir.resolve("caches/tenacity-mc-assets/$mcVersion/assets")

fun download(url: String, file: File) {
    file.parentFile.mkdirs()
    file.writeBytes(URI(url).toURL().readBytes())
}

fun sha1(file: File): String =
    MessageDigest.getInstance("SHA-1").digest(file.readBytes())
        .joinToString("") { "%02x".format(it.toInt() and 0xff) }

val downloadMcAssets = tasks.register("downloadMcAssets") {
    group = "minecraft"
    description = "下载 Minecraft $mcVersion 运行时资源到 $mcAssetsDir"
    outputs.dir(mcAssetsDir)
    doLast {
        @Suppress("UNCHECKED_CAST")
        val versions = JsonSlurper().parse(URI("https://launchermeta.mojang.com/mc/game/version_manifest.json").toURL()) as Map<String, Any?>
        @Suppress("UNCHECKED_CAST")
        val versionUrl = (versions["versions"] as List<Map<String, Any?>>).first { it["id"] == mcVersion }["url"] as String
        @Suppress("UNCHECKED_CAST")
        val index = (JsonSlurper().parse(URI(versionUrl).toURL()) as Map<String, Any?>)["assetIndex"] as Map<String, Any?>
        val indexFile = File(mcAssetsDir, "indexes/${index["id"]}.json")
        if (!indexFile.exists()) download(index["url"] as String, indexFile)

        @Suppress("UNCHECKED_CAST")
        val objects = (JsonSlurper().parse(indexFile) as Map<String, Any?>)["objects"] as Map<String, Map<String, Any?>>
        val hashes = objects.values.map { it["hash"] as String }.toSet()
        logger.lifecycle("Minecraft $mcVersion: ${hashes.size} assets")
        hashes.parallelStream().forEach { hash ->
            val file = File(mcAssetsDir, "objects/${hash.take(2)}/$hash")
            if (file.exists()) return@forEach
            download("https://resources.download.minecraft.net/${hash.take(2)}/$hash", file)
            if (sha1(file) != hash) {
                file.delete()
                error("SHA-1 mismatch: $file")
            }
        }
    }
}

tasks.jar {
    archiveBaseName.set("Tenacity")
    manifest {
        attributes(mapOf("Main-Class" to "Start"))
    }
}

fun JavaExec.minecraftRuntime() {
    mainClass.set("Start")
    classpath = sourceSets.main.get().runtimeClasspath
    workingDir = projectDir
    dependsOn(extractNatives, downloadMcAssets)
    jvmArgs(
        "-Djava.library.path=${nativesDir.get().asFile.absolutePath}",
        "-Dtenacity.assetsDir=${mcAssetsDir.absolutePath}"
    )
}

tasks.named<JavaExec>("run") { minecraftRuntime() }

tasks.register<JavaExec>("runClient") {
    group = "minecraft"
    description = "启动 Minecraft 客户端"
    minecraftRuntime()
}
