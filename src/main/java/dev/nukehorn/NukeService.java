package dev.nukehorn;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.MusicInstrument;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.MusicInstrumentMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class NukeService {

    private final NukeHornPlugin plugin;
    private final NamespacedKey hornKey;
    private final Map<UUID, Long> lockUntilTick = new HashMap<>();

    public NukeService(NukeHornPlugin plugin, NamespacedKey hornKey) {
        this.plugin = plugin;
        this.hornKey = hornKey;
    }

    // ------------------------------------------------------------- item

    public ItemStack createHorn() {
        ItemStack item = new ItemStack(Material.GOAT_HORN);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Nuke Horn", NamedTextColor.RED)
                .decoration(TextDecoration.ITALIC, false));
        meta.addEnchant(Enchantment.MENDING, 1, true);
        if (meta instanceof MusicInstrumentMeta mim) {
            MusicInstrument ponder = Registry.INSTRUMENT.get(NamespacedKey.minecraft("ponder_goat_horn"));
            if (ponder != null) {
                mim.setInstrument(ponder);
            }
        }
        meta.getPersistentDataContainer().set(hornKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    public boolean isNukeHorn(ItemStack item) {
        if (item == null || item.getType() != Material.GOAT_HORN || !item.hasItemMeta()) {
            return false;
        }
        return item.getItemMeta().getPersistentDataContainer().has(hornKey, PersistentDataType.BYTE);
    }

    // ------------------------------------------------------------- activation

    /** Called when a player has just blown a goat horn. */
    public void tryActivate(Player player) {
        var cfg = plugin.getConfig();

        if (cfg.getBoolean("require-permission", true) && !player.hasPermission("nukehorn.use")) {
            return;
        }
        List<String> worlds = cfg.getStringList("allowed-worlds");
        if (!worlds.isEmpty() && !worlds.contains(player.getWorld().getName())) {
            return;
        }

        // Same hand logic as vanilla/datapack: main hand first, off hand only if main isn't a goat horn.
        ItemStack main = player.getInventory().getItemInMainHand();
        ItemStack off = player.getInventory().getItemInOffHand();
        boolean tagged;
        if (main.getType() == Material.GOAT_HORN) {
            tagged = isNukeHorn(main);
        } else {
            tagged = isNukeHorn(off);
        }
        if (!tagged) {
            return;
        }

        long now = plugin.getServer().getCurrentTick();
        Long until = lockUntilTick.get(player.getUniqueId());
        if (until != null && now < until) {
            return;
        }
        lockUntilTick.put(player.getUniqueId(), now + cfg.getLong("lock-ticks", 40));

        launch(player);
    }

    public void clearLock(UUID id) {
        lockUntilTick.remove(id);
    }

    // ------------------------------------------------------------- formation

    private record Spawn(double dx, double dz, double vx, double vz) {}

    private List<Spawn> buildLayerTemplate(double yawDeg) {
        var cfg = plugin.getConfig();
        double safe = cfg.getDouble("safe-radius", 10.0);
        double outer = cfg.getDouble("outer-radius", 20.0);
        int ringCount = Math.max(1, cfg.getInt("ring-count", 18));
        double density = cfg.getDouble("tnt-per-block-of-radius", 4.0);

        List<Spawn> out = new ArrayList<>();
        for (int i = 0; i < ringCount; i++) {
            double r = ringCount == 1 ? safe : safe + (outer - safe) * i / (ringCount - 1);
            int n = (int) Math.round(density * r);
            // Spawn radius s and outward speed m with s + m = r and s >= safe,
            // so explosions never happen closer than the safe radius.
            double m = (r - safe) / 2.0;
            double s = r - m;
            for (int j = 0; j < n; j++) {
                double a = Math.toRadians(yawDeg) + 2 * Math.PI * j / n;
                double ux = -Math.sin(a);
                double uz = Math.cos(a);
                out.add(new Spawn(s * ux, s * uz, m * ux, m * uz));
            }
        }
        return out;
    }

    private void launch(Player player) {
        var cfg = plugin.getConfig();

        World world = player.getWorld();
        Location base = player.getLocation();

        double yaw = base.getYaw();
        int step = cfg.getInt("yaw-step", 5);
        if (step > 0) {
            double y = ((yaw % 360) + 360) % 360;
            yaw = Math.floor(y / step) * step;
        }

        int spacing = Math.max(1, cfg.getInt("layer-spacing", 7));
        int startHeight = cfg.getInt("start-height", 20);
        int minY = Math.max(cfg.getInt("min-y", -64), world.getMinHeight());

        // Mirrors the datapack: layers = floor((playerY + start - minY) / spacing) + 1, at least 1.
        int py = (int) base.getY();
        int layers = Math.max(1, Math.floorDiv(py + startHeight - minY, spacing) + 1);

        final List<Spawn> template = buildLayerTemplate(yaw);
        final double ox = base.getX();
        final double oz = base.getZ();
        final double oy = base.getY() + startHeight;
        final double gravity = cfg.getDouble("gravity-compensation", 0.04);
        final int fuse = cfg.getInt("fuse-ticks", 0);
        final int perTick = Math.max(1, cfg.getInt("layers-per-tick", 1));
        final boolean credit = cfg.getBoolean("credit-player", true);
        final UUID owner = player.getUniqueId();
        final int totalLayers = layers;

        new BukkitRunnable() {
            int layer = 0;

            @Override
            public void run() {
                Entity source = credit ? plugin.getServer().getPlayer(owner) : null;
                for (int i = 0; i < perTick && layer < totalLayers; i++, layer++) {
                    spawnLayer(world, ox, oy - (double) spacing * layer, oz, template, gravity, fuse, source);
                }
                if (layer >= totalLayers) {
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    private void spawnLayer(World world, double ox, double y, double oz, List<Spawn> template,
                            double gravity, int fuse, Entity source) {
        if (y >= world.getMaxHeight() || y < world.getMinHeight() - 64) {
            return;
        }
        for (Spawn s : template) {
            double x = ox + s.dx();
            double z = oz + s.dz();
            // Don't force-load chunks (formation is within 20 blocks, so normally loaded).
            if (!world.isChunkLoaded((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4)) {
                continue;
            }
            Location loc = new Location(world, x, y, z);
            world.spawn(loc, TNTPrimed.class, tnt -> {
                tnt.setFuseTicks(fuse);
                tnt.setVelocity(new Vector(s.vx(), gravity, s.vz()));
                if (source != null) {
                    tnt.setSource(source);
                }
            });
        }
    }
}
