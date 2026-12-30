public class Mentor extends Person {
    private String availability;
    private int maxMentees;
    private int activeMentees;
    private int totalRating;
    private int ratingCount;
    private int completedSessions;

    public Mentor(String id, String name, String email, String availability, int maxMentees) {
        super(id, name, email);
        this.availability = availability.trim();
        this.maxMentees = Math.max(1, maxMentees);
    }

    public String getAvailability() { return availability; }
    public void setAvailability(String a) { availability = a.trim(); }
    public int getMaxMentees() { return maxMentees; }
    public void setMaxMentees(int m) { maxMentees = Math.max(1, m); }
    public int getActiveMentees() { return activeMentees; }
    public void setActiveMentees(int a) { activeMentees = Math.max(0, a); }
    public int getTotalRating() { return totalRating; }
    public void setTotalRating(int t) { totalRating = t; }
    public int getRatingCount() { return ratingCount; }
    public void setRatingCount(int r) { ratingCount = r; }
    public int getCompletedSessions() { return completedSessions; }
    public void setCompletedSessions(int c) { completedSessions = c; }

    public boolean isFull() { return activeMentees >= maxMentees; }

    public boolean canAccept() { return !isFull(); }

    public void addRating(int rating) {
        totalRating += rating;
        ratingCount++;
        completedSessions++;
    }

    public double getAverageRating() {
        return ratingCount == 0 ? 0 : (double) totalRating / ratingCount;
    }

    public String getBadge() { return BadgeCalculator.badgeFor(this); }

    @Override public String goalOrAvailability() { return availability.isEmpty() ? "-" : availability; }
    @Override public String summary() {
        return "Badge " + getBadge() + " | " + activeMentees + "/" + maxMentees
                + " | avg " + String.format("%.1f", getAverageRating());
    }

    @Override public String getRole() { return "Mentor"; }

    @Override
    public String toFileLine() {
        return "M|" + getId() + "|" + FileHandler.enc(getName()) + "|" + getEmail() + "|"
                + FileHandler.enc(availability) + "|" + maxMentees + "|"
                + activeMentees + "|" + totalRating + "|" + ratingCount + "|" + completedSessions + "|" + skillsToFile();
    }

    @Override
    public String describe() {
        return "[Mentor] " + getId() + " - " + getName() + " (" + getEmail() + ") | Badge: " + getBadge() + "\n"
                + "   Availability: " + availability + " | Capacity: " + activeMentees + "/" + maxMentees
                + " | Avg rating: " + (ratingCount == 0 ? "no ratings yet" : String.format("%.1f", getAverageRating()))
                + " | Sessions: " + completedSessions + "\n   Skills: " + skillsToText();
    }
}
