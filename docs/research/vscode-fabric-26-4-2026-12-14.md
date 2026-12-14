**Created** 2026-12-14 20:41:54 UTC

**Last modified** 2026-12-14 20:46:38 UTC

# VS Code extensions for Fabric on Minecraft Java 26.4

## Abstract

Install Microsoft's [Extension Pack for Java](https://marketplace.visualstudio.com/items?itemName=vscjava.vscode-java-pack) in the VS Code profile used for this project. It includes Gradle support and the Java debugger needed for the existing launch configurations. The Gradle wrapper works independently of VS Code.

## Official guidance

[Fabric's VS Code guide](https://docs.fabricmc.net/develop/getting-started/vscode/setting-up) lists the Java pack. Its version selector showed 26.3 on December 14. [Fabric's 26.4 release notes](https://fabricmc.net/2026/12/08/264.html) cover the updated build tools and specify no additional editor extension. Microsoft's pack includes Java language support, debugging, testing, project management and Gradle integration.

## Local checks

The default VS Code profile, six additional profiles and the local extension directory contained neither the pack nor the relevant Java or Gradle extensions. This is a snapshot taken before installation. The existing Minecraft Client and Minecraft Server configurations in `.vscode/launch.json` both use the Java debugger, match the Gradle project name and reference the local Loom launch file.

A follow-up check on December 14 confirmed that the Java pack 0.31.2, Red Hat Java 1.59.0, debugger, test runner and Gradle extension were installed. The owner enabled automatic null analysis for this workspace.

## Setup

Open Extensions with **⇧⌘X**, search for `@id:vscjava.vscode-java-pack` and install it in the project profile. Open the repository root and let the Gradle import finish. Use the JDK 25 path in [codebase setup](../code-base-setup.md). In Run and Debug, select **Minecraft Client** or **Minecraft Server** and press **F5**. Regenerate missing launch configurations with `./gradlew vscode`.
