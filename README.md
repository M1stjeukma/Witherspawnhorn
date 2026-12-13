# SMP Arsenal for Paper 1.21.11 (horns only)

Two goat horns with the normal vanilla goat-horn cooldown (7 s). No crafting limits, no other rules. Server-side only.
Horns look like a normal Goat Horn (no custom name) with an invisible Mending glint; the instrument line is shown.

| Horn | Ability |
|---|---|
| Nuke Horn | Layered TNT formation, 5 layers from 14 blocks above to 14 below you; with blast reach it destroys about 20 above to 20 below (`nuke.startHeightAboveActivation`, `nuke.maxDepthBelowPlayer`) |
| Seek | 3 Withers (1 each side, 1 above) in the full spawn phase |

Recipes: Nuke `NHN/TPT/NHN`, Seek `WNW/NGN/WNW`
(N nether star, H heavy core, T TNT, P Ponder horn, W wither skull, G goat horn).

Commands (op): `/arsenal give <player> <nuke|seek|all>`, `/arsenal config`, `/arsenal reload`.

Build: push to GitHub (`.github/workflows/main.yml`) and download the **SmpArsenal** artifact, or `mvn package`.
