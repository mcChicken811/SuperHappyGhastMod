**Created** 2026-12-14 20:05:54 UTC

**Last modified** 2026-12-18 00:20:11 UTC

# Functional requirements

This document defines what Better Happy Ghast Mod must do. For each behavior,
describe the starting conditions, the action or event that triggers it,
and the observable result that confirms it works. Link any associated
[performance requirements](performance-requirement.md).

## Defined requirements

### FR-1 — Front-seat fireball

- A player in the front seat of a Happy Ghast can press and release **Shoot Happy Ghast Fireball** (default **V**, rebindable) to fire one explosive fireball from the ghast. Its size and harm depend on the charge ([FR-2](#fr-2--charged-shot)). Holding the key never fires more than once.
- The shot starts at the centre of the ghast's mouth. The mouth is a fixed point in the ghast's body frame, carried through the ghast's position, rotation and scale. A turned ghast therefore still fires from its mouth.
- When the rider fires, the server casts a ray from the rider's eyes along their view, up to 128 blocks. The shot flies from the mouth toward the first point where the ray meets a block that would stop a projectile. Entities and fluids do not stop the ray, and it ends at unloaded chunks.
- If the ray meets no block, the shot follows the rider's yaw and pitch.
- In fly mode the ray follows the cursor instead of the view ([FR-10](#fr-10--hover-and-fly-modes)). In the pilot's third-person view it goes to what the crosshair covers ([FR-13](#fr-13--pilots-third-person-view)).
- Players on foot or in other seats cannot fire. Riders keep their seats ([FR-8](#fr-8--choosing-a-seat)), so when the front rider dismounts nobody can fire until someone sits in front. A dismounted rider's delayed request must have no effect.
- The server owns spawning and validates the seat. A successful shot plays the ghast shooting sound and collides and explodes like a vanilla fireball.
- For half a second (10 ticks) after a shot, every player with the mod who can see the ghast sees its shooting face. The face is the vanilla Ghast's shooting texture, with red eyes and an open mouth. Players without the mod see the normal face.

### FR-2 — Charged shot

- While the pilot holds the shoot key, a charge bar replaces the experience bar, as the jump bar does on a horse. The charge rises a tenth per tick and is full after 10 ticks (half a second). Holding longer makes it drain toward 80%.
- Releasing the key fires at the current charge. With no charge, the shot is half the vanilla size, deals 1 impact damage and does not explode. At full charge it is twice the vanilla size, deals 12 impact damage and explodes with power 3. Charges in between scale linearly.
- After each shot the bar shows the cooldown sprite for 10 ticks. Presses during the cooldown are ignored, so tapping repeatedly fires only small shots about every half second.
- Opening a screen, pausing or leaving the front seat drops the charge without firing.
- When the server has waypoints, the locator bar shows instead of the charge bar except while charging or cooling down, as vanilla does for a horse.

### FR-3 — Feeding and forms

- Happy Ghast food is the `superhappyghast:happy_ghast_food` item tag: bone blocks, dragon's breath, snow blocks, and the three forms' [sleep food](#fr-16--sleeping), snowballs, bones and end stone. Only adults eat.
- A rider in any seat feeds the mount by right-clicking with food. This replaces placing the block or throwing the snowball. A player outside feeds a ghast by right-clicking within 1 block of its mouth.
- Eating 64 of one form's food in a row transforms the ghast: bone blocks into a bone ghast, dragon's breath into a dragon ghast, and snow blocks back to normal. Any other food restarts the count. Sleep food heals 1 health and breaks the streak.
- The ghast refuses food for its current form, another form's sleep food, and any food while transforming. Refused food is not used up. Dragon's breath leaves a glass bottle.
- Each feed shows particles at the mouth, growing with the streak: blue toward bone, purple toward dragon and fire toward normal.
- The transformation lasts 3 seconds. The ghast turns a full circle while particles shoot out. Smoke hides it when the texture changes halfway through.
- A bone ghast is ivory with carved stripes, with faint grey-teal eyes and mouth that glow soul blue while it shoots, and fires soul fireballs. A soul fireball burns with blue soul fire flames instead of orange ones, trails smoke like a regular fireball and deals 1.5× its impact damage. Where its explosion would set fire, it sets soul fire, turning the block underneath into soul sand. Unbreakable blocks and blocks that hold contents are skipped. A dragon ghast is the Ender Dragon's charcoal, with faint violet eyes and mouth that glow purple while it shoots, and fires dragon fireballs that leave a dragon's breath cloud. Both use the charge from FR-2. Their skins swap each of vanilla's tones for one of theirs, in the style of Minecraft's textures since 1.14 ([design](../research/ghast-forms-design-2026-12-14.md#revamped-skins)).

### FR-4 — Following the favourite rider

- An unridden, unleashed adult Happy Ghast floats toward a nearby player holding its food, up to 16 blocks away, and stops about 7 blocks short.
- Among food holders it prefers the player who rode it longest in the last 20 minutes of game time, in any seat. Otherwise it picks the nearest. This also works while it wears a harness.

### FR-5 — Armour and equipment screen

- Happy Ghast armour comes in leather, copper, chainmail, iron, gold, diamond and netherite. It is crafted from 8 of the material around any harness, with iron chains for chainmail. Netherite upgrades diamond at a smithing table. Leather can be dyed.
- A rider who presses the inventory key opens the ghast's equipment screen, laid out like a horse's: a harness slot, an armour slot and a portrait of the ghast. The armour slot only accepts Happy Ghast armour.
- Worn armour shows on adult ghasts as a layer of its own between the skin and the harness, with a visible gap to the skin, thick edges, and openings at the face, the corners, between the skirt's flaps and underneath. The harness, and what stands or hangs on the ghast, stays in place.
- Armour gives the material's horse armour protection, toughness and knockback resistance. Damage is reduced by vanilla's armour formula.
- Armour loses durability when the ghast is hurt, like player armour. It can be repaired with its material and always drops when the ghast dies.
- In survival it can be enchanted at an enchanting table and with books at an anvil. It takes Protection, Fire, Blast and Projectile Protection, Thorns, Unbreaking, and from books the curses of Binding and Vanishing. Their effects are vanilla's ([design](../research/ghast-armor-design-2026-12-15.md#enchanting)). It takes no others, except in creative mode, where an anvil takes any book for any item.

### FR-6 — Descend and leave keys

- While riding a Happy Ghast on a server with the mod, sneaking no longer dismounts. Any rider leaves by pressing **Leave Happy Ghast** (default **Z**). A pilot in fly mode gets off once the ghast has levelled out and stopped ([FR-10](#fr-10--hover-and-fly-modes)). Riders of other vehicles are unaffected.
- On boarding, the prompt above the hotbar reads "Press <key> to leave Happy Ghast" and names the current leave key.
- In hover mode ([FR-10](#fr-10--hover-and-fly-modes)), the pilot holds **Descend Happy Ghast** (default **Left Shift**) to descend. It mirrors holding Jump to ascend: the same vertical input, downward. Holding both cancels out.
- All the mod's keys are in their own group, **Controls → Key Binds → Better Happy Ghast Mod**. Shift is not flagged as a conflict with Sneak.
- Players without the mod, and players on servers without it, keep vanilla controls: Shift dismounts and there is no descend key.

### FR-7 — Mounted shields

- The equipment screen has eleven shield slots around the ghast's portrait: three per side, except the front, whose middle position in front of the mouth has no slot so shots and the face stay clear. They are laid out like a map with the ghast facing up: front above, back below, left and right beside it. Empty slots show a shield outline and name their side when hovered. They accept only items in the `superhappyghast:happy_ghast_shields` tag (vanilla shields), one per slot. Shift-clicking a shield fills the first free slot.
- Mounted shields show on adult ghasts with their patterns, hanging around the bottom of the body below the armour, tilted slightly upward.
- The pilot holds **Raise Happy Ghast Shields** (default **B**) to raise them. They slide up to just below the middle of each side and press flat over 5 ticks, and lower the same way on release. Only the front rider with at least one shield can raise them. They lower when that rider leaves the front seat or opens a screen.
- While fully raised, a projectile reaching a side whose shield covers that third of the side bounces back at half speed and does no damage. Projectiles steeper than 75° from horizontal hit the uncovered top or bottom. Each deflection:
  - plays the shield's block sound, as for a player;
  - wears the shield by 1 plus the projectile's impact damage, nothing below 3 damage;
  - swings the shield out and back, with a burst of crit particles;
  - starts a 5-tick cooldown shared by all the shields.
- While fully raised, the shields also block everything else that a player's shield blocks, by vanilla's own rules: melee attacks from players and mobs, explosions and the like. What goes through a player's shield, such as magic, lava or falling anvils, goes through these too.
  - The shield on the side the attack comes from blocks it, at the third nearest to the attacker. An attack from right above, right below or inside the ghast isn't covered, nor one at the mouth's third.
  - Each block has the same sound, recoil, wear and shared cooldown as a deflection. The wear counts the damage blocked.
- An attack that would disable a player's shield, such as any hit with an axe or a warden's, takes a fifth of the **shield health** that all the ghast's shields share.
  - At nothing left the shields break: they play the shield's breaking sound, go down, and can't be raised for as long as vanilla would disable a player's shield, 5 seconds for an axe. No shield is lost. Then they are whole again, and go up by themselves if the pilot still holds the key.
  - Once nothing has hit the shields for 6 seconds, the health refills, by a fifth each second. Any block puts that off, not only an axe's.
  - While the pilot holds the key, an all-orange bar in the charge bar's place shows the health. It also shows while the shields are broken, except during a shot, filling up until they are back.
- An adult ghast pushes players and mobs out of its body through the nearest side, whether or not its shields are up. Running at it isn't enough to get in. Those on its back and what hangs from it aren't pushed.
- A shield saved in front of the mouth by an earlier version drops on the ground. Projectiles at the mouth's third of the front are never deflected.
- The ghast can't shoot while the key is held.
- Mounted shields always drop when the ghast dies.

### FR-8 — Choosing a seat

- Right-clicking a harnessed adult Happy Ghast with an empty main hand, without sneaking, seats the player in the seat on the side their cursor points at: front, back, left or right. Clicking the top near an edge picks that edge's seat.
- If that seat is taken, or [blocks](#fr-9--building-on-the-ghast) close it, the player doesn't board.
- Riders keep their seats until they get off. Only the front seat's rider steers, fires and raises shields. A ghast with an empty front seat has no pilot.
- `/ride` and other ways aboard take the first free seat, front first.

### FR-9 — Building on the ghast

- A harnessed adult Happy Ghast can be built on like a 4x4x4 piece of ground. With a block in either hand, a player aims at its top face, at the upper two rows of its left, right and back sides, where the harness covers them, or at any block on it, and clicks. Sneaking is only needed against a block that opens, as in vanilla. The front, with the mouth, the sides below the harness and the underside take nothing ([design](../research/ghast-deck-grid-design-2026-12-15.md#harnessed-sides)).
- Blocks stand in a grid that turns with the ghast. They can go on top of and against each other, past the edges and down the sides. They face the player as they would in the world.
- Vanilla's outline shows the aimed square of the top or a harnessed side while a player holds a block, and the aimed block at any time.
- One ghast carries at most 50 blocks. A door or a bed counts as two and is never placed by half.
- Any block can be placed unless it is too heavy. Blocks as hard as obsidian or harder, unbreakable ones and heavy cores are too heavy. Dragon eggs can't be placed. Liquids can't be poured out.
- A message above the hotbar says why a block was refused: too heavy, not allowed, the ghast is full or has no harness, it is too far from the ghast, or someone is sitting there.
- Each seat sits across two squares. A block on either, or right above them, closes the seat. While someone sits there, nothing can be placed in those four spaces. Nothing can be placed where a player or mob stands either.
- Attacking a block mines it, with the usual speed, cracks and drops. That is the only way to take one off.
- Blocks work as they do in the world, from the ground, from on top or while riding:
  - menus such as crafting tables, anvils and chests open, and contents are saved with the ghast;
  - furnaces, brewing stands and campfires keep working in flight;
  - items work on them, such as an axe on a log or a bucket on a cauldron;
  - signs can be written on, and a jukebox's music follows the ghast.
- Blocks are solid, with the shapes they have in the world:
  - players and mobs stand on them, step up stairs and slabs, climb ladders, and are stopped by walls;
  - slime, ice, magma, cactus and pressure plates do what they do in the world;
  - arrows and other projectiles hit them, except those from the ghast itself or its riders;
  - a ghast stops or slides when its blocks meet terrain, and can always move out if it turned into some.
- A player on any part of a build holds the ghast still, as on its back. Nobody stands on a ghast in fly mode or on its blocks.
- Someone who gets off lands on top of any blocks in the middle of the ghast's back.
- Blocks on one ghast affect each other: chests join, bookshelves help an enchanting table, hoppers move items, and redstone and pistons work, with Lithium too. Apart from explosions and sounds, they don't affect blocks in the world, or the other way round.
- Explosions break blocks on a ghast as they do in the world, and hard blocks in between shelter them. TNT on a ghast can be lit in every usual way. It also breaks the ground around the ghast and hurts the ghast ([design](../research/deck-vanilla-parity-design-2026-12-17.md)).
- Sculk sensors and calibrated ones hear what happens on the ghast and around it, and what happens on the ghast can be heard in the world.
- Players can sleep in beds on a ghast by vanilla's rules ([design](../research/deck-beds-design-2026-12-17.md)).
  - That never sets their spawn point, nor does clicking such a bed by day.
  - They stay in bed while the ghast moves, turns and rolls. A pilot can fly on meanwhile. Without one the ghast holds still.
  - They get up on the ghast, beside the bed if there is room. If the ghast is in fly mode, they take a free seat.
  - Where beds explode, they do so at the ghast.
- Spawners, vaults, beehives, conduits, lodestones, and sculk catalysts and shriekers, among others, are only for show and can't be used.
- Light from blocks on the ghast spreads between them as in the world, with shaders too: it fades with distance, and solid blocks stop it ([design](../research/deck-block-light-design-2026-12-17.md)).
  - Riders get the light at their head. The ghast's body is lit evenly, with the average over its skin.
  - With LambDynamicLights installed, the blocks also light the world around the ghast. The ghast is then fully lit and its blocks almost evenly, which is a [known issue](../research/mod-compatibility-2026-12-15.md#known-issue-with-lambdynamiclights).
- While something stands at the front, the harness's goggles stay down over the ghast's eyes, even without a rider.
- Blocks and their contents drop when the ghast dies.
- Blocks from saves with the earlier fifteen spots move to the nearest free square, with their contents.
- Data packs can change which blocks are too heavy, allowed or only for show ([design](../research/ghast-deck-grid-design-2026-12-15.md#how-it-works)).

### FR-10 — Hover and fly modes

- The pilot of a harnessed adult Happy Ghast presses **Switch Hover/Fly Mode** (default **X**) to switch modes. Every ride starts in hover mode.
- **Hover mode** has the normal controls: move, ascend and descend ([FR-6](#fr-6--descend-and-leave-keys)).
  - While the pilot holds forward, back, left or right, the ghast turns toward where they look, at vanilla's speed. It moves along their look from the start, even while it is still turning.
  - With none of those held, the ghast keeps its heading, body and head, however the pilot looks. Ascending and descending don't turn it. A turn that was under way runs on for a moment, longer with a [load](#fr-15--inertia).
  - This holds in every view, and everyone sees the same heading.
- **Fly mode** flies the ghast like a spaceship.
  - The mouse drags a cursor away from the screen's centre, and the ghast keeps turning toward it. The cursor is a circle, in place of the crosshair. An [option](#fr-11--client-options), off by default, joins it to the centre by a thin line.
  - The circles, the small cross and the line, if it is on, invert the colours behind them, as vanilla's crosshair does, with no outline. Each pixel is inverted once, so they have no gaps or dots where they meet or cross, at any circle size, GUI scale and window size. They hide with the HUD.
  - The cursor follows the mouse with some damping: smoothly for small corrections, quickly for large movements, and never past where it was dragged. It feels the same at any frame rate.
  - With no keys held the ghast flies slowly forward. The forward and back keys fly it forward and backward.
  - The left and right keys roll it. It can turn all the way round in every axis.
  - Jump and **Descend in Fly Mode** (default **Left Ctrl**) move it along its own up and down directions. Upside down, descending climbs. The speed is fixed at 20% more than ascending in hover mode, about 2.2 blocks a second. The boost, rockets and forward speed don't change it. Holding both cancels out.
  - **Boost in Fly Mode** (default **Left Shift**) speeds it up while the stamina lasts.
- The ghast, its riders, equipment and deck blocks tilt together, and the pilot's view tilts with them, a moment later [from behind in third person](#fr-13--pilots-third-person-view). Switching to hover returns the ghast to level in one second by a smooth quaternion turn, with normal controls at once.
- The four ropes of a boat or animal hanging from the ghast stay tied to its lower corners, however it is turned, and pull from its turned body.
- Boosting is the only thing that uses stamina.
  - Full stamina lasts 6 seconds and refills in a minute whenever the ghast isn't boosting. Its level is saved with the ghast.
  - When it runs out, the boost ends and fly mode stays on. Boosting again takes 10% stamina and a new press of the key.
  - In fly mode a stamina bar replaces the charge bar, except during a shot and its cooldown.
- In fly mode the pilot can shoot ([FR-2](#fr-2--charged-shot)), raise shields ([FR-7](#fr-7--mounted-shields)) and leave.
  - A small cross marks where a shot goes: the cursor's centre, or with auto-aim on, the aim at a locked mob.
  - A second ring around the cursor's circle shows when a shot has something to hit, either a locked mob or a block within 128 blocks. With nothing to hit there is one circle.
  - Auto-aim is off by default ([FR-11](#fr-11--client-options)), and the cross then always stays at the cursor's centre. With it on, the aim locks onto a hostile mob that is at least partly inside the circle, nearest the centre first. It keeps the same mob until it leaves the circle by a small margin, dies or goes behind blocks.
  - Only mobs the game counts as monsters can be locked, in view within 128 blocks. That includes endermen and zombified piglins. Animals, villagers, golems, players and invisible mobs can't be.
  - A locked aim points ahead of a moving mob, to where the shot will meet it if the mob keeps its course.
  - A new lock sways at random around that point, by up to 80% of the circle's radius. The sway shrinks evenly to nothing over 2 seconds of holding the lock. When the lock ends or moves to another mob, the sway starts over in full.
  - The cross shows the aim with its sway, and a shot goes where the cross is.
  - Scrolling enlarges or shrinks the circle instead of switching items. From behind in third person the wheel zooms, so there the pilot holds **Hold to Scroll Items or Aiming Circle** (default **Left Alt**) while scrolling ([FR-13](#fr-13--pilots-third-person-view)). Each step changes the radius in proportion to the square root of the radius, between 2.5% and 20% of the screen's height. It starts at 4.5% and keeps its size between flights.
  - With no mob locked, a shot flies from the mouth to the first block under the cursor, up to 128 blocks away. With no block there, it goes the way the ghast faces, not toward the cursor. This holds in first person and from behind in third person.
  - Shots carry the ghast's speed, so a boosting ghast doesn't run into its own.
  - Shields cover the sides they are drawn on, however the ghast is turned.
  - The pilot can also use items, attack, break blocks, drop items, switch them with the number keys and open the equipment screen. All of it aims from their eyes to the cross. Only their view stays with the ghast.
  - Passengers look around and use items as usual.
- Opening chat or another screen keeps fly mode on, flying slowly straight ahead.
- Nobody can stand on a ghast in fly mode. It still collides with blocks.
- When the pilot presses the leave key in fly mode, or while the ghast is still levelling out, it first goes back to hover mode, levels out and stops. Only then does the pilot get off, standing on top of it.
  - This takes just over a second. Movement keys do nothing meanwhile, and the mode key calls it off and returns to fly mode.
  - If the ghast can't come to rest, the pilot gets off after 3 seconds anyway.
  - Pilots in hover mode leave at once.
  - Passengers always leave at once. In fly mode they drop off the ghast, which is intended.
- The ghast also hovers again if the pilot leaves the front seat in any other way.
- Shift is not flagged as a conflict with the hover mode descend key, nor Ctrl with Sprint.

### FR-11 — Client options

- Each player's own options are in `config/superhappyghast.json` in their game folder. They apply on any server, and servers don't need the file.

| Option | Default | Effect |
| --- | --- | --- |
| `autoAim` | `false` | Whether fly mode locks onto hostile mobs inside the circle ([FR-10](#fr-10--hover-and-fly-modes)) |
| `pilotThirdPerson` | `true` | Whether taking the pilot's seat switches to third person, until the pilot leaves it ([FR-13](#fr-13--pilots-third-person-view)) |
| `pilotCamera` | `true` | Whether the pilot's third-person camera keeps the ghast and its build in view, clear of the crosshair while hovering and centred in fly mode. With `false`, the mod leaves the camera to vanilla and other mods, and scrolling doesn't zoom. |
| `cameraMotion` | `true` | Whether that camera trails the ghast, so the ghast moves and turns on screen ([FR-13](#fr-13--pilots-third-person-view)). With `false`, it is fixed to the ghast in fly mode. Zooming still works. |
| `cursorLine` | `false` | Whether a thin line joins fly mode's circle to the middle of the screen ([FR-10](#fr-10--hover-and-fly-modes)), in every view. The circles and the cross always show. |

- The file is read when the game starts, and each time the player takes the pilot's seat or enters fly mode, so a change needs no restart.
- If the file or an option is missing, it is added with its default, and anything else in the file stays.
- If an option has a mistake, its default applies and the other options still work. If the file can't be read at all, every default applies. Either way the log says what is wrong, and the file is left unchanged.

### FR-12 — Rocket boost

- A pilot who uses firework rockets with at least five in that hand boosts the ghast and spends five, in hover or fly mode. With fewer, nothing special happens. Passengers can't boost.
- The boost lasts 1.5 seconds for rockets with one gunpowder, and half a second more for each extra one. Using rockets during a boost does nothing and takes none.
- In hover mode the pilot's keys and look decide the direction when the boost starts, not the way the ghast still drifts.
  - Forward boosts where the pilot looks up or down, and back the opposite way. Ascend and descend add to that, or boost straight up or down on their own.
  - Sideways keys don't count, so the boost is parallel to the left and right faces.
  - Without any of those keys it follows the pilot's look up or down.
  - A pilot who looks aside or behind still boosts along the way the ghast faces, because a hovering ghast [keeps its heading](#fr-10--hover-and-fly-modes).
- In fly mode it adds speed straight ahead. Turning is no faster.
- The boost keeps its first direction, relative to the ghast, until it ends. The movement keys don't turn it.
- Four 3D rockets, modelled on vanilla's, show while the boost lasts, without fading in or out. Each side face has one at its top back and one in the middle of the harness's panel, clear of the shields. They point along the boost and spray firework sparks behind them.
- The boost starts as soon as the key is pressed and lasts its full time, even while the server lags.
- The boost ends if the pilot leaves the front seat.

### FR-13 — Pilot's third-person view

- When a player takes the pilot's seat, their view switches to third person from behind. When they leave the seat in any way, the view they had before comes back. Passengers keep their own view.
- F5 works as usual while piloting. It doesn't change which view comes back.
- In third person from behind, the pilot's camera shows the whole ghast and everything built on it, above the hotbar. It allows for the field of view, the window's shape and any angle of view.
- In hover mode it keeps the middle of the screen free for the crosshair.
  - The ghast is below the crosshair. With a tall build that would need a distant camera, it goes beside the crosshair.
  - The camera goes at most 64 blocks back. If a build still doesn't fit, the middle stays free and its far ends leave the screen.
- In fly mode it tilts with the ghast and looks straight at the middle of the ghast and its build, taken together as one box. That middle is in the middle of the screen, also with a tall or lopsided build.
  - The view still points the way the ghast faces, so the ghast covers what is straight ahead. Shots, clicks and items go past the ghast and its build to what is behind them.
  - Blocks on the pilot's own ghast can't be clicked in this view. They can be while hovering, and in first person.
- The camera moves smoothly between the two places when the pilot switches modes, and when the build changes. Walls and ceilings stop it, as in vanilla.
- In that view the camera trails the ghast, so the ghast visibly moves on screen.
  - In fly mode the ghast faces and shifts into a turn, rises or sinks as it pitches, and rolls ahead of the view. A boost leaves the camera further behind, and backing up brings it closer.
  - The camera catches up smoothly within about a second, never swings past, and moves the same at any frame rate. The ghast stays on screen.
  - In hover mode the camera trails the ghast's movement. The view follows the mouse at once.
  - Steering doesn't depend on the camera. With the cursor in the middle, the ghast holds its course.
  - Shots, clicks and items go to what the cross or crosshair covered in the picture, also during a turn.
- In that view scrolling zooms, in both modes.
  - Scrolling up brings the camera closer. It goes from 0.35 to 2.5 times the distance it would have, and at most 64 blocks. Each step changes the distance by an eighth. Trackpads zoom smoothly.
  - While hovering, the middle of the screen stays free at every zoom. In fly mode, the middle of the ghast and its build stays there, and the camera stops short of the build. From close up, the ghast and its build don't fit on screen.
  - The zoom stays for later rides until the game closes.
  - While the pilot holds **Hold to Scroll Items or Aiming Circle** (default **Left Alt**), scrolling resizes the circle in fly mode and switches items in hover mode.
  - In any other view, for passengers and on foot, scrolling does what it did before.
- In that view the crosshair also shows while hovering. Shots, clicks, attacks, arrows and thrown items go to what it covers, within the usual reach. The pilot's own build never catches a shot.
- A hovering pilot who looks round at their ghast without moving can place, mine and use blocks under the crosshair for as long as they like.
- The switch, the camera and its trailing can each be turned off ([FR-11](#fr-11--client-options)).

### FR-14 — Mobs attack ridden ghasts

- When a mob starts to target a player on a Happy Ghast, in any seat, there is a 66% chance that it targets the ghast instead. Otherwise it goes after the player as usual.
- It decides once for each new target: when it notices the player, is provoked by them, or finds them again after losing them, and when a player it already targets gets on. It doesn't decide again while its target stays the same.
- This holds for every mob that targets a player. Only mobs on the same ghast, on its team, or that can't attack it stay after the player.
- A mob that targets the ghast attacks it and gives up by its own rules. Raised [shields](#fr-7--mounted-shields) protect the ghast.

### FR-15 — Inertia

- A piloted ghast has a mass and an inertia tensor, from its own body and every block on it. Both change as soon as a block is placed or broken, also in flight.
- The controls mean the same with any load, and the top speeds and turn rates stay. A load makes the ghast take longer to speed up, slow down and turn. It never swings past where the controls ask it to go.
  - The ghast pushes just as hard with any load. Twice as heavy, it takes twice as long to change its speed.
  - When blocks shift the centre of mass away from the middle of the ghast, the ghast gains [extra turning torque](../research/single-ghast-torque-design-2026-12-17.md). For the same turn request from rest, doubling that offset in the same direction quadruples the extra torque. A load directly above the middle helps pitch and roll but gives no extra yaw torque. A balanced load adds inertia without extra torque.
  - Blocks count more for turning the further out they are. A plank to the side slows yawing and rolling, but hardly pitching.
  - The ghast turns about the centre of mass of its body and blocks together. With a lopsided or tall build, its body and riders swing round that point when it turns, hovers round or levels out, while the centre of mass keeps its course.
  - Without blocks, the ghast flies in fly mode as it would without inertia.
- This holds in hover and fly mode and for [rockets](#fr-12--rocket-boost). Levelling out and stopping before the pilot gets off take at most 2.5 times longer, whatever the load.
- Blocks weigh what they do in Valkyrien Skies 2: wool and planks 500 kg, stone 2,500 and gold 19,300. A ghast weighs 32,000 kg. Data packs can change that with files in its format, `data/<namespace>/vs_mass/*.json`. A block that no file mentions weighs 1,000 kg.
- Riders, armour, shields and the contents of chests don't count. Without a pilot the ghast floats as in vanilla.

### FR-16 — Sleeping

- Each form has its sleep food: snowballs for a normal ghast, bones for a bone ghast and end stone for a dragon ghast. Data packs can change them through the item tags `superhappyghast:sleep_food/normal`, `/bone` and `/dragon`. A ghast refuses the other forms' sleep food without using it up.
- Fed as any [food](#fr-3--feeding-and-forms), each one adds a minute of sleep to a ghast that nobody pilots. Feeds add up, and the sleep counts down while the ghast is loaded. It is saved with the ghast. With a pilot aboard, sleep food only heals.
- A sleeping ghast holds still where it is, as vanilla holds a ghast still for a player standing on it. When its time is up it wakes and floats as usual.
- Whoever takes the front seat wakes it and resets its sleep to nothing. Riders in the other seats don't.
- While it sleeps it shows a snoring face: closed lids, and a mouth that opens from barely open to a wide "O" and closes again with each 4-second breath. Bone and dragon ghasts show it in their faint idle colours. The faces are painted from vanilla's Happy Ghast texture, in its palette.
- Each breath out trails three growing "Z" particles from the corner of the mouth, drifting up and out to the side.
- See the [design report](../research/ghast-sleep-design-2026-12-17.md).

See the [test commands](../code-base-setup.md#commands) for automated coverage. The design reports cover [sleeping](../research/ghast-sleep-design-2026-12-17.md), [inertia](../research/ghast-inertia-design-2026-12-16.md), [mobs that attack ridden ghasts](../research/ghast-mob-target-design-2026-12-16.md), [light on the deck](../research/deck-block-light-design-2026-12-17.md), the [pilot's camera](../research/pilot-camera-design-2026-12-15.md), [its motion and zoom](../research/flight-camera-dynamics-design-2026-12-16.md), [rocket boosts](../research/ghast-rocket-boost-design-2026-12-15.md), [hover and fly modes](../research/ghast-flight-modes-design-2026-12-15.md), [free building](../research/ghast-deck-grid-design-2026-12-15.md) and the [first](../research/ghast-deck-design-2026-12-15.md) and [second](../research/ghast-deck-blocks-design-2026-12-15.md) deck designs it replaced, the [seats](../research/ghast-seats-design-2026-12-15.md), the [shields](../research/ghast-shields-design-2026-12-15.md), the [rider controls and hover steering](../research/rider-controls-design-2026-12-15.md), the [armour](../research/ghast-armor-design-2026-12-15.md), the [charged shot](../research/charged-shot-design-2026-12-14.md) and the [forms](../research/ghast-forms-design-2026-12-14.md).
