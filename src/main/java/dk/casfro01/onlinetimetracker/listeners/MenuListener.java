package dk.casfro01.onlinetimetracker.listeners;

import dk.casfro01.onlinetimetracker.OnlineTimeTracker;
import dk.casfro01.onlinetimetracker.gui.LeaderboardGUI;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

public class MenuListener implements Listener {

    private final OnlineTimeTracker plugin;

    public MenuListener(OnlineTimeTracker plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (!LeaderboardGUI.isLeaderboardGUI(event.getInventory())) return;

        event.setCancelled(true);

        // close
        if (event.isShiftClick()) {
            event.getWhoClicked().closeInventory();
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (!LeaderboardGUI.isLeaderboardGUI(event.getInventory())) return;
        event.setCancelled(true);
    }
}
