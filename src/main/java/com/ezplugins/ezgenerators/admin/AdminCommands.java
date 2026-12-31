package com.ezplugins.ezgenerators.admin;

import com.ezplugins.ezgenerators.EzGeneratorsPlugin;
import java.util.*;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** Administrative operations run on the server thread after storage has loaded. */
public final class AdminCommands {
    private static final List<String> TYPES = List.of("cobble", "basalt", "obsidian");
    private final EzGeneratorsPlugin plugin;
    private record Pending(CommandSender sender, Runnable operation) {}
    private final Map<UUID, List<Pending>> loading = new HashMap<>();

    public AdminCommands(EzGeneratorsPlugin plugin) { this.plugin = plugin; }

    private void message(CommandSender sender, String key, Object... args) {
        sender.sendMessage(plugin.text(sender, key, args));
    }

    private boolean allowed(CommandSender sender, String permission) {
        if (sender.hasPermission(permission)) return true;
        message(sender, "admin-denied");
        return false;
    }

    public void execute(CommandSender sender, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            message(sender, "admin-help");
            return;
        }
        String action = args[0].toLowerCase(Locale.ROOT);
        if (action.equals("validate")) {
            if (allowed(sender, "ezgenerators.admin.validate")) new ConfigurationValidator(plugin).report(sender);
            return;
        }
        boolean inspect = action.equals("inspect");
        boolean modify = Set.of("set", "grant", "reset").contains(action);
        if (!inspect && !modify) { message(sender, "admin-help"); return; }
        if (!allowed(sender, inspect ? "ezgenerators.admin.inspect" : "ezgenerators.admin.modify")) return;
        int required = inspect ? 2 : action.equals("reset") ? 3 : 4;
        if (args.length < required) { message(sender, "admin-help"); return; }
        var online = Bukkit.getPlayerExact(args[1]);
        UUID id;
        String name;
        if (online != null) {
            id = online.getUniqueId();
            name = online.getName();
        } else {
            UUID parsed = null;
            try { parsed = UUID.fromString(args[1]); } catch (IllegalArgumentException ignored) {}
            if (parsed != null) {
                id = parsed;
                name = parsed.toString();
            } else {
                var cached = java.util.Arrays.stream(Bukkit.getOfflinePlayers())
                        .filter(player -> args[1].equalsIgnoreCase(player.getName()))
                        .findFirst().orElse(null);
                if (cached == null || (!cached.hasPlayedBefore() && !cached.isOnline())) {
                    message(sender, "admin-player-unknown");
                    return;
                }
                id = cached.getUniqueId();
                name = cached.getName() == null ? id.toString() : cached.getName();
            }
        }
        String type = args.length > 2 ? args[2].toLowerCase(Locale.ROOT) : "all";
        if (type.equals("cobblestone")) type = "cobble";
        if ((!TYPES.contains(type) && !(type.equals("all") && (inspect || action.equals("reset"))))) {
            message(sender, "admin-type");
            return;
        }
        int value = 0;
        if (action.equals("set") || action.equals("grant")) {
            try { value = Integer.parseInt(args[3]); } catch (NumberFormatException ignored) {}
            if (value < 1) { message(sender, "admin-value"); return; }
            var service = plugin.service(type);
            if (service == null || (action.equals("set") && value > service.getMaxLevel())) {
                message(sender, "admin-value");
                return;
            }
        }
        final String selected = type;
        final int amount = value;
        withData(sender, id, () -> {
            var data = plugin.getPlayerGeneratorData();
            if (inspect) {
                for (String t : selected.equals("all") ? TYPES : List.of(selected))
                    message(sender, "admin-inspect", "player", name, "type", t, "level", data.getLevel(id, t));
                return;
            }
            for (String t : selected.equals("all") ? TYPES : List.of(selected)) {
                int old = data.getLevel(id, t);
                int next = 1;
                if (action.equals("set")) next = amount;
                if (action.equals("grant")) {
                    int max = plugin.service(t).getMaxLevel();
                    next = (int) Math.min(max, (long) old + amount);
                }
                data.setLevel(id, t, next);
                var player = Bukkit.getPlayer(id);
                if (player != null) plugin.refreshPlayerMetadata(player);
                plugin.getLogger().info("Admin " + sender.getName() + " changed " + id + " " + t + " from " + old + " to " + next);
                message(sender, "admin-changed", "player", name, "type", t, "old", old, "level", next);
            }
        });
    }

    private void withData(CommandSender sender, UUID id, Runnable operation) {
        var pending = loading.get(id);
        if (pending != null) {
            pending.add(new Pending(sender, operation));
            return;
        }
        var data = plugin.getPlayerGeneratorData();
        if (data.isReady(id)) { operation.run(); return; }
        var operations = new ArrayList<Pending>();
        operations.add(new Pending(sender, operation));
        loading.put(id, operations);
        data.load(id);
        await(id, 0);
    }

    private void await(UUID id, int attempts) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            var data = plugin.getPlayerGeneratorData();
            if (data.isReady(id)) {
                var operations = loading.remove(id);
                try {
                    for (Pending pending : operations) {
                        try { pending.operation().run(); }
                        catch (RuntimeException error) {
                            plugin.getLogger().warning("Admin operation failed for " + id + ": " + error.getMessage());
                            message(pending.sender(), "admin-load-failed");
                        }
                    }
                } finally { if (Bukkit.getPlayer(id) == null) data.unload(id); }
            } else if (attempts >= 200) {
                var operations = loading.remove(id);
                if (Bukkit.getPlayer(id) == null) data.unload(id);
                for (Pending pending : operations) message(pending.sender(), "admin-load-failed");
            } else await(id, attempts + 1);
        }, 1L);
    }

    public List<String> complete(CommandSender sender, String[] args) {
        List<String> candidates = new ArrayList<>();
        if (args.length == 1) {
            if (sender.hasPermission("ezgenerators.command.reload")) candidates.add("reload");
            if (sender.hasPermission("ezgenerators.admin.inspect")) candidates.add("inspect");
            if (sender.hasPermission("ezgenerators.admin.modify")) candidates.addAll(List.of("set", "grant", "reset"));
            if (sender.hasPermission("ezgenerators.admin.validate")) candidates.add("validate");
            candidates.add("help");
        } else if (args.length == 2 && Set.of("inspect", "set", "grant", "reset").contains(args[0].toLowerCase(Locale.ROOT))) {
            if (sender.hasPermission(args[0].equalsIgnoreCase("inspect") ? "ezgenerators.admin.inspect" : "ezgenerators.admin.modify"))
                for (Player p : Bukkit.getOnlinePlayers()) candidates.add(p.getName());
        } else if (args.length == 3 && Set.of("inspect", "set", "grant", "reset").contains(args[0].toLowerCase(Locale.ROOT))) {
            if (sender.hasPermission(args[0].equalsIgnoreCase("inspect") ? "ezgenerators.admin.inspect" : "ezgenerators.admin.modify")) {
                candidates.addAll(TYPES);
                if (args[0].equalsIgnoreCase("inspect") || args[0].equalsIgnoreCase("reset")) candidates.add("all");
            }
        }
        if (args.length == 0) return candidates;
        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        return candidates.stream().filter(s -> s.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
    }
}
