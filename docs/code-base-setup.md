**Created** 2026-12-14 20:06:43 UTC

**Last modified** 2026-12-18 00:12:38 UTC

# Codebase setup

## Development target

On December 14, 2026, the project owner selected **Minecraft Java Edition 26.4 with Fabric** following the [version comparison](research/fabric-minecraft-versions-2026-12-14.md). The mod declares exact compatibility with 26.4. Test other game versions before extending that declaration.

| Component | Project version | Where to change it |
| --- | --- | --- |
| Minecraft | 26.4 | `minecraft_version` in [gradle.properties](../gradle.properties) |
| Fabric Loader | 0.20.1 | `loader_version` in the same file |
| Fabric API | 0.169.4+26.4 | `fabric_api_version` |
| Fabric Loom | 1.19.7 | `loom_version` |
| Gradle | 9.8.2 | [Wrapper configuration](../gradle/wrapper/gradle-wrapper.properties) |
| Java | JDK 25 | [build.gradle](../build.gradle) targets Java 25 bytecode |
| Error Prone and NullAway | 2.54.0 and 0.14.4 | `errorprone_version` and `nullaway_version`, with their plugin versions |

The build follows [Fabric's setup guide](https://docs.fabricmc.net/develop/getting-started/creating-a-project), [26.4 release guidance](https://fabricmc.net/2026/12/08/264.html) and [26.4 example project](https://github.com/FabricMC/fabric-example-mod/tree/26.4). It uses a stable Loom patch and the example's Gradle wrapper version. Minecraft 26.4 ships unobfuscated, so the build uses `net.fabricmc.fabric-loom` and ordinary `implementation` dependencies without a mappings step.

The loader may log `Mappings not present!` at INFO level. This is expected for 26.4. See the [mappings check](research/fabric-26-4-mappings-2026-12-14.md) for the verified Happy Ghast class and method names.

## First run

Run commands from the repository root. Use the included wrapper (`gradlew.bat` on Windows). The first build needs network access to fetch Gradle, Minecraft and the Fabric dependencies.

The development Mac runs macOS 26.7.1 on Apple silicon. The default shell uses Java 26.0.1. To use the verified Homebrew JDK 25.0.2 for this shell session, run the following commands. On other machines, set `JAVA_HOME` to the local JDK 25 installation instead.

```sh
export JAVA_HOME=/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"
./gradlew --version
./gradlew build
```

Check the launcher and daemon JVMs in the version output. In the IDE, open the repository root as a Gradle project, select the wrapper and set both the project SDK and Gradle JVM to JDK 25. Use `./gradlew genSources` for local Minecraft source navigation, then refresh the Gradle project.

## VS Code

The development Mac has Microsoft's [Extension Pack for Java](https://marketplace.visualstudio.com/items?itemName=vscjava.vscode-java-pack) 0.31.2 installed. The project owner enabled **automatic null analysis** in this workspace. VS Code uses it to flag potential null dereferences as you type. Gradle enforces null safety separately with NullAway (see [Null checking](#null-checking)). The two checkers can word problems differently, so trust the Gradle build when they disagree.

To reproduce the setup on a fresh checkout, follow these steps.

1. Install the Java extension pack in the active profile and let the Gradle project import finish.
2. In **Settings → Workspace**, set `java.compile.nullAnalysis.mode` to `automatic`. See the [Happy Ghast passenger example](research/java-null-analysis-2026-12-14.md) for what the check catches.
3. Run `./gradlew vscode` to generate launch configurations. In **Run and Debug**, select **Minecraft Client** or **Minecraft Server** and press **F5**.
4. For hotswapping, set `java.debug.settings.hotCodeReplace` to `auto` in the workspace settings. Add the attach configuration from [Hotswap code changes](#hotswap-code-changes) to `.vscode/launch.json`.

Git ignores `.vscode/` and `run/`. Each checkout has its own editor settings, launch files, server properties and EULA choice. See the [extension check](research/vscode-fabric-26-4-2026-12-14.md) for the components included in the pack.

## Commands

| Command | Purpose |
| --- | --- |
| `./gradlew classes clientClasses` | Compile shared and client sources and process resources. |
| `./gradlew test` | Run [Fabric Loader JUnit tests](https://docs.fabricmc.net/develop/automatic-testing). Open `build/reports/tests/test/index.html` for results. |
| `./gradlew runGameTest` | Run Fabric server game tests in an isolated test world. These also run during `build`. |
| `./gradlew -PclientGameTests runClientGameTest` | Launch the graphical client tests in temporary worlds, with real key presses and screenshots. Requires a graphical session. |
| `./gradlew -PgameTests=shields runGameTest` | Run only some game test sections, on the server or, with `-PclientGameTests runClientGameTest`, the client. See [Run selected game tests](#run-selected-game-tests). |
| `./gradlew -PcompatMods=sodium,iris runClient` | Run with other mods loaded. See [Test with other mods](#test-with-other-mods). |
| `./gradlew javadoc` | Generate the combined `main` and `client` API reference at `build/docs/javadoc/index.html`. Test and game sources are excluded. |
| `open build/docs/uml/index.html` | View [UMLDoclet diagrams](#generate-and-view-umldoclet-documentation) on macOS after generating the site. |
| `./gradlew clean build` | Rebuild from scratch, run checks and package the mod, sources and Javadoc in `build/libs/`. |
| `./gradlew vscode` | Generate local VS Code launch configurations. Use Run and Debug to launch a configuration with breakpoints. |
| `./gradlew configureClientLaunch` | Prepare the launch files and download game assets without opening the client. |
| `./gradlew runClient` | Launch the development client. Look for both initialization messages in `run/logs/latest.log`. |
| `./gradlew runServer` | Launch a dedicated development server. The first run stops for the Minecraft EULA. Review `run/eula.txt` before deciding whether to accept it. |
| `./gradlew runClient --debug-jvm` | Suspend startup for a Java debugger on localhost port 5005. Attach from the IDE. |
| `./scripts/install-hotswap-jbr.sh` | Install the pinned JetBrains Runtime into `.gradle/jbr/` for hotswapping. Run once per checkout. |
| `./gradlew runClientHotswap` | Launch the development client on JetBrains Runtime with the debugger port open. See [Hotswap code changes](#hotswap-code-changes). |
| `./gradlew tasks --all` | List available Gradle and Loom tasks. |

The current installable artifact is `build/libs/better-happy-ghast-mod-0.1.0-SNAPSHOT.jar`. Install it alongside Fabric API for 26.4 on a Fabric Loader installation. The `-sources.jar` and `-javadoc.jar` are for development. Each build also generates or reuses `build/docs/javadoc/index.html`. The development client and server use `run/` for local game data.

A local development client can log HTTP 401 responses for profile, Realms and signaling services. Check for `Better Happy Ghast Mod initialized` and `Better Happy Ghast Mod client initialized` to verify local startup. These messages do not verify online play.

Run one development client at a time. Every client task uses `run/`, so a second client rotates the first one's `latest.log`, writes to the same `debug.log` and rewrites `options.txt` when it exits.

## Run selected game tests

The full client suite takes about two minutes, because each test class builds its own world. To check a change in one area, run only that area's sections.

```sh
./gradlew -PgameTests=seats runGameTest                          # server tests for seats
./gradlew -PclientGameTests -PgameTests=seats runClientGameTest  # client tests for seats, about 30 seconds
./gradlew -PclientGameTests -PgameTests=shields,seats runClientGameTest
```

`-PgameTests` takes a comma-separated list of sections. A section matches every game test class whose name contains it, ignoring case and dashes. The same list filters both server and client tests:

| Section | Server class | Client class |
| --- | --- | --- |
| `fireball` | `GhastFireballsGameTest` | `FireballKeyGameTest` |
| `forms` | `GhastFormsGameTest` | `GhastFormsClientGameTest` |
| `sleep` | `GhastSleepGameTest` | `GhastSleepClientGameTest` |
| `armor` | `GhastArmorGameTest`, `GhastArmorEnchantingGameTest` | `GhastArmorClientGameTest`, `GhastArmorEnchantingClientGameTest`, `GhastArmorLayersClientGameTest` |
| `rider-controls` | `GhastRiderControlsGameTest` | `GhastRiderControlsClientGameTest` |
| `shields` | `GhastShieldsGameTest` | `GhastShieldsClientGameTest` |
| `mob-target` | `GhastMobTargetGameTest` | None |
| `inertia` | `GhastInertiaGameTest` | `GhastInertiaClientGameTest` |
| `seats` | `GhastSeatsGameTest` | `GhastSeatsClientGameTest` |
| `deck` | `GhastDeckGameTest`, `GhastDeckEdgeCasesGameTest`, `GhastDeckCollisionGameTest`, `GhastDeckParityGameTest`, `GhastDeckBedsGameTest` | `GhastDeckClientGameTest`, `GhastDeckBedsClientGameTest`, `GhastDeckLightClientGameTest`, `GhastDeckRedstoneClientGameTest`, `GhastDeckCollisionClientGameTest`, `GhastDeckServerClientGameTest` |
| `rocket` | `GhastRocketsGameTest` | `GhastRocketsClientGameTest` |
| `flight` | `GhastFlightGameTest` | `GhastFlightClientGameTest`, `GhastFlightAimClientGameTest`, `GhastFlightLockClientGameTest`, `GhastFlightCrosshairClientGameTest` |
| `hover` | None. The server's part is in `GhastFlightGameTest` | `GhastHoverClientGameTest` |
| `camera` | None. The server's part is in `GhastFireballsGameTest` | `GhastCameraClientGameTest`, `GhastCameraBuildClientGameTest`, `GhastCameraMotionClientGameTest` |
| `ropes` | None. The pull is in `GhastFlightGameTest` | `GhastRopesClientGameTest` |

### Test on a dedicated server

`GhastDeckServerClientGameTest` runs in single player unless you accept the [Minecraft EULA](https://aka.ms/MinecraftEULA), which a dedicated server needs. Accepting it is your own choice, so no script or agent should do it for you. The owner accepted it for this project on 2026-12-14, in `run/eula.txt`, and confirmed it for this test on 2026-12-16. The test has its own folder and doesn't read that file, so pass the flag:

```sh
./gradlew -PclientGameTests -PgameTests=deckserver -PminecraftEula=true runClientGameTest
```

The test then joins a real server on this computer. Its files, `eula.txt` included, stay in `build/run/clientGameTest/`.

### Test two players

`GhastTwoPlayersClientGameTest` starts a second game beside the first, and lets both play on one dedicated server. It needs the EULA flag too, and does nothing without it:

```sh
./gradlew -PclientGameTests -PgameTests=twoplayers -PminecraftEula=true runClientGameTest
```

- The first game runs the test and the server. `SecondPlayer` starts the second one, with its files in `build/run/clientGameTestGuest/`, and tells it what to do over a local socket. Its log is `output.log` there.
- Every scene runs twice: directly, and through `SlowLink`, which delays the second player by 150 to 190 milliseconds each way.
- Both games and the server need about 4 GB of free memory, and the test takes about four minutes.
- Keep the class first in the list of client tests in `fabric.mod.json`. The second game runs it too, and then ends before any other test.

### Pick a test class

To pick one class, use its whole name, such as `-PgameTests=GhastShieldsClientGameTest`. New test classes join a section automatically when their name contains its word. Name them `Ghast<Feature>GameTest` and `Ghast<Feature>ClientGameTest`, and register them in [the test mod's fabric.mod.json](../src/gametest/resources/fabric.mod.json) as usual.

In client tests that look through the pilot's eyes, open `ClientOptions.ownView()` before the world. Otherwise boarding switches to third person.

In server tests, make players with `MockPlayers.survival`, which puts them inside the arena. If mobs have to find the player by themselves, use `MockPlayers.survivalInLevel` and take the player out again with `leave`. Vanilla makes them at the world's origin, and a rider who starts there picks up other tests' dropped items.

To run single server tests, pass vanilla's test selector, which accepts `*` and `?`. A test's ID is `superhappyghast-test:` followed by its class and method names joined by `_`. Fabric adds an underscore only where a lower-case letter meets a capital, then lower-cases everything, so `shieldsShareACooldown` becomes `shields_share_acooldown`.

```sh
./gradlew -PgameTests=shields -PgameTestFilter='superhappyghast-test:ghast_shields_game_test_raised_shield_bounces_an_arrow_and_wears' runGameTest
./gradlew -PgameTestFilter='superhappyghast-test:ghast_seats_*' runGameTest
```

How it works and what to expect:

- **The filter.** Fabric finds game tests through the `fabric-gametest` and `fabric-client-gametest` entrypoints in the test mod's `fabric.mod.json`. With `-PgameTests`, [build.gradle](../build.gradle) removes the unselected classes from the processed copy under `build/`, so they never load. The source file is unchanged. The build prints the classes it kept, such as `Game test sections [seats]: [GhastSeatsGameTest, GhastSeatsClientGameTest]`.
- **Errors.** If no class matches, the build stops with an error. `-PgameTestFilter` sets Fabric's `fabric-api.gametest.filter` property. If it matches nothing, the server exits with "Test selection matcher found no tests".
- **The extra vanilla test.** Every server run also includes one built-in `minecraft:` test, so `-PgameTests=seats` reports 5 tests for the 4 seat tests.
- **Screenshots.** Fabric empties `build/run/clientGameTest/screenshots/` at the start of each client run, so a filtered run leaves only that section's screenshots.
- **`build`.** `./gradlew build` honours `-PgameTests` too. Run it without the property before committing, so the whole server suite runs.

## Test with other mods

Run `./scripts/install-compat-mods.sh` once. It downloads pinned mods and shader packs into `.gradle/compat/` and checks their checksums. Then load them into any run with `-PcompatMods`:

```sh
./gradlew -PcompatMods=lithium,krypton runGameTest
./gradlew -PclientGameTests -PcompatMods=sodium,iris -PshaderPack=complementary -PgameTests=deck runClientGameTest
./gradlew -PcompatMods=sodium,iris runClient
```

- `-PcompatMods` takes names from `.gradle/compat/mods/` without `.jar`, or `all`. Some need others: `iris` and `sodium-extra` need `sodium`, and `moreculling` needs `cloth-config`.
- `-PshaderPack` turns on a pack from `.gradle/compat/shaderpacks/` in the client game tests. It needs `iris`.
- **Look at the screenshots** in `build/run/clientGameTest/screenshots/`. Rendering problems rarely fail a test.
- To test a new version, change its line in the script and delete the old file.

The [compatibility report](research/mod-compatibility-2026-12-15.md) lists what was tested and fixed. Mixins into other mods go in the `client.compat.mixin` package and [their own config](../src/client/resources/superhappyghast.compat.mixins.json), which does nothing when the mod is missing.

## Hotswap code changes

`./gradlew runClient` has no debugger attached, so code changes need a restart. Use the hotswap client to apply changes to the running game instead. It follows [Fabric's hotswapping guidance](https://docs.fabricmc.net/develop/getting-started/intellij-idea/launching-the-game) with a project-local [JetBrains Runtime](https://github.com/JetBrains/JetBrainsRuntime). See the [hotswap research](research/hotswap-fabric-26-4-2026-12-14.md) for test results.

1. Run `./scripts/install-hotswap-jbr.sh` once per checkout. It downloads JBR 25.0.5.1 (b635.117), verifies its SHA-512 checksum and installs it under `.gradle/jbr/`. It does not change any global settings. On platforms other than macOS, install JBR inside the project and pass `-Photswap_jbr_home=<Java home>` to Gradle.
2. Close any other development client. Then run `./gradlew runClientHotswap` in a terminal. The game starts on JBR with `-XX:+AllowEnhancedClassRedefinition`, the Mixin hotswap agent and a debugger port on localhost 5005. It does not wait for a debugger.
3. In VS Code, select **Attach to Minecraft Client (Hotswap)** in **Run and Debug** and press **F5**. Save a Java file. With `java.debug.settings.hotCodeReplace` set to `auto`, VS Code compiles the change and replaces the class in the running game.

Add this entry to the `configurations` list in `.vscode/launch.json`. `./gradlew vscode` keeps entries with other names.

```json
{
    "type": "java",
    "name": "Attach to Minecraft Client (Hotswap)",
    "request": "attach",
    "hostName": "localhost",
    "port": 5005,
    "projectName": "superhappyghast"
}
```

| Change | What to do |
| --- | --- |
| Method bodies, including event lambdas | Save. The new code runs the next time the method is called. |
| Added or removed methods and fields, or changed signatures | Save. JBR applies these changes. The standard JDK rejects them. |
| Code that already ran, such as registrations in `onInitializeClient` | Restart the client. Hotswapping does not run initializers again. |
| Files under `assets/` | Run `./gradlew processClientResources`, then press F3+T in game. Not yet verified. |
| Files under `data/` | Run `./gradlew processResources`, then use `/reload` in a world. Not yet verified. |

If VS Code reports that hot code replace failed, restart `runClientHotswap`. The debugger port only accepts local connections. Fabric recommends IntelliJ IDEA for mod development. Its run configurations can use the same JBR and options.

## Verify the pilot key

Use a disposable world because vanilla large fireballs can damage nearby entities and terrain. For multiplayer, install the mod and Fabric API on both sides. The client skips shot requests if the server does not support them.

1. Take the front seat of a Happy Ghast. The experience bar becomes the jump bar. Look up at empty sky, hold **V** for half a second and release. Expect the bar to fill, then turn into the cooldown bar, and one large fireball to travel in your look direction. Holding longer makes the bar drain slightly before you release.
2. Tap **V** quickly several times. Taps during the cooldown do nothing. The shots that do fire are small and barely harmful.
3. Look horizontally at a block about 10 blocks away at rider eye level. It can be beyond the selection outline's reach. Press **V** again. The shot should leave the ghast's mouth and rise toward that point. The ghast should show red eyes and an open mouth for half a second, as seen from another player or in front third-person view (F5).
4. With a second player, check that only the front rider can fire. Have the front rider dismount: the other rider keeps their seat and can't fire until they get off and click the ghast's face to sit in front.

To change the key, find **Shoot Happy Ghast Fireball** under **Controls → Key Binds → Better Happy Ghast Mod**. The [client game test](../src/gametest/java/io/github/mcchicken811/superhappyghast/FireballKeyGameTest.java) exercises the first two steps with the default binding. It checks the charge bar, the cooldown and the shooting face. It saves screenshots under `build/run/clientGameTest/screenshots/`: idle, charging and shooting views, plus a size comparison of charged and vanilla fireballs. The [server game tests](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastFireballsGameTest.java) use simulated riders for the seat change, the mouth position and the view ray. Barriers enclose each server test about 10 blocks across, so those tests use a short aim range or aim at a block inside the arena.

## Verify feeding and forms

1. Ride a Happy Ghast holding 64 bone blocks and right-click repeatedly. Blue particles at the mouth should grow with each feed.
2. On the 64th, the ghast turns a full circle, sprays blue particles and disappears in smoke. It comes out as a bone ghast with blue eyes. Charged shots are now blue soul fireballs.
3. Feed dragon's breath for a dragon ghast. Feeding switches to purple particles, the bottles come back, and shots leave dragon's breath that can be bottled. Snow blocks turn it back to normal.
4. Feed a few of one food, then one of another. The count restarts. Snow blocks to a normal ghast are refused and stay in your hand.
5. Dismount, hold food and stand facing the ghast's mouth to right-click it. To check following, ride the ghast for a while, dismount, and have a second player hold food closer to it. The ghast should float toward you.

The [forms client test](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastFormsClientGameTest.java) covers steps 1 to 3 and saves screenshots of feeding, the turn, the smoke and each form shooting. The [forms server tests](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastFormsGameTest.java) cover the rules, the projectiles and the choice of whom to follow.

## Verify sleeping

1. Ride a harnessed Happy Ghast, get off, and right-click its mouth with a snowball. It holds still, its mouth opens and closes, and Zs drift out of it. It no longer floats away.
2. Feed it two more and wait: it sleeps three minutes in all, then floats off again.
3. Feed it again, sit in a back seat: it sleeps on. Take the front seat: it wakes at once, and its face is its own again.
4. Make a bone ghast and a dragon ghast. Bones put the first to sleep and end stone the second, each with a snoring face in its colours. Each refuses the others' sleep food.

`GhastSleepClientGameTest`, section `sleep`, does this with a real click and screenshots of every form. `GhastSleepGameTest` covers the rules.

## Verify armour

1. Craft armour from 8 of a material around a harness, then ride a Happy Ghast and press the inventory key (**E**). The ghast's screen should open with its harness and an empty armour slot.
2. Shift-click the armour from your inventory. It should appear on the ghast under the harness, standing off the skin: look up at a lower corner, where the skin shows between the skirt's flaps and behind the armour's edge. Walk round it, and nothing should flicker or poke through. Take the harness off, and the armour stays. Vanilla chestplates and horse armour should not fit.
3. Let something hurt the ghast. It should take less damage than without armour, and the armour's durability should drop. Kill the ghast in a test world to see the armour drop.
4. Dye leather Happy Ghast armour at a crafting table and check that the worn colour changes.
5. In survival, enchant a piece at an enchanting table, and put a book of Unbreaking on another at an anvil. A book of Mending or Feather Falling gives no result.

The [layers client test](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastArmorLayersClientGameTest.java) measures the layers and photographs them close by, with everything else that sits on a ghast. Look at its screenshots after changing the model or the art. The [armour client test](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastArmorClientGameTest.java) covers steps 1, 2 and 4 with real key presses and shift-clicks, and saves screenshots. The [armour server tests](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastArmorGameTest.java) cover the stats, damage, wear, drops, slot rules and recipes. The [enchanting tests](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastArmorEnchantingGameTest.java) cover step 5.

## Verify rider controls

1. Ride a harnessed Happy Ghast. The prompt above the hotbar should read "Press Z to leave Happy Ghast".
2. Hold **Space** and then **Left Shift**. The ghast should rise and then sink at the same speed, and Shift should not dismount you.
3. Press **Z** to leave. Rebind **Leave Happy Ghast** or **Descend Happy Ghast** under **Controls → Key Binds → Better Happy Ghast Mod**, board again and check that the prompt names the new key. The controls screen should not mark Left Shift as a conflict.
4. With a second player in another seat, check that their leave key works too. On a server without the mod, Shift should dismount as in vanilla.

The [rider controls client test](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastRiderControlsClientGameTest.java) covers steps 1 and 2 and the Z press with real keys, and saves a screenshot of the prompt. The [rider controls server tests](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastRiderControlsGameTest.java) cover leaving from either seat and ignoring other vehicles.

### Known problems

- **Multiplayer is untested.** Steps 4 and the vanilla-server fallback have not been checked on a dedicated or remote server. The fallback is reasoned from the code.
- **Riding keys and other in-game keys aren't checked against each other.** The controls screen doesn't flag a clash between a riding key and another in-game key. For example, if Leave is rebound to **V**, the shoot key and the leave key both receive the press, with no warning. This is the trade-off that keeps Left Shift from showing as a conflict with Sneak.
- **No sneaking while riding.** On a modded server, the rider no longer sneaks at all, so sneak-plus-use actions are unavailable while riding. Vanilla dismounted on Shift, so riders couldn't do them before either.
- **Toggle sneak.** With **Sneak** set to **Toggle**, a sneak toggled on before boarding resumes after leaving.
- **Both sides need the mod.** On a server without it, the keys do nothing even if rebound, and Shift dismounts as in vanilla.
- **Restart after updating.** The new mixins and key bindings register at startup, so `runClientHotswap` can't add them to a running client.

## Verify shields

1. Ride a Happy Ghast and press **E**. Eleven shield slots ring the portrait: front above, back below, left and right beside it. The top row has a gap in the middle, the mouth's position. Hover an empty slot to see its side. Shift-click a shield and it fills the first front slot. Other items don't fit.
2. Close the screen and look at the ghast in third person (F5). The shields hang around the bottom of the body below the armour, tilted slightly upward, with their patterns.
3. Hold **B**. The shields slide up to just below the middle of each side and press flat, and **V** no longer charges. Release B and they lower.
4. Have a skeleton shoot at a covered side while you hold B. The arrow bounces off with the shield block sound, the shield swings out and back, and the ghast takes no damage. The shield loses durability. Arrows at a side or third without a shield still hit.
5. Let a zombie hit a covered side while you hold **B**: the same happens. Light TNT beside it: the ghast isn't hurt there.
6. Have a second player hit a covered side with an axe. The orange bar loses a fifth each time. On the fifth hit the shields go down with a breaking sound, and the bar fills up again over 5 seconds. Keep holding **B**, and they go up by themselves. After fewer hits, wait 6 seconds and watch the bar refill.
7. Walk and run into a ghast from the side: it pushes you out. Stand on its back while it rises: it doesn't.

The [shields client test](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastShieldsClientGameTest.java) covers steps 1 to 4 with an arrow and real key presses, the bar's pixels while the shields wear down, break and recover, and a player running at a ghast. It takes screenshots, including views from the front, left side and a corner. The [shields server tests](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastShieldsGameTest.java) cover deflection, melee, explosions, wear, coverage, the shared cooldown, breaking with axes and recovery, pushing, who can raise, shooting, the menu and drops.

### Known shield problems

- **Multiplayer is untested**, as for every feature.
- **The shared cooldown lets hits through.** For 5 ticks after a block, a second attacker hits the ghast.
- **Wear by projectiles is an estimate.** It leaves out Power and critical-arrow bonuses, and other mods' projectiles cause no wear.
- **No cooldown indicator.** The 5-tick cooldown is shorter than the recoil, which stands in for it.
- **Repeat contact.** A projectile this ghast already deflected passes through it on a second contact and still wears the shield. Vanilla allows only one deflection per entity.
- **Restart after updating.** The new layer, key and mixins register at startup, so a running `runClientHotswap` client needs a restart.

## Verify seats

1. Stand behind a harnessed Happy Ghast and right-click its back. You sit on the back edge, with no charge bar, and **V** does nothing.
2. Press **Z**, walk round to the face and right-click it. You sit in front with the charge bar.
3. With a second player, click the side you're sitting on. They don't board. Clicking another side seats them there.
4. Leave the front seat. The other rider stays where they are, and the ghast has no pilot.

The [seats client test](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastSeatsClientGameTest.java) covers steps 1 and 2 with real clicks. The [seats server tests](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastSeatsGameTest.java) cover every side, taken seats, steering from the front only, and vanilla's click path.

## Verify the deck

1. Harness a Happy Ghast and get level with its top, on a pillar or on the ghast itself. Hold planks and aim at the top: the square under the crosshair is outlined. Click, without sneaking, and the block stands there. From the ground, aim at the ghast's left, right or back side in the upper two rows, where the harness covers it: that square is outlined, and a click places a block against it. Aim lower down or at the front: no outline, and nothing is placed.
2. Click the top and the sides of that block to stack and to build past the ghast's edge.
3. Build a small house with a door, stairs, a bed and two chests side by side. The chests join. Click the bed at night: you sleep, wake in the morning beside it, and your spawn point stays the same.
4. Try obsidian, then place 50 blocks and try one more: a message says why each is refused.
5. Right-click a furnace. Start smelting, fly around, and look again: it kept going.
6. Connect a lever, a lamp and a piston with redstone dust, and put a hopper above a chest. They work, also with Lithium. Put a sculk sensor beside the dust and walk past.
   Then light TNT: it breaks the build and the ground beside the ghast, and hurts the ghast.
7. Put a block on one of the two squares in the middle of the left edge and right-click the ghast's left side with an empty hand: you don't board. Take the block off and click again: you do. With any item in hand you never board.
8. Hold attack on a block to mine it. It drops at the ghast.
9. At night, place a lantern. The blocks beside it are bright and those further away darker, and the ghast glows softly. Wall the lantern in: nothing outside is lit.
10. Place a sign and write on it. Put a disc in a jukebox and fly: the music comes along.
11. Walk around on the build: up stairs, against walls, up a ladder, and along a beam past the ghast's edge. The ghast holds still and turns square. Shoot an arrow at a wall: it sticks.
12. Build a tower and fly it up under a roof and into a wall, in hover and fly mode. The ghast stops. Turn the tower into the wall: you can still fly away.

The [deck client test](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastDeckClientGameTest.java) covers most of these with real key presses and screenshots. The [deck server tests](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastDeckGameTest.java) cover the rules and the rest, and place every block item in the game. The collision tests, [client](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastDeckCollisionClientGameTest.java) and [server](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastDeckCollisionGameTest.java), cover the last two steps. The [light client test](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastDeckLightClientGameTest.java), section `decklight`, compares the light with the same blocks in the world.

The [parity server test](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastDeckParityGameTest.java), section `parity`, builds circuits and sensors on a ghast and on the ground and compares every change. **After changing how blocks on a ghast run, run it with Lithium too:** `./gradlew -PgameTests=parity -PcompatMods=lithium runGameTest`. To cover another block, add a build to its list. The [redstone client test](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastDeckRedstoneClientGameTest.java), section `deckredstone`, uses dust, a sensor and TNT with real clicks. The [bed tests](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastDeckBedsGameTest.java), section `deckbeds`, cover sleeping.

### Known deck problems

- **A moving ghast carries nobody** on its blocks, like on its back. It stops for players.
- **Walls have small steps** while the ghast isn't square to the world.
- **Forced riding.** `/ride` can still seat a rider when every seat is taken or blocked.

The [design report](research/ghast-deck-grid-design-2026-12-15.md#limits) lists the rest.

## Verify hover steering

1. Pilot a harnessed Happy Ghast without pressing movement keys and look all the way round. The ghast keeps its heading, also while you hold **Space** or **Left Shift**.
2. Look behind and hold **W**. The ghast flies where you look at once and turns round meanwhile, starting gently. Let go halfway: it stops turning there. **A**, **S** and **D** turn it too.
3. Look behind while hovering still and press **V**. The shot leaves the mouth in front and flies to the crosshair behind.
4. With a second player, check that they see the ghast face the same way throughout.

The [hover client test](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastHoverClientGameTest.java) covers steps 1 to 3 with real keys in first and third person, and compares the server's heading.

## Verify hover and fly modes

1. Pilot a harnessed Happy Ghast high above the ground and press **X**. The crosshair becomes a circle, the charge bar becomes the stamina bar, and the ghast drifts forward. The circle and the cross are dark against the sky and light against dark blocks, with no outline, gaps or dots.
2. Drag the mouse. The circle follows with slight damping, and the ghast keeps turning toward it. Set `cursorLine` to `true` in `run/config/superhappyghast.json` and press **X** twice: a thin line now joins the circle to the centre. Small corrections should feel smooth, and quick flicks should arrive without a noticeable delay. Fly a full loop.
3. Use **W** and **S** for speed, and **A** and **D** to roll. Hold **Space** and **Left Ctrl**: the ghast moves up and down a little faster than in hover mode, at the same speed even while boosting. Roll upside down, and **Left Ctrl** climbs. The stamina bar stays full.
4. Hold **Left Shift**. The ghast speeds up and the stamina drains. When it runs out the ghast slows down but stays in fly mode. Let go, wait for a little to refill, and boost again.
5. Charge and release **V** while boosting. The charge bar shows, and the shot flies ahead of you. Drag the circle over a block away from the screen's centre and fire, in first person and from behind (F5): the shot hits that block. With only sky under the circle, it goes straight ahead. A second ring shows whenever there is something to hit. Scroll to resize the circle, holding **Left Alt** in third person from behind. Get a zombie inside it: the cross stays in the centre. Set `autoAim` to `true` in `run/config/superhappyghast.json` and press **X** twice: now the cross jumps to it, wobbles, and steadies over 2 seconds. If the zombie walks, the cross runs ahead of it. Look away and back, and the wobble starts over. A cow is never locked. Hold **B** with shields mounted: they rise, and block arrows from the sides they are on even when you are rolled over.
6. Use items with the cursor off to one side: eggs and arrows fly to the cross, and blocks go where it points. **E**, **Q** and the number keys work too. Open chat: the ghast flies straight on until you close it.
7. Press **X** while rolled over. The ghast and your view turn smoothly upright within a second, with the normal controls back. Switch to fly mode again, boost, roll over and press **Z**: the ghast levels out and stops, then you get off and stand on top of it. Press **X** before it stops and you fly on instead.
8. With a second player, check that they see the ghast tilt smoothly, that they fall through if they stand on it in fly mode, and that a passenger stays in their seat. A passenger who presses **Z** in fly mode should drop off at once, while the flight carries on.
9. Hang a boat from the ghast with a lead and roll in fly mode. The ropes stay on the four orange corner knots, also while levelling out. Upside down they pass through the body, which is a [known limit](research/ghast-flight-modes-design-2026-12-15.md#limits).

The [flight client test](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastFlightClientGameTest.java) covers steps 1 to 7 with real keys and mouse movement, except the full loop, arrows and clicking. The [aiming client test](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastFlightAimClientGameTest.java) checks shots against the circle's place on screen. The [locking client test](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastFlightLockClientGameTest.java) checks the auto-aim option, scrolling, the ring, locking onto a husk, the sway and aiming ahead. The [crosshair client test](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastFlightCrosshairClientGameTest.java) compares the crosshair's pixels with what is behind them over several backgrounds, sizes and GUI scales, and saves a screenshot of each. The [flight server tests](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastFlightGameTest.java) cover the rules, shields on a rolled ghast, the ropes' pull, and that the ghast isn't solid. The [ropes client test](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastRopesClientGameTest.java) covers step 9 with a boat tied by the test, and flies with it at every speed. Known problems are in the [design report](research/ghast-flight-modes-design-2026-12-15.md#limits).

## Verify inertia

1. Pilot a ghast without blocks in both modes. It should feel as it always did.
2. Build a house of planks on it and then one of stone, and fly the same way. The ghast starts, stops and turns more slowly, and reaches the same speeds.
3. Build a long plank to one side. Yawing and rolling get slow, pitching doesn't.
4. Turn and roll in fly mode with the plank: you swing round a point between the ghast and the plank. Break the plank off in flight. The ghast answers quickly again at once.
5. Change a mass: put `[{"block": "minecraft:oak_planks", "mass": 20000}]` in `data/test/vs_mass/test.json` of a data pack and run `/reload`. A ghast with planks gets slow.

The [inertia client test](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastInertiaClientGameTest.java) compares a bare and a loaded ghast with real keys. The [server tests](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastInertiaGameTest.java) cover weighing the blocks.

## Verify the pilot's camera

1. In first person, take the pilot's seat. The view moves behind the ghast, with the whole ghast below the crosshair. Press **Z**: first person is back. Try it again from the front view.
2. While piloting, press **F5** a few times. Leaving still restores the view from before boarding.
3. In third person, put the crosshair on a block some way off and press **V**: the shot hits that block. Switch to fly mode and do the same with the circle off to one side.
4. Back the ghast against a wall, and fly under a low ceiling. The camera comes closer instead of going into the blocks.
5. Throw an egg and shoot an arrow while hovering in third person: they fly toward the crosshair.
6. Build a house, a tall tower and a long plank on the ghast and pilot it. Each time the whole build is in view and the crosshair is free. The tower stands beside the crosshair. Look up and down, and change the field of view.
7. Hover without moving, with a block in hand, and turn round to look down at your ghast. The square under the crosshair is outlined, and a click places there. Mine a block and open a chest the same way. Take your time: the ghast keeps its heading.
8. Set `pilotThirdPerson` to `false` in `run/config/superhappyghast.json` and board again: the view stays. Set `pilotCamera` to `false`: third person is vanilla's, without a crosshair, and scrolling doesn't zoom.
9. In fly mode, turn hard, climb, dive, roll and boost. The ghast leans and shifts into each turn, rolls ahead of the view, and pulls away on a boost. Let go, and the camera catches up without swinging past. The ghast never leaves the screen. Shoot at a wall in the middle of a turn: the shot lands where the cross was.
10. Scroll in hover and fly mode, with a mouse and a trackpad. The camera moves smoothly closer and further. The crosshair stays free while hovering, and the ghast stays in the middle in fly mode. Hold **Left Alt** and scroll: the circle changes size in fly mode, and the item changes while hovering. In first person, scrolling does that without the key. Leave and board again: the zoom stays.
11. Set `cameraMotion` to `false` and board again: the ghast is fixed on screen in fly mode, and scrolling still zooms.
12. Press **X** with a bare ghast, a house and a tall tower. The camera glides behind the middle of the ghast and its build, and back beside or above them when you press **X** again. Roll in fly mode: they turn on the spot. Click with the cross on the build: nothing on the ghast is mined.

The [camera client test](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastCameraClientGameTest.java), the [test with builds](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastCameraBuildClientGameTest.java) and the [motion and zoom test](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastCameraMotionClientGameTest.java) cover these with real keys and take screenshots. How the motion feels needs a person.

## Verify rocket boosts

1. Pilot a harnessed Happy Ghast in hover mode with a stack of firework rockets. Fly ahead and right-click. Five rockets leave your hand, four appear at once on the ghast's sides pointing ahead, and it speeds up with sparks behind.
2. Fly ahead, let go, and boost at once while holding only **Space**: the rockets point straight up, although the ghast still drifts ahead. Boost with **S** held: they point back. Look up and boost without any keys: they point where you look. They keep pointing that way if you change keys during the boost. Mount shields and raise them: the rockets don't touch them.
3. Right-click again during a boost, and with only four rockets. Nothing happens and none are taken.
4. Boost in fly mode with the circle off to one side. The ghast speeds up but turns no faster, and the rockets stay pointing ahead as it rolls.
5. With a second player, check that they see the rockets and sparks, and that they can't boost from another seat.

The [rocket client test](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastRocketsClientGameTest.java) covers these steps with real key presses, except moving backward, repeated use and the second player, and checks that a thrown egg flies to the cross. It also holds the client's clock 40 ticks ahead of and behind the server's, as during lag, and checks that the boost and the rockets last as long as usual. The [rocket server tests](../src/gametest/java/io/github/mcchicken811/superhappyghast/GhastRocketsGameTest.java) cover those except what the second player sees.

If a boost seems to be missing, look for `Can't keep up!` in `run/logs/latest.log`. It means the server was lagging, which delays the launch sound and the rockets leaving your hand, but not the boost. On the owner's Mac such freezes are a known performance issue.

## Project layout

- [Shared Java](../src/main/java/) contains `SuperHappyGhast`, the initializer for both environments, plus the payloads (including the leave request), firing logic, mouth transform and charged fireball. Its `charge` package holds the reusable charge meter. [Client Java](../src/client/java/) contains `SuperHappyGhastClient`, the charge bar, the fireball renderer, the shooting face, the descend and leave keys in `RiderControls`, and the client mixins. Each package is `@NullMarked`, so types are non-null unless annotated `@Nullable`. Keep client-only imports in that source set.
- [superhappyghast.mixins.json](../src/main/resources/superhappyghast.mixins.json) lists the shared mixins. [superhappyghast.client.mixins.json](../src/client/resources/superhappyghast.client.mixins.json) lists the client mixins, which `fabric.mod.json` loads on the client only.
- The shared `rocket` package holds rocket boosts. `GhastRocketsClient` pushes the ghast, draws the rockets and sprays the sparks.
- The shared `flight` package holds fly mode: the flight model, cursor, stamina, each ghast's attitude and the server's side. `FlightControls`, `FlightCamera`, `FlightCrosshair` and `FlightTilt` are its client half. The package also holds the plain Java for hover steering, `HoverTurn`, and for the pilot's camera, `PilotFraming`, `CameraZoom`, `ChaseMotion`, `CameraLag` and `PilotViewSwitch`, and for the crosshair, `CrosshairPixels`, which `InvertedPixels` draws. `HoverSteering`, `PilotCamera` and `PilotPick` use them on the client.
- The shared `inertia` package holds a ghast's mass, its inertia tensor, how they slow its answer to the controls, and what blocks weigh. The map of masses is in `data/superhappyghast/vs_mass/`.
- The shared `deck` package holds the working blocks on the ghast: the grid in `DeckGrid`, the positions block code sees in `DeckRegion`, the blocks in `DeckBlocks`, collision in `DeckCollision` and `DeckTerrain`, and the rules for building in `GhastDeck`. `GhastDeckClient` draws them. The rules are block tags under `data/superhappyghast/tags/block/`.
- The shared `seat` package holds chosen seats: `SeatChoice` picks the clicked side, and `GhastSeats` stores each rider's seat and boards players.
- The shared `shield` package holds the mounted shields, raising, coverage, deflection, blocking and the shields' shared health, with the `happy_ghast_shields` item tag. `GhastShieldsClient` draws them.
- The shared `armor` package holds the armour items, materials and the equipment menu. Original item icons and worn textures live in [client textures](../src/client/resources/assets/superhappyghast/textures/item/). Equipment assets, recipes and the `happy_ghast_armor` tag sit under each source set's resources.
- The shared `form` package holds feeding, forms, ride history and the following goal. The [food tag](../src/main/resources/data/superhappyghast/tags/item/happy_ghast_food.json) lists what Happy Ghasts eat. Data packs can extend it.
- [fabric.mod.json](../src/main/resources/fabric.mod.json) declares the mod ID `superhappyghast`, entry points and dependencies. Gradle fills in versions during resource processing.
- [Client resources](../src/client/resources/) hold assets such as the English translation file.
- [Tests](../src/test/java/) check that Fabric discovers the mod, Minecraft and Fabric API, and cover the charge meter, fireball strengths, form rules and ride history. [Game tests](../src/gametest/java/) exercise front-seat changes, the mouth position, view-ray targeting, duplicate requests, the key binding, the shooting face, feeding, transformations and the form projectiles. Their separate test mod stays out of the release JAR.
- [LICENSE](../LICENSE) is the mod's own licence, MIT. [LICENSES/](../LICENSES/) has those of files under another one. Both go into every JAR. Before adding someone else's work, check its licence, say where it comes from beside it, and add its licence there and to `fabric.mod.json`.
- [scripts/](../scripts/) holds developer tooling: the hotswap JBR installer, the [compatibility mods](#test-with-other-mods) installer, the armour art and the snore particle's art (`java scripts/SnoreParticleArt.java`). After changing the art, run `java scripts/GhastArmorArt.java` and check the screenshots of both armour client tests.
- `build/`, `.gradle/`, `.vscode/` and `run/` are local outputs. `.gradle/jbr/` holds the hotswap runtime. Keep the wrapper scripts and JAR in version control.
- Keep Markdown and Mermaid source in Git. Generated sites and archives stay under `build/`. For manual exports, `javadoc/` at the repository root, `docs/javadoc/`, `docs/generated/` and `*-javadoc.jar` files are also ignored. `./gradlew clean` removes the Gradle outputs, including the optional UML preview. `genSources` generates local game sources only.

## Null checking

Every Java compile runs [NullAway](research/nullaway-gradle-2026-12-14.md) through Error Prone and fails on likely null bugs. It checks code in `@NullMarked` packages, which covers all mod and test packages, using JSpecify rules. Calls into unannotated libraries are not checked, and Error Prone's other checks are off.

- **New packages.** Add a `package-info.java` annotated `@NullMarked` to each new package, or NullAway will skip it.
- **Nullable values.** Mark a value that may be missing `@Nullable` (from `org.jspecify.annotations`). Check it before use.
- **Test assertions.** NullAway does not know that a failed assertion stops the test. Use an `if (value == null)` check that throws before dereferencing.
- **Requirements.** Error Prone requires JDK 21 or newer to run javac. The plugin forks javac with the flags it needs. Builds pass on JDK 25 and 26.

## Javadoc validation

`./gradlew javadoc` checks HTML, accessibility, syntax, references and missing documentation with `-Xdoclint:all`. Errors such as unresolved `{@link ...}` targets fail the task and the build. Warnings remain advisory. Write comments for public types and members and inspect the generated HTML when changing API contracts.

## Architecture diagrams

Preview the [startup sequence](architecture/overview.md) with Markdown Preview in VS Code (⇧⌘V on macOS) or on GitHub. Update the sequence when startup behavior changes. Generate class diagrams from Java on demand.

## Generate and view UMLDoclet documentation

Regular builds generate standard Javadoc. Run UMLDoclet separately for an HTML site with SVG diagrams for both shared and client code. If the site already exists, skip to **View the diagrams**.

### Generate the site

Run this block from the repository root in a macOS terminal with JDK 25 active (see [First run](#first-run)). It downloads UMLDoclet 2.3.4 from Maven Central on first use, verifies its SHA-256 and reuses Gradle's Javadoc inputs. The separate output directory preserves the standard Javadoc site.

```sh
(
    set -eu
    jar=.gradle/umldoclet/umldoclet-2.3.4.jar
    if [ ! -f "$jar" ]; then
        mkdir -p .gradle/umldoclet
        curl -fsSL --remove-on-error -o "$jar" \
            https://repo.maven.apache.org/maven2/nl/talsmasoftware/umldoclet/2.3.4/umldoclet-2.3.4.jar
    fi
    expected=43e0f69c5b0c1404ae614ba7d49083c554458a6ff99f57558e394fbb50cf8cbb
    printf '%s  %s\n' "$expected" "$jar" | shasum -a 256 -c -
    ./gradlew javadoc --rerun
    sed '/^-d /d' build/tmp/javadoc/javadoc.options > build/tmp/javadoc/uml.options
    javadoc -J-Djava.awt.headless=true -docletpath "$jar" \
        -doclet nl.talsmasoftware.umldoclet.UMLDoclet \
        -d build/docs/uml @build/tmp/javadoc/uml.options
)
```

Repeat the block after Java changes or `./gradlew clean`. The cached JAR under `.gradle/` survives a clean build. If the checksum fails, stop and verify the download against [Maven Central](https://repo.maven.apache.org/maven2/nl/talsmasoftware/umldoclet/2.3.4/) before retrying.

### View the diagrams

Open the generated index in your default browser on macOS.

```sh
open build/docs/uml/index.html
```

- **Overview** shows dependencies between packages.
- **Package** pages show the classes and interfaces in each package.
- **Class** pages show individual types, members and implemented interfaces. Select `SuperHappyGhast` or `SuperHappyGhastClient` from **All Classes and Interfaces**.
- **VS Code** can also preview individual SVGs. Open `build/docs/uml/package-dependencies.svg` or a class SVG under `build/docs/uml/io/github/mcchicken811/superhappyghast/`.

If the index is missing, rerun the generation block. After a Gradle upgrade, check that `build/tmp/javadoc/javadoc.options` still exists and uses a separate `-d` line. See the [UMLDoclet evaluation](research/umldoclet-2026-12-14.md) for test results and limitations.

## Documentation workflow

The local `main` branch tracks `origin/main` on [GitHub](https://github.com/mcChicken811/SuperHappyGhastMod). Read the [project rules](project-rule.md) and [journal](journal.md) before editing. Update affected documents and prepend a journal entry for each commit. Use `date -u '+%Y-%m-%d %H:%M:%S UTC'` for timestamps. Review `git status --short` and `git diff --cached` before committing.
