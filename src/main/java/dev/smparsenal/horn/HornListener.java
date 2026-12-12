package dev.smparsenal.horn;

import dev.smparsenal.SmpArsenal;
import dev.smparsenal.core.HornType;
import dev.smparsenal.core.TimeFmt;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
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

/**
 * Activation on right-click with a tagged horn (either hand). Cooldowns are per player (not per item), so swapping,
 * dropping or re-picking the horn changes nothing.
 */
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
        HornType type = found.get();
        Player p = e.getPlayer();

        // Vanilla uses the main hand first; the off-hand event is ignored when the main hand also holds a goat horn.
        if (e.getHand() == EquipmentSlot.OFF_HAND
                && p.getInventory().getItemInMainHand().getType() == Material.GOAT_HORN) return;

        // Right-clicking a chest/door/etc. opens it instead of blowing the horn (unless sneaking).
        if (a == Action.RIGHT_CLICK_BLOCK && !p.isSneaking() && e.getClickedBlock() != null
                && e.useInteractedBlock() != Event.Result.DENY && e.getClickedBlock().getType().isInteractable()) return;

        // Vanilla's own goat-horn cooldown: vanilla will refuse to blow, so do not fire the ability either.
        if (p.hasCooldown(item)) return;

        long rem = plugin.remaining(p.getUniqueId(), type.id);
        if (rem > 0) {
            p.sendActionBar(Component.text(type.displayName + " is recharging: " + TimeFmt.ticks(rem), NamedTextColor.RED));
            e.setUseItemInHand(Event.Result.DENY);
            return;
        }
        if (!plugin.abilities().activate(type, p)) {
            e.setUseItemInHand(Event.Result.DENY);     // refused (e.g. no target block) -> cooldown NOT consumed
            return;
        }
        plugin.startCooldown(p.getUniqueId(), type.id);   // let vanilla play the horn
    }
}
