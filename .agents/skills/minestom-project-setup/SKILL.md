---
name: minestom-project-setup
description: Set up a new Minestom Minecraft server project — Gradle (Kotlin DSL) build, the net.minestom:minestom dependency, fat-jar packaging, and a minimal runnable main class. Use when starting a Minestom project, adding/upgrading the Minestom dependency, configuring the build, or producing a runnable server jar.
---

# Minestom project setup

Minestom is a Java **library**, not a server you drop plugins into. You create a normal Java application that depends on it and call `MinecraftServer.init()`.

## Hard requirements (current)

- **Java 25+** — set toolchain to 25.
- **Gradle 9.1+**.
- Artifact: `net.minestom:minestom` from Maven Central.
- Versions are date-based: `<YYYY.MM.DD>-<Minecraft version>`, e.g. `2026.06.05-26.1.2`. Note: Minecraft moved to year-based versioning in 2026 (`26.1.x` = year 26, drop 1, patch x), so the MC-version suffix looks like `26.1.2`, not the old `1.21.x`. Pin an explicit version; the latest tag is the latest GitHub release name. Do not invent a version — look it up at https://github.com/Minestom/Minestom/releases or https://mvnrepository.com/artifact/net.minestom/minestom.

## build.gradle.kts

```kotlin
plugins {
    java
    application
    id("com.gradleup.shadow") version "8.3.5" // fat jar; check for newer
}

group = "com.example"
version = "1.0.0"

repositories {
    mavenCentral()
}

dependencies {
    implementation("net.minestom:minestom:2026.06.05-26.1.2") // pin a real release
    // logging backend (Minestom uses SLF4J)
    implementation("org.slf4j:slf4j-simple:2.0.16")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

application {
    mainClass = "com.example.Main"
}

tasks.shadowJar {
    archiveFileName = "server.jar"
    mergeServiceFiles()
}

tasks.build { dependsOn(tasks.shadowJar) }
```

`../../../settings.gradle.kts`:

```kotlin
rootProject.name = "my-minestom-server"
```

## Minimal main class

```java
package com.example;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.AsyncPlayerConfigurationEvent;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.InstanceManager;
import net.minestom.server.instance.block.Block;

public class Main {
    public static void main(String[] args) {
        MinecraftServer minecraftServer = MinecraftServer.init();

        InstanceManager instanceManager = MinecraftServer.getInstanceManager();
        InstanceContainer instance = instanceManager.createInstanceContainer();
        instance.setGenerator(unit -> unit.modifier().fillHeight(0, 40, Block.GRASS_BLOCK));

        GlobalEventHandler handler = MinecraftServer.getGlobalEventHandler();
        handler.addListener(AsyncPlayerConfigurationEvent.class, event -> {
            final Player player = event.getPlayer();
            event.setSpawningInstance(instance);
            player.setRespawnPoint(new Pos(0, 42, 0));
        });

        minecraftServer.start("0.0.0.0", 25565);
    }
}
```

## Run / build

```bash
./gradlew run          # run directly
./gradlew shadowJar    # produces build/libs/server.jar
java -jar build/libs/server.jar
```

By default (`MinecraftServer.init()` with no arg) the server runs in **offline mode**. Auth/forwarding is now chosen by passing an `Auth` value to `init`: `new Auth.Online()` for Mojang online mode, `new Auth.Velocity(secret)` / `new Auth.Bungee(...)` behind a proxy. The old `MojangAuth.init()` / `VelocityProxy.enable()` helpers are gone — see `minestom-proxies`.

## Notes & gotchas

- Minestom has **no vanilla gameplay** — no block physics, mob AI, world saving, etc., unless you add it. That is the point.
- A `main` that finishes after `start()` is fine; the server keeps running on its own threads.
- See `minestom-instances-worlds` for real world generation/loading, `minestom-events` for the event model.

Sources: https://minestom.net/docs/setup/dependencies, https://minestom.net/docs/setup/your-first-server
