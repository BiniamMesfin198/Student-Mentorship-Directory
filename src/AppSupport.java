import java.util.ArrayList;

public final class AppSupport {
    private AppSupport() { }

    public static String loadOrSeed(DirectoryManager dir, String fileName) {
        try {
            if (FileHandler.load(dir, fileName)) return "";
            SeedData.load(dir);
            return "(First run: demo data loaded. Students S001-S004, mentors M001-M003,"
                    + " admin A001 with password \"admin123\".)";
        } catch (FileHandler.PersistenceException e) {
            dir.clearAll();
            SeedData.load(dir);
            return "Could not read data file (" + e.getMessage() + "). Starting with demo data.";
        }
    }

    public static String rankingText(MatchEngine engine, Student s) {
        StringBuilder sb = new StringBuilder("Matching style: " + engine.getMatcher().getLabel()
                + " | Goal: " + s.getGoalSkill() + "\n");
        ArrayList<Mentor> ranked = engine.rankMentors(s);
        if (ranked.isEmpty()) sb.append("No mentor has this skill yet. The admins will see your demand!\n");
        int rank = 1;
        for (Mentor m : ranked) {
            sb.append(String.format("%d. %s (%s) - MATCH %.1f%%  [%s]%n   %s%n", rank++, m.getName(), m.getId(),
                    engine.getMatcher().score(s, m), m.getBadge(), engine.getMatcher().explain(s, m)));
        }
        return sb.toString();
    }

    public static String roadmapText(MatchEngine engine, Student s) {
        StringBuilder sb = new StringBuilder("Roadmap to: " + s.getGoalSkill() + "\n");
        for (String line : engine.buildRoadmap(s)) sb.append("  ").append(line).append('\n');
        return sb.toString();
    }
}
