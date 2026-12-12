package dev.smparsenal;

import dev.smparsenal.ability.Abilities;
import dev.smparsenal.ability.DragonController;
import dev.smparsenal.ability.TaskScheduler;
import dev.smparsenal.command.ArsenalCommand;
import dev.smparsenal.config.ArsenalConfig;
import dev.smparsenal.core.HornType;
import dev.smparsenal.core.TimeFmt;
import dev.smparsenal.horn.HornCrafting;
import dev.smparsenal.horn.HornItems;
import dev.smparsenal.horn.HornListener;
import dev.smparsenal.rules.RulesListener;
import dev.smparsenal.rules.Sanitizer;
import dev.smparsenal.state.ArsenalState;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Optional;
import java.util.UUID;

/** SMP Arsenal for Paper 1.21.11. Server-side only: vanilla clients can join. */
public final class SmpArsenal extends JavaPlugin {

    private ArsenalConfig cfg;
    private ArsenalState state;
    private TaskScheduler scheduler;
    private DragonController dragons;
    private HornItems items;
    private HornCrafting crafting;
    private Abilities abilities;
    private Sanitizer sanitizer;
    private long lastSave;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadArsenalConfig();

        World main = Bukkit.getWorlds().get(0);
        state = new ArsenalState(main.getWorldFolder(), getLogger());
        state.load();
        lastSave = now();

        scheduler = new TaskScheduler(this);
        items = new HornItems(this);
        dragons = new DragonController(this);
        abilities = new Abilities(this);
        sanitizer = new Sanitizer(this);
        crafting = new HornCrafting(this);
        crafting.registerRecipes();

        var pm = getServer().getPluginManager();
        pm.registerEvents(new HornListener(this), this);
        pm.registerEvents(crafting, this);
        pm.registerEvents(new RulesListener(this), this);
        pm.registerEvents(dragons, this);

        ArsenalCommand cmd = new ArsenalCommand(this);
        var pc = getCommand("arsenal");
        if (pc != null) {
            pc.setExecutor(cmd);
            pc.setTabCompleter(cmd);
        }

        new BukkitRunnable() {
            long tick;

            @Override
            public void run() {
                tick++;
                long now = now();
                scheduler.tick(cfg.nukeMaxTntPerTick);
                if (tick % 5 == 0) dragons.tick(now);
                if (tick % 10 == 0) cooldownHud(now);
                int sweep = cfg.sanitizeIntervalTicks;
                if (sweep > 0 && tick % sweep == 0) sanitizer.sweepAll();
                if (state.isDirty() && now - lastSave >= 1200) {
                    state.save(now);
                    lastSave = now;
                }
            }
        }.runTaskTimer(this, 1L, 1L);

        getLogger().info("SMP Arsenal enabled.");
    }

    @Override
    public void onDisable() {
        if (crafting != null) crafting.unregisterRecipes();
        if (state != null) state.save(now());
        if (scheduler != null) {
            int dropped = scheduler.clear();
            if (dropped > 0) getLogger().warning(dropped + " unfinished ability task(s) discarded (cooldowns were already consumed).");
        }
        if (dragons != null) dragons.clear();
    }

    // ---------------------------------------------------------------- accessors
    public ArsenalConfig cfg() { return cfg; }
    public ArsenalState state() { return state; }
    public TaskScheduler scheduler() { return scheduler; }
    public DragonController dragons() { return dragons; }
    public HornItems items() { return items; }
    public HornCrafting crafting() { return crafting; }
    public Abilities abilities() { return abilities; }
    public Sanitizer sanitizer() { return sanitizer; }

    public void reloadArsenalConfig() {
        reloadConfig();
        cfg = ArsenalConfig.load(getConfig());
    }

    /** Persistent clock: game time of the main world (advances only while the server ticks). */
    public long now() {
        return Bukkit.getWorlds().get(0).getGameTime();
    }

    // ---------------------------------------------------------------- cooldown API
    public long remaining(UUID player, String key) {
        return state == null ? 0 : state.remaining(player, key, now());
    }

    public void startCooldown(UUID player, String key) {
        int ticks = cfg.cooldownTicks(key);
        if (ticks > 0 && state != null) state.start(player, key, now(), ticks);
    }

    public static String label(String key) {
        return HornType.byId(key).map(t -> t.displayName).orElse("Mace");
    }

    // ---------------------------------------------------------------- HUD
    private void cooldownHud(long now) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            String key = keyFor(p.getInventory().getItemInMainHand());
            if (key == null) key = keyFor(p.getInventory().getItemInOffHand());
            if (key == null) continue;
            long rem = state.remaining(p.getUniqueId(), key, now);
            if (rem > 0) {
                p.sendActionBar(Component.text(label(key) + ": " + TimeFmt.ticks(rem), NamedTextColor.GRAY));
            }
        }
    }

    private String keyFor(ItemStack s) {
        if (s == null || s.getType() == Material.AIR) return null;
        if (s.getType() == Material.MACE) return "mace";
        Optional<HornType> h = items.identify(s);
        return h.map(t -> t.id).orElse(null);
    }
}
