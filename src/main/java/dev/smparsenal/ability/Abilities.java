package dev.smparsenal.ability;

import dev.smparsenal.SmpArsenal;
import dev.smparsenal.core.HornType;
import dev.smparsenal.core.NukeGeometry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wither;
import org.bukkit.util.RayTraceResult;

/** The four abilities. Each returns false when it refused to start (then no cooldown is consumed). */
public final class Abilities {
    private final SmpArsenal plugin;

    public Abilities(SmpArsenal plugin) {
        this.plugin = plugin;
    }

    public boolean activate(HornType type, Player p) {
        return switch (type) {
            case NUKE -> nuke(p);
            case SEEK -> seek(p);
            case YEARN -> yearn(p);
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
        if (!plugin.cfg().witherEnabled) {
            fail(p, "Wither summoning is disabled by the server.");
            return false;
        }
        World world = p.getWorld();
        Location loc = p.getLocation();
        double yaw = Math.toRadians(loc.getYaw());
        for (int i = 0; i < 3; i++) {                      // exactly 3, 120 degrees apart, first one straight ahead
            double a = yaw + i * (2 * Math.PI / 3);
            Location at = new Location(world, loc.getX() - Math.sin(a) * 10, loc.getY(), loc.getZ() + Math.cos(a) * 10);
            world.spawn(at, Wither.class);
        }
        feedback(p, Sound.ENTITY_WITHER_SPAWN, "Seek: three Withers rise around you", NamedTextColor.DARK_GRAY);
        return true;
    }

    // ------------------------------------------------------------------ Yearn
    private boolean yearn(Player p) {
        var b = plugin.cfg();
        if (!b.dragonEnabled) {
            fail(p, "Ender Dragon summoning is disabled by the server.");
            return false;
        }
        if (plugin.dragons().count() >= b.maxActiveDragons) {
            fail(p, "Too many Ender Dragons are already active.");
            return false;
        }
        RayTraceResult hit = p.rayTraceBlocks(b.yearnMaxTargetDistance, FluidCollisionMode.NEVER);
        Block block = hit == null ? null : hit.getHitBlock();
        if (block == null) {
            fail(p, "Yearn needs a block in sight (within " + (int) b.yearnMaxTargetDistance + " blocks).");
            return false;
        }
        Location at = new Location(p.getWorld(), block.getX() + 0.5, block.getY(), block.getZ() + 0.5);
        plugin.dragons().spawn(at);
        feedback(p, Sound.ENTITY_ENDER_DRAGON_GROWL,
                "Yearn: the dragon answers at " + block.getX() + " " + block.getY() + " " + block.getZ(),
                NamedTextColor.DARK_PURPLE);
        return true;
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
