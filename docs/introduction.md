**Created** 2026-12-14 20:19:26 UTC

**Last modified** 2026-12-14 22:23:32 UTC

# SuperHappyGhastMod · Agent guide

SuperHappyGhastMod targets **Minecraft Java 26.4 with Fabric**. The front rider presses **V** to shoot a fireball at the selected block or along their look direction. The server checks the seat and computes aim. Performance targets remain open. See [codebase setup](code-base-setup.md) to build and run the mod. To apply code changes without restarting the game, use [`runClientHotswap`](code-base-setup.md#hotswap-code-changes). The owner approved the Homebrew JDK, the user-level Gradle cache and the user-profile VS Code extensions as exceptions to the local-files and isolated-setup rules. See the [journal](journal.md) for details.

## Documentation index

Start with the rules and the latest journal entry before making changes.

| Document | What it covers |
| --- | --- |
| [Project rules](project-rule.md) | Owner approval, documentation, commit, local-file and isolated-setup requirements. |
| [Development journal](journal.md) | Recent changes, decisions, test results and known issues, newest first. |
| [Functional requirements](requirement/functional-requirement.md) | What the mod must do and how to verify each behavior. |
| [Performance requirements](requirement/performance-requirement.md) | Performance targets, test conditions and measurement methods. |
| [Fabric version research](research/fabric-minecraft-versions-2026-12-14.md) | December 2026 activity, downloads and the rationale for 26.4. |
| [VS Code extension check](research/vscode-fabric-26-4-2026-12-14.md) | Java, Gradle and debugger support for Fabric 26.4. |
| [Java null analysis](research/java-null-analysis-2026-12-14.md) | VS Code null checks and a Happy Ghast passenger example. |
| [Minecraft mappings](research/fabric-26-4-mappings-2026-12-14.md) | Why 26.4 needs no mapping files and how to browse game sources. |
| [Architecture](architecture/overview.md) | Fabric startup, key registration and server-side targeting. |
| [Javadoc and class diagrams](research/javadoc-class-diagrams-2026-12-14.md) | Tool comparison and the original Javadoc build experiment. |
| [UMLDoclet evaluation](research/umldoclet-2026-12-14.md) | Generate detailed local class and package diagrams on demand. |
| [Hotswap research](research/hotswap-fabric-26-4-2026-12-14.md) | Live code changes in the dev client, standard JDK versus JetBrains Runtime. |
| [Codebase setup](code-base-setup.md) | Tool versions, project layout, build, test, debug and hotswap commands. |
| [README](../README.md) | Repository entry point. |
| [Introduction](introduction.md) | This guide and index. |

Before committing, update the affected docs, refresh their UTC timestamps and add a journal entry at the top.
