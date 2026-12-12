package dev.nukehorn;

import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerStatisticIncrementEvent;

/**
 * Same trigger as the datapack: the "used goat horn" statistic going up.
 * That only increments when a horn is actually played (not while on cooldown).
 */
public final class HornListener implements Listener {

    private final NukeHornPlugin plugin;
    private final NukeService service;

    public HornListener(NukeHornPlugin plugin, NukeService service) {
        this.plugin = plugin;
        this.service = service;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onStat(PlayerStatisticIncrementEvent e) {
        if (e.getStatistic() != Statistic.USE_ITEM || e.getMaterial() != Material.GOAT_HORN) {
            return;
        }
        service.tryActivate(e.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        service.clearLock(e.getPlayer().getUniqueId());
    }
}
