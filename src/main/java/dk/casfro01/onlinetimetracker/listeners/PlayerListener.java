package dk.casfro01.onlinetimetracker.listeners;

import dk.casfro01.onlinetimetracker.OnlineTimeTracker;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerListener implements Listener {

    private final OnlineTimeTracker plugin;

    public PlayerListener(OnlineTimeTracker plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        // Registrer join-time
        plugin.getCacheManager().onJoinSync(player);
        // Fetch data from db - async
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () ->
            plugin.getCacheManager().onJoinLoadAsync(player));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        // Save session - async
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () ->
            plugin.getCacheManager().onQuit(player));
    }
}
