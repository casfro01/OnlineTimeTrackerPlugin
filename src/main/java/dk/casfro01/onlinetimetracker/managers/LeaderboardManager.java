package dk.casfro01.onlinetimetracker.managers;

import dk.casfro01.onlinetimetracker.OnlineTimeTracker;
import dk.casfro01.onlinetimetracker.model.PlayerData;

import java.util.*;

public class LeaderboardManager {

    private static final int SIZE = 15;

    private final OnlineTimeTracker plugin;
    private volatile List<PlayerData> cachedLeaderboard = new ArrayList<>();
    private volatile long lastUpdateMs = 0;

    public LeaderboardManager(OnlineTimeTracker plugin) {
        this.plugin = plugin;
    }

    /**
     * Update cached leaderboard by merging cached sessions
     */
    public synchronized void updateLeaderboard() {
        // Top 15 from DB
        List<PlayerData> fromDb = plugin.getDatabaseManager().getTopPlayers(SIZE);

        // Active players
        List<PlayerData> active = plugin.getCacheManager().getActiveSessionsSnapshot();

        // Merged map
        Map<UUID, PlayerData> merged = new LinkedHashMap<>();
        for (PlayerData pd : fromDb) {
            merged.put(pd.getUuid(), pd);
        }
        for (PlayerData pd : active) {
            merged.put(pd.getUuid(), pd); // Override
        }

        List<PlayerData> sorted = new ArrayList<>(merged.values());
        sorted.sort((a, b) -> Long.compare(b.getSeconds(), a.getSeconds()));

        if (sorted.size() > SIZE) {
            sorted = sorted.subList(0, SIZE);
        }

        cachedLeaderboard = Collections.unmodifiableList(sorted);
        lastUpdateMs = System.currentTimeMillis();
    }

    public List<PlayerData> getLeaderboard() {
        return cachedLeaderboard;
    }

    /**
     * Minutes since last update
     */
    public long minutesSinceUpdate() {
        if (lastUpdateMs == 0) return -1;
        return (System.currentTimeMillis() - lastUpdateMs) / 60000;
    }
}
