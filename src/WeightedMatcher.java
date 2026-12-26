/**
 * Scores = skill fit + experience gap + free capacity + rating, each with its own weight.
 * (Owner: Member 2) The scoring formula is unchanged from the progress report; the class
 * only gained explicit @Override annotations and clearer comments.
 */
public class WeightedMatcher implements Matchable {
    private final String label;
    private final int wSkill, wGap, wLoad, wRating;

    public WeightedMatcher(String label, int wSkill, int wGap, int wLoad, int wRating) {
        this.label = label;
        this.wSkill = wSkill;
        this.wGap = wGap;
        this.wLoad = wLoad;
        this.wRating = wRating;
    }

    private double[] parts(Student s, Mentor m) {
        String goal = s.getGoalSkill();
        int mentorLevel = m.getSkillLevel(goal);
        if (mentorLevel == 0) return new double[]{0, 0, 0, 0};
        double skill = wSkill * mentorLevel / 5.0;
        int gap = mentorLevel - s.getSkillLevel(goal);
        double gapPts;
        if (gap >= 1 && gap <= 3) gapPts = wGap;          // ideal: mentor is a bit ahead
        else if (gap > 3) gapPts = wGap * 0.6;            // too far ahead, can still help
        else if (gap == 0) gapPts = wGap * 0.4;           // same level
        else gapPts = 0;                                  // mentor is behind the student
        double load = wLoad * (m.getMaxMentees() - m.getActiveMentees()) / (double) m.getMaxMentees();
        double rating = (m.getRatingCount() == 0) ? wRating * 0.5 : wRating * m.getAverageRating() / 5.0;
        return new double[]{skill, gapPts, load, rating};
    }

    @Override
    public double score(Student s, Mentor m) {
        double[] p = parts(s, m);
        return Math.round((p[0] + p[1] + p[2] + p[3]) * 10) / 10.0;
    }

    @Override
    public String explain(Student s, Mentor m) {
        double[] p = parts(s, m);
        return String.format("skill %.1f/%d + level-gap %.1f/%d + free capacity %.1f/%d + rating %.1f/%d",
                p[0], wSkill, p[1], wGap, p[2], wLoad, p[3], wRating);
    }

    @Override
    public String getLabel() { return label; }
}
