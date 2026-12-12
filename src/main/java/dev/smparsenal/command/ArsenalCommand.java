package dev.smparsenal.command;

import dev.smparsenal.SmpArsenal;
import dev.smparsenal.core.HornType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * /arsenal give <player> <nuke|seek|call|all>
 * /arsenal config  |  /arsenal reload
 */
public final class ArsenalCommand implements CommandExecutor, TabCompleter {
    private static final List<String> HORNS = List.of("nuke", "seek", "call");

    private final SmpArsenal plugin;

    public ArsenalCommand(SmpArsenal plugin) {
        this.plugin = plugin;
    }

    private static void ok(CommandSender s, String msg) { s.sendMessage(Component.text(msg, NamedTextColor.GREEN)); }
    private static void err(CommandSender s, String msg) { s.sendMessage(Component.text(msg, NamedTextColor.RED)); }
    private static void info(CommandSender s, String msg) { s.sendMessage(Component.text(msg, NamedTextColor.GRAY)); }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) return false;
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "give" -> give(sender, args);
            case "config" -> {
                for (String line : plugin.getConfig().saveToString().split("\n")) {
                    if (!line.isBlank() && !line.startsWith("#")) info(sender, line);
                }
            }
            case "reload" -> {
                try {
                    plugin.reloadArsenalConfig();
                    ok(sender, "SMP Arsenal config reloaded.");
                } catch (RuntimeException e) {
                    err(sender, "Config error: " + e.getMessage());
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private void give(CommandSender sender, String[] a) {
        if (a.length < 3) { err(sender, "Usage: /arsenal give <player> <nuke|seek|call|all>"); return; }
        Player p = Bukkit.getPlayerExact(a[1]);
        if (p == null) { err(sender, "Player not found."); return; }
        String which = a[2].toLowerCase(Locale.ROOT);
        List<HornType> list = new ArrayList<>();
        if (which.equals("all")) list.addAll(List.of(HornType.values()));
        else HornType.byId(which).ifPresent(list::add);
        if (list.isEmpty()) { err(sender, "Unknown horn '" + which + "'. Use nuke, seek, call or all."); return; }
        for (HornType t : list) {      
            for (ItemStack left : p.getInventory().addItem(plugin.items().create(t)).values()) {
                p.getWorld().dropItemNaturally(p.getLocation(), left);
            }
        }
        ok(sender, "Gave " + list.size() + " horn(s) to " + p.getName());
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] a) {
        List<String> out = new ArrayList<>();
        if (a.length == 1) {
            out.addAll(List.of("give", "config", "reload"));
        } else if (a.length == 2) {
            switch (a[0].toLowerCase(Locale.ROOT)) {
                case "give" -> Bukkit.getOnlinePlayers().forEach(p -> out.add(p.getName()));
                default -> { }
            }
        } else if (a.length == 3) {
            switch (a[0].toLowerCase(Locale.ROOT)) {
                case "give" -> { out.addAll(HORNS); out.add("all"); }
                default -> { }
            }
        }
        String prefix = a[a.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(s -> !s.toLowerCase(Locale.ROOT).startsWith(prefix));
        return out;
    }
}
