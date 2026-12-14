**Created** 2026-12-14 22:23:32 UTC

**Last modified** 2026-12-14 22:23:32 UTC

# Hotswapping code into the Minecraft 26.4 development client

## Abstract

**Code changes did not reach a running dev client before this setup.** `./gradlew runClient` starts the game without a debugger, so nothing can replace its classes. Under a debugger on the standard JDK 25, a changed method body was replaced live, but adding a method failed with `add method not implemented`.

Fabric's documentation recommends JetBrains Runtime (JBR) with `-XX:+AllowEnhancedClassRedefinition`, plus the Mixin Java agent for mixins. The project now provides `./gradlew runClientHotswap` with that setup, using a project-local JBR 25. On it, adding and removing a method in the live client both succeeded. See [codebase setup](../code-base-setup.md#hotswap-code-changes) for the workflow.

## Official guidance

Fabric documents hotswapping only for IntelliJ IDEA. Its [VS Code pages](https://docs.fabricmc.net/develop/getting-started/vscode/launching-the-game) cover launching with debugging, not hotswapping. The [VS Code setup page](https://docs.fabricmc.net/develop/getting-started/vscode/setting-up) recommends IntelliJ IDEA over VS Code. The documentation's version selector ended at 26.3 on December 14, and the [26.4 release notes](https://fabricmc.net/2026/12/08/264.html) do not mention hotswapping.

| Source | Guidance |
| --- | --- |
| [Debugging](https://docs.fabricmc.net/develop/debugging) | Hotswapping requires starting the game in debug mode. Mixins are an exception that needs extra setup. Press F3+T after changing `assets/` and run `/reload` after changing `data/`. |
| [IntelliJ launch page](https://docs.fabricmc.net/develop/getting-started/intellij-idea/launching-the-game) | The default JVM cannot add or remove methods or fields, or change method parameters. [JetBrains Runtime](https://github.com/JetBrains/JetBrainsRuntime) lifts most limits when the run configuration adds `-XX:+AllowEnhancedClassRedefinition`. Mixin hotswapping needs `-javaagent:` pointing to the Mixin library JAR. |

VS Code applies changes through the Java debugger's [hot code replace](https://github.com/microsoft/vscode-java-debug/blob/main/README.md) setting, `java.debug.settings.hotCodeReplace`. It works over the same debugger connection.

## Experiments

All tests launched a separate client with the project's Loom argument file and redefined `SuperHappyGhastClient` over JDWP with `jdb`. Probe classes were compiled outside the project. Each probe logged from the client tick listener on the title screen, so a running client showed whether the new code ran.

| Runtime and flags | Change | Result |
| --- | --- | --- |
| Homebrew JDK 25.0.2, debugger only | New statement in the tick lambda | Applied within seconds |
| Homebrew JDK 25.0.2, debugger only | New private method called from the lambda | Rejected: `UnsupportedOperationException: add method not implemented` |
| JBR 25.0.5.1 b635.117, `-XX:+AllowEnhancedClassRedefinition`, Mixin agent | Same new method | Applied. The Mixin agent logged `Redefining class` |
| Same JBR setup | Restore the original class, removing the method | Applied, and the probe output stopped |
| `./gradlew runClientHotswap` | New method, then restore the original | Both applied through the task's debug port 5005 |

The JBR runs logged the same Realms HTTP 401 and Metal warnings as the standard runtime. Fabric Loader logged `Attempting to load Hot-Swap agent` at startup.

## Decisions

- **Runtime.** Use the JBR SDK build, which includes the JDWP debug agent. JBR 25.0.5.1 b635.117 was the newest stable JBR 25 release on December 14. The [installer script](../../scripts/install-hotswap-jbr.sh) pins it with SHA-512 checksums from JetBrains' release page and keeps it under `.gradle/jbr/`, following Rules 7 and 8.
- **Launch path.** Loom's `vscode` task replaces launch entries by name and keeps the rest. A generated hotswap entry would run on VS Code's default JVM, which rejects `-XX:+AllowEnhancedClassRedefinition`. So the Gradle task starts the game on JBR with a non-suspending debug port, and VS Code attaches to it.
- **Mixin agent.** The project has no mixins yet. The agent is still included, as Fabric documents, so future mixins can be hotswapped. Its JAR comes from the Gradle cache.

## Limits

- Redefined code takes effect the next time it runs. Code that already ran, such as `onInitializeClient` registrations, needs a restart to take effect again.
- The VS Code attach flow and automatic hot code replace were configured but not exercised through the VS Code interface. The JDWP redefinitions above use the same mechanism.
- Resource reloading with F3+T and `/reload` was not tested. The dev client reads resources from `build/resources/`, so rebuild resources with Gradle first.
- Only macOS on Apple silicon was tested. The script also pins the Intel macOS build, which is untested.
