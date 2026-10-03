---
name: minestom-events
description: Handle Minestom events with the EventNode tree — GlobalEventHandler, EventNode.all/type/value, EventFilter, EventListener.builder, instance/entity-scoped nodes, and dispatching custom events. Use when listening to player/instance/entity events, organizing listeners, filtering events, or creating custom events.
---

# Minestom events

Events flow through a **tree of `EventNode`s**. The root is `MinecraftServer.getGlobalEventHandler()`. When an event is called it filters at each node and propagates to matching children and listeners. Group listeners by building your own subtree instead of dumping everything on the global handler.

## Listening

```java
GlobalEventHandler global = MinecraftServer.getGlobalEventHandler();

global.addListener(PlayerChatEvent.class, event -> {
    event.getPlayer().sendMessage("You said: " + event.getRawMessage());
});
```

## Building nodes

```java
EventNode.all("name")                              // any Event, no filter
EventNode.type("players", EventFilter.PLAYER)      // only PlayerEvent
EventNode.value("fast", EventFilter.ENTITY,        // custom predicate
        entity -> entity.getVelocity().length() > 1);

EventNode<Event> root = EventNode.all("root");
EventNode<PlayerEvent> players = EventNode.type("players", EventFilter.PLAYER);
root.addChild(players);
MinecraftServer.getGlobalEventHandler().addChild(root);
```

`EventFilter` (PLAYER, ENTITY, INSTANCE, INVENTORY, BLOCK, ...) both narrows the event type and exposes the filtered object as a second handler arg in some overloads.

## Advanced listeners (builder)

```java
node.addListener(EventListener.builder(EntityTickEvent.class)
    .expireCount(50)                                  // auto-remove after 50 calls
    .filter(e -> e.getEntity().getVelocity().length() > 0)
    .handler(e -> System.out.println("moving"))
    .build());
```

Also `.expireWhen(predicate)` and `.ignoreCancelled(...)`.

## Scoped nodes

- `instance.eventNode()` — fires only for that instance (`PlayerSpawnEvent`, `InstanceTickEvent`, ...).
- `entity.eventNode()` / `player.eventNode()` — only that entity's events.

These let you attach/detach behavior with the object's lifecycle instead of filtering globally.

## Common events

- Connection: `AsyncPlayerConfigurationEvent` (set spawning instance here — runs before spawn), `PlayerSpawnEvent`, `PlayerDisconnectEvent`.
- Gameplay: `PlayerMoveEvent`, `PlayerBlockBreakEvent`, `PlayerBlockPlaceEvent`, `PlayerChatEvent`, `PlayerUseItemEvent`, `EntityAttackEvent`.
- Most are **cancellable**: `event.setCancelled(true)`.

## Custom events

```java
public class MyEvent implements Event {
    private final Player player;
    public MyEvent(Player player) { this.player = player; }
    public Player getPlayer() { return player; }
}

// dispatch globally
EventDispatcher.call(new MyEvent(player));
// or to a specific node
node.call(new MyEvent(player));
```

Implement `Event` (or a trait like `PlayerEvent`/`CancellableEvent`) so it routes through the right filters.

Sources: https://minestom.net/docs/feature/events, /docs/feature/events/implementation
