**Created** 2026-12-14 20:22:36 UTC

**Last modified** 2026-12-15 03:44:29 UTC

# SuperHappyGhastMod

Ride in the front seat of a Happy Ghast, hold **V** to charge and release to fire. Rebind **Shoot Happy Ghast Fireball** under **Controls → Key Binds → Gameplay**.

Hold **Space** to rise and **Left Shift** to sink. Press **Z** to leave the ghast from any seat, since Shift no longer dismounts. Rebind **Descend Happy Ghast** and **Leave Happy Ghast** under **Controls → Key Binds → Movement**. Without the mod on the server, vanilla controls apply.

Hold **X** to flee. The ghast flies like a spaceship until you let go or its stamina runs out:

- Drag the circle away from the centre with the mouse, and the ghast keeps turning toward it.
- **W** and **S** fly forward and backward, **A** and **D** roll, and **Left Shift** boosts.
- The blue bar is the ghast's stamina. Boosting and hard turns drain it faster, and it refills slowly afterwards.

You can't shoot, raise shields or use items while fleeing, and anyone standing on the ghast falls through. Let go of **X** and it levels out. Rebind **Flee on Happy Ghast** and **Boost While Fleeing** under **Movement**.

## Options

Opening a world creates `config/superhappyghast.json` in your game folder. On a multiplayer server, the server's file applies to everyone. Edit it, then reopen the world or run `/reload`.

```json
{
  "flee": {
    "allowShooting": false,
    "staminaDrainMultiplier": 1.0
  }
}
```

- **`allowShooting`**: set to `true` to charge and fire with **V** while fleeing. Shots go where the ghast faces.
- **`staminaDrainMultiplier`**: how fast fleeing uses stamina, from 0 to 100. `0.5` is half as fast, `2` twice as fast, and `0` makes fleeing free.

## More about your ghast

- The charge bar works like a horse's jump bar. It fills in half a second, drains slightly if you keep holding, and needs half a second to recover after each shot.
- A full charge fires a fireball twice the vanilla size that hits much harder. A quick tap fires a small one that barely hurts.

- The fireball leaves the ghast's mouth, which briefly shows the Ghast's red-eyed shooting face.
- If a block lies along your view within 128 blocks, the ghast aims at the point where your view meets it.
- Otherwise, the fireball travels in the direction you face. Entities and water do not block the aim.

Fireballs can cause explosion and fire damage, including to nearby riders.

Sneak and use a chest, trapped chest or ender chest on a harnessed Happy Ghast to place it on top, on one of seven spots around the edge, facing you. Right-click it to open it, or sneak-use an empty hand to take it back. A chest on a side seat keeps riders off that seat.

Right-click the side of a harnessed Happy Ghast where you want to sit: front, back, left or right. Only the front seat steers and shoots, and riders keep their seats until they get off.

Feed your Happy Ghast by right-clicking with food while riding, or by right-clicking its mouth from outside. It follows the player who rode it most in the last 20 minutes when they hold food.

- **64 bone blocks in a row:** a bone ghast that fires blue soul fireballs.
- **64 dragon's breath in a row:** a dragon ghast whose fireballs leave dragon's breath.
- **64 snow blocks in a row:** back to a normal Happy Ghast.

Feeding a different food restarts the count. Particles grow as the ghast gets close, and it turns a full circle in a cloud of smoke as it changes.

Install the mod and Fabric API on the client and server for Minecraft Java Edition 26.4. Use JDK 25 and run `./gradlew build` from the project root. See [codebase setup](docs/code-base-setup.md) for launch and debug instructions.

Each build checks Javadoc and writes the shared and client API reference to `build/docs/javadoc/index.html`. Generated output stays local. View the [startup sequence](docs/architecture/overview.md) or [generate class diagrams from Java](docs/research/umldoclet-2026-12-14.md).

Start with the [agent guide](docs/introduction.md) for the project status, open decisions and documentation index.

Dress your Happy Ghast in armour made from leather, copper, chainmail, iron, gold, diamond or netherite: 8 of the material around a harness, or iron chains for chainmail, with netherite upgraded from diamond at a smithing table. Press **E** while riding to open its equipment screen, as on a horse. Armour protects like horse armour, wears down like player armour, and leather can be dyed.

The same screen has eleven shield slots: three on each side of the ghast, and two on the front either side of its mouth. Mounted shields hang under the armour with their patterns. Hold **B** as the pilot to raise them: they bounce back arrows and fireballs from their own side, with a shared quarter-second cooldown, and wear like a player's shield. The ghast can't shoot while its shields are up.
