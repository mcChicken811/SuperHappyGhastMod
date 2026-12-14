**Created** 2026-12-14 20:56:06 UTC

**Last modified** 2026-12-14 21:00:24 UTC

# Javadoc and class diagrams for SuperHappyGhastMod

## Abstract

Use **JDK 25 Javadoc through Gradle** for the API reference and **Mermaid class diagrams in Markdown** for a small, reviewable view of the mod. VS Code already supports both Java hierarchy navigation and Mermaid preview. For diagrams that regenerate directly from Java, evaluate UMLDoclet separately.

At the start of this study, the `./gradlew javadoc` task covered only shared code. A temporary Gradle configuration successfully generated HTML and a Javadoc JAR for both shared and client classes. This report records the experiment. See the [setup guide](../code-base-setup.md) for the current build.

## View the mod today

Open this report in VS Code and press **⇧⌘V** on macOS to preview it. The dotted arrows with hollow triangles mean that each class implements a Fabric interface. The other arrow shows the client's dependency on the shared logger.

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

This diagram is a manually maintained snapshot. I checked the relationships against the two Java files and the compiled mod using [JDK 25 jdeps](https://docs.oracle.com/en/java/javase/25/docs/specs/man/jdeps.html). The [Fabric metadata](../../src/main/resources/fabric.mod.json) registers both initializers. The dependency arrow does not imply that one initializer launches the other.

## Which tool fits each question?

| Question | Tool | Maintenance |
| --- | --- | --- |
| What does a public type expose? | Javadoc HTML and its **Tree** page | Regenerate from declarations and documentation comments. |
| Which types implement this interface? | In VS Code, right-click a Java type and select **Show Type Hierarchy**. | Uses the current Java project index. |
| Which methods call this method? | VS Code **Call Hierarchy** | Uses indexed calls. Check Fabric entry points, event registrations and mixins separately. |
| How do the client and shared components relate? | A Mermaid class diagram like the one above | Update the Markdown when the design changes. |
| Can the build draw diagrams automatically? | [UMLDoclet](https://github.com/talsma-ict/umldoclet) embeds PlantUML diagrams in Javadoc. | Third-party integration. Test JDK 25 compatibility and rendering in CI before adopting it. |
| Can I generate a diagram from a Java package in an IDE? | [IntelliJ IDEA's Java Class Diagram](https://www.jetbrains.com/help/idea/class-diagram.html) | An alternative if the IDE's diagram feature is available. |

[UML](https://www.omg.org/spec/UML/2.5.1) is the formal modeling standard. [Mermaid](https://mermaid.js.org/syntax/classDiagram.html) is a text format that supports the relationships shown here. There is no single Fabric-mandated diagram tool. [VS Code's Markdown preview](https://code.visualstudio.com/docs/languages/markdown) and [GitHub Markdown](https://docs.github.com/en/get-started/writing-on-github/working-with-advanced-formatting/creating-diagrams) render Mermaid. The local VS Code 1.143.1 installation includes Mermaid Markdown Features and [Java navigation](https://code.visualstudio.com/docs/java/java-editing).

## What Javadoc automates

The [JDK 25 Javadoc tool](https://docs.oracle.com/en/java/javase/25/javadoc/javadoc-tool.html) turns declarations and documentation comments into searchable HTML. It can list signatures and inheritance without comments. Contributors supply the contract, including when a method runs, what may be null, which side can call it and any side effects. Avoid comments that just restate the method name.

The [VS Code Java extension](https://github.com/redhat-developer/vscode-java/blob/main/README.md) offers `java.codeGeneration.generateComments` for generated methods. It can provide a starting point. Use [JDK documentation comment syntax](https://docs.oracle.com/en/java/javase/25/docs/specs/javadoc/doc-comment-spec.html) and review the rendered result. For this codebase a useful class description would explain that shared initialization runs on both the client and the dedicated server.

## What the build actually does

The [Gradle Java plugin](https://docs.gradle.org/current/userguide/java_plugin.html) supplies `javadoc`. [Fabric Loom](https://docs.fabricmc.net/develop/loom/) splits this project into `main` and `client`. Fabric's own [26.2 API build](https://github.com/FabricMC/fabric-api/blob/26.2/build.gradle) provides a published example of combining both sets. I tested the approach locally against this project's **Minecraft 26.4, Loom 1.19.7, Gradle 9.8.2 and JDK 25.0.2**.

| Check | Result |
| --- | --- |
| `./gradlew --offline javadoc` | Wrote `build/docs/javadoc/index.html` with only `SuperHappyGhast`. Four warnings. |
| `./gradlew --offline build --dry-run` | The original build skipped Javadoc generation entirely. |
| Temporary combined Javadoc task | Generated pages for both initializers. Six warnings about missing comments and implicit constructors. |
| Temporary build with `withJavadocJar()` | The build succeeded. The documentation JAR contained the index and both class pages. |

### Proposed Gradle changes

To adopt automatic generation, add this block after the Loom source sets are configured in [build.gradle](../../build.gradle). The preview used the same source and classpath additions with separate output directories under `build/reports/`.

```groovy
def clientSources = sourceSets.client
tasks.named('javadoc', Javadoc) {
    source clientSources.allJava
    classpath += clientSources.compileClasspath
    options.encoding = 'UTF-8'
}
```

For **HTML only**, run `./gradlew javadoc` locally or `./gradlew build javadoc` in CI. For **automatic packaging on every build**, also add `withJavadocJar()` alongside `withSourcesJar()` in the existing `java` block. The standard output is a separate `-javadoc.jar` under `build/libs/`. Install only the mod JAR in Minecraft.

Keep [DocLint](https://docs.oracle.com/en/java/javase/25/docs/specs/man/javadoc.html) enabled. Review the current warnings before considering a strict warnings policy. Keep generated HTML, Minecraft sources and binary artifacts out of Git. Track the comments, Gradle configuration and small diagrams instead. An offline run requires previously cached dependencies.

## Limits of the experiment

The combined preview is local and will disappear on `clean`. The original `javadoc` task covered only `main`. No VS Code extensions or third-party doclets were installed. The Mermaid diagram reflects the current source and bytecode. It does not update itself or show runtime mixin injection. A dependency graph from `jdeps` can help verify edges, but it does not describe their UML semantics.
