import java.time.LocalDate;

public class Session {
    private int requestId;
    private LocalDate day;
    private String topic;
    private int rating;

    public Session(int requestId, LocalDate day, String topic, int rating) {
        this.requestId = requestId;
        this.day = day;
        this.topic = Skill.clean(topic);
        this.rating = rating;
    }

    public int getRequestId() { return requestId; }
    public LocalDate getDay() { return day; }
    public String getTopic() { return topic; }
    public int getRating() { return rating; }

    public String toFileLine() {
        return "L|" + requestId + "|" + day + "|" + FileHandler.enc(topic) + "|" + rating;
    }

    @Override
    public String toString() {
        return day + " | request #" + requestId + " | " + topic + " | rating " + rating + "/5";
    }
}
