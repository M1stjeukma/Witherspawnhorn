package dev.smparsenal.command;

import dev.smparsenal.SmpArsenal;
import dev.smparsenal.core.HornType;
import dev.smparsenal.core.TimeFmt;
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
 * /arsenal give <player> <nuke|seek|yearn|call|all>
 * /arsenal cooldown check <player> [key]   |  cooldown reset <player> <key|all>
 * /arsenal crafting status                 |  crafting reset <horn|all>
 * /arsenal config  |  /arsenal reload
 */
public final class ArsenalCommand implements CommandExecutor, TabCompleter {
    private static final List<String> HORNS = List.of("nuke", "seek", "yearn", "call");
    private static final List<String> KEYS = List.of("nuke", "seek", "yearn", "call", "mace");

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
            case "cooldown" -> cooldown(sender, args);
            case "crafting" -> crafting(sender, args);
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
        if (a.length < 3) { err(sender, "Usage: /arsenal give <player> <nuke|seek|yearn|call|all>"); return; }
        Player p = Bukkit.getPlayerExact(a[1]);
        if (p == null) { err(sender, "Player not found."); return; }
        String which = a[2].toLowerCase(Locale.ROOT);
        List<HornType> list = new ArrayList<>();
        if (which.equals("all")) list.addAll(List.of(HornType.values()));
        else HornType.byId(which).ifPresent(list::add);
        if (list.isEmpty()) { err(sender, "Unknown horn '" + which + "'. Use nuke, seek, yearn, call or all."); return; }
        for (HornType t : list) {      // admin path: does not touch the crafting limit
            for (ItemStack left : p.getInventory().addItem(plugin.items().create(t)).values()) {
                p.getWorld().dropItemNaturally(p.getLocation(), left);
            }
        }
        ok(sender, "Gave " + list.size() + " horn(s) to " + p.getName());
    }

    private void cooldown(CommandSender sender, String[] a) {
        if (a.length < 3) { err(sender, "Usage: /arsenal cooldown <check|reset> <player> [key]"); return; }
        Player p = Bukkit.getPlayerExact(a[2]);
        if (p == null) { err(sender, "Player not found."); return; }
        String sub = a[1].toLowerCase(Locale.ROOT);
        if (sub.equals("check")) {
            List<String> keys = a.length >= 4 ? List.of(a[3].toLowerCase(Locale.ROOT)) : KEYS;
            StringBuilder sb = new StringBuilder(p.getName() + ":");
            for (String k : keys) {
                if (!KEYS.contains(k)) { err(sender, "Unknown key '" + k + "'"); return; }
                long rem = plugin.remaining(p.getUniqueId(), k);
                sb.append("\n  ").append(k).append(": ").append(rem > 0 ? TimeFmt.ticks(rem) + " remaining" : "ready");
            }
            info(sender, sb.toString());
        } else if (sub.equals("reset")) {
            if (a.length < 4) { err(sender, "Usage: /arsenal cooldown reset <player> <key|all>"); return; }
            String key = a[3].toLowerCase(Locale.ROOT);
            if (!key.equals("all") && !KEYS.contains(key)) { err(sender, "Unknown key '" + key + "'"); return; }
            plugin.state().reset(p.getUniqueId(), key.equals("all") ? null : key);
            ok(sender, "Reset " + key + " cooldown(s) for " + p.getName());
        } else {
            err(sender, "Usage: /arsenal cooldown <check|reset> <player> [key]");
        }
    }

    private void crafting(CommandSender sender, String[] a) {
        if (a.length < 2) { err(sender, "Usage: /arsenal crafting <status|reset <horn|all>>"); return; }
        String sub = a[1].toLowerCase(Locale.ROOT);
        if (sub.equals("status")) {
            StringBuilder sb = new StringBuilder("Horn crafting status (this world):");
            for (HornType t : HornType.values()) {
                sb.append("\n  ").append(t.id).append(": ")
                        .append(plugin.state().isCrafted(t) ? "CRAFTED (recipe locked)" : "available");
            }
            info(sender, sb.toString());
        } else if (sub.equals("reset")) {
            if (a.length < 3) { err(sender, "Usage: /arsenal crafting reset <nuke|seek|yearn|call|all>"); return; }
            String which = a[2].toLowerCase(Locale.ROOT);
            int n = 0;
            if (which.equals("all")) {
                for (HornType t : HornType.values()) if (plugin.state().resetCrafted(t)) n++;
            } else {
                var t = HornType.byId(which);
                if (t.isEmpty()) { err(sender, "Unknown horn '" + which + "'"); return; }
                if (plugin.state().resetCrafted(t.get())) n++;
            }
            plugin.state().save(plugin.now());
            ok(sender, "Unlocked the crafting recipe of " + n + " horn(s) in this world.");
        } else {
            err(sender, "Usage: /arsenal crafting <status|reset <horn|all>>");
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] a) {
        List<String> out = new ArrayList<>();
        if (a.length == 1) {
            out.addAll(List.of("give", "cooldown", "crafting", "config", "reload"));
        } else if (a.length == 2) {
            switch (a[0].toLowerCase(Locale.ROOT)) {
                case "give" -> Bukkit.getOnlinePlayers().forEach(p -> out.add(p.getName()));
                case "cooldown" -> out.addAll(List.of("check", "reset"));
                case "crafting" -> out.addAll(List.of("status", "reset"));
                default -> { }
            }
        } else if (a.length == 3) {
            switch (a[0].toLowerCase(Locale.ROOT)) {
                case "give" -> { out.addAll(HORNS); out.add("all"); }
                case "cooldown" -> Bukkit.getOnlinePlayers().forEach(p -> out.add(p.getName()));
                case "crafting" -> { if (a[1].equalsIgnoreCase("reset")) { out.addAll(HORNS); out.add("all"); } }
                default -> { }
            }
        } else if (a.length == 4 && a[0].equalsIgnoreCase("cooldown")) {
            out.addAll(KEYS);
            if (a[1].equalsIgnoreCase("reset")) out.add("all");
        }
        String prefix = a[a.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(s -> !s.toLowerCase(Locale.ROOT).startsWith(prefix));
        return out;
    }
}
