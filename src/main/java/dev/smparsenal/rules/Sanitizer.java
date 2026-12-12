package dev.smparsenal.rules;

import dev.smparsenal.SmpArsenal;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Map;

/**
 * Enforces the mace enchantment caps and the reduced stack sizes on items players carry.
 *
 * Paper plugins cannot change an item type's default maximum stack size, so stack limits are enforced per stack:
 * limited items get a per-item max_stack_size component and oversized stacks are split. Chests/ender chests are not
 * scanned (only online players' inventories).
 */
public final class Sanitizer {
    private final SmpArsenal plugin;

    public Sanitizer(SmpArsenal plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------- caps
    /** @return cap, or 0 if the enchantment is not restricted. */
    public int capFor(Enchantment e) {
        var l = plugin.cfg();
        if (!l.enforceMaceEnchantLimits) return 0;
        if (e.equals(Enchantment.WIND_BURST)) return l.windBurstMax;
        if (e.equals(Enchantment.DENSITY)) return l.densityMax;
        if (e.equals(Enchantment.BREACH)) return l.breachMax;
        return 0;
    }

    /** Clamps mace / enchanted-book enchantments in place. @return true if the stack was changed. */
    public boolean clampEnchants(ItemStack stack) {
        if (stack == null) return false;
        Material type = stack.getType();
        if (type != Material.MACE && type != Material.ENCHANTED_BOOK) return false;
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return false;
        boolean changed = false;
        if (meta instanceof EnchantmentStorageMeta esm) {
            for (Map.Entry<Enchantment, Integer> en : new ArrayList<>(esm.getStoredEnchants().entrySet())) {
                int cap = capFor(en.getKey());
                if (cap > 0 && en.getValue() > cap) {
                    esm.addStoredEnchant(en.getKey(), cap, true);
                    changed = true;
                }
            }
        } else {
            for (Map.Entry<Enchantment, Integer> en : new ArrayList<>(meta.getEnchants().entrySet())) {
                int cap = capFor(en.getKey());
                if (cap > 0 && en.getValue() > cap) {
                    meta.addEnchant(en.getKey(), cap, true);
                    changed = true;
                }
            }
        }
        if (changed) stack.setItemMeta(meta);
        return changed;
    }

    // ------------------------------------------------------------- stack limits
    /** @return the configured limit for this material, or 0 when it is not limited (or the limit is vanilla). */
    private int stackLimit(Material m) {
        var c = plugin.cfg();
        if (!c.enforceStackLimits) return 0;
        int limit = switch (m) {
            case ENDER_PEARL -> c.enderPearlStack;
            case WIND_CHARGE -> c.windChargeStack;
            case BREEZE_ROD -> c.breezeRodStack;
            default -> 0;
        };
        return limit >= 64 ? 0 : limit;
    }

    public boolean isLimited(Material m) {
        return stackLimit(m) > 0;
    }

    // ------------------------------------------------------------- sweeps
    public void sweepAll() {
        for (Player p : Bukkit.getOnlinePlayers()) sweep(p);
    }

    public void sweep(Player p) {
        PlayerInventory inv = p.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s == null || s.getType() == Material.AIR) continue;

            if (clampEnchants(s)) inv.setItem(i, s);

            int limit = stackLimit(s.getType());
            if (limit <= 0) continue;

            ItemMeta meta = s.getItemMeta();
            boolean tagged = meta != null && meta.hasMaxStackSize() && meta.getMaxStackSize() == limit;
            if (!tagged && meta != null) {
                meta.setMaxStackSize(limit);
                s.setItemMeta(meta);
            }
            int total = s.getAmount();
            if (total > limit) {
                s.setAmount(limit);
                int rest = total - limit;
                while (rest > 0) {
                    int n = Math.min(limit, rest);
                    rest -= n;
                    ItemStack part = s.clone();
                    part.setAmount(n);
                    int slot = inv.firstEmpty();
                    if (slot < 0) p.getWorld().dropItem(p.getLocation(), part);
                    else inv.setItem(slot, part);
                }
                inv.setItem(i, s);
            } else if (!tagged) {
                inv.setItem(i, s);
            }
        }
    }
}
