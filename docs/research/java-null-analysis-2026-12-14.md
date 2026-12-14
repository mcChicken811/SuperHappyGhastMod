**Created** 2026-12-14 20:45:04 UTC

**Last modified** 2026-12-14 23:10:55 UTC

# Java null analysis in VS Code for Minecraft 26.4

## Abstract

**Automatic null analysis is enabled in this workspace.** VS Code found annotations that describe which references may be missing. The prompt alone does not identify a bug. Minecraft 26.4 uses these annotations, including on the Happy Ghast's controlling passenger. Checking them in the editor can catch a possible crash before launching the game.

## How it works

In Java, a reference can hold `null` when there is no object. Calling an instance method through that reference throws a [NullPointerException](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/NullPointerException.html). [Eclipse's Java analysis](https://help.eclipse.org/latest/topic/org.eclipse.jdt.doc.user/tasks/task-using_null_annotations.htm) uses annotations and control flow to check which paths through the code could allow such a call. It can also catch passing a possibly null argument to a method that requires a value.

[JSpecify](https://jspecify.dev/docs/user-guide/) defines these common annotations.

| Annotation | Meaning |
| --- | --- |
| `@Nullable` | The reference may be null. Handle that case before using the object. |
| `@NonNull` | The reference is expected to hold an object. |
| `@NullMarked` | Most unannotated reference types in the marked scope default to non-null. |

## Happy Ghast example

The local Minecraft 26.4 sources mark `HappyGhast.getControllingPassenger()` as nullable. Calling `ghast.getControllingPassenger().getName()` can crash when nobody is steering. Assuming `ghast` itself is present, this version handles both cases and reads the passenger only once.

```java
var pilot = ghast.getControllingPassenger();
String pilotName = pilot == null ? "No pilot" : pilot.getName().getString();
```

## What triggered the prompt

The installed Red Hat Java extension (1.59.0) recognizes JSpecify. Minecraft's local 26.4 dependency metadata lists `org.jspecify:jspecify:1.0.1`. No nullness annotations were found in the mod's own Java files. Minecraft is a likely source of the prompt, though the notification does not identify the exact dependency.

## Recommendation and limits

In VS Code Settings, select **Workspace** and search for `java.compile.nullAnalysis.mode`. [Red Hat's extension documentation](https://github.com/redhat-developer/vscode-java/blob/main/README.md) lists three modes. The default `interactive` asks when it detects annotations. Use `automatic` to enable the checks when available or `disabled` to opt out.

The setting affects Java diagnostics in VS Code. It does not add runtime checks. Since 23:10 UTC the Gradle build enforces null safety separately with NullAway, as described in the [NullAway report](nullaway-gradle-2026-12-14.md). Incomplete annotations can leave gaps or produce warnings that need review. Keep testing both occupied and unoccupied mounts when implementing riding logic.
