**Created** 2026-12-17 02:47:35 UTC

**Last modified** 2026-12-17 03:26:30 UTC

# Sleeping Happy Ghasts

## Abstract

**A Happy Ghast fed its form's sleep food sleeps for a minute per feed: snowballs for a normal ghast, bones for a bone ghast and end stone for a dragon ghast.** While it sleeps, it holds still where it is instead of floating off once its riders get off. It shows a snoring face whose mouth opens and closes with each slow breath, and each breath out trails three "Z"s from its mouth. Whoever takes the front seat wakes it, and its sleep starts again from nothing.

Holding still is vanilla's own: the Happy Ghast already holds still while a player stands on it, and a sleeping ghast counts as one. The snoring faces are painted at run time from vanilla's Happy Ghast texture, like the shooting face and the bone and dragon skins, so they keep vanilla's palette and follow resource packs. The "Z" is an original 8 by 8 particle in the style of vanilla's heart and note.

## Behaviour

| Topic | Behaviour | Decided by |
| --- | --- | --- |
| Why | A ghast holds still after its riders get off, rather than floating away | Owner |
| Sleep food | Snowballs for a normal ghast, bones for a bone ghast and end stone for a dragon ghast. The item tags `superhappyghast:sleep_food/normal`, `/bone` and `/dragon` hold them, so data packs can change them. | Owner (the foods); **my choice** (the tags) |
| Other forms' sleep food | Refused and not used up, as a form's own transformation food is. So a bone or dragon ghast no longer eats snowballs. | **My choice** |
| Feeding | As any food: from any seat, or at the mouth from outside. It also heals 1 health and breaks a transformation streak, as snowballs did. | **My choice**, following the forms |
| How long | Each feed adds 1 minute (1,200 ticks). Feeds add up without a limit. The time counts down only while the ghast is loaded, as vanilla's timers do. It is saved with the ghast. | Owner (1 minute each); **my choice** (no limit, counting while loaded) |
| Pilot | Whoever takes the front seat wakes the ghast and resets its sleep to nothing, whether by clicking, `/ride` or any other way. While someone sits there, sleep food only heals. | Owner (resets); **my choice** (no sleep with a pilot aboard) |
| Passengers | Riders in the other seats don't wake it | **My choice**, since only the pilot seat was named |
| Holding still | As vanilla holds a ghast still for a player above it: it doesn't move or float, faces square, and others can stand on it. With its AI on, it moved less than 0.05 blocks in the test. | **My choice**, by Rule 10 |
| Waking | When its time is up it wakes, and floats off again after vanilla's own half-second timeout. A pilot can steer at once. | **My choice** |
| Face | Closed lids that dip in the middle, and a mouth that goes from barely open to a small "o" and a wide "O" and back. The bone and dragon ghasts show it faint, in their idle colours (since their [revamp](ghast-forms-design-2026-12-14.md#revamped-skins) the same day; it first glowed). | Owner (snoring face, small animation, vanilla style); **my choice** (the drawing) |
| Breath | 4 seconds: closed for 1.5, opening, open for 1.2, closing, closed again. Each ghast starts at its own point, so a row of them doesn't snore in step. | **My choice** |
| Zs | Three per breath out, each larger, from the corner of the mouth. They drift up and out to the ghast's left, sway, grow, and fade after 2.5 seconds, so they don't hide the face. | Owner (Zs); **my choice** (the rest) |
| Sound | None | **My choice**: not asked for. Vanilla's fox sleeping sound could be added. |

## Design

- **`sleep.GhastSleep`** holds the rules on the server. The `sleep_ticks` attachment is saved and stays on the server. The `asleep` attachment is synced to every client that sees the ghast, and only changes when it falls asleep or wakes. `tick` counts down, and resets the sleep at once when the front seat is taken.
- **`GhastForm.sleepFood`** gives each form its tag, beside its transformation food. `GhastFeeding.canFeed` refuses another form's sleep food, and `feed` adds the sleep after healing.
- **Holding still.** `HappyGhastMixin` adds a sleeping ghast to vanilla's `scanPlayerAboveGhast`. Vanilla then keeps its still timeout topped up, syncs its stay-still flag and position, stops its move, float and look controls, and lets players stand on it. No movement code of our own runs.
- **Waking.** In `addPassenger`, after the seat is recorded, a new pilot wakes the ghast. Vanilla had just topped up the still timeout because the ghast slept, so the mixin asks `scanPlayerAboveGhast` again, as vanilla does when someone boards, and clears it if nobody stands on the ghast. Without that the pilot couldn't steer for half a second.
- **The face.** `client.SnoringFacePainter`, plain Java, clears vanilla's eyes and mouth and draws the snoring ones from pixel templates on vanilla's 32 by 32 face grid, scaled to the sheet's resolution. Every colour is the face's own: its skin, its darkest feature colour, and the face colours nearest to vanilla's edge and shade between them. `GhastFormTextures` registers three frames for each form. The bone and dragon frames run the snoring sheet through `GhastSkinPainter`, as their idle faces run vanilla's, so the new features take the same faint colours.
- **The animation.** `client.GhastSleepClient` works out the breath from the ghast's tick count and id, and `HappyGhastRendererMixin` picks the frame's texture. Entity textures can't be animated by `.mcmeta`, so each frame is a texture of its own.
- **The Zs.** `GhastSleep.SNORE` is a simple particle type from Fabric's `FabricParticleTypes`, and `client.SnoreParticle` a vanilla `SingleQuadParticle`, registered with Fabric's `ParticleProviderRegistry`. Each client makes them itself in time with the face, so nothing is sent for them. `scripts/SnoreParticleArt.java` draws `textures/particle/snore.png`.

## Alternatives considered

- **Stopping movement in our own code**, by zeroing the ghast's motion or removing its goals. Vanilla's still timeout already does all of it, with its sync, so Rule 10 points to it.
- **Sending the count to clients.** A synced count that changes every tick would send a packet every tick. Clients only need to know whether the ghast sleeps, and the face's timing comes from its own ticks.
- **Comparing game times** for when the sleep ends. The journal warns that client and server clocks drift apart while a server lags. A count on the server and a flag for clients don't.
- **An animated `.mcmeta` texture.** Vanilla only animates textures on atlases, not entity textures.
- **Drawing the faces as checked-in PNG files.** They would ship a copy of vanilla's face and ignore resource packs. Painting at run time, as the other faces are, avoids both.
- **Zs rising straight from the mouth.** Seen from in front they crossed the eyes in the first screenshots, so they now trail out to one side.

## Verification

- **Server game tests** (`GhastSleepGameTest`, 4 tests):
  - two snowballs make two minutes, the ghast holds still by vanilla's timeout, and when the time is up it wakes and is free to float off;
  - each form sleeps on its own food and refuses the others' without using them up;
  - a passenger at the back leaves it asleep, a pilot wakes it and can steer at once, a snowball with a pilot aboard only heals, and without the pilot it sleeps again;
  - the sleep is saved and loaded.
- **Client game test** (`GhastSleepClientGameTest`) with three harnessed ghasts, one of each form:
  - a real right-click with a snowball at the normal ghast's mouth makes it sleep, and its client hears so;
  - the bone and dragon ghasts sleep on a bone and end stone;
  - with their AI on, they don't move while asleep;
  - every frame of the breath is seen in turn, and screenshots show all three faces close up, wide open, and a trail of Zs;
  - `/ride` into the front seat wakes the ghast and its face goes back to normal.
- **The art** was tuned on enlarged renders from the vanilla textures, next to vanilla's own face, for all three forms, and then looked at in the game.
- The forms, seats, armour, rider controls, shields and hover client tests passed with the change.

## Limits

- A resource pack that moves the Happy Ghast's eyes or mouth away from vanilla's places gets the snoring features in vanilla's places.
- Nothing else wakes a ghast: not damage, not a leash and not a passenger. Mobs that attack it find it holding still.
- Leads on a sleeping ghast weren't tried.
- Two players, a dedicated server and other mods weren't tested with this.
