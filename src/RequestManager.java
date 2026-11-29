/**
 * Sending, answering and expiring requests, plus the mentor waiting lists.
 * The waiting list is the requests with status WAITLISTED, in the order they
 * were made, so the first one waiting is always the first one promoted (FIFO).
 */
public class RequestManager {
    public static final int EXPIRY_DAYS = 7;
    private DirectoryManager dir;

    public RequestManager(DirectoryManager dir) {
        this.dir = dir;
    }

    /** How many students are waiting for this mentor. */
    public int waitingCount(String mentorId) {
        int count = 0;
        for (int i = 0; i < dir.getRequestCount(); i++) {
            MentorshipRequest r = dir.getRequest(i);
            if (r.getMentorId().equals(mentorId) && r.getStatus() == RequestStatus.WAITLISTED) count++;
        }
        return count;
    }

    /** Version that takes IDs typed by the user, checks them, then calls the other version. */
    public String sendRequest(String studentId, String mentorId, String topic) {
        Person s = dir.find(studentId);
        Person m = dir.find(mentorId);
        if (!(s instanceof Student)) return "No student with ID " + studentId + ".";
        if (!(m instanceof Mentor)) return "No mentor with ID " + mentorId + ".";
        return sendRequest((Student) s, (Mentor) m, topic);
    }

    /** Overloaded version: works with the objects directly. */
    public String sendRequest(Student student, Mentor mentor, String topic) {
        if (mentor.getSkillLevel(topic) == 0) return mentor.getName() + " does not list the skill \"" + topic + "\".";
        for (int i = 0; i < dir.getRequestCount(); i++) {
            MentorshipRequest r = dir.getRequest(i);
            boolean open = r.getStatus() == RequestStatus.PENDING || r.getStatus() == RequestStatus.ACCEPTED
                    || r.getStatus() == RequestStatus.WAITLISTED;
            if (open && r.getStudentId().equals(student.getId()) && r.getMentorId().equals(mentor.getId())) {
                return "You already have an open request with this mentor (#" + r.getId() + ").";
            }
        }
        MentorshipRequest req = new MentorshipRequest(student.getId(), mentor.getId(), topic, dir.getToday());
        if (mentor.isFull()) {
            req.setStatus(RequestStatus.WAITLISTED);
            dir.addRequest(req);
            return "Mentor is full. You are number " + waitingCount(mentor.getId())
                    + " on the waiting list (request #" + req.getId() + ").";
        }
        dir.addRequest(req);
        return "Request #" + req.getId() + " sent. It expires if unanswered for " + EXPIRY_DAYS + " days.";
    }

    public String respond(String mentorId, int requestId, boolean accept) {
        MentorshipRequest r = findRequest(requestId);
        if (r == null || !r.getMentorId().equals(mentorId)) return "That request is not addressed to you.";
        if (r.getStatus() != RequestStatus.PENDING) return "Request is " + r.getStatus() + ", so it cannot be answered.";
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
        String message = "Mentorship #" + requestId + " completed.";
        Person p = dir.find(r.getMentorId());
        if (p instanceof Mentor) {
            Mentor mentor = (Mentor) p;
            mentor.setActiveMentees(mentor.getActiveMentees() - 1);
            message += " " + promoteFromWaitlist(mentor);
        }
        return message;
    }

    /** A place opened up: the student who has waited longest becomes PENDING. */
    public String promoteFromWaitlist(Mentor mentor) {
        for (int i = 0; i < dir.getRequestCount(); i++) {
            MentorshipRequest r = dir.getRequest(i);
            if (r.getMentorId().equals(mentor.getId()) && r.getStatus() == RequestStatus.WAITLISTED) {
                r.setStatus(RequestStatus.PENDING);
                r.setDay(dir.getToday());
                return "Waiting-list request #" + r.getId() + " (student " + r.getStudentId() + ") is now PENDING.";
            }
        }
        return "";
    }

    /** Pending requests older than EXPIRY_DAYS become EXPIRED. */
    public int expireOldRequests() {
        int count = 0;
        for (int i = 0; i < dir.getRequestCount(); i++) {
            MentorshipRequest r = dir.getRequest(i);
            if (r.getStatus() == RequestStatus.PENDING && dir.getToday() - r.getDay() > EXPIRY_DAYS) {
                r.setStatus(RequestStatus.EXPIRED);
                count++;
            }
        }
        return count;
    }

    /** Called when a profile is deleted, so no open request points at nobody. */
    public void cleanupFor(String personId) {
        for (int i = 0; i < dir.getRequestCount(); i++) {
            MentorshipRequest r = dir.getRequest(i);
            if (!r.getStudentId().equals(personId) && !r.getMentorId().equals(personId)) continue;
            RequestStatus st = r.getStatus();
            if (st == RequestStatus.ACCEPTED && r.getStudentId().equals(personId)) {
                Person m = dir.find(r.getMentorId());
                if (m instanceof Mentor) ((Mentor) m).setActiveMentees(((Mentor) m).getActiveMentees() - 1);
            }
            if (st == RequestStatus.PENDING || st == RequestStatus.ACCEPTED || st == RequestStatus.WAITLISTED) {
                r.setStatus(RequestStatus.EXPIRED);
            }
        }
    }

    public MentorshipRequest findRequest(int id) {
        for (int i = 0; i < dir.getRequestCount(); i++) {
            if (dir.getRequest(i).getId() == id) return dir.getRequest(i);
        }
        return null;
    }

    public MentorshipRequest[] forMentor(String mentorId) {
        int count = 0;
        for (int i = 0; i < dir.getRequestCount(); i++) {
            if (dir.getRequest(i).getMentorId().equals(mentorId)) count++;
        }
        MentorshipRequest[] result = new MentorshipRequest[count];
        int k = 0;
        for (int i = 0; i < dir.getRequestCount(); i++) {
            if (dir.getRequest(i).getMentorId().equals(mentorId)) {
                result[k] = dir.getRequest(i);
                k++;
            }
        }
        return result;
    }
}
