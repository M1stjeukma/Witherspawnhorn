# SMP Arsenal for Paper 1.21.11 (horns only)

Three goat horns. No cooldowns, no crafting limits, no other rules. Server-side only.

| Horn | Ability |
|---|---|
| Nuke Horn | Layered TNT formation. Stops `nuke.maxDepthBelowPlayer` (default 60) blocks below you |
| Seek | 3 Withers: 1 on each side of you and 1 above, each in its full spawn phase (animation, explosion, sound) |
| Call | 25 orbital TNT columns |

Recipes: Nuke `NHN/TPT/NHN`, Seek `WNW/NGN/WNW`, Call `THT/AGA/THT`
(N nether star, H heavy core, T TNT, P Ponder horn, W wither skull, G goat horn, A enchanted golden apple).
Craft as many as you like. The vanilla 7 s goat-horn cooldown is removed too.

Commands (op): `/arsenal give <player> <nuke|seek|call|all>`, `/arsenal config`, `/arsenal reload`.

Build: push to GitHub (`.github/workflows/main.yml`) and download the **SmpArsenal** artifact, or `mvn package`.
