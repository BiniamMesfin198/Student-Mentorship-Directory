/**
 * Lifecycle of a mentorship request. (Owner: Member 3)
 * Final version: the enum carries its own description and knows which statuses are
 * still "open" — an enum with behaviour, not just a list of names.
 */
public enum RequestStatus {
    PENDING("Waiting for the mentor to answer", true),
    ACCEPTED("Active mentorship", true),
    DECLINED("Mentor refused the request", false),
    COMPLETED("Mentorship finished", false),
    EXPIRED("No answer before the deadline", false),
    WAITLISTED("Mentor is full; waiting in line", true);

    private final String description;
    private final boolean open;

    RequestStatus(String description, boolean open) {
        this.description = description;
        this.open = open;
    }

    public String getDescription() { return description; }

    /** Open = still counts toward the student's request limit and blocks duplicates. */
    public boolean isOpen() { return open; }
}
