import java.time.LocalDate;

// Input checks shared by the game, library, favorites and wishlist code
public final class Check {
    private Check() {}

    // Text must not be empty and must fit the column size
    public static String text(String value, String label, int max) {
        if (value == null || value.trim().isEmpty())
            throw new IllegalArgumentException(label + " is required.");
        String t = value.trim();
        if (t.length() > max)
            throw new IllegalArgumentException(label + " must be " + max + " characters or fewer.");
        return t;
    }

    // Status must be Available or Unavailable (any capitalization)
    public static String status(String value) {
        if (value != null) {
            if (value.trim().equalsIgnoreCase("Available")) return "Available";
            if (value.trim().equalsIgnoreCase("Unavailable")) return "Unavailable";
        }
        throw new IllegalArgumentException("Status must be Available or Unavailable.");
    }

    // Start date must not be after end date
    public static void dateRange(LocalDate start, LocalDate end) {
        if (start == null || end == null)
            throw new IllegalArgumentException("Select both a start date and an end date.");
        if (start.isAfter(end))
            throw new IllegalArgumentException("Start date must be on or before the end date.");
    }

    // Use today if no date was given
    public static LocalDate dateOrToday(LocalDate d) {
        return d == null ? LocalDate.now() : d;
    }
}
