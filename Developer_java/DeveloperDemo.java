import java.time.LocalDate;

// Runs every developer function and the report to test them
public class DeveloperDemo {
    public static void main(String[] args) throws Exception {
        DeveloperDAO dao = new DeveloperDAO();

        System.out.println("== List A-Z ==");
        dao.listAlphabetical().forEach(System.out::println);

        System.out.println("\n== List by most published ==");
        for (Developer d : dao.listByMostPublished())
            System.out.println(d.getPublishedCount() + "  " + d.getDeveloperName());

        System.out.println("\n== View developer 4 ==");
        Developer sg = dao.view(4);
        System.out.println(sg);
        sg.getGames().forEach(g -> System.out.println("   " + g.gameId() + " " + g.gameName()));

        System.out.println("\n== Search by name 'cherry' ==");
        dao.searchByName("cherry").forEach(d -> System.out.println(d + " -> " + d.getGames()));

        System.out.println("\n== Add developer 11 ==");
        dao.add(11, "  Innersloth  ", null);
        System.out.println(dao.view(11));

        System.out.println("\n== Rename developer 11 ==");
        dao.rename(11, "Innersloth LLC");
        System.out.println(dao.view(11));

        System.out.println("\n== Rule checks ==");
        attempt("add duplicate id", () -> dao.add(11, "Dup", null));
        attempt("add bad steam_id", () -> dao.add(12, "Ghost", 9999));
        attempt("add user already linked", () -> dao.add(12, "Twin", 1004));
        attempt("add empty name", () -> dao.add(12, "   ", null));
        attempt("rename missing", () -> dao.rename(999, "X"));
        attempt("delete dev with games", () -> dao.delete(4));
        attempt("delete dev 11 (no games)", () -> dao.delete(11));
        attempt("view deleted 11", () -> dao.view(11));

        System.out.println("\n== Customer Game Ownership Report 2024-01-01 to 2025-12-31 ==");
        CustomerOwnershipReport report = new CustomerOwnershipReport();
        LocalDate s = LocalDate.of(2024, 1, 1), e = LocalDate.of(2025, 12, 31);
        report.generate(s, e).forEach(r -> System.out.printf("%-15s %-16s %-11s #%d %s%n",
            r.username(), r.gameName(), r.genre(), r.transactionId(), r.purchaseDate()));
        System.out.println("-- summary --");
        report.summary(s, e).forEach(x -> System.out.println(x.username() + ": " + x.gamesOwned()));
        attempt("report with start > end", () -> report.generate(e, s));
    }

    private interface Action { void run() throws Exception; }

    private static void attempt(String label, Action a) {
        try { a.run(); System.out.println("OK    " + label); }
        catch (IllegalArgumentException ex) { System.out.println("BLOCK " + label + ": " + ex.getMessage()); }
        catch (Exception ex) { System.out.println("ERROR " + label + ": " + ex); }
    }
}
