**Created** 2026-12-14 20:22:36 UTC

**Last modified** 2026-12-14 22:05:10 UTC

# SuperHappyGhastMod

Ride in the front seat of a Happy Ghast and press **V** to fire a vanilla large fireball. Release the key before firing again. Rebind **Shoot Happy Ghast Fireball** under **Controls → Key Binds → Gameplay**.

- If your crosshair selects a block within normal interaction reach, the ghast aims at the point you selected.
- Otherwise, the fireball travels in the direction you face. This also applies when you aim at an entity or a distant block.

Fireballs can cause explosion and fire damage, including to nearby riders.

Install the mod and Fabric API on the client and server for Minecraft Java Edition 26.4. Use JDK 25 and run `./gradlew build` from the project root. See [codebase setup](docs/code-base-setup.md) for launch and debug instructions.

Each build checks Javadoc and writes the shared and client API reference to `build/docs/javadoc/index.html`. Generated output stays local. View the [startup sequence](docs/architecture/overview.md) or [generate class diagrams from Java](docs/research/umldoclet-2026-12-14.md).

Start with the [agent guide](docs/introduction.md) for the project status, open decisions and documentation index.
