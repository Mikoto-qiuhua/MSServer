---
name: minestom-tags-persistence
description: Attach custom typed data to entities, players, items, and blocks in Minestom with the Tag API — Tag.String/Integer/etc factories, getTag/setTag/hasTag/removeTag on TagHandler, default values, .map/.transform views, TagSerializer for structured data, and NBT-backed persistence. Use when storing custom metadata/state on game objects, reading/writing NBT, or persisting per-entity/per-item data.
---

# Minestom tags & persistence

A `Tag<T>` is a typed key for reading/writing data on any `TagHandler` (entities, players, `ItemStack`, blocks, instances). Storage is backed by **NBT**, so tags serialize and persist (and, for items/blocks, sync to the client) automatically.

## Define tags

Declare tags as `static final` constants — one canonical key, reused everywhere:

```java
import net.minestom.server.tag.Tag;

public static final Tag<Integer> KILLS  = Tag.Integer("kills");
public static final Tag<String>  RANK   = Tag.String("rank");
public static final Tag<Boolean> FROZEN = Tag.Boolean("frozen");
```

Factories: `String`, `Boolean`, `Byte`, `Short`, `Integer`, `Long`, `Float`, `Double`, `UUID`, `NBT`, `ItemStack`, plus `.list()` for list variants.

## Read / write

```java
player.setTag(KILLS, 5);
int kills = player.getTag(KILLS);      // null if unset (and not boxed-safe) — see defaultValue
boolean has = player.hasTag(KILLS);
player.removeTag(KILLS);
```

Guard against null with a default:

```java
public static final Tag<Integer> KILLS = Tag.Integer("kills").defaultValue(0);
int kills = player.getTag(KILLS);      // 0 when unset
```

## Items

```java
ItemStack item = ItemStack.builder(Material.DIAMOND_SWORD)
    .set(KILLS, 0)
    .build();

ItemStack updated = item.withTag(KILLS, item.getTag(KILLS) + 1); // ItemStack is immutable
```

`ItemStack` is immutable — `withTag` returns a new stack. Item tags survive client round-trips and saving.

## Transform / map a tag's view

```java
// store as String, expose as a parsed object:
Tag<UUID> OWNER = Tag.String("owner").map(UUID::fromString, UUID::toString);

// path into nested NBT:
Tag<Integer> LEVEL = Tag.Integer("level").path("stats");
```

## Structured data — TagSerializer

For grouping several values into one compound, implement `TagSerializer<T>`:

```java
record Home(int x, int y, int z) {}

Tag<Home> HOME = Tag.Structure("home", new TagSerializer<Home>() {
    public Home read(TagReadable r) {
        return new Home(r.getTag(Tag.Integer("x")),
                        r.getTag(Tag.Integer("y")),
                        r.getTag(Tag.Integer("z")));
    }
    public void write(TagWritable w, Home h) {
        w.setTag(Tag.Integer("x"), h.x());
        w.setTag(Tag.Integer("y"), h.y());
        w.setTag(Tag.Integer("z"), h.z());
    }
});

player.setTag(HOME, new Home(0, 64, 0));
```

## Persistence

- **Items & blocks**: tags ride along in their NBT — saved and client-synced for free.
- **Entities/players**: tags live in memory for the session. Minestom does **not** persist player data to disk on its own — write your own save (e.g. read tags on quit, serialize to DB; restore on `AsyncPlayerConfigurationEvent`/spawn). Tags give you the typed in-memory store; you own the durable storage.

## Notes & gotchas

- A tag without `defaultValue` returns `null` when unset — beware unboxing NPEs on primitive types.
- Reuse the same `Tag` constant for read and write; a differently-keyed tag is a different value.
- `view()` exposes raw NBT for last-resort access — prefer typed tags.
- See `minestom-inventories-items` for `ItemStack` building and `minestom-events` for hooking save/load on join/quit.

Sources: https://minestom.net/docs/feature/tags
