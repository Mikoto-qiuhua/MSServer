plugins {
    id("java")
}

repositories {
    mavenLocal()
    mavenCentral()
    maven("https://jitpack.io")
    maven("https://repo.codemc.io/repository/maven-public/")
    maven("https://mvn.everbuild.org/public/")
    maven("https://repo.hypera.dev/snapshots/")
    maven("https://s01.oss.sonatype.org/content/repositories/snapshots/")
}

dependencies {
    implementation(project(":"))
    implementation("com.ezylang:EvalEx:3.6.0")
    implementation("net.minestom:minestom:1.21.11")
}

tasks.register<JavaExec>("runVerification") {
    group = "verification"
    description = "运行固定验证主类"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set(providers.gradleProperty("verificationMain").orElse("org.qiuhua.server.test.test"))
}
