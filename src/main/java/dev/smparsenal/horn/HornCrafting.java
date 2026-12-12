package dev.smparsenal.horn;

import dev.smparsenal.SmpArsenal;
import dev.smparsenal.core.HornType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.recipe.CraftingBookCategory;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * Four shaped recipes plus the crafting rules:
 *  - a custom horn can never be an ingredient of another recipe
 *  - the Nuke recipe's centre must be a genuine vanilla Ponder horn
 *  - each horn can be crafted once per world (persisted)
 *  - Crafter blocks cannot make horns, shift-click mass crafting is refused
 */
public final class HornCrafting implements Listener {
    private final SmpArsenal plugin;
    private final Map<HornType, NamespacedKey> keys = new EnumMap<>(HornType.class);

    public HornCrafting(SmpArsenal plugin) {
        this.plugin = plugin;
        for (HornType t : HornType.values()) keys.put(t, new NamespacedKey(plugin, t.id + "_horn"));
    }

    // ------------------------------------------------------------- recipes
    public void registerRecipes() {
        unregisterRecipes();
        add(HornType.NUKE, new String[]{"NHN", "TPT", "NHN"}, new Object[]{
                'N', Material.NETHER_STAR, 'H', Material.HEAVY_CORE, 'T', Material.TNT, 'P', Material.GOAT_HORN});
        add(HornType.SEEK, new String[]{"WNW", "NGN", "WNW"}, new Object[]{
                'W', Material.WITHER_SKELETON_SKULL, 'N', Material.NETHER_STAR, 'G', Material.GOAT_HORN});
        add(HornType.CALL, new String[]{"THT", "AGA", "THT"}, new Object[]{
                'T', Material.TNT, 'H', Material.HEAVY_CORE, 'A', Material.ENCHANTED_GOLDEN_APPLE, 'G', Material.GOAT_HORN});
        add(HornType.YEARN, new String[]{"PEP", "EDE", "PEP"}, new Object[]{
                'P', Material.ENDER_PEARL, 'E', Material.ENDER_EYE, 'D', Material.DRAGON_EGG});
    }

    private void add(HornType type, String[] shape, Object[] ingredients) {
        ShapedRecipe r = new ShapedRecipe(keys.get(type), plugin.items().create(type));
        r.shape(shape);
        for (int i = 0; i < ingredients.length; i += 2) {
            r.setIngredient((Character) ingredients[i], (Material) ingredients[i + 1]);
        }
        r.setCategory(CraftingBookCategory.EQUIPMENT);
        Bukkit.addRecipe(r);
    }

    public void unregisterRecipes() {
        for (NamespacedKey k : keys.values()) Bukkit.removeRecipe(k);
    }

    private Optional<HornType> typeOf(Recipe recipe) {
        if (!(recipe instanceof Keyed k)) return Optional.empty();
        for (var en : keys.entrySet()) {
            if (en.getValue().equals(k.getKey())) return Optional.of(en.getKey());
        }
        return Optional.empty();
    }

    // ------------------------------------------------------------- rules
    private boolean canCraft(HornType type, CraftingInventory inv) {
        ItemStack[] matrix = inv.getMatrix();
        for (ItemStack s : matrix) {
            if (s != null && s.getType() == Material.GOAT_HORN && plugin.items().identify(s).isPresent()) return false;
        }
        if (type == HornType.NUKE) {
            ItemStack centre = matrix.length == 9 ? matrix[4] : null;
            if (!plugin.items().isPonder(centre)) return false;
        }
        var cfg = plugin.cfg();
        return !(cfg.enforceOnePerWorld && plugin.state().isCrafted(type));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPrepare(PrepareItemCraftEvent e) {
        Optional<HornType> t = typeOf(e.getRecipe());
        if (t.isEmpty()) return;
        if (!canCraft(t.get(), e.getInventory())) e.getInventory().setResult(null);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onCraft(CraftItemEvent e) {
        Optional<HornType> t = typeOf(e.getRecipe());
        if (t.isEmpty()) return;
        ClickType c = e.getClick();
        if (e.isShiftClick() || c == ClickType.DROP || c == ClickType.CONTROL_DROP) {
            e.setCancelled(true);
            e.getWhoClicked().sendMessage(Component.text("Craft horns with a normal click.", NamedTextColor.RED));
            return;
        }
        // Stale-preview guard: another player may have crafted it since the preview was shown.
        if (!canCraft(t.get(), e.getInventory())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCrafted(CraftItemEvent e) {
        Optional<HornType> t = typeOf(e.getRecipe());
        if (t.isEmpty()) return;
        plugin.state().markCrafted(t.get());
        plugin.state().save(plugin.now());     // persist immediately: the limit must survive a crash
        String who = e.getWhoClicked().getName();
        Bukkit.broadcast(Component.text(who + " forged the " + t.get().displayName
                + ". It can never be crafted again in this world."));
        plugin.getLogger().info(who + " crafted the " + t.get().id + " horn; world limit reached.");
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onCrafter(CrafterCraftEvent e) {
        if (!plugin.cfg().blockCrafterBlock) return;
        if (typeOf(e.getRecipe()).isPresent()) e.setCancelled(true);
    }
}
