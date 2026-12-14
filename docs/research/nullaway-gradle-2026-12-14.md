**Created** 2026-12-14 23:10:55 UTC

**Last modified** 2026-12-14 23:10:55 UTC

# Enforcing null checks in the Gradle build

## Abstract

**Every Gradle compile now fails on likely null bugs in the mod's own code.** VS Code's null analysis was already on, but it ran only in the editor. The build now runs [NullAway](https://github.com/uber/NullAway) 0.14.4 through [Error Prone](https://errorprone.info/) 2.54.0, set to ERROR in JSpecify mode and limited to `@NullMarked` packages. All other Error Prone checks are off.

The first run found one real issue, a callback returning `null` where Minecraft requires a value, and one test that needed an explicit null check. Deliberate null dereferences failed the shared and client compiles, and the build passes on JDK 25 and 26.

## Choice

| Option | Verdict |
| --- | --- |
| Error Prone + NullAway via `net.ltgt.errorprone` and `net.ltgt.nullaway` | **Chosen.** It is a standard javac plugin with Gradle plugins, and it reads JSpecify annotations, which Minecraft 26.4 and our packages use. |
| Eclipse's compiler (the engine behind VS Code's check) in Gradle | Rejected. It would replace javac in a Loom build and has no maintained Gradle integration. |
| Checker Framework | Rejected. It is heavier and slower, and annotates more than this project needs. |

## Configuration

Versions are pinned in [gradle.properties](../../gradle.properties) and applied in [build.gradle](../../build.gradle).

| Component | Version | Released |
| --- | --- | --- |
| `net.ltgt.errorprone` Gradle plugin | 5.2.0 | 30 October 2026 |
| `net.ltgt.nullaway` Gradle plugin | 3.3.0 | 5 October 2026 |
| Error Prone core | 2.54.0 | 14 December 2026 |
| NullAway | 0.14.4 | November 2026 |

- `onlyNullMarked = true` checks only code in `@NullMarked` scopes. Each mod package has a `package-info.java` with that annotation. Test classes share those package names, so they are checked too.
- `jspecifyMode = true` enables JSpecify semantics, including generics. JDK 22 and newer need no extra javac flag for it.
- `error()` makes violations fail the build. `disableAllChecks = true` turns off Error Prone's other checks, so the build gains null checks and nothing else.
- Error Prone requires JDK 21 or newer. The plugin forks javac and passes the needed `--add-exports` flags itself.

## Verification

- The first build failed in `GhastFireballs.aimPoint`. The ray's "no hit" callback returned `null`, but Minecraft's `traverseBlocks` declares its result non-null. It now returns a miss result, as vanilla's `clip` does. A game test needed an explicit null check, because NullAway cannot tell that `assertTrue(hit != null, …)` stops the test.
- A temporary method dereferencing a `@Nullable` parameter failed `compileJava` (shared) and `compileClientJava` (client) with `[NullAway] dereferenced expression 'text' is @Nullable`. Removing it restored the build.
- The full build passed on Homebrew JDK 25.0.2, with JUnit, 7 game tests and DocLint. All four source sets also compiled on the shell's default Java 26.0.1.
- The release JAR contains no Error Prone or NullAway classes. They are compile-time only.

## Limits

- Calls into unannotated code, such as parts of the JDK and Fabric API, are not checked. NullAway treats their results as non-null.
- Gradle checks with javac and VS Code checks with Eclipse's compiler. Their messages can differ, so trust the Gradle build when they disagree.
- No source page states that Error Prone 2.54.0 is tested on JDK 25 or 26 specifically. The local builds above are the evidence. A later NullAway or JDK upgrade can report new errors in code that passed before.
- The plugin documentation does not mention Gradle's configuration cache. Builds with the cache enabled passed and reused cache entries normally.

## Sources

[gradle-errorprone-plugin](https://github.com/tbroyer/gradle-errorprone-plugin), [gradle-nullaway-plugin](https://github.com/tbroyer/gradle-nullaway-plugin), [NullAway README](https://github.com/uber/NullAway), [NullAway configuration](https://github.com/uber/NullAway/wiki/Configuration), [JSpecify support](https://github.com/uber/NullAway/wiki/JSpecify-Support), [Error Prone installation](https://errorprone.info/docs/installation), and the Error Prone and NullAway release notes.
