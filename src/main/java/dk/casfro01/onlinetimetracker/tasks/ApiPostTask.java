package dk.casfro01.onlinetimetracker.tasks;

import dk.casfro01.onlinetimetracker.OnlineTimeTracker;
import org.bukkit.scheduler.BukkitRunnable;

public class ApiPostTask extends BukkitRunnable {

    private final OnlineTimeTracker plugin;

    public ApiPostTask(OnlineTimeTracker plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        plugin.getApiManager().postLeaderboard();
    }
}
