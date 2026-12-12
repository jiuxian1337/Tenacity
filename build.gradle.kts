import groovy.json.JsonSlurper
import org.gradle.api.logging.Logger
import org.gradle.jvm.toolchain.JavaLanguageVersion
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.security.MessageDigest
import java.util.Collections
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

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
    implementation("com.viaversion:viarewind-core:2.0.3")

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

val nativesPlatform: String = providers.gradleProperty("targetOs").getOrElse(
    when {
        System.getProperty("os.name").lowercase().contains("win") -> "windows"
        System.getProperty("os.name").lowercase().contains("mac") -> "osx"
        else -> "linux"
    }
)

val natives: Configuration = configurations.create("natives") {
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

val mcVersion: String = providers.gradleProperty("mcVersion").getOrElse("1.8.9")
val mcAssetsCacheRoot: File = providers.gradleProperty("mcAssetsCache")
    .map { project.file(it) }
    .getOrElse(project.gradle.gradleUserHomeDir.resolve("caches/tenacity-mc-assets"))
val mcAssetsVersionDir: File = mcAssetsCacheRoot.resolve(mcVersion)
val mcAssetsDir: File = mcAssetsVersionDir.resolve("assets")

val downloadMcAssets = tasks.register("downloadMcAssets") {
    group = "minecraft"
    description = "下载 Minecraft $mcVersion 运行时资源到本地缓存"
    inputs.property("mcVersion", mcVersion)
    outputs.dir(mcAssetsVersionDir)
    doLast {
        downloadMinecraftAssets(mcVersion, mcAssetsVersionDir, logger)
    }
}

tasks.jar {
    archiveBaseName.set("Tenacity")
    manifest {
        attributes(mapOf("Main-Class" to "Start"))
    }
}

tasks.named<JavaExec>("run") {
    dependsOn(extractNatives, downloadMcAssets)
    workingDir = projectDir
    jvmArgs(
        "-Djava.library.path=${nativesDir.get().asFile.absolutePath}",
        "-Dtenacity.assetsDir=${mcAssetsDir.absolutePath}"
    )
}

@Suppress("UNCHECKED_CAST")
fun parseJson(text: String): Map<String, Any?> = JsonSlurper().parseText(text) as Map<String, Any?>

fun sha1Of(file: File): String {
    val digest = MessageDigest.getInstance("SHA-1")
    file.inputStream().use { input ->
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            digest.update(buffer, 0, read)
        }
    }
    return digest.digest().joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
}

fun httpGetText(url: String, retries: Int = 3): String {
    var lastError: Exception? = null
    for (attempt in 1..retries) {
        try {
            val connection = (URI(url).toURL().openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 120_000
                instanceFollowRedirects = true
            }
            try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    throw IOException("HTTP ${connection.responseCode}")
                }
                return connection.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
            } finally {
                connection.disconnect()
            }
        } catch (e: Exception) {
            lastError = e
            Thread.sleep(500L * attempt)
        }
    }
    throw IOException("GET $url", lastError)
}

fun httpDownload(
    url: String,
    target: File,
    expectedSha1: String?,
    expectedSize: Long?,
    log: Logger,
    retries: Int = 3
) {
    target.parentFile?.mkdirs()
    val temp = File(target.parentFile, target.name + ".part")
    var lastError: Exception? = null
    for (attempt in 1..retries) {
        try {
            val connection = (URI(url).toURL().openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 300_000
                instanceFollowRedirects = true
            }
            try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    throw IOException("HTTP ${connection.responseCode}")
                }
                connection.inputStream.use { input ->
                    temp.outputStream().use { output -> input.copyTo(output) }
                }
            } finally {
                connection.disconnect()
            }
            if (expectedSize != null && temp.length() != expectedSize) {
                throw IOException("size ${temp.length()} != $expectedSize")
            }
            if (expectedSha1 != null && sha1Of(temp) != expectedSha1) {
                throw IOException("sha1 mismatch")
            }
            if (target.isFile) target.delete()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            return
        } catch (e: Exception) {
            lastError = e
            temp.delete()
            if (attempt < retries) {
                log.info("retry $attempt/$retries: $url (${e.message})")
                Thread.sleep(500L * attempt)
            }
        }
    }
    throw IOException("download failed: $url", lastError)
}

fun downloadMinecraftAssets(version: String, outputRoot: File, log: Logger) {
    log.lifecycle("fetch version manifest")
    val manifest = parseJson(httpGetText("https://launchermeta.mojang.com/mc/game/version_manifest.json"))
    @Suppress("UNCHECKED_CAST")
    val versions = manifest["versions"] as? List<Map<String, Any?>>
        ?: throw GradleException("bad version manifest")
    val versionUrl = versions.firstOrNull { it["id"] == version }?.get("url") as? String
        ?: throw GradleException("unknown Minecraft version $version")

    log.lifecycle("fetch version info $version")
    val versionJson = parseJson(httpGetText(versionUrl))
    @Suppress("UNCHECKED_CAST")
    val assetIndex = versionJson["assetIndex"] as? Map<String, Any?>
        ?: throw GradleException("no assetIndex for $version")
    val indexId = assetIndex["id"] as String
    val indexUrl = assetIndex["url"] as String
    val indexSha1 = assetIndex["sha1"] as String
    val indexSize = (assetIndex["size"] as Number).toLong()

    val assetsRoot = File(outputRoot, "assets")
    val indexFile = File(assetsRoot, "indexes/$indexId.json")
    if (indexFile.isFile && sha1Of(indexFile) == indexSha1) {
        log.lifecycle("asset index cached: $indexFile")
    } else {
        log.lifecycle("download asset index $indexId")
        httpDownload(indexUrl, indexFile, indexSha1, indexSize, log)
    }

    @Suppress("UNCHECKED_CAST")
    val objects = parseJson(indexFile.readText())["objects"] as? Map<String, Any?>
        ?: throw GradleException("bad asset index")
    val uniqueObjects = LinkedHashMap<String, Long>()
    for (value in objects.values) {
        @Suppress("UNCHECKED_CAST")
        val entry = value as? Map<String, Any?> ?: continue
        val hash = entry["hash"] as? String ?: continue
        uniqueObjects[hash] = (entry["size"] as Number).toLong()
    }

    val objectsRoot = File(assetsRoot, "objects")
    val total = uniqueObjects.size
    log.lifecycle("assets for Minecraft $version: $total objects")

    val pool = Executors.newFixedThreadPool(8)
    val failures = Collections.synchronizedList(mutableListOf<String>())
    val completed = AtomicInteger()
    for ((hash, size) in uniqueObjects) {
        pool.execute {
            val target = File(objectsRoot, "${hash.substring(0, 2)}/$hash")
            try {
                if (!(target.isFile && target.length() == size)) {
                    httpDownload(
                        "https://resources.download.minecraft.net/${hash.substring(0, 2)}/$hash",
                        target, hash, size, log
                    )
                }
            } catch (e: Exception) {
                failures.add("$hash (${size}B): ${e.message}")
            }
            val done = completed.incrementAndGet()
            if (done % 100 == 0 || done == total) {
                log.lifecycle("  objects $done/$total")
            }
        }
    }
    pool.shutdown()
    if (!pool.awaitTermination(30, TimeUnit.MINUTES)) {
        pool.shutdownNow()
        throw GradleException("assets download timeout")
    }
    if (failures.isNotEmpty()) {
        throw GradleException(
            "${failures.size} asset objects failed:\n" + failures.take(10).joinToString("\n")
        )
    }
    log.lifecycle("assets ready: $assetsRoot")
}
