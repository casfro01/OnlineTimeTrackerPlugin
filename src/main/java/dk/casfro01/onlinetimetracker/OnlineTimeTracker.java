package dk.casfro01.onlinetimetracker;

import dk.casfro01.onlinetimetracker.commands.OnlineTimeCommand;
import dk.casfro01.onlinetimetracker.listeners.MenuListener;
import dk.casfro01.onlinetimetracker.listeners.PlayerListener;
import dk.casfro01.onlinetimetracker.managers.ApiManager;
import dk.casfro01.onlinetimetracker.managers.CacheManager;
import dk.casfro01.onlinetimetracker.managers.DatabaseManager;
import dk.casfro01.onlinetimetracker.managers.LeaderboardManager;
import dk.casfro01.onlinetimetracker.tasks.ActionBarTask;
import dk.casfro01.onlinetimetracker.tasks.ApiPostTask;
import dk.casfro01.onlinetimetracker.tasks.DatabaseFlushTask;
import dk.casfro01.onlinetimetracker.tasks.LeaderboardUpdateTask;
import org.bukkit.plugin.java.JavaPlugin;

public final class OnlineTimeTracker extends JavaPlugin {

    private static OnlineTimeTracker instance;

    private DatabaseManager databaseManager;
    private CacheManager cacheManager;
    private LeaderboardManager leaderboardManager;
    private ApiManager apiManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        try{
            Class.forName("org.sqlite.JDBC");
        }
        catch (Exception e){
            getLogger().severe("Tried to load SQLite, but failed... trying again");
        }

        // Managers
        databaseManager = new DatabaseManager(this);
        if (!databaseManager.init()) {
            getLogger().severe("Could not connect to database — disabling plugin.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        cacheManager = new CacheManager(this);
        leaderboardManager = new LeaderboardManager(this);
        apiManager = new ApiManager(this);

        // Listeners
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(new MenuListener(this), this);

        // Kommando
        getCommand("onlinetime").setExecutor(new OnlineTimeCommand(this));

        // Tasks
        int actionBarIntervalSecs = getConfig().getInt("display.update-interval", 2);
        long actionBarTicks = Math.max(1, actionBarIntervalSecs) * 20L;
        new ActionBarTask(this).runTaskTimer(this, 40L, actionBarTicks);

        // Leaderboard opdateres hvert 15. minut (async)
        new LeaderboardUpdateTask(this)
            .runTaskTimerAsynchronously(this, 60L, 20L * 60 * 15);

        // API post (interval fra config, i minutter)
        long apiMins = getConfig().getLong("api.refresh-time", 5);
        long apiTicks = Math.max(1, apiMins) * 60L * 20L;
        new ApiPostTask(this)
            .runTaskTimerAsynchronously(this, 200L, apiTicks);

        // Periodisk DB-flush hvert 5. minut (backup mod crash)
        new DatabaseFlushTask(this)
            .runTaskTimerAsynchronously(this, 20L * 60 * 5, 20L * 60 * 5);

        // Indlæs leaderboard med det samme
        getServer().getScheduler().runTaskAsynchronously(this,
            () -> leaderboardManager.updateLeaderboard());

        getLogger().info("OnlineTimeTracker er startet!");
    }

    @Override
    public void onDisable() {
        // Gem alle aktive sessioner til DB
        if (cacheManager != null) {
            cacheManager.flushAll();
        }
        if (databaseManager != null) {
            databaseManager.close();
        }
        getLogger().info("OnlineTimeTracker er stoppet. Al data gemt.");
    }

    public static OnlineTimeTracker getInstance() { return instance; }
    public DatabaseManager getDatabaseManager() { return databaseManager; }
    public CacheManager getCacheManager() { return cacheManager; }
    public LeaderboardManager getLeaderboardManager() { return leaderboardManager; }
    public ApiManager getApiManager() { return apiManager; }
}
