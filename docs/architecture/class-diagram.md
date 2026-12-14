**Created** 2026-12-14 21:02:13 UTC

**Last modified** 2026-12-14 21:02:13 UTC

# Entry point classes

```mermaid
classDiagram
    direction TB
    class ModInitializer {
        <<interface>>
        +onInitialize() void
    }
    class ClientModInitializer {
        <<interface>>
        +onInitializeClient() void
    }
    class SuperHappyGhast {
        +String MOD_ID$
        +Logger LOGGER$
        +onInitialize() void
    }
    class SuperHappyGhastClient {
        +onInitializeClient() void
    }
    ModInitializer <|.. SuperHappyGhast
    ClientModInitializer <|.. SuperHappyGhastClient
    SuperHappyGhastClient ..> SuperHappyGhast : uses LOGGER
```

The triangle arrows point to Fabric interfaces. The client uses the shared logger. The shared class has no dependency on client code. See the [startup sequence](overview.md) for invocation order.

- [SuperHappyGhast](../../src/main/java/io/github/mcchicken811/superhappyghast/SuperHappyGhast.java) owns the namespace and logger.
- [SuperHappyGhastClient](../../src/client/java/io/github/mcchicken811/superhappyghast/client/SuperHappyGhastClient.java) initializes on the game client.

Keep this view focused on entry points and dependencies between source sets. Update it when those boundaries change. Use the generated Javadoc for individual member signatures.
