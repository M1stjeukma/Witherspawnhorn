package dev.smparsenal.horn;

import dev.smparsenal.SmpArsenal;
import dev.smparsenal.core.HornType;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Optional;

/** Right-click with a horn (either hand) fires its ability. Only the normal vanilla goat-horn cooldown applies. */
public final class HornListener implements Listener {
    private final SmpArsenal plugin;

    public HornListener(SmpArsenal plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent e) {
        Action a = e.getAction();
        if (a != Action.RIGHT_CLICK_AIR && a != Action.RIGHT_CLICK_BLOCK) return;
        if (e.useItemInHand() == Event.Result.DENY) return;

        ItemStack item = e.getItem();
        Optional<HornType> found = plugin.items().identify(item);
        if (found.isEmpty()) return;
        Player p = e.getPlayer();

        // Vanilla uses the main hand first; ignore the off-hand event when the main hand also holds a goat horn.
        if (e.getHand() == EquipmentSlot.OFF_HAND
                && p.getInventory().getItemInMainHand().getType() == Material.GOAT_HORN) return;

        // Right-clicking a chest/door/etc. opens it instead of blowing the horn (unless sneaking).
        if (a == Action.RIGHT_CLICK_BLOCK && !p.isSneaking() && e.getClickedBlock() != null
                && e.useInteractedBlock() != Event.Result.DENY && e.getClickedBlock().getType().isInteractable()) return;

        // Normal vanilla goat-horn cooldown (7 s, shared by all goat horns): while it runs the horn does not play,
        // so the ability must not fire either. Vanilla applies the cooldown itself right after the horn is played.
        if (p.hasCooldown(item)) return;

        plugin.abilities().activate(found.get(), p);
    }
}
