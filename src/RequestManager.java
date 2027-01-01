import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Sending, answering, expiring requests plus the mentor waiting lists. (Owner: Member 3)
 * Final version adds the progress-report item "limit of 3 open requests per student"
 * and uses the RequestStatus.isOpen() enum behaviour; stream pipelines replace the
 * manual result loops in forMentor/forStudent.
 */
public class RequestManager {
    public static final int EXPIRY_DAYS = 7;
    /** Progress-report item: a student cannot spam more than 3 requests at once. */
    public static final int MAX_OPEN_REQUESTS_PER_STUDENT = 3;

    private final DirectoryManager dir;
    // One FIFO queue per mentor: first student to wait is first to be promoted
    private final HashMap<String, LinkedList<MentorshipRequest>> waitlists = new HashMap<>();

    public RequestManager(DirectoryManager dir) {
        this.dir = dir;
        loadWaitlists();
    }

    /** Rebuilds the per-mentor FIFO queues (private, so no virtual call escapes the constructor). */
    private void loadWaitlists() {
        waitlists.clear();
        for (MentorshipRequest r : dir.getRequests()) {
            if (r.getStatus() == RequestStatus.WAITLISTED) addToWaitlist(r);
        }
    }

    /** Public rebuild used after data changes. */
    public void rebuildWaitlists() {
        loadWaitlists();
    }

    private void addToWaitlist(MentorshipRequest r) {
        waitlists.computeIfAbsent(r.getMentorId(), k -> new LinkedList<>()).add(r);
    }

    public int waitingCount(String mentorId) {
        LinkedList<MentorshipRequest> q = waitlists.get(mentorId);
        return q == null ? 0 : q.size();
    }

    public long openRequestCount(String studentId) {
        return dir.getRequests().stream()
                .filter(r -> r.getStudentId().equals(studentId) && r.isOpen())
                .count();
    }

    public String sendRequest(String studentId, String mentorId, String topic) {
        Person s = dir.find(studentId);
        Person m = dir.find(mentorId);
        if (!(s instanceof Student)) return "No student with ID " + studentId + ".";
        if (!(m instanceof Mentor)) return "No mentor with ID " + mentorId + ".";
        Mentor mentor = (Mentor) m;
        if (mentor.getSkillLevel(topic) == 0) return mentor.getName() + " does not list the skill \"" + topic + "\".";
        for (MentorshipRequest r : dir.getRequests()) {
            if (r.isOpen() && r.getStudentId().equals(studentId) && r.getMentorId().equals(mentorId)) {
                return "You already have an open request with this mentor (#" + r.getId() + ").";
            }
        }
        long openCount = openRequestCount(studentId);
        if (openCount >= MAX_OPEN_REQUESTS_PER_STUDENT) {
            return "You already have " + openCount + " open requests (limit "
                    + MAX_OPEN_REQUESTS_PER_STUDENT + "). Wait for one to be answered or close a mentorship first.";
        }
        MentorshipRequest req = new MentorshipRequest(studentId, mentorId, topic, dir.getToday());
        dir.getRequests().add(req);
        if (mentor.isFull()) {
            req.setStatus(RequestStatus.WAITLISTED);
            addToWaitlist(req);
            return "Mentor is full. You are number " + waitingCount(mentorId) + " on the waiting list (request #" + req.getId() + ").";
        }
        return "Request #" + req.getId() + " sent. It expires if unanswered for " + EXPIRY_DAYS + " days.";
    }

    public String respond(String mentorId, int requestId, boolean accept) {
        MentorshipRequest r = findRequest(requestId);
        if (r == null || !r.getMentorId().equals(mentorId)) return "That request is not addressed to you.";
        if (r.getStatus() != RequestStatus.PENDING) return "Request is " + r.getStatus() + ", so it cannot be answered.";
        if (!(dir.find(mentorId) instanceof Mentor)) return "The mentor profile no longer exists.";
        Mentor mentor = (Mentor) dir.find(mentorId);
        if (!accept) {
            r.setStatus(RequestStatus.DECLINED);
            return "Request #" + requestId + " declined.";
        }
        if (mentor.isFull()) return "You are at full capacity. Close a mentorship first.";
        r.setStatus(RequestStatus.ACCEPTED);
        mentor.setActiveMentees(mentor.getActiveMentees() + 1);
        return "Request #" + requestId + " accepted. Capacity now " + mentor.getActiveMentees() + "/" + mentor.getMaxMentees() + ".";
    }

    public String closeMentorship(int requestId) {
        MentorshipRequest r = findRequest(requestId);
        if (r == null || r.getStatus() != RequestStatus.ACCEPTED) return "Only ACCEPTED mentorships can be closed.";
        r.setStatus(RequestStatus.COMPLETED);
        Mentor mentor = (Mentor) dir.find(r.getMentorId());
        String msg = "Mentorship #" + requestId + " completed.";
        if (mentor != null) {
            mentor.setActiveMentees(mentor.getActiveMentees() - 1);
            msg += " " + promoteFromWaitlist(mentor);
        }
        return msg;
    }

    /** A free place opened up: the longest-waiting student becomes PENDING. */
    public String promoteFromWaitlist(Mentor mentor) {
        LinkedList<MentorshipRequest> q = waitlists.get(mentor.getId());
        if (q == null || q.isEmpty()) return "";
        MentorshipRequest next = q.poll();
        next.setStatus(RequestStatus.PENDING);
        next.setDate(dir.getToday());
        return "Waiting-list request #" + next.getId() + " (student " + next.getStudentId() + ") is now PENDING.";
    }

    /** Expiry now works on the real system clock (day offset 0), so no manual time skip
     *  is needed any more — the skip-ahead option remains only for testing. */
    public int expireOldRequests() {
        int count = 0;
        for (MentorshipRequest r : dir.getRequests()) {
            if (r.getStatus() == RequestStatus.PENDING
                    && ChronoUnit.DAYS.between(r.getDate(), dir.getToday()) > EXPIRY_DAYS) {
                r.setStatus(RequestStatus.EXPIRED);
                count++;
            }
        }
        return count;
    }

    /** Called when a profile is deleted so no request is left pointing at nobody. */
    public void cleanupFor(String personId) {
        for (MentorshipRequest r : dir.getRequests()) {
            if (!r.getStudentId().equals(personId) && !r.getMentorId().equals(personId)) continue;
            RequestStatus st = r.getStatus();
            if (st == RequestStatus.ACCEPTED && r.getStudentId().equals(personId)) {
                Person m = dir.find(r.getMentorId());
                if (m instanceof Mentor) ((Mentor) m).setActiveMentees(((Mentor) m).getActiveMentees() - 1);
            }
            if (st.isOpen()) {
                r.setStatus(RequestStatus.EXPIRED);
            }
        }
        rebuildWaitlists();
    }

    public MentorshipRequest findRequest(int id) {
        return dir.getRequests().stream().filter(r -> r.getId() == id).findFirst().orElse(null);
    }

    public ArrayList<MentorshipRequest> forMentor(String mentorId) {
        return dir.getRequests().stream()
                .filter(r -> r.getMentorId().equals(mentorId))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public ArrayList<MentorshipRequest> forStudent(String studentId) {
        return dir.getRequests().stream()
                .filter(r -> r.getStudentId().equals(studentId))
                .collect(Collectors.toCollection(ArrayList::new));
    }
}
