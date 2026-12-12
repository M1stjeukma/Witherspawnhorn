package dev.smparsenal.horn;

import dev.smparsenal.SmpArsenal;
import dev.smparsenal.core.HornType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.MusicInstrument;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.MusicInstrumentMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Optional;

/** Creation and identification of the four horns. A horn is identified ONLY by the PDC tag "weapon" on a goat horn. */
public final class HornItems {
    private final NamespacedKey weaponKey;

    public HornItems(SmpArsenal plugin) {
        this.weaponKey = new NamespacedKey(plugin, "weapon");
    }

    public ItemStack create(HornType type) {
        ItemStack item = new ItemStack(Material.GOAT_HORN);
        ItemMeta meta = item.getItemMeta();
        NamedTextColor color = NamedTextColor.NAMES.value(type.color);
        if (color == null) color = NamedTextColor.WHITE;
        meta.displayName(Component.text(type.displayName, color).decoration(TextDecoration.ITALIC, false));
        meta.lore(List.of(Component.text(type.subtitle, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)));
        meta.addEnchant(Enchantment.MENDING, 1, true);
        if (meta instanceof MusicInstrumentMeta mim) {
            MusicInstrument inst = Registry.INSTRUMENT.get(NamespacedKey.minecraft(type.instrument));
            if (inst != null) mim.setInstrument(inst);
        }
        meta.getPersistentDataContainer().set(weaponKey, PersistentDataType.STRING, type.id);
        item.setItemMeta(meta);
        return item;
    }

    public Optional<HornType> identify(ItemStack stack) {
        if (stack == null || stack.getType() != Material.GOAT_HORN || !stack.hasItemMeta()) return Optional.empty();
        String id = stack.getItemMeta().getPersistentDataContainer().get(weaponKey, PersistentDataType.STRING);
        return HornType.byId(id);
    }

    /** True for an unmodified vanilla Ponder horn (no custom tag). */
    public boolean isPonder(ItemStack stack) {
        if (stack == null || stack.getType() != Material.GOAT_HORN) return false;
        if (identify(stack).isPresent()) return false;
        if (!(stack.getItemMeta() instanceof MusicInstrumentMeta mim)) return false;
        MusicInstrument inst = mim.getInstrument();
        return inst != null && inst.getKey().getKey().equals("ponder_goat_horn");
    }
}
