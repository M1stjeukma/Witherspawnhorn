package dev.smparsenal.rules;

import dev.smparsenal.SmpArsenal;
import dev.smparsenal.core.TimeFmt;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.entity.minecart.ExplosiveMinecart;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.BrewEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.BrewerInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

import java.util.Map;

/** Mace cooldown, mace enchant caps, Strength-potion block, TNT-Minecart damage cap, join/pickup clean-up. */
public final class RulesListener implements Listener {
    private final SmpArsenal plugin;

    public RulesListener(SmpArsenal plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------- damage rules
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent e) {
        // TNT Minecart: cap per entity per explosion (applied before armour)
        float cap = (float) plugin.cfg().tntMinecartMaxDamage;
        if (cap > 0 && e.getDamager() instanceof ExplosiveMinecart && e.getDamage() > cap) {
            e.setDamage(cap);
            return;
        }

        // Mace cooldown: any mace, any hand switch / drop / relog, persisted
        if (!(e.getDamager() instanceof Player p)) return;
        if (e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;
        ItemStack held = p.getInventory().getItemInMainHand();
        if (held.getType() != Material.MACE) return;

        if (plugin.sanitizer().clampEnchants(held)) p.getInventory().setItemInMainHand(held);

        long rem = plugin.remaining(p.getUniqueId(), "mace");
        if (rem > 0) {
            p.sendActionBar(Component.text("Mace is recharging: " + TimeFmt.ticks(rem), NamedTextColor.RED));
            e.setCancelled(true);
            return;
        }
        plugin.startCooldown(p.getUniqueId(), "mace");
    }

    // ------------------------------------------------------------- enchant caps
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEnchant(EnchantItemEvent e) {
        for (Map.Entry<Enchantment, Integer> en : e.getEnchantsToAdd().entrySet()) {
            int cap = plugin.sanitizer().capFor(en.getKey());
            if (cap > 0 && en.getValue() > cap) en.setValue(cap);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onAnvil(PrepareAnvilEvent e) {
        ItemStack result = e.getResult();
        if (result == null) return;
        ItemStack copy = result.clone();
        if (plugin.sanitizer().clampEnchants(copy)) e.setResult(copy);
    }

    // ------------------------------------------------------------- Strength potions
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBrew(BrewEvent e) {
        if (!plugin.cfg().blockStrengthPotions) return;
        BrewerInventory inv = e.getContents();
        ItemStack ingredient = inv.getIngredient();
        boolean blaze = ingredient != null && ingredient.getType() == Material.BLAZE_POWDER;
        for (int i = 0; i < 3; i++) {
            ItemStack potion = inv.getItem(i);
            if (potion == null || !(potion.getItemMeta() instanceof PotionMeta pm)) continue;
            PotionType base = pm.getBasePotionType();
            if (base == null) continue;
            boolean strength = base == PotionType.STRENGTH || base == PotionType.LONG_STRENGTH
                    || base == PotionType.STRONG_STRENGTH;
            if (strength || (blaze && base == PotionType.AWKWARD)) {
                e.setCancelled(true);
                return;
            }
        }
    }

    // ------------------------------------------------------------- clean-up
    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        if (plugin.cfg().sanitizeOnJoin) plugin.sanitizer().sweep(e.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (!plugin.sanitizer().isLimited(e.getItem().getItemStack().getType())) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (p.isOnline()) plugin.sanitizer().sweep(p);
        });
    }
}
