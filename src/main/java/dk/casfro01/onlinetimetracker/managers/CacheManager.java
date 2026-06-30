package dk.casfro01.onlinetimetracker.managers;

import dk.casfro01.onlinetimetracker.OnlineTimeTracker;
import dk.casfro01.onlinetimetracker.model.PlayerData;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class CacheManager {

    private final OnlineTimeTracker plugin;

    /** Time (ms) when player joined current session. */
    private final Map<UUID, Long> joinTimes = new ConcurrentHashMap<>();

    /** Accumulated seconds (used as base for display reasons). */
    private final Map<UUID, Long> baseSeconds = new ConcurrentHashMap<>();

    /** Players which has the action bar enabled. */
    private final Set<UUID> displayEnabled = Collections.newSetFromMap(new ConcurrentHashMap<>());

    public CacheManager(OnlineTimeTracker plugin) {
        this.plugin = plugin;
    }

    /**
     * Main thread - set join time
     * DB-fetch - async
     */
    public void onJoinSync(Player player) {
        UUID uuid = player.getUniqueId();
        // If old session persists
        if (joinTimes.containsKey(uuid)) {
            long oldJoin = joinTimes.get(uuid);
            //long oldBase = baseSeconds.getOrDefault(uuid, 0L);
            long sessionSecs = (System.currentTimeMillis() - oldJoin) / 1000;
            plugin.getDatabaseManager().addSeconds(uuid, player.getName(), sessionSecs);
        }
        joinTimes.put(uuid, System.currentTimeMillis());
        baseSeconds.put(uuid, 0L);
    }

    /**
     * Load async
     */
    public void onJoinLoadAsync(Player player) {
        UUID uuid = player.getUniqueId();
        if (!joinTimes.containsKey(uuid)) return; // Spilleren er allerede holdt op med at spille

        long dbSeconds = plugin.getDatabaseManager().getSeconds(uuid);
        baseSeconds.put(uuid, dbSeconds);
    }

    /**
     * Save session
     */
    public void onQuit(Player player) {
        UUID uuid = player.getUniqueId();
        Long joinTime = joinTimes.remove(uuid);
        //Long base = baseSeconds.remove(uuid);
        displayEnabled.remove(uuid);

        if (joinTime != null) {
            long sessionSeconds = (System.currentTimeMillis() - joinTime) / 1000;
            plugin.getDatabaseManager().addSeconds(uuid, player.getName(), sessionSeconds);
        }
    }

    /**
     * Current online time (seconds)
     */
    public long getCurrentTotalSeconds(UUID uuid) {
        Long joinTime = joinTimes.get(uuid);
        Long base = baseSeconds.get(uuid);
        if (joinTime == null || base == null) {
            return plugin.getDatabaseManager().getSeconds(uuid);
        }
        long sessionSeconds = (System.currentTimeMillis() - joinTime) / 1000;
        return base + sessionSeconds;
    }

    public void toggleDisplay(UUID uuid) {
        if (displayEnabled.contains(uuid)) {
            displayEnabled.remove(uuid);
        } else {
            displayEnabled.add(uuid);
        }
    }

    public boolean isDisplayEnabled(UUID uuid) {
        return displayEnabled.contains(uuid);
    }

    /**
     * Periodic flush
     */
    public void flushToDatabase() {
        for (Map.Entry<UUID, Long> entry : joinTimes.entrySet()) {
            UUID uuid = entry.getKey();
            Player player = plugin.getServer().getPlayer(uuid);
            if (player == null) continue;

            long sessionSecs = (System.currentTimeMillis() - entry.getValue()) / 1000;
            long total = baseSeconds.getOrDefault(uuid, 0L) + sessionSecs;

            plugin.getDatabaseManager().setSeconds(uuid, player.getName(), total);

            // Reset, so next flush is incremental
            baseSeconds.put(uuid, total);
            joinTimes.put(uuid, System.currentTimeMillis());
        }
    }

    /**
     * When plugin is disabled - flush all data
     */
    public void flushAll() {
        for (Map.Entry<UUID, Long> entry : new HashMap<>(joinTimes).entrySet()) {
            UUID uuid = entry.getKey();
            Player player = plugin.getServer().getPlayer(uuid);
            String name = player != null ? player.getName() : "Unknown";

            long sessionSeconds = (System.currentTimeMillis() - entry.getValue()) / 1000;
            plugin.getDatabaseManager().addSeconds(uuid, name, sessionSeconds);
        }
        joinTimes.clear();
        baseSeconds.clear();
        displayEnabled.clear();
    }

    /**
     * Save snapshot of leaderboard, used primarily by {@link LeaderboardManager}
     */
    public List<PlayerData> getActiveSessionsSnapshot() {
        List<PlayerData> result = new ArrayList<>();
        for (Map.Entry<UUID, Long> entry : joinTimes.entrySet()) {
            UUID uuid = entry.getKey();
            Player player = plugin.getServer().getPlayer(uuid);
            String name = player != null ? player.getName() : "Unknown";
            long sessionSecs = (System.currentTimeMillis() - entry.getValue()) / 1000;
            long total = baseSeconds.getOrDefault(uuid, 0L) + sessionSecs;
            result.add(new PlayerData(uuid, name, total));
        }
        return result;
    }

    /**
     * Clears cached data, used when resetting the tracker
     */
    public void resetCache() {
        joinTimes.clear();
        baseSeconds.clear();
        displayEnabled.clear();
    }

    /**
     * Re-register players after reset
     */
    public void reloadOnlinePlayers() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            joinTimes.put(player.getUniqueId(), System.currentTimeMillis());
            baseSeconds.put(player.getUniqueId(), 0L);
        }
    }
}
