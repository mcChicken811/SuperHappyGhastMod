**Created** 2026-12-14 20:05:32 UTC

**Last modified** 2026-12-14 22:23:32 UTC

# Development journal

**Journal entries must appear in reverse chronological order, with the newest at the top and the oldest at the bottom.**

Use a UTC timestamp and a short title for each entry. Record what changed, why, how it was checked, and any bugs,
flaky tests, workarounds, or open issues relevant to the next contributor.

## 2026-12-14 22:23:32 UTC — Hotswap code changes into the dev client

- The owner asked whether code changes reach a running dev client without a restart. They did not. `runClient` has no debugger. Under a debugger, the standard JDK 25 replaced a method body but rejected an added method. Wrote the [hotswap research report](research/hotswap-fabric-26-4-2026-12-14.md).
- Fabric documents hotswapping only for IntelliJ, using JetBrains Runtime with `-XX:+AllowEnhancedClassRedefinition` and the Mixin Java agent. Followed that guidance for VS Code with a [new hotswap section](code-base-setup.md#hotswap-code-changes) in the setup guide.
  - Added [scripts/install-hotswap-jbr.sh](../scripts/install-hotswap-jbr.sh). It pins JBR 25.0.5.1 b635.117 with JetBrains' SHA-512 checksums for both macOS architectures and installs it under the ignored `.gradle/jbr/`, following Rules 7 and 8.
  - Added the Loom run `clientHotswap` (`./gradlew runClientHotswap`). It runs on that JBR with the flag, the Mixin agent from the Gradle cache and a non-suspending debugger on localhost 5005. Its VS Code launch entry is disabled, because VS Code's default JVM rejects the JBR-only flag.
  - Locally added `java.debug.settings.hotCodeReplace: auto` and an **Attach to Minecraft Client (Hotswap)** entry under the ignored `.vscode/`. `./gradlew vscode` kept the attach entry and added a game test launch entry.
- **Checks.**
  - Verified the JBR archive checksum. Reran the installer through its checksum, extraction and cleanup path.
  - On JBR, both a standalone client and `runClientHotswap` applied an added method and its removal through `jdb`. The Mixin agent logged each redefinition.
  - The offline `build` passed with all five required game tests.
- **Not verified.**
  - The VS Code attach and automatic hot code replace were not exercised through the editor interface.
  - The Intel macOS JBR build and resource reloading with F3+T and `/reload` are untested.
- **Incident.** The owner's own `runClient` was running during testing. A Gradle init script meant to give my test client a separate folder had no effect, because Loom sets the working directory itself. For about a minute both clients shared `run/`.
  - The owner's session log up to 22:21 UTC was rotated into `run/logs/2026-12-14-4.log.gz`. Its later output goes to a deleted file, so it is not saved on disk.
  - `latest.log` and `debug.log` now contain test output, and my client rewrote `options.txt` on exit.
  - The setup guide now says to run one client at a time.
- The owner's open client was started from a shell on Java 26.0.1, not the documented JDK 25. It worked, but builds should still use JDK 25.
- Rule 7 and 8 notes. The Mixin agent JAR comes from `~/.gradle`, which is covered by the approved Gradle cache exception. Probe classes and logs stayed in the session's temporary scratch folder, and the probe game folder under `build/tmp/` was deleted.

## 2026-12-14 22:09:07 UTC — Require local project files and isolated setup

- Added Rules 7 and 8 to the [project rules](project-rule.md) with the owner's explicit consent. Project files must stay inside the project directory unless the owner explicitly approves an exception. All setup must happen in an isolated, project-local environment and must not change the computer's global setup.
- Updated the agent guide's rules summary and noted that the existing setup predates these rules. No build, Java or setup changes were made.
- **Approved exceptions to Rules 7 and 8.** At 22:10 UTC the owner explicitly approved keeping these three items, which were set up before the rules. No migration is needed.
  - JDK 25 comes from a global Homebrew install at `/opt/homebrew/opt/openjdk@25`.
  - The Gradle wrapper distribution, dependency caches and Loom's Minecraft files live in the user-level `~/.gradle`.
  - The Java extension pack is installed in a VS Code user profile.
  - These exceptions cover only these items. Any other global or out-of-project change still needs the owner's explicit permission.
- **Known documentation inconsistencies.** The owner said to leave these as they are for now.
  - `introduction.md` has no explicit open-decisions or next-steps section, though Rule 5 asks for both and the README says the guide covers them.
  - Before this entry, the introduction's **Last modified** time (21:23:35 UTC) was older than the 22:05 fireball commit that changed the project's state.
  - [The UMLDoclet evaluation](research/umldoclet-2026-12-14.md) says the download's SHA-512 was verified, but its script and the [setup guide](code-base-setup.md#generate-the-site) check a SHA-256 checksum.

## 2026-12-14 22:05:19 UTC — Add front-seat Happy Ghast fireballs

- Documented [FR-1](requirement/functional-requirement.md#defined-requirements), client and server responsibilities, controls and [manual checks](code-base-setup.md#verify-the-pilot-key). Updated the README and agent guide.
- Added the rebindable **Shoot Happy Ghast Fireball** action under Gameplay. Press V once per shot. The client ignores held repeats and checks the server supports the request.
- The client reports whether it selected a block. The server verifies the front seat, limits each ghast to one shot per tick and traces from the rider's eyes within normal block reach. A miss uses rider yaw and pitch. Vanilla large fireballs start at the ghast's eyes and can cause damage at close range.
- Testing exposed a difference between animated head rotation and the rider's current look direction. The server uses the latter. Fixed the test setup by pinning mock rotation and checking clearance before the shot hits the test arena wall.
- Added isolated Fabric game tests for seat changes, invalid riders, duplicate requests, block aiming, missing blocks and clearing the mount. The offline clean build passed, including JUnit, DocLint and all five required game tests.
- The opt-in graphical client test passed with a held V aimed at the sky and a second press aimed at stone. Remote multiplayer remains untested. Verified the release JAR includes the gameplay classes and translation, excludes game tests and has a matching Javadoc archive. Regenerated the local UMLDoclet site and checked its diagram links.

## 2026-12-14 21:11:31 UTC — Document UMLDoclet generation and viewing

- Added a [macOS walkthrough](code-base-setup.md#generate-and-view-umldoclet-documentation) covering JDK 25, a checksum-verified local JAR cache, regeneration after a clean build, browser navigation and SVG viewing in VS Code.
- Ran the generation commands from the project root. Verified the checksum, both HTML sites and all five embedded UML diagrams. Git ignores the cache and generated site. The standard build remains unchanged.

## 2026-12-14 21:09:37 UTC — Remove the manually maintained class diagram

- Removed the hand-written class diagram at the owner's request. Updated the guides and research notes to point to generated UMLDoclet diagrams. Kept the Mermaid startup sequence.
- Checked local Markdown links and confirmed no references to the deleted file remain. No build or Java changes.

## 2026-12-14 21:05:06 UTC — Exclude generated documentation from version control

- Confirmed that `build/` already excludes Gradle's HTML, SVG previews and archives. Added targeted ignores for exported Javadoc sites, `docs/generated/` and standalone `*-javadoc.jar` files. Updated the README and setup guide with output locations.
- Verified ignore rules with `git check-ignore --no-index`. The Mermaid Markdown, research reports and wrapper JAR remain trackable. No tracked paths match the exclusions. An offline `build --rerun-tasks` passed with DocLint, the discovery test and both class pages in the Javadoc JAR.

## 2026-12-14 21:04:36 UTC — Evaluate UMLDoclet 2.3.4 on JDK 25

- Tested the Maven Central artifact with the combined Gradle Javadoc inputs. Verified its checksum, five SVG files and their HTML embeds. Reproduced the [evaluation recipe](research/umldoclet-2026-12-14.md) on macOS.
- Kept the preview optional under `build/docs/uml/`. The class views describe signatures but omit the client logger usage and Fabric startup sequence. No third-party dependency was added to the standard build.

## 2026-12-14 21:02:13 UTC — Maintain startup and class diagrams in Mermaid

- Added an [initialization sequence](architecture/overview.md) and moved the class diagram out of the research report to keep one maintained copy. Linked both from the agent guide.
- Checked the diagram names and calls against Fabric metadata and the Java sources. Diagrams are maintained by hand when entry points or dependencies change.

## 2026-12-14 21:01:36 UTC — Validate API documentation with DocLint

- Enabled all DocLint groups on the Javadoc task and made error handling explicit. Documented both entry points, their public no-argument constructors and the shared constants. This cleared the six warnings.
- An isolated temporary source with a broken `@link` failed Javadoc as expected. The zsh probe used a reserved variable after that failure, so I inspected the Gradle log and ran the clean offline build separately. Both HTML pages, the Javadoc JAR and the Fabric test passed without documentation warnings.

## 2026-12-14 21:00:48 UTC — Include client classes in the API reference

- Extended Gradle's main Javadoc task with Loom's client sources and compile classpath. The runtime source sets remain separate.
- A clean offline build and discovery test passed. Verified that both initializer pages match the JAR contents and that the test class is absent. Six documentation warnings remain for the two entry points.

## 2026-12-14 21:00:24 UTC — Generate Javadoc on every build

- Enabled `withJavadocJar()` and included the preceding Javadoc research report. Gradle now builds HTML and a separate documentation archive, reusing unchanged outputs.
- Ran `./gradlew --offline clean build` on JDK 25. Verified the index and shared initializer page against the JAR and checked the Fabric test result. Four missing documentation warnings remain. Client coverage follows separately.

## 2026-12-14 20:56 UTC — Evaluate Javadoc and class diagrams

- Added the [research report](research/javadoc-class-diagrams-2026-12-14.md) with a Mermaid diagram of the current initializers. Linked the report from the setup guide and introduction.
- The default Javadoc task covered only shared code and logged four warnings. A temporary Gradle script added client sources and their compile classpath. Verified both pages in the generated HTML and Javadoc JAR. The combined task logged six documentation warnings. The tracked build remains unchanged.
- Checked the diagram against source and compiled dependencies. The initial `jdeps` run could not resolve Fabric interfaces until the Loader JAR was on the classpath. Its multi-release format required `--multi-release 25`. Confirmed local Mermaid support. No third-party tools were installed.

## 2026-12-14 20:50 UTC — Verify Minecraft 26.4 naming and source navigation

- Checked Fabric's Loom and migration guides against the 26.4 build. Added the [mappings report](research/fabric-26-4-mappings-2026-12-14.md) and linked it from setup and the agent guide.
- Verified the client JAR checksum and inspected the Happy Ghast class with JDK 25's `javap`. Readable names were present in both the original game and generated sources. The loader's mappings notice is expected.
- Checked document links and journal order. No build changes were needed.

## 2026-12-14 20:46 UTC — Commit the Fabric 26.4 development environment

- Included the Gradle wrapper, shared and client initializers, mod metadata, client resources, discovery test and Git exclusions. Included the previously approved research rule and all three research reports.
- Verified the Java extension pack installation and the owner's `java.compile.nullAnalysis.mode` setting of `automatic`. Updated the [setup guide](code-base-setup.md) and research notes so a fresh checkout can reproduce the editor configuration. Null analysis runs in VS Code only.
- Ran `./gradlew --offline clean build` on JDK 25. The discovery test passed. Verified Minecraft 26.4 and both entry points in the packaged JAR. Checked documentation links and the staged diff.
- The owner's local EULA setting is true. The server has yet to be tested beyond the EULA prompt. Editor settings, server files, game assets and build outputs stay local.

## 2026-12-14 20:45 UTC — Investigate the Java null analysis prompt

- Added the [null analysis report](research/java-null-analysis-2026-12-14.md) and indexed it in the agent guide. Recommended enabling workspace diagnostics.
- Checked the installed Red Hat Java extension, JSpecify documentation, the mod sources and the generated 26.4 Happy Ghast source. A controlling passenger can be absent. The exact dependency that triggered the notice is unconfirmed.
- No editor settings, Java code or build configuration changed. Verified local documentation links and entry order.

## 2026-12-14 20:41 UTC — Check VS Code support for Minecraft 26.4

- Compared Fabric's VS Code guide and 26.4 release notes with Microsoft's extension list. Documented the [extension check](research/vscode-fabric-26-4-2026-12-14.md) and linked it from setup and the agent guide.
- The Java pack and its relevant components were absent from all seven local VS Code profiles. Verified both Java launch configurations against the project name and Loom file. No extensions were installed or launched.
- Confirmed the owner set `eula=true` locally. The server was not restarted during this check.

## 2026-12-14 20:38 UTC — Set up Fabric for Minecraft Java 26.4

- Recorded the owner's 26.4 decision in [codebase setup](code-base-setup.md), the introduction and README. Added the checksum-verified Gradle 9.8.2 wrapper, Loom 1.19.7, Loader 0.20.1, Fabric API 0.169.4+26.4 and a Java 25 build. Used Homebrew JDK 25.0.2 for this session and left the default Java 26 installation alone.
- Chose `superhappyghast` as the mod ID, `io.github.mcchicken811` as the group and `0.1.0-SNAPSHOT` as the initial development version. Added shared and client initializers, a Fabric Loader discovery test and ignores for generated files. No gameplay logic yet.
- Both the clean build and offline rebuild passed with one test. Checked the JAR's expanded metadata, Java 25 classes and client resources. Generated local Minecraft sources, client assets and VS Code launch configurations.
- The first client run warned about a missing client resource directory. Added an empty English language file and confirmed the warning disappeared. Both client launches logged both initializers and loaded graphics and sound. Stopped each with Ctrl+C (exit 130) before entering a world. Online services returned HTTP 401 and Metal logged rendering warnings. Online play remains untested.
- The server loaded the common initializer, reported missing first-run settings and created `run/server.properties` and `run/eula.txt`. It stopped at the EULA check with `eula=false`. No server world was started.

## 2026-12-14 20:30 UTC — Research Minecraft versions for Fabric development

- Added the [Fabric version comparison](research/fabric-minecraft-versions-2026-12-14.md) and linked it from the agent guide. The report recommends testing 26.4 first. No project version or dependencies were pinned.
- The sandbox blocked the initial Modrinth lookup. Retried with approved network access, matched projects to builds, and checked the result against release-only and newest-project samples. Compared the findings with Fabric API downloads and official release notes.
- Verified the report counts, local links, UTC timestamps and journal order. The sample covers launch week, so player demand remains uncertain.

## 2026-12-14 20:27 UTC — Define the research report format

- Added Rule 6 at the owner's request and indexed `docs/research/` in the agent guide. Each assigned research task gets a separate Markdown report with an opening abstract summarizing the key findings.
- Verified the directory, document links, UTC timestamps and journal order. The directory is empty until the first report is written.

## 2026-12-14 20:24 UTC — Commit the initial project documentation

- Added the project rules, agent guide, setup notes, journal and two requirements documents after the owner's README commit (`3bfe449`). The README now links to the guide.
- Added the owner's rule for a concise introduction. Shortened the guide to highlight the project's status, open decisions and next steps. Updated setup notes to reflect Git tracking on `main`.
- Used blank lines between UTC fields to avoid trailing whitespace. Checked the document index, local links, timestamps, journal order and staged diff. There is no application test suite yet.

## 2026-12-14 20:21 UTC — Add the agent guide and documentation index

- Added [the starting guide](introduction.md) with a reading order, an index of all six documents and a pre-commit checklist.
- Defined the purpose of each requirements document and updated the setup guide. Gameplay behavior and performance targets remain open.
- Checked index coverage, relative links, UTC headers and journal order. No application tests are available yet.

## 2026-12-14 20:16 UTC — Add document timestamps and clarify journal order

- Added the UTC timestamp rule and applied it to all five documents using their filesystem creation times. Both requirements files remain placeholders.
- Clarified where to insert new entries. Checked the timestamps against file metadata and verified that entries run from newest to oldest.

## 2026-12-14 20:13 UTC — Establish the documentation workflow

- Recorded the owner's three [project rules](project-rule.md) and documented the [local environment and project setup](code-base-setup.md). Left both requirements files empty for future specifications.
- Inspected the workspace and checked macOS, CPU architecture, shell, Git, Java, Maven and Gradle availability. Maven runs on Java 25.0.2 while the shell defaults to Java 26.0.1. Gradle was absent from the shell path.
- Git status and history checks failed because the workspace has no Git repository. This entry records the initial setup before the first commit.
- Verified all seven internal links, the three numbered rules, the UTC timestamp format and the empty requirements files. No application build or tests could run because the workspace has no source code, build configuration or test suite.
