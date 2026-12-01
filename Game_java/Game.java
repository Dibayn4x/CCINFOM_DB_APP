import java.time.LocalDate;

// Holds one game
public class Game {
    private final int gameId;
    private final int developerId;
    private final String developerName;   // filled in when the developer is joined
    private final String gameName;
    private final String genre;
    private final String status;
    private final LocalDate releaseDate;

    public Game(int gameId, int developerId, String developerName, String gameName,
                String genre, String status, LocalDate releaseDate) {
        this.gameId = gameId;
        this.developerId = developerId;
        this.developerName = developerName;
        this.gameName = gameName;
        this.genre = genre;
        this.status = status;
        this.releaseDate = releaseDate;
    }

    public int getGameId() { return gameId; }
    public int getDeveloperId() { return developerId; }
    public String getDeveloperName() { return developerName; }
    public String getGameName() { return gameName; }
    public String getGenre() { return genre; }
    public String getStatus() { return status; }
    public LocalDate getReleaseDate() { return releaseDate; }

    @Override public String toString() {
        return gameId + " | " + gameName + " | " + genre + " | " + status + " | " + releaseDate
            + (developerName != null ? " | " + developerName : "");
    }
}
