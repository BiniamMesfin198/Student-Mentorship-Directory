import java.time.LocalDate;

public class MentorshipRequest {
    private static int nextId = 1;
    private int id;
    private String studentId;
    private String mentorId;
    private String topic;
    private RequestStatus status;
    private LocalDate day;

    public MentorshipRequest(String studentId, String mentorId, String topic, LocalDate day) {
        this(nextId, studentId, mentorId, topic, RequestStatus.PENDING, day);
    }

    public MentorshipRequest(int id, String studentId, String mentorId, String topic, RequestStatus status, LocalDate day) {
        this.id = id;
        this.studentId = studentId;
        this.mentorId = mentorId;
        this.topic = Skill.clean(topic);
        this.status = status;
        this.day = day;
        if (id >= nextId) nextId = id + 1;
    }

    public int getId() { return id; }
    public String getStudentId() { return studentId; }
    public String getMentorId() { return mentorId; }
    public String getTopic() { return topic; }
    public RequestStatus getStatus() { return status; }
    public void setStatus(RequestStatus status) { this.status = status; }
    public LocalDate getDay() { return day; }
    public void setDay(LocalDate day) { this.day = day; }

    public String toFileLine() {
        return "R|" + id + "|" + studentId + "|" + mentorId + "|" + FileHandler.enc(topic) + "|" + status + "|" + day;
    }

    @Override
    public String toString() {
        return "#" + id + " student " + studentId + " -> mentor " + mentorId + " | topic: " + topic
                + " | " + status + " (since " + day + ")";
    }
}
