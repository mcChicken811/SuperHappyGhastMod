**Created** 2026-12-14 20:19:26 UTC

**Last modified** 2026-12-16 17:45:29 UTC

# SuperHappyGhastMod · Agent guide

SuperHappyGhastMod targets **Minecraft Java 26.4 with Fabric**. The front rider holds **V** to charge a horse-style bar and releases it to shoot a fireball from the ghast's mouth. Its size and damage grow with the charge. Feeding 64 bone blocks, dragon's breath or snow blocks in a row turns the ghast into a bone, dragon or normal ghast with its own look and projectile. A ghast follows its most frequent recent rider when they hold food. Riders press the inventory key to equip a harness and armour in seven materials, which is drawn as a separate layer between the skin and the harness and protects the ghast like horse armour. It aims at the first block along the rider's view, or along the look direction when there is none, and the ghast briefly shows the Ghast's shooting face. The server checks the seat and computes the mouth position and aim. Players with an empty hand sit in the seat on the side they click, and only the front seat steers. A harnessed ghast can be built on: with a block in hand, players click its 4x4 top or the blocks there, up to 50 blocks. They work as in the world, affect each other but not the ground, light the ghast if they glow, and close the seats they cover. Blocks as hard as obsidian are too heavy. The blocks are solid for players, mobs, projectiles and the ghast's own flight into terrain. Rebindable keys let the pilot descend (Left Shift) and any rider leave (Z) in place of Shift-to-dismount. Eleven shield slots in the equipment screen mount patterned shields around the ghast, leaving the mouth clear. The pilot holds B to raise them, deflecting projectiles side by side with a shared cooldown, but can't shoot meanwhile. X switches between hover mode, with those controls, where the ghast holds its heading until the pilot moves it, and fly mode, which flies the ghast like a spaceship, free to pitch and roll, with Space and Left Ctrl moving it along its own up and down. Fly mode shots aim at the block under the cursor, or straight ahead. The cursor inverts the colours behind it, like vanilla's crosshair. The client option `cursorLine`, off by default, joins it to the middle of the screen by a line. Taking the pilot's seat switches to third person, with a camera that keeps the ghast and its build in view, and leaving restores the earlier view. In hover mode they are beside a free crosshair, and in fly mode their middle is in the middle of the screen. Shots and clicks follow the crosshair. That camera trails the ghast, so it turns and shifts on screen in fly mode, and scrolling zooms it. The client option `autoAim` in `config/superhappyghast.json`, off by default, makes them lock onto and lead hostile mobs inside the cursor's circle, which scrolling resizes, with Left Alt held in that view. Shooting and shields work in both, and only the fly mode boost uses stamina. A pilot who uses five firework rockets boosts the ghast in either mode. In fly mode the pilot's items aim through the cursor's cross. It is tested with Sodium, Iris, Lithium and other popular mods. Building, seats and rejoining have been tested on a [dedicated server](code-base-setup.md#test-on-a-dedicated-server) with one player. Two players building, riding and flying together have been tested there too, on a fast and a slow connection ([how](code-base-setup.md#test-two-players)). Shields, rockets, forms and armour haven't been tested with two. Performance targets remain open. See [codebase setup](code-base-setup.md) to build and run the mod. To apply code changes without restarting the game, use [`runClientHotswap`](code-base-setup.md#hotswap-code-changes). To run only some game tests, pass [`-PgameTests=<sections>`](code-base-setup.md#run-selected-game-tests). The owner approved the Homebrew JDK, the user-level Gradle cache and the user-profile VS Code extensions as exceptions to the local-files and isolated-setup rules. See the [journal](journal.md) for details.

## Documentation index

Start with the rules and the latest journal entry before making changes.

| Document | What it covers |
| --- | --- |
| [Project rules](project-rule.md) | Owner approval, documentation, commit, design report, local-file and isolated-setup requirements, following vanilla's and Fabric's code, and working with agents. |
| [Development journal](journal.md) | Recent changes, decisions, test results and known issues, newest first. |
| [Functional requirements](requirement/functional-requirement.md) | What the mod must do and how to verify each behavior. |
| [Performance requirements](requirement/performance-requirement.md) | Performance targets, test conditions and measurement methods. |
| [Fabric version research](research/fabric-minecraft-versions-2026-12-14.md) | December 2026 activity, downloads and the rationale for 26.4. |
| [VS Code extension check](research/vscode-fabric-26-4-2026-12-14.md) | Java, Gradle and debugger support for Fabric 26.4. |
| [Java null analysis](research/java-null-analysis-2026-12-14.md) | VS Code null checks and a Happy Ghast passenger example. |
| [NullAway in Gradle](research/nullaway-gradle-2026-12-14.md) | Build-time null checking that fails compilation, with versions and limits. |
| [Minecraft mappings](research/fabric-26-4-mappings-2026-12-14.md) | Why 26.4 needs no mapping files and how to browse game sources. |
| [Architecture](architecture/overview.md) | Fabric startup, networking, the mouth transform, targeting and the shooting face. |
| [Javadoc and class diagrams](research/javadoc-class-diagrams-2026-12-14.md) | Tool comparison and the original Javadoc build experiment. |
| [UMLDoclet evaluation](research/umldoclet-2026-12-14.md) | Generate detailed local class and package diagrams on demand. |
| [Hotswap research](research/hotswap-fabric-26-4-2026-12-14.md) | Live code changes in the dev client, standard JDK versus JetBrains Runtime. |
| [Charged shot design](research/charged-shot-design-2026-12-14.md) | Why the charge reuses the horse's bar this way, with the class design and tuning. |
| [Forms design](research/ghast-forms-design-2026-12-14.md) | Feeding, transformations, favourite riders, generated textures and which behaviour was chosen by the owner or by default. |
| [Free building design](research/ghast-deck-grid-design-2026-12-15.md) | Building on the ghast's 4x4 top: the grid, the region where block code sees it, limits, seats, how blocks affect each other, and which choices were the owner's. |
| [First deck design](research/ghast-deck-design-2026-12-15.md) | Chests on seven spots. Replaced by free building. |
| [Deck blocks design](research/ghast-deck-blocks-design-2026-12-15.md) | How any block came to work on the ghast, which blocks are refused, and light. Its spots were replaced by free building. |
| [Mod compatibility](research/mod-compatibility-2026-12-15.md) | Tests with Sodium, Iris, Lithium and others, the problems found and their fixes. |
| [Rocket boost design](research/ghast-rocket-boost-design-2026-12-15.md) | Boosting with firework rockets, the mounted rocket models, using items through the cross in fly mode, and which choices were the owner's. |
| [3D rocket modelling](research/minecraft-3d-rocket-model-2026-12-15.md) | How 3D rocket packs and Blockbench's style guide shaped the mounted rocket model. |
| [Flight modes design](research/ghast-flight-modes-design-2026-12-15.md) | Hover and fly modes, spaceship controls, the quaternion attitude, boost stamina, and which choices were the owner's. |
| [Pilot's camera design](research/pilot-camera-design-2026-12-15.md) | The automatic third-person view, how its camera fits the ghast and its build, and how shots, clicks and thrown items follow the crosshair. |
| [Camera motion and zoom design](research/flight-camera-dynamics-design-2026-12-16.md) | How the pilot's camera trails the ghast, why steering and aiming stay exact, zooming by scrolling, and which choices were the owner's. |
| [No Man's Sky mouse flight](research/no-mans-sky-mouse-flight-2026-12-15.md) | How that game damps its flight cursor, what is and isn't known, and how fly mode does something similar. |
| [Space game chase cameras](research/space-game-chase-camera-2026-12-16.md) | How No Man's Sky, Star Fox 64 and others let the camera trail the ship, what is documented, and what it means for fly mode. |
| [Seats design](research/ghast-seats-design-2026-12-15.md) | Choosing a seat by clicking, front-seat steering, taken seats, and which choices were the owner's. |
| [Shields design](research/ghast-shields-design-2026-12-15.md) | Mounted shields, raising, coverage and deflection, wear, drawing, and which choices were the owner's. |
| [Rider controls design](research/rider-controls-design-2026-12-15.md) | Descend and leave keys, hover steering, why sneak is withheld on the client, and which choices were the owner's. |
| [Armour design](research/ghast-armor-design-2026-12-15.md) | Happy Ghast armour, its stats and wear, how it is drawn as a layer between the skin and the harness, the equipment screen and which choices were the owner's. |
| [Codebase setup](code-base-setup.md) | Tool versions, project layout, build, test, debug and hotswap commands. |
| [README](../README.md) | Repository entry point. |
| [Introduction](introduction.md) | This guide and index. |

Before committing, update the affected docs, refresh their UTC timestamps and add a journal entry at the top.
