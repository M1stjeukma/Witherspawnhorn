# SMP Arsenal for Paper 1.21.11

Paper port of the SMP Arsenal Fabric mod (1.0.1): four unique goat horns plus SMP balance rules.
Server-side only, vanilla clients can join. **Not compiled or run by the author yet - see "Status".**

## Nuke Horn nerf (new)
The old formation went from 20 blocks above you all the way down to the world floor (about 22 layers / 44,000 TNT from Y=64).
Now it stops `nuke.maxDepthBelowPlayer` blocks under you (default **60**):

| Standing at | Before | Now |
|---|---|---|
| Y=64 | 22 layers, 44,198 TNT | 12 layers, 24,108 TNT |
| Y=0 | 13 layers, 26,117 TNT | 12 layers, 24,108 TNT |
| Y=-40 | 7 layers | 7 layers |

Make it deeper or shallower in `config.yml` (400 = old behaviour).

## Horns (all: Mending I, tag on the item, own per-player cooldown, either hand)
| Horn | Cooldown | Ability |
|---|---|---|
| Nuke Horn | 180 s | 28-ring layered TNT formation (10-25.9 blocks out, safe zone 10) |
| Seek | 180 s | 3 Withers, 10 blocks away, 120 degrees apart |
| Yearn | 300 s | Ender Dragon at the block you look at |
| Call | 300 s | 25 TNT columns over 50 ticks, full build height |

Recipes (3x3): Nuke `NHN/TPT/NHN`, Seek `WNW/NGN/WNW`, Call `THT/AGA/THT`, Yearn `PEP/EDE/PEP`
(N nether star, H heavy core, T TNT, P Ponder horn / ender pearl for Yearn, W wither skull, G goat horn,
A enchanted golden apple, E eye of ender, D dragon egg). Each horn can be crafted once per world.

## Other rules
Mace cooldown 30 s; Wind Burst I / Density III / Breach III; Ender Pearl 16 / Breeze Rod 32 stacks;
Strength potions cannot be brewed; TNT-Minecart damage capped at 4 HP.

## Commands (permission `smparsenal.admin`, default op)
`/arsenal give <player> <nuke|seek|yearn|call|all>`, `/arsenal cooldown check|reset <player> [key]`,
`/arsenal crafting status|reset <horn|all>`, `/arsenal config`, `/arsenal reload`

## Build
GitHub: push this folder, Actions builds it, download the **SmpArsenal** artifact (jar).
Local: JDK 21 + `mvn package` -> `target/SmpArsenal-1.1.0.jar` into `plugins/`.

## Differences from the Fabric mod (Paper API limits)
* **Stack sizes**: a plugin cannot change an item type's default max stack. Online players' inventories are checked every
  `limits.sanitizeIntervalTicks` (default 2 s): pearls / breeze rods get a per-item max stack and oversized stacks are split.
  Chests and ender chests are not scanned, so a stack can briefly exceed the limit until it is in a player's inventory.
* **Enchant caps**: enforced on the enchanting table, anvil, mace attacks and the same inventory sweep (covers loot, trades,
  `/enchant`). Items inside chests are not scanned.
* **Strength**: the brew is cancelled, so the stand keeps the ingredients (it may restart the cycle).
* **Yearn dragon AI**: Paper has no API for the "charge player" phase. Instead the dragon's flight centre (podium) is moved
  onto the nearest player, so vanilla circling/strafing happens around them. Unverified in-game.
* Cooldown / crafted-horn data is in `<main world>/smp_arsenal/state.yml` (the Fabric `state.json` is not imported).
  Dragons are tagged with persistent data instead of UUID lists.
* Horns made by the Fabric mod (custom_data) are not recognised; use `/arsenal give`.

## Status
Source only. The previous build attempt of another plugin hit an API-name mismatch, so expect possible small compile
errors on first build (most likely: `EnderDragon#setPodium`, `HumanEntity#hasCooldown(ItemStack)`). Send the error log
and it is a one-line fix.
