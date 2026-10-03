---
name: minestom-entities-players
description: Work with Minestom players and entities — spawning entities, Entity/LivingEntity/EntityCreature, movement and teleport, instance transfer, player capabilities (gamemode, health, food, abilities), and basic entity AI goals/targets. Use when spawning mobs, moving/controlling entities, manipulating players, or adding entity AI.
---

# Minestom entities & players

`Player` and every mob are subclasses of `Entity`. Minestom ships **no default AI or behavior** — entities stand still until you give them goals.

## Hierarchy

- `Entity` — base; position, velocity, metadata, viewers.
- `LivingEntity` — health, damage, equipment.
- `EntityCreature` — adds pathfinding + AI goal/target groups.
- `Player` — a connected client.

## Spawning an entity

```java
Entity entity = new Entity(EntityType.ZOMBIE);
entity.setInstance(instance, new Pos(0, 42, 0));   // setInstance == spawn

EntityCreature mob = new EntityCreature(EntityType.SKELETON);
mob.setInstance(instance, new Pos(5, 42, 5));
```

`setInstance(instance, pos)` both spawns and (for an entity already in a world) **transfers** it between instances. For players, prefer `player.setInstance(instance, pos)` to move them.

## Movement & teleport

```java
entity.teleport(new Pos(10, 42, 10));
entity.setVelocity(new Vec(0, 20, 0));   // blocks/sec-ish; knockback/jump
entity.lookAt(target);
```

Entities are server-authoritative; players send their own movement (intercept via `PlayerMoveEvent`).

## Players

```java
player.setGameMode(GameMode.CREATIVE);
player.setHealth(20f);
player.setFood(20);
player.setFlying(true);
player.setAllowFlying(true);
player.getInventory().addItemStack(ItemStack.of(Material.DIAMOND_SWORD));
player.sendMessage(Component.text("hi"));        // Adventure component
player.playSound(Sound.sound(SoundEvent.ENTITY_PLAYER_LEVELUP, Sound.Source.PLAYER, 1f, 1f));
```

Messages, titles, bossbars, sounds all use **Adventure** (`net.kyori.adventure`). Build text with `Component.text(...)`; do not concatenate legacy `§` codes.

## Entity AI

`EntityCreature` uses goal selectors (what to do) and target selectors (who to do it to), grouped:

```java
EntityCreature mob = new EntityCreature(EntityType.ZOMBIE);

EntityAIGroup group = new EntityAIGroupBuilder()
    .addGoalSelector(new MeleeAttackGoal(mob, 1.6, 20, TimeUnit.SERVER_TICK))
    .addGoalSelector(new RandomStrollGoal(mob, 20))
    .addTargetSelector(new ClosestEntityTarget(mob, 32, e -> e instanceof Player))
    .build();
mob.getAIGroups().add(group);   // no addAIGroup(...) — mutate the group list

mob.setInstance(instance, new Pos(0, 42, 0));
```

Write custom behavior by extending `GoalSelector` / `TargetSelector`. Pathfinding needs loaded chunks with collision data.

## Viewers & visibility

Entities are only sent to players in their **viewer** set (auto-managed by view distance). Control manually with `entity.updateViewableRule(...)` / `entity.setAutoViewable(false)` for per-player visibility (vanish, NPCs).

> Exact AI class names/signatures move between releases — confirm goal/target constructors against https://javadoc.minestom.net for your pinned version.

Sources: https://minestom.net/docs/feature/entities, /docs/feature/entities/ai, /docs/feature/player-capabilities
