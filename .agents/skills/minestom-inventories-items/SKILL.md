---
name: minestom-inventories-items
description: Build Minestom GUIs and items — ContainerInventory with InventoryType, ItemStack creation and components (name/lore/material), opening/closing inventories, and handling clicks via InventoryPreClickEvent/InventoryClickEvent with Click.Info. Use when making chest GUIs/menus, giving or customizing items, or handling inventory clicks.
---

# Minestom inventories & items

> Recent API rename: the old `Inventory` class is now `ContainerInventory`, and the old `AbstractInventory` interface is now `Inventory`. Click handling moved to events (no more `addInventoryCondition`). Code written against older tutorials will not compile.

## Items (`ItemStack`)

`ItemStack` is **immutable** — `with*` methods return a new stack.

```java
ItemStack sword = ItemStack.of(Material.DIAMOND_SWORD);

ItemStack named = ItemStack.of(Material.PAPER, 16)
    .withCustomName(Component.text("Quest Note", NamedTextColor.GOLD))
    .withLore(List.of(
        Component.text("Right-click to read", NamedTextColor.GRAY)
    ));

// builder form for multiple edits
ItemStack b = ItemStack.builder(Material.NETHERITE_PICKAXE)
    .amount(1)
    .customName(Component.text("Driller"))
    .build();
```

Names/lore are **Adventure `Component`s**. Item data is component-based (`DataComponents`); set advanced data with `.with(DataComponents.X, value)` — confirm component keys in the Javadoc for your version.

Give to a player: `player.getInventory().addItemStack(stack);` or set a slot: `player.getInventory().setItemStack(slot, stack);`.

## Building a GUI

```java
ContainerInventory menu = new ContainerInventory(
    InventoryType.CHEST_3_ROW,            // 27 slots
    Component.text("Shop"));

menu.setItemStack(13, ItemStack.of(Material.EMERALD)
    .withCustomName(Component.text("Buy", NamedTextColor.GREEN)));

player.openInventory(menu);
// later: player.closeInventory();
```

`InventoryType` sizes the GUI (`CHEST_1_ROW`..`CHEST_6_ROW`, `HOPPER`, `BOX` (dropper), etc.). Slot indices are top-left to bottom-right.

## Handling clicks

Three-stage event flow; scope a node to your inventory so you only get its clicks:

```java
EventNode<InventoryEvent> node = EventNode.type("shop-clicks", EventFilter.INVENTORY,
        (event, inv) -> inv == menu);
MinecraftServer.getGlobalEventHandler().addChild(node);

node.addListener(InventoryPreClickEvent.class, event -> {
    event.setCancelled(true);                  // prevent taking the item
    Player player = event.getPlayer();
    if (event.getSlot() == 13) {
        player.sendMessage("Purchased!");
    }
});
```

- `InventoryPreClickEvent` — earliest; cancel here to make a read-only menu. Click details via `event.getClickInfo()` (`Click.Info` subtypes: `Left`, `Right`, `RightShift`, ...).
- `InventoryClickEvent` — slot changes computed.
- `InventoryPostClickEvent` — view-only, after the fact.

For static menus, **always cancel** the pre-click event or players will pull your buttons out.

Sources: https://minestom.net/docs/feature/inventories, /docs/feature/items, /docs/feature/adventure
