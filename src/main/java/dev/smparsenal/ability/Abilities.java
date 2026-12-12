package dev.smparsenal.ability;

import dev.smparsenal.SmpArsenal;
import dev.smparsenal.core.HornType;
import dev.smparsenal.core.NukeGeometry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wither;

/** The three abilities. Each returns false when it refused to start. */
public final class Abilities {
    private final SmpArsenal plugin;

    public Abilities(SmpArsenal plugin) {
        this.plugin = plugin;
    }

    public boolean activate(HornType type, Player p) {
        return switch (type) {
            case NUKE -> nuke(p);
            case SEEK -> seek(p);
            case CALL -> call(p);
        };
    }

    // ------------------------------------------------------------------ Nuke
    private boolean nuke(Player p) {
        var c = plugin.cfg();
        World world = p.getWorld();
        Location loc = p.getLocation();

        var rings = NukeGeometry.rings(c.nukeInnerSafetyRadius, c.nukeBaseOuterRadius, c.nukeBaseRings,
                c.nukeExtraRings, c.nukeTntPerBlock);
        double startY = loc.getY() + c.nukeStartHeight;

        // NERF: the formation stops maxDepthBelowPlayer blocks under the player (and never goes below the world floor).
        int minY = Math.max(world.getMinHeight(), (int) Math.floor(loc.getY()) - c.nukeMaxDepthBelow);
        int layers = NukeGeometry.layerCount(startY, minY, c.nukeVerticalSpacing);
        if (layers <= 0) {
            fail(p, "Nothing to bombard: you are below the world.");
            return false;
        }
        var seq = new NukeGeometry.Sequence(rings, layers, startY, c.nukeVerticalSpacing,
                loc.getX(), loc.getZ(), loc.getYaw());
        plugin.scheduler().add(new NukeTask(world, p.getUniqueId(), seq));
        long total = layers * NukeGeometry.tntPerLayer(rings);
        feedback(p, Sound.BLOCK_BEACON_ACTIVATE,
                "Nuke Horn: " + rings.size() + " rings x " + layers + " layers, " + total + " TNT incoming",
                NamedTextColor.RED);
        return true;
    }

    // ------------------------------------------------------------------ Seek
    private boolean seek(Player p) {
        var c = plugin.cfg();
        World world = p.getWorld();
        Location loc = p.getLocation();
        double yaw = Math.toRadians(loc.getYaw());
        // "right" of the facing direction (yaw 0 faces +Z, so right is -X)
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);

        int count = 0;
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 1; i <= c.seekPerSide; i++) {
                double off = side * i * c.seekSideSpacing;
                spawnWither(world, loc.getX() + rx * off, loc.getY(), loc.getZ() + rz * off, c.seekSpawnTicks);
                count++;
            }
        }
        if (c.seekAbove) {
            spawnWither(world, loc.getX(), loc.getY() + c.seekAboveHeight, loc.getZ(), c.seekSpawnTicks);
            count++;
        }
        if (count == 0) {
            fail(p, "Seek is configured to spawn no Withers.");
            return false;
        }
        // No sound here on purpose: the vanilla spawn sound plays by itself when each Wither finishes its spawn phase.
        p.sendActionBar(Component.text("Seek: " + count + " Withers are awakening", NamedTextColor.DARK_GRAY));
        return true;
    }

    private void spawnWither(World world, double x, double y, double z, int spawnTicks) {
        world.spawn(new Location(world, x, y, z), Wither.class, w -> {
            if (spawnTicks > 0) w.setInvulnerableTicks(spawnTicks);   // vanilla spawn phase: animation, then explosion + sound
        });
    }

    // ------------------------------------------------------------------ Call
    private boolean call(Player p) {
        World world = p.getWorld();
        Location loc = p.getLocation();
        plugin.scheduler().add(new OrbitalTask(plugin, world, p.getUniqueId(), loc.getX(), loc.getZ(), world.getGameTime()));
        feedback(p, Sound.BLOCK_BEACON_ACTIVATE, "Call: " + plugin.cfg().orbitalColumns + " orbital columns inbound",
                NamedTextColor.GOLD);
        return true;
    }

    // ------------------------------------------------------------------ helpers
    private void feedback(Player p, Sound sound, String msg, NamedTextColor colour) {
        p.getWorld().playSound(p.getLocation(), sound, SoundCategory.PLAYERS, 1.0f, 1.0f);
        p.sendActionBar(Component.text(msg, colour));
    }

    private void fail(Player p, String msg) {
        p.sendActionBar(Component.text(msg, NamedTextColor.RED));
    }
}
