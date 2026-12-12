# NukeHorn (Paper 1.21.11)

Port of the "Nuke Horn" datapack. Blowing the tagged goat horn spawns layers of
TNT rings 10-20 blocks out from you, every 7 blocks, from 20 blocks above you down to Y=-64.

## Build
Requires JDK 21 and Maven:

    mvn package

Jar: `target/NukeHorn-1.0.0.jar` -> put in `plugins/`.

## Use
- `/nukehorn give [player]` - gives the horn
- `/nukehorn reload`
- Permissions: `nukehorn.use` (blow it, default op), `nukehorn.admin` (command, default op)

All numbers from the datapack's generator CONFIG are in `config.yml`.
Unlike the datapack, TNT is spawned `layers-per-tick` layers per tick (default 1, ~1000 TNT/tick)
so the server doesn't freeze; no `max_command_sequence_length` gamerule is needed.
Back up your world first.

## Build on GitHub
Push the project to a GitHub repo. The workflow in `.github/workflows/build.yml` runs on every push,
and the jar appears under the run's **Artifacts**. Pushing a tag like `v1.0.0` also attaches the jar to a Release.
