/**
 * Turns a mentor's sessions and average rating into a badge.
 * Final class: nobody should extend it.
 */
public final class BadgeCalculator {

    /** 
     * @param m the mentor
     * @return GOLD, SILVER, BRONZE or "none yet"
     */
    public static String badgeFor(Mentor m) {
        int sessions = m.getCompletedSessions();
        double avg = m.getAverageRating();
        if (sessions >= 6 && avg >= 4.5) return "GOLD";
        if (sessions >= 4 && avg >= 4.0) return "SILVER";
        if (sessions >= 2 && avg >= 3.0) return "BRONZE";
        return "none yet";
    }

    /**
     * @param m the mentor
     * @return a sentence telling what the next badge needs
     */
    public static String nextGoal(Mentor m) {
        String badge = m.getBadge();
        if (badge.equals("GOLD")) return "Top badge reached!";
        if (badge.equals("SILVER")) return "Gold needs 6 sessions and 4.5 average.";
        if (badge.equals("BRONZE")) return "Silver needs 4 sessions and 4.0 average.";
        return "Bronze needs 2 sessions and 3.0 average.";
    }
}
