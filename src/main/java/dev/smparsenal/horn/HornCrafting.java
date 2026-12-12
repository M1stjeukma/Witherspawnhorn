package dev.smparsenal.horn;

import dev.smparsenal.SmpArsenal;
import dev.smparsenal.core.HornType;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.recipe.CraftingBookCategory;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/** Three shaped recipes. Unlimited crafting. The Nuke recipe's centre must be a genuine vanilla Ponder horn. */
public final class HornCrafting implements Listener {
    private final SmpArsenal plugin;
    private final Map<HornType, NamespacedKey> keys = new EnumMap<>(HornType.class);

    public HornCrafting(SmpArsenal plugin) {
        this.plugin = plugin;
        for (HornType t : HornType.values()) keys.put(t, new NamespacedKey(plugin, t.id + "_horn"));
    }

    public void registerRecipes() {
        unregisterRecipes();
        add(HornType.NUKE, new String[]{"NHN", "TPT", "NHN"}, new Object[]{
                'N', Material.NETHER_STAR, 'H', Material.HEAVY_CORE, 'T', Material.TNT, 'P', Material.GOAT_HORN});
        add(HornType.SEEK, new String[]{"WNW", "NGN", "WNW"}, new Object[]{
                'W', Material.WITHER_SKELETON_SKULL, 'N', Material.NETHER_STAR, 'G', Material.GOAT_HORN});
        add(HornType.CALL, new String[]{"THT", "AGA", "THT"}, new Object[]{
                'T', Material.TNT, 'H', Material.HEAVY_CORE, 'A', Material.ENCHANTED_GOLDEN_APPLE, 'G', Material.GOAT_HORN});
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

    @EventHandler(priority = EventPriority.HIGH)
    public void onPrepare(PrepareItemCraftEvent e) {
        Optional<HornType> t = typeOf(e.getRecipe());
        if (t.isEmpty() || t.get() != HornType.NUKE) return;
        ItemStack[] matrix = e.getInventory().getMatrix();
        ItemStack centre = matrix.length == 9 ? matrix[4] : null;
        if (!plugin.items().isPonder(centre)) e.getInventory().setResult(null);
    }
}
