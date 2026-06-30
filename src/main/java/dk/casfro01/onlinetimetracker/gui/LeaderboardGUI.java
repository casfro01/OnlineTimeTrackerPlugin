package dk.casfro01.onlinetimetracker.gui;

import dk.casfro01.onlinetimetracker.model.PlayerData;
import dk.casfro01.onlinetimetracker.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class LeaderboardGUI {

    public static final String TITLE = ChatColor.DARK_AQUA + "" + ChatColor.BOLD + "Top 15 Online Time";

    /**
     * 3 rows (27 seats)
     *
     * Layout:
     *   Row 0 (slots 0-8): Players #1-#9
     *   Row 1 (slots 9-17): players #10-#15 + filler
     *   Row 2 (slots 18-26): Info-item middle, filler
     */
    public static Inventory build(List<PlayerData> leaderboard, long minutesSinceUpdate) {
        Inventory inv = Bukkit.createInventory(null, 27, TITLE);

        // Gray things
        ItemStack filler = makeFiller();
        for (int i = 0; i < 27; i++) {
            inv.setItem(i, filler);
        }

        // Player heads slots 0-14 (top 15)
        for (int i = 0; i < leaderboard.size() && i < 15; i++) {
            inv.setItem(i, makeSkull(leaderboard.get(i), i + 1));
        }

        // Info-item (last updated) at slot 22
        inv.setItem(22, makeInfoItem(minutesSinceUpdate));

        // close
        inv.setItem(26, makeCloseItem());

        return inv;
    }

    public static void open(Player player, List<PlayerData> leaderboard, long minutesSinceUpdate) {
        player.openInventory(build(leaderboard, minutesSinceUpdate));
    }

    public static boolean isLeaderboardGUI(Inventory inv) {
        return inv != null && TITLE.equals(inv.getTitle());
    }

    //
    // helpers
    //

    @Deprecated
    private static ItemStack makeSkull(PlayerData pd, int rank) {
        ItemStack skull = new ItemStack(Material.SKULL_ITEM, 1, (short) 3);
        SkullMeta meta = (SkullMeta) skull.getItemMeta();
        meta.setOwner(pd.getName());
        meta.setDisplayName(rankColor(rank) + "#" + rank + " " + ChatColor.YELLOW + pd.getName());
        meta.setLore(Collections.singletonList(
            ChatColor.GRAY + "Time: " + ChatColor.GOLD + TimeUtil.format(pd.getSeconds())
        ));
        skull.setItemMeta(meta);
        return skull;
    }

    @Deprecated
    private static ItemStack makeFiller() {
        ItemStack glass = new ItemStack(Material.STAINED_GLASS_PANE, 1, (short) 7);
        ItemMeta meta = glass.getItemMeta();
        meta.setDisplayName(" ");
        glass.setItemMeta(meta);
        return glass;
    }

    private static ItemStack makeInfoItem(long minutesSinceUpdate) {
        ItemStack clock = new ItemStack(Material.WATCH);
        ItemMeta meta = clock.getItemMeta();
        meta.setDisplayName(ChatColor.AQUA + "Leaderboard info");
        String updateStr = minutesSinceUpdate < 0
            ? ChatColor.GRAY + "Not updated yet"
            : ChatColor.GRAY + "Last updated: " + ChatColor.WHITE + minutesSinceUpdate + " min. ago";
        meta.setLore(Arrays.asList(
            updateStr,
            ChatColor.GRAY + "Updates every " + ChatColor.WHITE + "15 min."
        ));
        clock.setItemMeta(meta);
        return clock;
    }

    private static ItemStack makeCloseItem() {
        ItemStack barrier = new ItemStack(Material.BARRIER);
        ItemMeta meta = barrier.getItemMeta();
        meta.setDisplayName(ChatColor.RED + "Close menu");
        meta.setLore(Collections.singletonList(
            ChatColor.GRAY + "Shift-click to close"
        ));
        barrier.setItemMeta(meta);
        return barrier;
    }

    private static String rankColor(int rank) {
        switch (rank) {
            case 1: return ChatColor.GOLD.toString() + ChatColor.BOLD;
            case 2: return ChatColor.GRAY.toString() + ChatColor.BOLD;
            case 3: return ChatColor.YELLOW.toString() + ChatColor.BOLD;
            default: return ChatColor.AQUA.toString();
        }
    }
}
