package dev.smparsenal.ability;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.util.Vector;

final class Spawn {
    private Spawn() {}

    /**
     * Instant-fuse TNT placed exactly at its final position (no motion, no gravity), so terrain cannot shorten its
     * travel and the safe zone is exact. Normal vanilla explosion. Skips unloaded chunks instead of loading them.
     */
    static boolean tnt(World world, double x, double y, double z, Entity owner) {
        if (y < world.getMinHeight() || y >= world.getMaxHeight()) return false;
        if (!world.isChunkLoaded((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4)) return false;
        world.spawn(new Location(world, x, y, z), TNTPrimed.class, t -> {
            t.setFuseTicks(0);
            t.setGravity(false);
            t.setVelocity(new Vector(0, 0, 0));
            if (owner != null) t.setSource(owner);
        });
        return true;
    }
}
