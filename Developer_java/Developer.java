package cogs.model;

import java.util.ArrayList;
import java.util.List;

// Holds one developer and their games
public class Developer {
    private final int developerId;
    private final String developerName;
    private final Integer steamId;          // empty if not linked to a user
    private final List<GameSummary> games = new ArrayList<>();
    private int publishedCount;

    public Developer(int developerId, String developerName, Integer steamId) {
        this.developerId = developerId;
        this.developerName = developerName;
        this.steamId = steamId;
    }

    public int getDeveloperId() { return developerId; }
    public String getDeveloperName() { return developerName; }
    public Integer getSteamId() { return steamId; }
    public List<GameSummary> getGames() { return games; }
    public int getPublishedCount() { return publishedCount; }
    public void setPublishedCount(int n) { this.publishedCount = n; }

    // A game made by this developer
    public record GameSummary(int gameId, String gameName) {}

    @Override public String toString() {
        return developerId + " | " + developerName
            + (steamId != null ? " | linked user " + steamId : "");
    }
}
