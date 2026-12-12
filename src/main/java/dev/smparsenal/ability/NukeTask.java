package dev.smparsenal.ability;

import dev.smparsenal.core.NukeGeometry;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.UUID;

/** Streams the Nuke formation into the world, limited by the shared per-tick TNT budget. */
final class NukeTask implements TaskScheduler.Task {
    private final World world;
    private final UUID owner;
    private final NukeGeometry.Sequence seq;

    NukeTask(World world, UUID owner, NukeGeometry.Sequence seq) {
        this.world = world;
        this.owner = owner;
        this.seq = seq;
    }

    @Override
    public boolean tick(TaskScheduler.Budget budget) {
        Player ownerEntity = Bukkit.getPlayer(owner);   // null if offline: TNT simply has no owner
        while (budget.tnt > 0 && seq.hasNext()) {
            double[] p = seq.next();
            Spawn.tnt(world, p[0], p[1], p[2], ownerEntity);
            budget.tnt--;
        }
        return !seq.hasNext();
    }
}
