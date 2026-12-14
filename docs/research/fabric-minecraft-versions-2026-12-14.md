**Created** 2026-12-14 20:30:29 UTC

**Last modified** 2026-12-14 20:30:29 UTC

# Which Minecraft version leads Fabric mod development?

## Abstract

**Minecraft Java 26.4 led recent Fabric development on Modrinth as of December 14, 2026.**
Of 1,957 projects with a recent Fabric build, 1,335 (68.2%) listed 26.4 and
424 (21.7%) listed 26.3 on their latest build. I recommend **26.4** for
SuperHappyGhastMod's first prototype. The release is six days old, so this
snapshot captures a wave of updates. Player demand may settle differently.

## What developers are targeting

Each row counts projects whose latest sampled Fabric build explicitly supports
that Minecraft version. One build can support multiple versions, so the
percentages overlap.

| Minecraft Java | Projects | Share of sample |
| --- | ---: | ---: |
| 26.4 | 1,335 | 68.2% |
| 26.3 | 424 | 21.7% |
| 1.21.1 | 184 | 9.4% |
| 26.2 | 174 | 8.9% |
| 26.1.2 | 156 | 8.0% |
| 1.21.11 | 150 | 7.7% |

Two checks support the lead. Among builds marked as releases, 1,200 of 1,714
(70.0%) supported 26.4. In a separate search sorted by newest projects, 162 of
244 qualifying builds (66.4%) supported 26.4 and 97 (39.8%) supported 26.3.
The two searches overlap and are counted separately.

## What players are downloading

The December 13 builds of Fabric API 0.169.4 had about
[53,500 downloads for 26.3](https://www.curseforge.com/minecraft/mc-mods/fabric-api/files/10272921)
and [43,700 for 26.4](https://www.curseforge.com/minecraft/mc-mods/fabric-api/files/10273003)
on CurseForge at the time of review. This comparison covers a single library
and a short window. Modpack installs and repeated downloads can affect it.

Before 26.4 launched, 26.3 led with 22.1% of Fabric downloads in
[GBTI's October 17–24 study of 500 popular Modrinth mods](https://gbti.network/articles/what-is-the-most-used-version-of-minecraft-java/).
Neither dataset establishes a current count of active players. If players
request support for another version, **26.3** is the first one I would evaluate.

## Implications for SuperHappyGhastMod

- **Start with 26.4.** [Fabric's December 8 release notes](https://fabricmc.net/2026/12/08/264.html) recommend Loom 1.19 and Gradle 9.8.0. Fabric API already has a stable build for [Minecraft 26.4](https://www.curseforge.com/minecraft/mc-mods/fabric-api/files/10273003).
- **Check for a stable hotfix before pinning dependencies.** Mojang published [26.4.1 Release Candidate 2](https://www.minecraft.net/ja-jp/article/minecraft-26-4-1-release-candidate-2) on December 14. Test any stable update with the required libraries before declaring compatibility.
- **Keep the native Happy Ghast.** [Mojang added it in 1.21.6](https://www.minecraft.net/en-us/article/minecraft-java-edition-1-21-6). Older targets such as 1.21.1 and 1.20.1 would require a backport. For a 1.21.x audience, 1.21.11 includes the mob, but supporting it alongside 26.4 crosses [the change to unobfuscated game code](https://docs.fabricmc.net/develop/porting/mappings/).

## How to repeat the comparison

1. At about 20:29 UTC on December 14, I queried [Modrinth project search](https://docs.modrinth.com/api/operations/searchprojects/) via `GET /v2/search` with `facets=[["project_type:mod"],["categories:fabric"]]`. I requested 100 results per page, taking 20 pages sorted by `index=updated` and 10 by `index=newest`.
2. Within each search, I checked for duplicate project IDs and looked up the `latest_version` IDs using [Modrinth's versions endpoint](https://docs.modrinth.com/api/operations/getversions/). I matched each version to its project and kept builds listing `fabric` in `loaders` with a publication time from December 8 at 00:00 UTC through collection.
3. I counted each exact entry in `game_versions` once per project. The main comparison includes alpha, beta and release builds. The release-only check uses `version_type=release`.

This is a rolling sample. A project that published separate builds for several
Minecraft versions contributes only its latest one. A newer build for another
loader can hide a recent Fabric build. Recheck after the launch rush and before
committing to a second supported version.
