---
name: minestom-schedulers-tasks
description: Schedule work in Minestom — SchedulerManager, scheduleNextTick, submitTask returning TaskSchedule (delay/repeat), per-object schedulers (player/instance), cancelling Tasks, and sync vs async ExecutionType. Use when running delayed or repeating logic, ticking custom behavior, or deciding sync vs async execution.
---

# Minestom schedulers & tasks

Minestom ticks at 20 TPS by default. Use the scheduler instead of raw threads so timed work lines up with ticks and runs on the right thread.

## Access

```java
Scheduler scheduler = MinecraftServer.getSchedulerManager();
```

Objects also expose their own scheduler — `player.scheduler()`, `instance.scheduler()`, `entity.scheduler()` — tasks there are tied to that object's lifecycle and ticking thread.

## One-shot

```java
scheduler.scheduleNextTick(() -> System.out.println("next tick"));
scheduler.scheduleTask(() -> doThing(), TaskSchedule.seconds(5), TaskSchedule.stop());
```

## Repeating — `submitTask`

The task returns the **next** `TaskSchedule`; return `TaskSchedule.stop()` to end it.

```java
scheduler.submitTask(() -> {
    broadcastCountdown();
    return TaskSchedule.seconds(1);   // run now, then every second
});
```

`TaskSchedule` factories: `tick(n)`, `ticks(n)`, `seconds(n)`, `duration(Duration)`, `nextTick()`, `immediate()`, `stop()`, `future(CompletableFuture)`.

## Builder + cancelling

```java
Task task = scheduler.buildTask(() -> tickBossbar())
    .delay(TaskSchedule.seconds(2))
    .repeat(TaskSchedule.tick(1))
    .executionType(ExecutionType.TICK_START)
    .schedule();

task.cancel();
```

## Sync vs async — `ExecutionType`

- `ExecutionType.TICK_START` / `TICK_END` (sync) — runs on the ticking thread. **Default and correct** for touching world/entity/player state. Keep it short; it blocks the tick.
- Async — run off-thread for blocking I/O (DB, HTTP, file). Do **not** mutate game state from async; hop back with `scheduleNextTick` or use the Acquirable API (see thread-architecture docs) before touching entities in another thread.

Rule of thumb: anything that reads or writes blocks/entities/players → sync tick task. Blocking I/O → async, then marshal results back onto a tick.

Sources: https://minestom.net/docs/feature/schedulers, /docs/thread-architecture/thread-safety
