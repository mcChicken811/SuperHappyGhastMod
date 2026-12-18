**Created** 2026-12-14 20:22:36 UTC

**Last modified** 2026-12-18 00:12:38 UTC

# Better Happy Ghast Mod

Ride in the front seat of a Happy Ghast, hold **V** to charge and release to fire. Rebind **Shoot Happy Ghast Fireball** under **Controls → Key Binds → Better Happy Ghast Mod**, where all the mod's keys are.

Hold **Space** to rise and **Left Shift** to sink. Press **Z** to leave the ghast from any seat, since Shift no longer dismounts. Rebind **Descend Happy Ghast** and **Leave Happy Ghast**. Without the mod on the server, vanilla controls apply.

While you hold **W**, **A**, **S** or **D**, the ghast turns to where you look and flies that way. Let go, and it keeps facing the way it does while you look round, build on it or shoot.

You see your ghast from behind while you pilot it, with everything you built on it, and shots, arrows and clicks go where the crosshair points. **Scroll** to bring the camera closer or further away. Hold **Left Alt** to scroll through your items instead. Press **F5** for another view. Leaving the seat brings your earlier view back.

Press **X** to switch between **hover mode**, with the controls above, and **fly mode**, which flies the ghast like a spaceship:

- Drag the circle away from the centre with the mouse, and the ghast keeps turning toward it. The circle follows your mouse smoothly, so small corrections are precise. The ghast can loop and roll all the way over.
- **W** and **S** fly forward and backward, and **A** and **D** roll.
- **Space** and **Left Ctrl** move up and down as the ghast sees it. Upside down, **Left Ctrl** climbs.
- **Left Shift** boosts. The blue bar is the ghast's stamina: only boosting uses it, it lasts about 6 seconds, and it refills in a minute.
- You can still shoot with **V** and raise shields with **B**. Shots fly to the small cross: whatever block it covers, or straight ahead if there is none. A second ring around the circle means there is something to hit. All of it inverts the colours behind it, like the normal crosshair.
- Hold **Left Alt** and scroll to make the circle larger or smaller. Without it, scrolling moves the camera, as in hover mode. In first person you don't need the key. Rebind it as **Hold to Scroll Items or Aiming Circle**.
- The camera follows your ghast a moment late, so you see it lean into turns and pull away when you boost. [Turn that off](#options) if it makes you feel sick.
- **Auto-aim** is off unless you [turn it on](#options). It locks onto hostile mobs inside the circle. The cross jumps to the one nearest its middle, aims ahead if it moves, and shows where your shot will go. It wobbles at first and steadies if you hold the lock for 2 seconds. A larger circle locks more easily but wobbles more.
- You can use items, attack and open the inventory as usual. Everything aims at the cross. Switch items with the number keys, because scrolling moves the camera or resizes the circle.

**Rocket boost:** hold at least 5 firework rockets and right-click as the pilot, in either mode. It uses 5 rockets and pushes the ghast along for a moment, longer with more gunpowder in the rockets. In hover mode it pushes where your movement keys and your look point, or up or down with your look if you hold none, always along the way the ghast faces, and in fly mode straight ahead.

Press **X** again and the ghast levels out. Press **Z** to leave: the ghast levels out and stops first, so you get off standing on top of it. Passengers who press **Z** drop off right away. Nobody can stand on a ghast in fly mode, so anyone on top falls through. Rebind **Switch Hover/Fly Mode**, **Boost in Fly Mode** and **Descend in Fly Mode** in the same place.

## Options

The mod keeps your own options in `config/superhappyghast.json` in your game folder:

```json
{
  "autoAim": false,
  "pilotThirdPerson": true,
  "pilotCamera": true,
  "cameraMotion": true,
  "cursorLine": false
}
```

- **`autoAim`**: set to `true` to lock onto hostile mobs in fly mode. With `false`, the cross stays in the middle of the circle. A change applies the next time you press **X** to enter fly mode. It affects only you, on any server.
- **`pilotThirdPerson`**: switches to third person when you take the pilot's seat, and back to your own view when you leave it. Set it to `false` to keep your view.
- **`pilotCamera`**: keeps your whole ghast and what you built on it in view, in the pilot's third-person view: beside a free crosshair in hover mode, and in the middle of the screen in fly mode. Set it to `false` if another camera mod should decide. Scrolling then no longer zooms.
- **`cameraMotion`**: lets that camera follow your ghast a moment late. Set it to `false` to fix the ghast in place on screen in fly mode. Changes to these three apply the next time you take the pilot's seat.
- **`cursorLine`**: set to `true` to draw a thin line from the middle of the screen to the circle in fly mode. A change applies the next time you press **X** to enter fly mode.

## More about your ghast

- The charge bar works like a horse's jump bar. It fills in half a second, drains slightly if you keep holding, and needs half a second to recover after each shot.
- A full charge fires a fireball twice the vanilla size that hits much harder. A quick tap fires a small one that barely hurts.

- The fireball leaves the ghast's mouth, which briefly shows the Ghast's red-eyed shooting face.
- If a block lies along your view within 128 blocks, the ghast aims at the point where your view meets it.
- Otherwise, the fireball travels in the direction you face. Entities and water do not block the aim.

Fireballs can cause explosion and fire damage, including to nearby riders.

Hold a block and aim at the top of a harnessed Happy Ghast, or at its left, right or back side where the harness covers it, two blocks down from the top. The square you aim at is outlined, as on the ground. The front, with the mouth, takes nothing. Click to place the block, then build on and against it: up, past the edges and down the sides, up to 50 blocks.

Blocks are heavy, so the more your ghast carries, the longer it takes to speed up, stop and turn, though it gets as fast in the end. Stone weighs five times as much as planks. It turns about the balance point of the whole build, so with a tall or lopsided one you swing round that. Tall and long builds are the hardest to turn, so brake and level out early in fly mode.

- Blocks work as they do in the world, even in flight. Chests store items and join, furnaces smelt, hoppers, redstone and pistons run, sculk sensors listen, and a jukebox's music comes along. They don't affect blocks on the ground, except by exploding or making noise.
- Blocks are solid. Walk on them, climb ladders and stand behind walls: the ghast holds still while you are on it. When you fly, your build stops at terrain, so mind your tower.
- Mine a block to take it off.
- Light from lanterns, glowstone and others spreads between the blocks as in the world, with shaders too, and lights the ghast softly. With LambDynamicLights installed, they also light the world around it, but see the known issue below.
- Obsidian, netherite blocks and anything harder are too heavy.
- TNT goes off as usual. It breaks your build and the ground around it, and hurts your ghast. Creepers and other explosions break your build too.
- Sleep in a bed on your ghast, even while someone else flies it. It never changes your spawn point.
- Spawners and beehives, among others, are only for show.
- To ride, click with an empty hand. Each seat covers the two squares in the middle of its edge, and a block on either closes it.

Right-click the side of a harnessed Happy Ghast where you want to sit: front, back, left or right. Only the front seat steers and shoots, and riders keep their seats until they get off.

Feed your Happy Ghast by right-clicking with food while riding, or by right-clicking its mouth from outside. It follows the player who rode it most in the last 20 minutes when they hold food.

- **64 bone blocks in a row:** a bone ghast that fires blue soul fireballs.
- **64 dragon's breath in a row:** a dragon ghast whose fireballs leave dragon's breath.
- **64 snow blocks in a row:** back to a normal Happy Ghast.

Feeding a different food restarts the count. Particles grow as the ghast gets close, and it turns a full circle in a cloud of smoke as it changes.

Want your ghast to stay put after you hop off? Feed it its sleep food: **snowballs** for a normal ghast, **bones** for a bone ghast and **end stone** for a dragon ghast. Each one is a minute of sleep, and they add up. A sleeping ghast holds still where it is, snores with its mouth opening and closing, and puffs out little Zs. Take the front seat and it wakes up at once, with its sleep reset. Riders in the other seats let it sleep on. A ghast refuses another form's sleep food.

The mod is tested with Sodium, Iris, Lithium and other [popular mods](docs/research/mod-compatibility-2026-12-15.md).

**Known issue with LambDynamicLights:** the two can be used together, but light on the ghast looks wrong. A single lantern lights the whole ghast brightly, and its blocks hardly get darker further from the lantern. That mod treats the ghast itself as a light. See the [details](docs/research/mod-compatibility-2026-12-15.md#known-issue-with-lambdynamiclights).

Install the mod and Fabric API on the client and server for Minecraft Java Edition 26.4. Use JDK 25 and run `./gradlew build` from the project root. See [codebase setup](docs/code-base-setup.md) for launch and debug instructions.

Each build checks Javadoc and writes the shared and client API reference to `build/docs/javadoc/index.html`. Generated output stays local. View the [startup sequence](docs/architecture/overview.md) or [generate class diagrams from Java](docs/research/umldoclet-2026-12-14.md).

Start with the [agent guide](docs/introduction.md) for the project status, open decisions and documentation index.

Dress your Happy Ghast in armour made from leather, copper, chainmail, iron, gold, diamond or netherite: 8 of the material around a harness, or iron chains for chainmail, with netherite upgraded from diamond at a smithing table. Press **E** while riding to open its equipment screen, as on a horse. The armour sits between the ghast's skin and its harness, with the skin showing behind its edges. It protects like horse armour, wears down like player armour, and leather can be dyed. Enchant it at an enchanting table or an anvil with any Protection, Thorns or Unbreaking.

The same screen has eleven shield slots: three on each side of the ghast, and two on the front either side of its mouth. Mounted shields hang under the armour with their patterns. Hold **B** as the pilot to raise them: they bounce back arrows and fireballs from their own side, and block melee hits, explosions and whatever else your own shield would, with a shared quarter-second cooldown. They wear like a player's shield. The ghast can't shoot while its shields are up.

Axes wear the shields down. The orange bar shows what they can still take: each axe hit costs a fifth, and the fifth one breaks them for 5 seconds. Six seconds without a hit, and the bar refills. Nobody can slip past the shields by walking into your ghast either, because it pushes them out.

You will need them: two out of three mobs that come after you while you ride go for your ghast instead.

## Licence

Better Happy Ghast Mod is under the [MIT License](LICENSE).

One file isn't: the [block masses](src/main/resources/data/superhappyghast/vs_mass/vanilla.json) are based on data from [Valkyrien Skies 2](https://github.com/ValkyrienSkies/Valkyrien-Skies-2) and are under the [LGPL-3.0](LICENSES/LGPL-3.0-only.txt), as [its note](src/main/resources/data/superhappyghast/vs_mass/SOURCE.txt) says.
