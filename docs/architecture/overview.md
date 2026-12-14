**Created** 2026-12-14 21:02:13 UTC

**Last modified** 2026-12-14 21:23:35 UTC

# Fabric startup and fireballs

The mod uses one JAR for the game client and dedicated server. Fabric Loader reads [fabric.mod.json](../../src/main/resources/fabric.mod.json) and invokes the shared initializer in both environments. Only the game client runs the second initializer.

```mermaid
sequenceDiagram
    participant Loader as Fabric Loader
    participant Shared as SuperHappyGhast
    participant Client as SuperHappyGhastClient
    participant Net as Fabric Networking
    participant Keys as Key bindings
    Loader->>Shared: onInitialize()
    Shared->>Net: Register shoot_fireball payload and server receiver
    opt Game client only
        Loader->>Client: onInitializeClient()
        Client->>Keys: Register Shoot Happy Ghast Fireball and end tick listener
    end
```

## Firing a shot

The front rider's client sends a single flag describing whether the crosshair selected a block. The server checks the current first passenger, ignores duplicate requests for that ghast in the same tick and traces any requested block from the rider's eyes using their interaction reach. It aims from the ghast's eyes at the hit point or uses the rider's look vector on a miss. The ghast owns the vanilla fireball, so its passengers are excluded from the initial collision check. A nearby explosion can still cause damage.

Place gameplay logic that must work on a dedicated server in `src/main/java`. Keep references to client-only Minecraft classes in `src/client/java`. Client code can use shared classes. Shared code must remain loadable without client classes.

When changing entry points, update this sequence alongside the metadata. Check both launch paths using the [setup guide](../code-base-setup.md). The discovery test checks mod availability, while launch logs show which initializers actually ran.
