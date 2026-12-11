import org.gradle.jvm.toolchain.JavaLanguageVersion

plugins {
    java
    application
}

group = "dev.tenacity"
version = "5.1"

// ---------------------------------------------------------------------------
// 仓库：所有依赖均来自远程 Maven 仓库（不再使用 libs/ 下的本地 jar）
// ---------------------------------------------------------------------------
repositories {
    mavenCentral()

    // Minecraft 1.8 时代 Mojang 官方库（LWJGL 2、authlib、paulscode 等）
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

    // ViaVersion / ViaBackwards / ViaRewind
    maven {
        name = "ViaVersion"
        url = uri("https://repo.viaversion.com/")
        content {
            includeGroup("com.viaversion")
        }
    }

    // discord-game-sdk4j 仅发布在 JitPack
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
        // 反编译的 Minecraft 1.8 源码依赖 JDK 8（Nashorn、com.sun.net 等）
        languageVersion.set(JavaLanguageVersion.of(8))
    }
}

application {
    mainClass.set("Start")
}

// ---------------------------------------------------------------------------
// 依赖
// ---------------------------------------------------------------------------
dependencies {
    // Minecraft 1.8 运行库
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

    // 基础库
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

    // Tenacity 功能依赖
    implementation("org.java-websocket:Java-WebSocket:1.5.3")
    implementation("me.xdrop:fuzzywuzzy:1.4.0")
    implementation("se.michaelthelin.spotify:spotify-web-api-java:6.5.4")
    implementation("com.github.JnCrMx:discord-game-sdk4j:0.5.4")
    implementation("com.viaversion:viaversion:4.4.2")
    implementation("com.viaversion:viabackwards:4.4.2")
    implementation("com.viaversion:viarewind-core:2.0.3")

    // Lombok（编译期注解处理）
    compileOnly("org.projectlombok:lombok:1.18.24")
    annotationProcessor("org.projectlombok:lombok:1.18.24")

    // 唯一保留的本地依赖：IntentGuard 注解没有公开的 Maven 坐标，仅编译期使用
    compileOnly(files("libs/IntentGuard-Annotations-1.0.jar"))
}

// ---------------------------------------------------------------------------
// 编译
// ---------------------------------------------------------------------------
tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

// ---------------------------------------------------------------------------
// 资源：游戏运行时通过 classpath 读取 assets/ 与 pack.png
// ---------------------------------------------------------------------------
tasks.processResources {
    from("assets") {
        into("assets")
    }
}

// ---------------------------------------------------------------------------
// 本地库（LWJGL 2 / jinput）：从 Maven 按当前平台自动下载并解压
// ---------------------------------------------------------------------------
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

// ---------------------------------------------------------------------------
// 打包 / 运行
// ---------------------------------------------------------------------------
tasks.jar {
    archiveBaseName.set("Tenacity")
    manifest {
        attributes(mapOf("Main-Class" to "Start"))
    }
}

tasks.named<JavaExec>("run") {
    dependsOn(extractNatives)
    workingDir = projectDir
    jvmArgs("-Djava.library.path=${nativesDir.get().asFile.absolutePath}")
}
