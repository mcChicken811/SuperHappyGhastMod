**Created** 2026-12-14 20:06:43 UTC

**Last modified** 2026-12-14 20:24:25 UTC

# Codebase setup

## Current state

As of 2026-12-14, this workspace contains only Markdown documentation.
The local `main` branch tracks `origin/main` on [GitHub](https://github.com/mcChicken811/SuperHappyGhastMod).
There is no source tree, build configuration, wrapper, test suite or automated documentation generator.

## Local environment

Run these checks from the project root. The versions below describe the
development machine on 2026-12-14. Project requirements are still open.

| Check | Command | Observed result |
| --- | --- | --- |
| Operating system and CPU | `sw_vers` and `uname -m` | macOS 26.7.1, arm64 |
| Shell | `zsh --version` | zsh 5.9 |
| Version control | `git --version` | Git 2.49.0 |
| Java runtime and compiler | `java -version` and `javac -version` | OpenJDK 26.0.1 and javac 26.0.1 |
| Java installations registered with macOS | `/usr/libexec/java_home -V` | 26.0.1, 24.0.2, 17.0.18, 11.0.26 and 1.8.461.11 |
| Maven | `mvn --version` | Maven 3.9.14 running on Homebrew Java 25.0.2 |
| Gradle | `command -v gradle` | No executable on the shell path |

Maven uses a different Java version from the shell on this machine. If a
build behaves differently across tools, check the runtime reported by the
build tool as well as `java -version`.

## Project commands

| Task | Status |
| --- | --- |
| Set up dependencies | No build tool, target runtime, or dependencies have been specified. |
| Compile, build and package | No tasks or output paths are defined. |
| Run and debug | No launch configuration or entry point exists. |
| Run tests | No test runner or test cases exist. |
| Generate documentation | The Markdown files in `docs/` are maintained by hand. |

When the project is scaffolded, replace these status notes with verified
commands, prerequisites, source and test locations, and output paths.

## Documentation workflow

- Read [project rules](project-rule.md) and the latest [journal entries](journal.md) before making changes.
- The [functional requirements](requirement/functional-requirement.md) and [performance requirements](requirement/performance-requirement.md) documents define the scope of each specification. Individual requirements are still open.
- For each commit, update the affected documentation, refresh its last-modified timestamps and insert a journal entry above the previous one. Use `date -u '+%Y-%m-%d %H:%M UTC'` for the timestamp.
- Use `git status --short` and `git diff --cached` to review the files and staged changes before committing.
