package dk.casfro01.onlinetimetracker.commands;

import dk.casfro01.onlinetimetracker.OnlineTimeTracker;
import dk.casfro01.onlinetimetracker.gui.LeaderboardGUI;
import dk.casfro01.onlinetimetracker.model.PlayerData;
import dk.casfro01.onlinetimetracker.util.ActionBarUtil;
import dk.casfro01.onlinetimetracker.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class OnlineTimeCommand implements CommandExecutor {

    private final OnlineTimeTracker plugin;
    private final String PREFIX;

    public OnlineTimeCommand(OnlineTimeTracker plugin) {
        this.plugin = plugin;
        this.PREFIX = ChatColor.translateAlternateColorCodes('&',
            plugin.getConfig().getString("messages.prefix", "&8[&bOnlineTime&8] &r"));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {

        if (args.length == 0) {
            // /onlinetime - your own time in chat + action bar
            if (!(sender instanceof Player)) {
                sender.sendMessage(PREFIX + ChatColor.RED + "Only players can use that command.");
                return true;
            }
            showOwnTime((Player) sender);
            return true;
        }

        switch (args[0].toLowerCase()) {

            case "top":
            case "leaderboard":
                // /top
                if (!(sender instanceof Player)) {
                    showLeaderboardInChat(sender);
                    return true;
                }
                openLeaderboardGUI((Player) sender);
                return true;

            case "toggle":
                // /onlinetime toggle - toggle action bar
                if (!(sender instanceof Player)) {
                    sender.sendMessage(PREFIX + ChatColor.RED + "Only players can use this command.");
                    return true;
                }
                toggleActionBar((Player) sender);
                return true;

            case "reset":
                // /onlinetime reset - reset data (admin)
                if (!sender.hasPermission("onlinetimetracker.admin")) {
                    sender.sendMessage(PREFIX + ChatColor.RED + "You don't have permission.");
                    return true;
                }
                handleReset(sender);
                return true;

            case "reload":
                // /onlinetime reload - reload config (admin)
                if (!sender.hasPermission("onlinetimetracker.admin")) {
                    sender.sendMessage(PREFIX + ChatColor.RED + "You don't have permission.");
                    return true;
                }
                plugin.reloadConfig();
                sender.sendMessage(PREFIX + ChatColor.GREEN + "Config reloaded.");
                return true;

            default:
                // /onlinetime <spiller> - show another players time
                showPlayerTime(sender, args[0]);
                return true;
        }
    }

    // subcommands
    private void showOwnTime(Player player) {
        long seconds = plugin.getCacheManager().getCurrentTotalSeconds(player.getUniqueId());

        player.sendMessage("");
        player.sendMessage(PREFIX + ChatColor.YELLOW + "Your time:");
        player.sendMessage(PREFIX + ChatColor.GOLD + TimeUtil.formatFull(seconds));
        player.sendMessage("");

        // Action bar middle-bottom
        String barMsg = ChatColor.DARK_AQUA + "Online time: " + ChatColor.GOLD + TimeUtil.format(seconds);
        for (int i = 0; i < 5; i++) {
            final int tick = i * 20;
            Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, () ->
                ActionBarUtil.sendActionBar(player, barMsg), tick);
        }
    }

    @Deprecated()
    private void showPlayerTime(CommandSender sender, String targetName) {
        // Async lookup
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            Player online = Bukkit.getPlayerExact(targetName);
            UUID uuid;
            String name;
            long seconds;

            if (online != null) {
                uuid = online.getUniqueId();
                name = online.getName();
                seconds = plugin.getCacheManager().getCurrentTotalSeconds(uuid);
            } else {
                // Offline player
                OfflinePlayer off = Bukkit.getOfflinePlayer(targetName);
                if (!off.hasPlayedBefore() && off.getUniqueId() == null) {
                    Bukkit.getScheduler().runTask(plugin, () ->
                        sender.sendMessage(PREFIX + ChatColor.RED + "Player '" + targetName + "' was not found."));
                    return;
                }
                uuid = off.getUniqueId();
                name = off.getName() != null ? off.getName() : targetName;
                seconds = plugin.getDatabaseManager().getSeconds(uuid);
            }

            final String displayName = name;
            final long finalSeconds = seconds;
            Bukkit.getScheduler().runTask(plugin, () -> {
                sender.sendMessage("");
                sender.sendMessage(PREFIX + ChatColor.YELLOW + displayName + ChatColor.GRAY + "'s online time:");
                sender.sendMessage(PREFIX + ChatColor.GOLD + TimeUtil.formatFull(finalSeconds));
                sender.sendMessage("");
            });
        });
    }

    private void openLeaderboardGUI(Player player) {
        List<PlayerData> lb = plugin.getLeaderboardManager().getLeaderboard();
        long mins = plugin.getLeaderboardManager().minutesSinceUpdate();

        if (lb.isEmpty()) {
            player.sendMessage(PREFIX + ChatColor.YELLOW + "The Leaderboard is not ready. Try again later.");
            return;
        }
        LeaderboardGUI.open(player, lb, mins);
    }

    private void showLeaderboardInChat(CommandSender sender) {
        List<PlayerData> lb = plugin.getLeaderboardManager().getLeaderboard();
        if (lb.isEmpty()) {
            sender.sendMessage(PREFIX + ChatColor.YELLOW + "No data yet.");
            return;
        }
        sender.sendMessage(ChatColor.DARK_AQUA + "" + ChatColor.BOLD + "=== Top 15 Online Time ===");
        for (int i = 0; i < lb.size(); i++) {
            PlayerData pd = lb.get(i);
            sender.sendMessage(ChatColor.GOLD + "#" + (i + 1) + " " + ChatColor.YELLOW + pd.getName()
                + ChatColor.GRAY + " - " + ChatColor.WHITE + TimeUtil.format(pd.getSeconds()));
        }
    }

    private void toggleActionBar(Player player) {
        if (!plugin.getConfig().getBoolean("display.actionbar-enabled", true)) {
            player.sendMessage(PREFIX + ChatColor.RED + "Action bar is disabled by the server admin.");
            return;
        }
        plugin.getCacheManager().toggleDisplay(player.getUniqueId());
        boolean enabled = plugin.getCacheManager().isDisplayEnabled(player.getUniqueId());
        if (enabled) {
            player.sendMessage(PREFIX + ChatColor.GREEN + "Action bar display "
                + ChatColor.BOLD + "ON" + ChatColor.GREEN + ".");
        } else {
            player.sendMessage(PREFIX + ChatColor.RED + "Action bar display "
                + ChatColor.BOLD + "OFF" + ChatColor.RED + ".");
        }
    }

    private void handleReset(CommandSender sender) {
        sender.sendMessage(PREFIX + ChatColor.YELLOW + "Preparing dump and reset...");

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            // 1. Merged list (DB + active sessions)
            List<PlayerData> dbData = plugin.getDatabaseManager().getAllPlayers();
            List<PlayerData> active = plugin.getCacheManager().getActiveSessionsSnapshot();

            java.util.Map<UUID, PlayerData> merged = new java.util.LinkedHashMap<>();
            for (PlayerData pd : dbData) merged.put(pd.getUuid(), pd);
            for (PlayerData pd : active) {
                // Active sessions-total wins
                PlayerData existing = merged.get(pd.getUuid());
                if (existing == null || pd.getSeconds() > existing.getSeconds()) {
                    merged.put(pd.getUuid(), pd);
                }
            }

            // 2. Dump to file
            File dump = plugin.getDatabaseManager().dumpToFile(new ArrayList<>(merged.values()));

            // 3. Reset DB
            plugin.getDatabaseManager().resetAll();

            // 4. Reset cache and re-register online players
            plugin.getCacheManager().resetCache();
            plugin.getCacheManager().reloadOnlinePlayers();

            // 5. Reset leaderboard-cache
            plugin.getLeaderboardManager().updateLeaderboard();

            // 6. Send confirmation
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (dump != null) {
                    sender.sendMessage(PREFIX + ChatColor.GREEN + "Data saved to: "
                        + ChatColor.YELLOW + dump.getName());
                } else {
                    sender.sendMessage(PREFIX + ChatColor.RED + "Warning: Dump-file can't be restored.");
                }
                sender.sendMessage(PREFIX + ChatColor.RED + "" + ChatColor.BOLD
                    + "All data deleted! Tracker restarted.");

                // Informér alle online spillere
                for (Player p : Bukkit.getOnlinePlayers()) {
                    p.sendMessage(PREFIX + ChatColor.RED + "Online time statistics has been reset.");
                }
            });
        });
    }
}
