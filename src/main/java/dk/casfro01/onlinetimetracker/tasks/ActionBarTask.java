package dk.casfro01.onlinetimetracker.tasks;

import dk.casfro01.onlinetimetracker.OnlineTimeTracker;
import dk.casfro01.onlinetimetracker.util.ActionBarUtil;
import dk.casfro01.onlinetimetracker.util.TimeUtil;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

public class ActionBarTask extends BukkitRunnable {

    private final OnlineTimeTracker plugin;

    public ActionBarTask(OnlineTimeTracker plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        if (!plugin.getConfig().getBoolean("display.actionbar-enabled", true)) return;
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (!plugin.getCacheManager().isDisplayEnabled(player.getUniqueId())) continue;

            long seconds = plugin.getCacheManager().getCurrentTotalSeconds(player.getUniqueId());
            String msg = ChatColor.DARK_AQUA + "Online time: "
                + ChatColor.GOLD + TimeUtil.format(seconds);
            ActionBarUtil.sendActionBar(player, msg);
        }
    }
}
