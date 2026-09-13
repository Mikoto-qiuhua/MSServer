plugins {
    id("java")
    id("com.gradleup.shadow") version "9.3.1"
}

group = "org.qiuhua.server"
version = "1.0-SNAPSHOT"

repositories {
    mavenLocal()  //加载本地仓库
    mavenCentral()  //加载中央仓库
    maven("https://jitpack.io")
    maven("https://repo.codemc.io/repository/maven-public/")
    maven("https://mvn.everbuild.org/public/")
    maven("https://repo.hypera.dev/snapshots/")
    maven("https://s01.oss.sonatype.org/content/repositories/snapshots/")
}

dependencies {
    compileOnly("com.google.code.gson:gson:2.13.2")
    compileOnly ("org.projectlombok:lombok:1.18.42")
    annotationProcessor("org.projectlombok:lombok:1.18.42")
    implementation("net.minestom:minestom:1.21.11")
    implementation("org.yaml:snakeyaml:2.2")
    implementation("de.articdive:jnoise-pipeline:4.1.0")
    implementation("ch.qos.logback:logback-classic:1.5.32")
    implementation("org.slf4j:slf4j-api:2.0.16")
    implementation("com.ezylang:EvalEx:3.6.0")
    implementation("jakarta.json:jakarta.json-api:2.1.3")
    implementation("org.apache.commons:commons-math3:3.6.1")
    implementation("io.netty:netty-all:4.2.15.Final")
    implementation("com.zaxxer:HikariCP:7.0.2")
    implementation("org.xerial:sqlite-jdbc:3.51.1.0")
    implementation("com.mysql:mysql-connector-j:9.7.0")
    implementation("io.lettuce:lettuce-core:6.6.0.RELEASE")
    implementation("org.graalvm.sdk:graal-sdk:25.1.3")
    implementation("org.graalvm.js:js:25.1.3")
}



tasks {

    jar {
        manifest {
            attributes["Main-Class"] = "org.qiuhua.server.Main"
        }
    }

    build {
        dependsOn(shadowJar)
    }
    shadowJar {
        destinationDirectory.set(file("D:\\Server-Minestom"))
        archiveClassifier.set("")
        mergeServiceFiles()
    }
}
