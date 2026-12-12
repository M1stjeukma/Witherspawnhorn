package dev.nukehorn;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.java.JavaPlugin;

public final class NukeHornPlugin extends JavaPlugin {

    private NamespacedKey hornKey;
    private NukeService service;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.hornKey = new NamespacedKey(this, "nuke_horn");
        this.service = new NukeService(this, hornKey);

        getServer().getPluginManager().registerEvents(new HornListener(this, service), this);

        NukeCommand cmd = new NukeCommand(this, service);
        var pc = getCommand("nukehorn");
        if (pc != null) {
            pc.setExecutor(cmd);
            pc.setTabCompleter(cmd);
        }
    }

    public NukeService service() {
        return service;
    }
}
