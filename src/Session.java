/**
 * One logged mentoring session.
 */
public class Session {
    private int requestId;
    private int day;
    private String topic;
    private int rating;

    public Session(int requestId, int day, String topic, int rating) {
        this.requestId = requestId;
        this.day = day;
        this.topic = Skill.clean(topic);
        this.rating = rating;
    }

    public int getRequestId() { return requestId; }
    public int getDay() { return day; }
    public String getTopic() { return topic; }
    public int getRating() { return rating; }

    public String toFileLine() {
        return "L#" + requestId + "#" + day + "#" + topic + "#" + rating;
    }

    public String toString() {
        return "day " + day + " | request #" + requestId + " | " + topic + " | rating " + rating + "/5";
    }
}
