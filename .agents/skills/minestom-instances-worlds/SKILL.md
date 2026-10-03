---
name: minestom-instances-worlds
description: Work with Minestom worlds — instances (InstanceContainer/SharedInstance), chunk generation via the Generator API, loading Anvil worlds, chunk management, and coordinates (Pos/Vec/Point). Use when creating worlds, generating terrain, loading existing maps, managing chunks/loading, or doing block/position math.
---

# Minestom instances & worlds

An **instance** is an isolated world. A server can hold many. Players exist in exactly one instance. There is no global "world" — you always create at least one.

## Creating instances

```java
InstanceManager im = MinecraftServer.getInstanceManager();
InstanceContainer instance = im.createInstanceContainer();
```

- `InstanceContainer` — a standalone world with its own blocks/chunks.
- `SharedInstance` — shares chunk data with a source `InstanceContainer` (e.g. many lobbies over one map): `im.createSharedInstance(container)`. Cheap to duplicate a world.
- Set the dimension at creation if non-overworld: `createInstanceContainer(DimensionType...)` (register custom dimension types via the registry).

## Generation (the `Generator` API)

`setGenerator` runs per `GenerationUnit` (an aggregate of chunk sections). Modify through `unit.modifier()`.

```java
// flat layer
instance.setGenerator(unit -> unit.modifier().fillHeight(0, 40, Block.STONE));
```

Useful modifier ops:

- `modifier().fillHeight(minY, maxY, block)` — optimized bulk fill.
- `modifier().setBlock(point, block)` — single block (absolute coords).
- `unit.absoluteStart()`, `unit.size()` — the region this call covers; iterate within these bounds.
- `unit.fork(...)` — for structures that cross unit boundaries.

```java
instance.setGenerator(unit -> {
    Point start = unit.absoluteStart();
    for (int x = 0; x < unit.size().x(); x++) {
        for (int z = 0; z < unit.size().z(); z++) {
            Point bottom = start.add(x, 0, z);
            unit.modifier().fill(bottom, bottom.add(1, 1, 1), Block.GRASS_BLOCK);
        }
    }
});
```

`setGenerator` only affects chunks generated **after** it is set. It does not retroactively fill loaded chunks.

## Loading existing worlds (Anvil)

```java
instance.setChunkLoader(new AnvilLoader("path/to/world"));
```

Point at a vanilla/Anvil world folder (the one containing `region/`). Combine with — or instead of — a generator; the loader supplies saved chunks, the generator fills any that are missing.

## Chunk management

- Chunks load lazily around players. Force-load with `instance.loadChunk(x, z)` (returns `CompletableFuture<Chunk>`); pre-load spawn area to avoid players falling.
- `instance.setChunkSupplier(...)` to customize the `Chunk` implementation (e.g. `LightingChunk` for client lighting — see the lighting docs).
- Unload, save: `instance.saveChunksToStorage()`, `instance.unloadChunk(...)`.
- Per-instance logic via its event node: `instance.eventNode().addListener(InstanceTickEvent.class, ...)` — see `minestom-events`.

## Coordinates

- `Point` — interface for any block/position (`Pos` and `Vec` implement it).
- `Pos(x, y, z, yaw, pitch)` — a position **with rotation**; use for player/entity placement and spawn points.
- `Vec(x, y, z)` — a direction/offset, no rotation. Math helpers: `add`, `sub`, `mul`, `normalize`, `dot`, `cross`.
- `BlockVec` — integer block coordinates.
- Pos/Vec are **immutable** — methods return new instances; assign the result.

```java
Pos spawn = new Pos(0, 42, 0);
Pos infront = spawn.add(spawn.direction().mul(3)); // 3 blocks ahead
instance.setBlock(0, 41, 0, Block.GOLD_BLOCK);
```

Sources: https://minestom.net/docs/world/instances, /docs/world/generation, /docs/world/anvilloader, /docs/world/chunk-management, /docs/world/coordinates
