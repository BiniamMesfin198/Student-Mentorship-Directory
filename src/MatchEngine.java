import java.util.*;
import java.util.stream.Collectors;

/**
 * Ranks mentors and builds learning roadmaps. (Owner: Member 2)
 * Final version: the prerequisite table uses List.of (immutable lists) and ranking is a
 * stream pipeline that sorts mentors by a pre-computed score, so the sort never
 * re-scores the same pair twice.
 */
public class MatchEngine {
    private final DirectoryManager dir;
    private Matchable matcher;
    private final Map<String, List<String>> prerequisites = new HashMap<>(); // skill -> skills to learn first

    public MatchEngine(DirectoryManager dir) {
        this.dir = dir;
        this.matcher = new WeightedMatcher("Balanced", 40, 20, 20, 20);
        prerequisites.put("java oop", List.of("Java Basics"));
        prerequisites.put("java basics", List.of("Programming Logic"));
        prerequisites.put("data structures", List.of("Java OOP", "Programming Logic"));
        prerequisites.put("web development", List.of("HTML", "CSS", "JavaScript"));
        prerequisites.put("javascript", List.of("Programming Logic"));
        prerequisites.put("machine learning", List.of("Python", "Statistics"));
        prerequisites.put("python", List.of("Programming Logic"));
    }

    public Matchable getMatcher() { return matcher; }
    public void setMatcher(Matchable m) { matcher = m; }

    /** Read-only view for tests and reports. */
    public Map<String, List<String>> getPrerequisites() {
        return Collections.unmodifiableMap(prerequisites);
    }

    /** Mentors that can teach the goal, best score first (streams + Comparator). */
    public ArrayList<Mentor> rankMentors(Student s) {
        Map<Mentor, Double> scores = dir.getMentors().stream()
                .filter(m -> matcher.canMentor(s, m))       // default method from the interface
                .collect(Collectors.toMap(m -> m, m -> matcher.score(s, m),
                        (a, b) -> a, LinkedHashMap::new));
        return scores.entrySet().stream()
                .sorted(Map.Entry.<Mentor, Double>comparingByValue().reversed())
                .map(Map.Entry::getKey)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    /** Builds the ordered list of skills a student must learn, prerequisites first. */
    public ArrayList<String> buildRoadmap(Student s) {
        LinkedHashSet<String> order = new LinkedHashSet<>();
        collect(s.getGoalSkill(), order);
        ArrayList<String> lines = new ArrayList<>();
        int step = 1;
        for (String skill : order) {
            int mine = s.getSkillLevel(skill);
            if (mine >= 3) {
                lines.add("Step " + step + ": " + skill + "  -> already known (level " + mine + "), skip");
            } else {
                Mentor best = bestMentorFor(skill);
                lines.add("Step " + step + ": " + skill + "  -> " + (best == null
                        ? "no mentor available yet (demand signal for admins!)"
                        : "contact " + best.getName() + " (" + best.getId() + ", level " + best.getSkillLevel(skill) + ")"));
            }
            step++;
        }
        return lines;
    }

    private void collect(String skill, LinkedHashSet<String> order) {
        if (skill == null || skill.isEmpty() || order.contains(skill)) return;
        List<String> pre = prerequisites.get(skill.toLowerCase());
        if (pre != null) {
            for (String p : pre) collect(p, order);
        }
        order.add(skill);
    }

    private Mentor bestMentorFor(String skill) {
        return dir.getMentors().stream()
                .filter(m -> m.getSkillLevel(skill) > 0)
                .max(Comparator.comparingInt((Mentor m) -> m.getSkillLevel(skill))
                        .thenComparingDouble(Mentor::getAverageRating))  // tie: better rating wins
                .orElse(null);
    }
}
