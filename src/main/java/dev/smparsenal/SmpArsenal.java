package dev.smparsenal;

import dev.smparsenal.ability.Abilities;
import dev.smparsenal.ability.TaskScheduler;
import dev.smparsenal.command.ArsenalCommand;
import dev.smparsenal.config.ArsenalConfig;
import dev.smparsenal.horn.HornCrafting;
import dev.smparsenal.horn.HornItems;
import dev.smparsenal.horn.HornListener;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

/** SMP Arsenal for Paper 1.21.11: Nuke, Seek and Call horns. Server-side only. */
public final class SmpArsenal extends JavaPlugin {

    private ArsenalConfig cfg;
    private TaskScheduler scheduler;
    private HornItems items;
    private HornCrafting crafting;
    private Abilities abilities;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadArsenalConfig();

        scheduler = new TaskScheduler(this);
        items = new HornItems(this);
        abilities = new Abilities(this);
        crafting = new HornCrafting(this);
        crafting.registerRecipes();

        var pm = getServer().getPluginManager();
        pm.registerEvents(new HornListener(this), this);
        pm.registerEvents(crafting, this);

        ArsenalCommand cmd = new ArsenalCommand(this);
        var pc = getCommand("arsenal");
        if (pc != null) {
            pc.setExecutor(cmd);
            pc.setTabCompleter(cmd);
        }

        new BukkitRunnable() {
            @Override
            public void run() {
                scheduler.tick(cfg.nukeMaxTntPerTick);
            }
        }.runTaskTimer(this, 1L, 1L);

        getLogger().info("SMP Arsenal enabled.");
    }

    @Override
    public void onDisable() {
        if (crafting != null) crafting.unregisterRecipes();
        if (scheduler != null) scheduler.clear();
    }

    public ArsenalConfig cfg() { return cfg; }
    public TaskScheduler scheduler() { return scheduler; }
    public HornItems items() { return items; }
    public Abilities abilities() { return abilities; }

    public void reloadArsenalConfig() {
        reloadConfig();
        cfg = ArsenalConfig.load(getConfig());
    }
}
