package dk.casfro01.onlinetimetracker.model;

import java.util.UUID;

public class PlayerData {

    private final UUID uuid;
    private final String name;
    private final long seconds;

    public PlayerData(UUID uuid, String name, long seconds) {
        this.uuid = uuid;
        this.name = name;
        this.seconds = seconds;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public long getSeconds() {
        return seconds;
    }
}
