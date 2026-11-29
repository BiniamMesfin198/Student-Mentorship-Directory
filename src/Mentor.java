/**
 * A mentor with limited capacity, ratings and a badge.
 */
public class Mentor extends Person {
    private String availability;
    private int maxMentees;
    private int activeMentees;
    private int totalRating;
    private int ratingCount;
    private int completedSessions;

    public Mentor(String id, String name, String email, String availability, int maxMentees) {
        super(id, name, email);
        this.availability = Skill.clean(availability);
        setMaxMentees(maxMentees);
    }

    /** Cascading constructor: used when a student is promoted to mentor. */
    public Mentor(String id, String name, String email) {
        this(id, name, email, "Flexible", 2);
    }

    public String getAvailability() { return availability; }
    public void setAvailability(String availability) { this.availability = Skill.clean(availability); }
    public int getMaxMentees() { return maxMentees; }

    public void setMaxMentees(int maxMentees) {
        if (maxMentees < 1) maxMentees = 1;
        this.maxMentees = maxMentees;
    }

    public int getActiveMentees() { return activeMentees; }

    public void setActiveMentees(int activeMentees) {
        if (activeMentees < 0) activeMentees = 0;
        this.activeMentees = activeMentees;
    }

    public int getTotalRating() { return totalRating; }
    public void setTotalRating(int totalRating) { this.totalRating = totalRating; }
    public int getRatingCount() { return ratingCount; }
    public void setRatingCount(int ratingCount) { this.ratingCount = ratingCount; }
    public int getCompletedSessions() { return completedSessions; }
    public void setCompletedSessions(int completedSessions) { this.completedSessions = completedSessions; }

    public boolean isFull() { return activeMentees >= maxMentees; }

    public void addRating(int rating) {
        totalRating += rating;
        ratingCount++;
        completedSessions++;
    }

    public double getAverageRating() {
        if (ratingCount == 0) return 0;
        return (double) totalRating / ratingCount;
    }

    public String getBadge() { return BadgeCalculator.badgeFor(this); }

    public String getRole() { return "Mentor"; }

    public String toFileLine() {
        return "M#" + getId() + "#" + getName() + "#" + getEmail() + "#" + availability + "#" + maxMentees + "#"
                + activeMentees + "#" + totalRating + "#" + ratingCount + "#" + completedSessions + "#" + skillsToFile();
    }

    public String describe() {
        String rating = "no ratings yet";
        if (ratingCount > 0) rating = "" + (Math.round(getAverageRating() * 10) / 10.0);
        return "[Mentor] " + getId() + " - " + getName() + " (" + getEmail() + ") | Badge: " + getBadge() + "\n"
                + "   Availability: " + availability + " | Capacity: " + activeMentees + "/" + maxMentees
                + " | Avg rating: " + rating + " | Sessions: " + completedSessions
                + "\n   Skills: " + skillsToText();
    }
}
