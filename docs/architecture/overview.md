**Created** 2026-12-14 21:02:13 UTC

**Last modified** 2026-12-14 21:09:37 UTC

# Fabric startup

The mod uses one JAR for the game client and dedicated server. Fabric Loader reads [fabric.mod.json](../../src/main/resources/fabric.mod.json) and invokes the shared initializer in both environments. Only the game client runs the second initializer.

```mermaid
sequenceDiagram
    participant Loader as Fabric Loader
    participant Shared as SuperHappyGhast
    participant Client as SuperHappyGhastClient
    participant Log as Mod logger
    Loader->>Shared: onInitialize()
    Shared->>Log: Log shared startup
    opt Game client only
        Loader->>Client: onInitializeClient()
        Client->>Log: Log client startup
    end
```

The only current behavior is startup logging. Place gameplay logic that must work on a dedicated server in `src/main/java`. Keep references to client-only Minecraft classes in `src/client/java`. Client code can use shared classes. Shared code must remain loadable without client classes.

When changing entry points, update this sequence alongside the metadata. Check both launch paths using the [setup guide](../code-base-setup.md). The discovery test checks mod availability, while launch logs show which initializers actually ran.
