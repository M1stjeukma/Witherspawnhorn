package dev.smparsenal.ability;

import dev.smparsenal.SmpArsenal;
import dev.smparsenal.core.FireSchedule;
import dev.smparsenal.core.OrbitalPlanner;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Orbital Cannons. Column k starts at activationTick + k*interval (game ticks). A column is spawned whole in the tick it
 * starts (all levels, 3x3 each) so its vertical formation is always intact.
 */
final class OrbitalTask implements TaskScheduler.Task {
    private final SmpArsenal plugin;
    private final World world;
    private final UUID owner;
    private final double ox, oz;
    private final FireSchedule schedule;
    private final double minR, maxR;
    private final int spacing, minY, topY;
    private int skippedColumns;

    OrbitalTask(SmpArsenal plugin, World world, UUID owner, double ox, double oz, long startTick) {
        var cfg = plugin.cfg();
        this.plugin = plugin;
        this.world = world;
        this.owner = owner;
        this.ox = ox;
        this.oz = oz;
        this.schedule = new FireSchedule(startTick, cfg.orbitalIntervalTicks, cfg.orbitalColumns);
        this.minR = OrbitalPlanner.minCenterRadius(cfg.orbitalSafetyRadius, 1);
        this.maxR = Math.max(cfg.orbitalRadius, minR + 0.5);
        this.spacing = cfg.orbitalVerticalSpacing;
        this.minY = world.getMinHeight();
        this.topY = world.getMaxHeight() - 1;       // full build height, independent of the player's Y
    }

    @Override
    public boolean tick(TaskScheduler.Budget budget) {
        int due = schedule.poll(world.getGameTime());
        if (due > 0) {
            Player ownerEntity = Bukkit.getPlayer(owner);
            for (int i = 0; i < due; i++) fireColumn(ownerEntity);
        }
        if (schedule.done() && skippedColumns > 0) {
            plugin.getLogger().warning("Orbital Cannons: " + skippedColumns + " column(s) skipped (chunk not loaded)");
            skippedColumns = 0;
        }
        return schedule.done();
    }

    private void fireColumn(Player ownerEntity) {
        double[] off = OrbitalPlanner.sampleOffset(ThreadLocalRandom.current()::nextDouble, minR, maxR);
        double cx = ox + off[0], cz = oz + off[1];
        if (!world.isChunkLoaded((int) Math.floor(cx) >> 4, (int) Math.floor(cz) >> 4)) {
            skippedColumns++;
            return;
        }
        for (double y = topY; y >= minY; y -= spacing)
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++)
                    Spawn.tnt(world, cx + dx, y, cz + dz, ownerEntity);
    }
}
