package dk.casfro01.onlinetimetracker.managers;

import dk.casfro01.onlinetimetracker.OnlineTimeTracker;
import dk.casfro01.onlinetimetracker.model.PlayerData;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class ApiManager {

    private final OnlineTimeTracker plugin;

    public ApiManager(OnlineTimeTracker plugin) {
        this.plugin = plugin;
    }

    /** Posts leaderboard as JSON. */
    public void postLeaderboard() {
        String apiUrl = plugin.getConfig().getString("api.url", "");
        String token  = plugin.getConfig().getString("api.token", "");

        if (apiUrl == null || apiUrl.trim().isEmpty()) return;

        List<PlayerData> leaderboard = plugin.getLeaderboardManager().getLeaderboard();
        String json = buildJson(leaderboard);

        try {
            URL url = new URL(apiUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            if (!token.isEmpty()) {
                conn.setRequestProperty("Authorization", "Bearer " + token);
            }
            conn.setDoOutput(true);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(json.getBytes(StandardCharsets.UTF_8));
            }

            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                plugin.getLogger().warning("API answered with code " + code);
            }
            conn.disconnect();
        } catch (Exception e) {
            plugin.getLogger().warning("Could not post leaderboard to API: " + e.getMessage());
        }
    }

    private String buildJson(List<PlayerData> leaderboard) {
        StringBuilder sb = new StringBuilder("{[");
        for (int i = 0; i < leaderboard.size(); i++) {
            if (i > 0) sb.append(",");
            PlayerData pd = leaderboard.get(i);
            long minutes = pd.getSeconds() / 60;
            sb.append("{")
              .append("\"rank\":").append(i + 1).append(",")
              .append("\"playerUuid\":\"").append(pd.getUuid()).append("\",")
              .append("\"playerName\":\"").append(escapeJson(pd.getName())).append("\",")
              .append("\"valueMinutes\":").append(minutes)
              .append("}");
        }
        sb.append("]}");
        return sb.toString();
    }

    private String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
