import java.time.LocalDate;

/** A student's request to a mentor. (Owner: Member 3) */
public class MentorshipRequest {
    private static int nextId = 1;
    private final int id;
    private final String studentId;
    private final String mentorId;
    private String topic;
    private RequestStatus status;
    private LocalDate date;   // date it became (or last became) pending

    public MentorshipRequest(String studentId, String mentorId, String topic, LocalDate date) {
        this.id = nextId++;
        this.studentId = studentId;
        this.mentorId = mentorId;
        this.topic = Skill.clean(topic);
        this.date = date;
        this.status = RequestStatus.PENDING;
    }

    public MentorshipRequest(int id, String studentId, String mentorId, String topic,
                             RequestStatus status, LocalDate date) {
        this.id = id;
        this.studentId = studentId;
        this.mentorId = mentorId;
        this.topic = topic;
        this.status = status;
        this.date = date;
        if (id >= nextId) nextId = id + 1;
    }

    public int getId() { return id; }
    public String getStudentId() { return studentId; }
    public String getMentorId() { return mentorId; }
    public String getTopic() { return topic; }
    public RequestStatus getStatus() { return status; }
    public void setStatus(RequestStatus s) { status = s; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate d) { date = d; }

    /** True while the request still needs action (delegates to the enum). */
    public boolean isOpen() { return status.isOpen(); }

    public String toFileLine() {
        // topic is Base64-encoded so it may contain any characters
        return "R|" + id + "|" + studentId + "|" + mentorId + "|" + FileHandler.enc(topic) + "|" + status + "|" + date;
    }

    @Override
    public String toString() {
        return "#" + id + " student " + studentId + " -> mentor " + mentorId + " | topic: " + topic
                + " | " + status + " (since " + date + ")";
    }
}
