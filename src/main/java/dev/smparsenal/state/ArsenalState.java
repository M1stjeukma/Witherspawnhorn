package dev.smparsenal.state;

import dev.smparsenal.core.HornType;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Per-WORLD persistent state: which horns were ever crafted and every player's cooldown expiry.
 * Stored in {@code <main world folder>/smp_arsenal/state.yml}.
 * Cooldown expiry is an absolute game-tick value of the main world, so it only advances while the server ticks.
 */
public final class ArsenalState {
    private final File file;
    private final Logger log;
    private YamlConfiguration yaml = new YamlConfiguration();
    private boolean dirty;

    public ArsenalState(File worldFolder, Logger log) {
        this.file = new File(new File(worldFolder, "smp_arsenal"), "state.yml");
        this.log = log;
    }

    public void load() {
        if (!file.exists()) return;
        try {
            yaml = YamlConfiguration.loadConfiguration(file);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot read " + file + " (move it away to reset): " + e.getMessage(), e);
        }
    }

    /** Atomic write (temp file + move) so a crash mid-save cannot corrupt the limits. */
    public void save(long nowTick) {
        ConfigurationSection cds = yaml.getConfigurationSection("cooldowns");
        if (cds != null) {
            for (String player : cds.getKeys(false)) {
                ConfigurationSection m = cds.getConfigurationSection(player);
                if (m == null) continue;
                for (String key : m.getKeys(false)) {
                    if (m.getLong(key) <= nowTick) m.set(key, null);
                }
                if (m.getKeys(false).isEmpty()) cds.set(player, null);
            }
        }
        try {
            File dir = file.getParentFile();
            if (!dir.exists() && !dir.mkdirs()) throw new IllegalStateException("cannot create " + dir);
            File tmp = new File(dir, "state.yml.tmp");
            yaml.save(tmp);
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            dirty = false;
        } catch (Exception e) {
            log.severe("Failed to save " + file + ": " + e);
        }
    }

    public boolean isDirty() { return dirty; }

    // ---- crafting limit ----
    public boolean isCrafted(HornType t) { return yaml.getBoolean("crafted." + t.id, false); }

    public void markCrafted(HornType t) {
        yaml.set("crafted." + t.id, true);
        dirty = true;
    }

    public boolean resetCrafted(HornType t) {
        boolean was = isCrafted(t);
        yaml.set("crafted." + t.id, null);
        dirty |= was;
        return was;
    }

    // ---- cooldowns ----
    public long remaining(UUID player, String key, long now) {
        long exp = yaml.getLong("cooldowns." + player + "." + key, 0L);
        return Math.max(0, exp - now);
    }

    public void start(UUID player, String key, long now, long ticks) {
        yaml.set("cooldowns." + player + "." + key, now + ticks);
        dirty = true;
    }

    /** @param key null = every cooldown of the player */
    public void reset(UUID player, String key) {
        yaml.set(key == null ? "cooldowns." + player : "cooldowns." + player + "." + key, null);
        dirty = true;
    }
}
