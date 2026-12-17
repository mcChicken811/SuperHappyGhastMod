**Created** 2026-12-17 01:26:48 UTC

**Last modified** 2026-12-17 01:26:48 UTC

# Sleeping on the ghast

## Abstract

**Players can sleep in beds on a ghast, and it never sets their spawn point.** Vanilla does the sleeping: the rules, the night that passes, and the insomnia that ends. The mod puts the sleeper where the bed is in the world, keeps them in it while the ghast moves or rolls over, and lets them get up beside it.

## Decisions

| Topic | Decision | Decided by |
| --- | --- | --- |
| Sleeping | Beds on a ghast can be slept in | Owner |
| Spawn point | Never set, neither by sleeping nor by a click during the day | Owner |
| While someone sleeps | A ghast without a pilot holds still. A pilot can fly on, also in fly mode, and the sleeper stays in bed. | **My choice** |
| Waking in fly mode | The player sits down in a free seat, because nobody can stand there. With no free seat they fall. | **My choice** |
| The Nether and the End | The bed explodes at the ghast, as beds do there | **My choice**, vanilla's rule |
| Straw beds | Work too, and fall apart after one night as usual | Comes with vanilla's code |

## How it works

A sleeper's bed is stored by its block position, which on a ghast is far above the world.

- **`DeckBeds`** turns that into the place on the ghast. `LivingEntityMixin` uses it to lie down and get up.
- **Staying in bed.** On the server `GhastDeck.tick` moves sleepers with the ghast. On a client `PlayerMixin` does, because the client knows best where it draws the ghast. `ServerGamePacketListenerImplMixin` stops the server from pulling them back.
- **Getting up** uses vanilla's search for a free place. It looks into chunks for walls, so `LevelMixin` answers for regions there too.
- **The spawn point.** `ServerPlayerMixin` answers that a bed on a ghast can't set it. So sleeping there doesn't earn the advancement for setting it either.
- **`AbstractBedBlockMixin`** takes the rules for sleeping from where the ghast is, and **`BedBlockMixin`** makes beds explode there.
- **Drawing.** `DeckSleepers` draws sleepers exactly where the ghast is drawn, turned with it, and shows the view from the bed.

## Verification

- **Server game tests** (`GhastDeckBedsGameTest`): falling asleep, moving and turning with the ghast, getting up beside the bed and not into walls, the spawn point, flying on and rolling with someone asleep, waking in flight, by day, from the ground, and in the Nether.
- **Client game test** (`GhastDeckBedsClientGameTest`), with a real click: lies down, stays in bed for 30 ticks while the ghast moves and turns, and gets up in the morning on the ghast with the spawn point unchanged. I looked at the pictures from the bed and from outside.
- It passed without other mods and with Lithium, Sodium and Iris. All 126 server game tests passed, also with Lithium, C2ME, Krypton and FerriteCore. The deck, seat and first camera client tests passed.
- **Not run:** the other client game tests, to save time.

## Limits

- **Two players were not tested in the game,** so nobody has yet seen someone else asleep on a flying ghast. The server tests use two mock players.
- **Leaving the game** while asleep puts the player where the bed was. If the ghast moves on meanwhile, they come back without it.
- **Villagers** don't find beds on a ghast.
- Monsters near the ghast keep players awake, as they do on the ground.
