---
name: minestom-proxies
description: Run a Minestom server behind a proxy — Velocity modern forwarding, BungeeCord/BungeeGuard, online (Mojang) vs offline auth via the Auth sealed interface passed to MinecraftServer.init, and bungeecord:main player transfers. Use when putting Minestom behind Velocity/Gate/BungeeCord, enabling online mode, configuring player info forwarding, or moving players between backend servers.
---

# Minestom proxies & auth

Auth/forwarding mode is chosen by the `Auth` value passed to `MinecraftServer.init(...)`. `Auth` is a **sealed interface** (`net.minestom.server.Auth`) with four records. The old `MojangAuth.init()` / `VelocityProxy.enable()` static helpers are **gone** — use the `Auth` argument.

```java
import net.minestom.server.Auth;

MinecraftServer server = MinecraftServer.init(new Auth.Velocity("my_secret"));
```

`MinecraftServer.init()` with no argument defaults to offline.

## The four modes

```java
new Auth.Offline()              // no auth, offline UUIDs — local/dev only
new Auth.Online()               // Mojang authentication (direct online server)
new Auth.Velocity("secret")     // Velocity modern forwarding
new Auth.Bungee()               // BungeeCord/Waterfall legacy forwarding
new Auth.Bungee(Set.of(tokens)) // BungeeCord + BungeeGuard token allowlist
```

Pick **one**. A backend server behind a proxy must NOT use `Auth.Online()` — the proxy authenticates with Mojang, the backend trusts the proxy. Backend uses `Auth.Velocity` or `Auth.Bungee`; only a standalone server uses `Auth.Online`.

## Velocity (recommended)

Backend:

```java
MinecraftServer server = MinecraftServer.init(new Auth.Velocity("the_forwarding_secret"));
```

In Velocity's `velocity.toml` set `player-info-forwarding-mode = "modern"` and use the **same** `forwarding.secret`. Modern forwarding (MC 1.13+) passes the player's real IP and Mojang UUID during login; Minestom verifies the HMAC signature (`Auth.Velocity.checkIntegrity`) before trusting it.

## BungeeCord / BungeeGuard

```java
MinecraftServer server = MinecraftServer.init(new Auth.Bungee());                 // legacy
MinecraftServer server = MinecraftServer.init(new Auth.Bungee(Set.of("token1"))); // + BungeeGuard
```

Legacy forwarding has **no cryptographic protection** — anyone who can reach the port can spoof identities. Always firewall the backend port, and prefer BungeeGuard (token allowlist) or, better, Velocity modern forwarding.

## Moving players between servers (`bungeecord:main`)

Works through Velocity and BungeeCord. Send the plugin message on the `bungeecord:main` channel:

```java
import net.minestom.server.network.NetworkBuffer;

player.sendPluginMessage("bungeecord:main", NetworkBuffer.makeArray(buffer -> {
    buffer.write(NetworkBuffer.STRING_IO_UTF8, "Connect");
    buffer.write(NetworkBuffer.STRING_IO_UTF8, "lobby"); // target server name on proxy
}));
```

## Notes & gotchas

- Mismatched Velocity secret → players bounce with a forwarding error; the HMAC check fails closed.
- Backend should bind to localhost / a firewalled interface; never expose a forwarded backend to the open internet.
- `Auth.Online()` generates an RSA `KeyPair` on construction — fine, just don't combine it with a proxy.
- See `minestom-project-setup` for the surrounding `init` → register → `start` flow.

Sources: https://minestom.net/docs/compatibility/proxies, Minestom `net.minestom.server.Auth` source (verified 2026-06-18)
