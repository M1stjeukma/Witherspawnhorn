package dev.smparsenal.ability;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import dev.smparsenal.SmpArsenal;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Yearn dragons are marked with a persistent-data tag, so they are recognised again after restarts and chunk reloads.
 *
 * AI: a dragon outside The End has no fight and circles the world origin. This controller moves the dragon's flight
 * centre (podium) onto the nearest player, so the vanilla holding-pattern/strafing logic keeps it around that player.
 * Safety nets: stuck watchdog (teleport above target), idle despawn (no players in the world), dragon cap.
 * NOT VERIFIED IN-GAME.
 */
public final class DragonController implements Listener {
    private static final int PROGRESS_WINDOW = 100;     // ticks between progress samples

    private static final class Tracked {
        final EnderDragon dragon;
        Location lastSample;
        long lastSampleTick, lastPlayerSeen = -1;
        int stuckTicks;
        Tracked(EnderDragon d) { dragon = d; }
    }

    private final SmpArsenal plugin;
    private final NamespacedKey tag;
    private final Map<UUID, Tracked> dragons = new HashMap<>();

    public DragonController(SmpArsenal plugin) {
        this.plugin = plugin;
        this.tag = new NamespacedKey(plugin, "yearn_dragon");
    }

    /** Spawns a tagged Ender Dragon. */
    public void spawn(Location at) {
        at.getWorld().spawn(at, EnderDragon.class,
                d -> d.getPersistentDataContainer().set(tag, PersistentDataType.BYTE, (byte) 1));
    }

    private boolean isYearn(Entity e) {
        return e instanceof EnderDragon d && d.getPersistentDataContainer().has(tag, PersistentDataType.BYTE);
    }

    @EventHandler
    public void onAdd(EntityAddToWorldEvent e) {
        if (isYearn(e.getEntity())) {
            EnderDragon d = (EnderDragon) e.getEntity();
            dragons.put(d.getUniqueId(), new Tracked(d));
        }
    }

    @EventHandler
    public void onRemove(EntityRemoveFromWorldEvent e) {
        dragons.remove(e.getEntity().getUniqueId());
    }

    public int count() {
        dragons.values().removeIf(t -> !t.dragon.isValid() || t.dragon.isDead());
        return dragons.size();
    }

    public void clear() { dragons.clear(); }

    public void tick(long now) {
        if (dragons.isEmpty() || !plugin.cfg().dragonAiEnabled) return;
        for (Iterator<Tracked> it = dragons.values().iterator(); it.hasNext(); ) {
            Tracked t = it.next();
            EnderDragon d = t.dragon;
            if (!d.isValid() || d.isDead()) { it.remove(); continue; }
            think(t, now);
        }
    }

    private void think(Tracked t, long now) {
        var cfg = plugin.cfg();
        EnderDragon d = t.dragon;
        Player target = nearestTarget(d);
        if (t.lastPlayerSeen < 0) t.lastPlayerSeen = now;

        if (target == null) {                                           // nobody to fight in this world
            if (cfg.dragonIdleDespawnSeconds > 0 && now - t.lastPlayerSeen > cfg.dragonIdleDespawnSeconds * 20L) {
                plugin.getLogger().info("Yearn dragon discarded after " + cfg.dragonIdleDespawnSeconds
                        + "s with no players in its world");
                d.remove();
            }
            return;
        }
        t.lastPlayerSeen = now;

        // stuck watchdog: no real movement for dragonStuckSeconds while a target exists -> reposition above the target
        Location pos = d.getLocation();
        if (t.lastSample == null) {
            t.lastSample = pos;
            t.lastSampleTick = now;
        } else if (now - t.lastSampleTick >= PROGRESS_WINDOW) {
            boolean moved = pos.distance(t.lastSample) >= 4.0;
            t.lastSample = pos;
            t.lastSampleTick = now;
            t.stuckTicks = moved ? 0 : t.stuckTicks + PROGRESS_WINDOW;
            if (cfg.dragonStuckSeconds > 0 && t.stuckTicks >= cfg.dragonStuckSeconds * 20) {
                d.teleport(target.getLocation().add(0, 25, 0));
                t.stuckTicks = 0;
                plugin.getLogger().info("Yearn dragon was stuck; repositioned above its target");
            }
        }

        // keep the dragon's flight centre on the target so it fights there instead of circling the world origin
        d.setPodium(target.getLocation());
    }

    /** Nearest survival-mode player at ANY distance, else the nearest creative player. Spectators/dead ignored. */
    private static Player nearestTarget(EnderDragon d) {
        Player survival = null, creative = null;
        double bs = Double.MAX_VALUE, bc = Double.MAX_VALUE;
        for (Player p : d.getWorld().getPlayers()) {
            if (p.getGameMode() == GameMode.SPECTATOR || p.isDead()) continue;
            double dist = p.getLocation().distanceSquared(d.getLocation());
            if (p.getGameMode() == GameMode.CREATIVE) {
                if (dist < bc) { bc = dist; creative = p; }
            } else if (dist < bs) {
                bs = dist;
                survival = p;
            }
        }
        return survival != null ? survival : creative;
    }
}
