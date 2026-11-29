/**
 * A student's request to a mentor. Time is counted in program days.
 */
public class MentorshipRequest {
    private static int nextId = 1;      // static: shared by all requests, gives each a new number
    private int id;
    private String studentId;
    private String mentorId;
    private String topic;
    private RequestStatus status;
    private int day;                    // the day it became (or last became) pending

    public MentorshipRequest(String studentId, String mentorId, String topic, int day) {
        this.id = nextId;
        nextId++;
        this.studentId = studentId;
        this.mentorId = mentorId;
        this.topic = topic;
        this.day = day;
        this.status = RequestStatus.PENDING;
    }

    /** Used when loading from the file: the ID is already known. */
    public MentorshipRequest(int id, String studentId, String mentorId, String topic, RequestStatus status, int day) {
        this.id = id;
        this.studentId = studentId;
        this.mentorId = mentorId;
        this.topic = topic;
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
    public int getDay() { return day; }
    public void setDay(int day) { this.day = day; }

    public String toFileLine() {
        return "R#" + id + "#" + studentId + "#" + mentorId + "#" + topic + "#" + status + "#" + day;
    }

    public String toString() {
        return "#" + id + " student " + studentId + " -> mentor " + mentorId + " | topic: " + topic
                + " | " + status + " (since day " + day + ")";
    }
}
