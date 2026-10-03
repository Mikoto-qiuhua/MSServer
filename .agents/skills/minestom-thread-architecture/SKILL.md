---
name: minestom-thread-architecture
description: Work safely with Minestom's multithreaded tick model — the Acquirable API (acquire/sync/async, local, lock/unlock, unwrap), AcquirableCollection batch access, why cross-instance/cross-thread entity access needs acquisition, and marshaling back onto a tick. Use when touching entities/players from another thread, an async task, or another instance, or when debugging concurrency/race conditions in tick logic.
---

# Minestom thread architecture

Minestom ticks instances in parallel across a thread pool — different instances (and potentially different chunk regions) tick on **different threads**. Touching an entity that another thread owns is a data race. The **Acquirable API** makes that access safe.

Inside a normal event listener or tick task you are already on the owning thread for the entities involved — no acquisition needed. You only reach for `Acquirable` when crossing a thread boundary: an `async` scheduler task, code touching an entity in **another instance**, or a background thread holding a cached reference.

## Getting an Acquirable

```java
Acquirable<Entity> acq = entity.getAcquirable();
```

Cache the **`Acquirable`**, not the unwrapped entity, if you need to hold a reference across threads.

## sync vs async

```java
// Block the current thread until the entity's thread is free, run there:
entity.getAcquirable().sync(e -> {
    e.setVelocity(new Vec(0, 5, 0));   // safe: runs on owner thread
});

// Schedule the access for later (typically tick end), non-blocking:
entity.getAcquirable().async(e -> {
    e.remove();
});
```

`sync` blocks until it can run; `async` defers and returns immediately. Both run the consumer on the entity's owning thread.

## local / lock / unwrap

```java
Optional<Entity> here = acq.local();   // present only if already on this thread

Acquired<Entity> a = acq.lock();        // manual lock
try { a.get().teleport(pos); }
finally { a.unlock(); }

Entity raw = acq.unwrap();              // NO synchronization — only when you can prove safety
```

`unwrap()` is the escape hatch; it skips all safety, so only use it when you already hold the right thread (e.g. reading an immutable field).

## Batch — AcquirableCollection

```java
AcquirableCollection<Entity> entities = instance.getEntities().stream()
        .map(Entity::getAcquirable)
        .collect(Acquirable.collector());

entities.acquireSync(e -> e.setGlowing(true));   // efficient grouped acquisition
entities.acquireAsync(e -> ...);
Stream<Entity> raw = entities.unwrap();
```

Grouped acquisition is cheaper than acquiring each element one at a time because it batches the lock ordering.

## Pattern: async I/O then back on tick

The common shape — do blocking work off-thread, then mutate game state safely:

```java
player.scheduler().submitTask(() -> {
    // ... on a tick thread ...
    return TaskSchedule.stop();
});

// async DB read, then hop back onto the player's thread to apply:
CompletableFuture.supplyAsync(() -> db.loadProfile(uuid))
    .thenAccept(profile -> player.getAcquirable().sync(p -> applyProfile(p, profile)));
```

## Notes & gotchas

- Never store and reuse an unwrapped `Entity`/`Player` on another thread — store the `Acquirable`.
- Don't call blocking I/O inside `sync(...)` — you're holding up the owner thread (and its whole tick).
- Deadlock risk: don't `sync` on entity B from inside a `sync` on entity A if another path does the reverse; prefer `AcquirableCollection` for multi-entity work so ordering is handled.
- Same-instance, in-event work needs none of this. Reach for Acquirable only across threads/instances.
- See `minestom-schedulers-tasks` for sync vs async `ExecutionType`.

Sources: https://minestom.net/docs/thread-architecture/acquirable-api, /docs/thread-architecture/thread-safety
