**Created** 2026-12-14 21:04:36 UTC

**Last modified** 2026-12-14 21:04:36 UTC

# UMLDoclet evaluation for Fabric 26.4

## Abstract

**UMLDoclet 2.3.4 works locally on JDK 25.** It added five SVG diagrams to a second copy of the combined Javadoc. Use it on demand for detailed class and package views. Keep the standard HTML and Javadoc JAR as the default build outputs. The [Mermaid diagrams](../architecture/overview.md) explain runtime startup and dependencies that signatures alone cannot capture.

## Evidence

I downloaded the [2.3.4 artifact from Maven Central](https://repo.maven.apache.org/maven2/nl/talsmasoftware/umldoclet/2.3.4/), verified its SHA-512 against the published checksum and ran the [UMLDoclet entry point](https://github.com/talsma-ict/umldoclet/blob/main/usage.md) in headless mode. The input was Gradle's Javadoc argument file with only its output directory removed. That preserved both source sets, their compile classpath, UTF-8 and DocLint.

| Generated view | Files verified in `build/docs/uml/` |
| --- | --- |
| Class details | `SuperHappyGhast.svg` and `SuperHappyGhastClient.svg` show their Fabric interfaces and initialization methods. |
| Package contents | Each package has a `package.svg` embedded in its summary. |
| Package dependencies | The index embeds `package-dependencies.svg` with mod and external packages. |

I followed the five HTML object references, parsed each SVG as XML and checked its text. A second run also succeeded. The test used local rendering on Apple silicon without a PlantUML server or a system `dot` executable on PATH. Other operating systems and hosted CI were not tested.

## Reproduce the preview

From the project root with JDK 25 active, download the JAR to a temporary directory and set `UMLDOCLET_JAR` to its full path. The following macOS shell commands check the tested artifact and generate a separate site.

```sh
(
    set -eu
    : "${UMLDOCLET_JAR:?Set UMLDOCLET_JAR to the downloaded 2.3.4 JAR}"
    expected=43e0f69c5b0c1404ae614ba7d49083c554458a6ff99f57558e394fbb50cf8cbb
    printf '%s  %s\n' "$expected" "$UMLDOCLET_JAR" | shasum -a 256 -c -
    ./gradlew javadoc --rerun
    sed '/^-d /d' build/tmp/javadoc/javadoc.options > build/tmp/javadoc/uml.options
    javadoc -J-Djava.awt.headless=true -docletpath "$UMLDOCLET_JAR" \
        -doclet nl.talsmasoftware.umldoclet.UMLDoclet \
        -d build/docs/uml @build/tmp/javadoc/uml.options
)
```

Open `build/docs/uml/index.html` and select a package or class. The preview is disposable. Run the commands again after a clean build or changes to the Java API. Gradle's temporary argument file is an implementation detail, so check its path and format again when upgrading Gradle.

## Decision

The doclet adds useful detail for a larger API, but the two current entry points fit in one [class diagram](../architecture/class-diagram.md). The generated class views omit the client method's use of the shared logger. Neither the invocation order nor Fabric's environment selection appears in the type signatures. Reconsider an automated optional task if the number of packages grows or the team needs published diagram pages.
