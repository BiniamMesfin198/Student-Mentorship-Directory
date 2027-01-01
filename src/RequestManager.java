import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

public class RequestManager {
    public static final int EXPIRY_DAYS = 7;
    public static final int MAX_OPEN_REQUESTS_PER_STUDENT = 3;
    private DirectoryManager dir;

    public RequestManager(DirectoryManager dir) {
        this.dir = dir;
    }

    private static boolean isOpen(MentorshipRequest r) {
        RequestStatus st = r.getStatus();
        return st == RequestStatus.PENDING || st == RequestStatus.ACCEPTED || st == RequestStatus.WAITLISTED;
    }

    private int countFor(String mentorId, RequestStatus status) {
        return (int) dir.getRequests().stream()
                .filter(r -> r.getMentorId().equals(mentorId) && r.getStatus() == status)
                .count();
    }

    public int waitingCount(String mentorId) {
        return countFor(mentorId, RequestStatus.WAITLISTED);
    }

    public String sendRequest(String studentId, String mentorId, String topic) {
        Person s = dir.find(studentId);
        Person m = dir.find(mentorId);
        if (!(s instanceof Student)) return "No student with ID " + studentId + ".";
        if (!(m instanceof Mentor)) return "No mentor with ID " + mentorId + ".";
        return sendRequest((Student) s, (Mentor) m, topic);
    }

    public String sendRequest(Student student, Mentor mentor, String topic) {
        if (mentor.getSkillLevel(topic) == 0) return mentor.getName() + " does not list the skill \"" + topic + "\".";
        int open = 0;
        for (MentorshipRequest r : dir.getRequests()) {
            if (!isOpen(r) || !r.getStudentId().equals(student.getId())) continue;
            if (r.getMentorId().equals(mentor.getId())) {
                return "You already have an open request with this mentor (#" + r.getId() + ").";
            }
            open++;
        }
        if (open >= MAX_OPEN_REQUESTS_PER_STUDENT) {
            return "You reached the limit of " + MAX_OPEN_REQUESTS_PER_STUDENT + " open requests.";
        }
        boolean mustWait = mentor.isFull() || waitingCount(mentor.getId()) > 0;
        MentorshipRequest req = new MentorshipRequest(student.getId(), mentor.getId(), topic, dir.getToday());
        if (mustWait) req.setStatus(RequestStatus.WAITLISTED);
        dir.addRequest(req);
        if (mustWait) {
            return "Mentor is not free yet. You are number " + waitingCount(mentor.getId())
                    + " on the waiting list (request #" + req.getId() + ").";
        }
        return "Request #" + req.getId() + " sent. It expires if unanswered for " + EXPIRY_DAYS + " days.";
    }

    public String respond(String mentorId, int requestId, boolean accept) {
        MentorshipRequest r = findRequest(requestId);
        if (r == null || !r.getMentorId().equals(mentorId)) return "That request is not addressed to you.";
        if (r.getStatus() != RequestStatus.PENDING) return "Request is " + r.getStatus() + ", so it cannot be answered.";
        Person p = dir.find(mentorId);
        if (!(p instanceof Mentor)) return "No mentor with ID " + mentorId + ".";
        Mentor mentor = (Mentor) p;
        if (!accept) {
            r.setStatus(RequestStatus.DECLINED);
            return ("Request #" + requestId + " declined. " + promoteFromWaitlist(mentor)).trim();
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
        return message.trim();
    }

    public String promoteFromWaitlist(Mentor mentor) {
        if (mentor.isFull()) return "";
        for (MentorshipRequest r : dir.getRequests()) {
            if (r.getMentorId().equals(mentor.getId()) && r.getStatus() == RequestStatus.WAITLISTED) {
                r.setStatus(RequestStatus.PENDING);
                r.setDay(dir.getToday());
                return "Waiting-list request #" + r.getId() + " (student " + r.getStudentId() + ") is now PENDING.";
            }
        }
        return "";
    }

    public void rebuildWaitlists() {
        for (Mentor m : dir.getMentors()) {
            int free = m.getMaxMentees() - m.getActiveMentees() - countFor(m.getId(), RequestStatus.PENDING);
            while (free > 0 && !promoteFromWaitlist(m).isEmpty()) free--;
        }
    }

    public int expireOldRequests() {
        int count = 0;
        for (MentorshipRequest r : dir.getRequests()) {
            if (r.getStatus() == RequestStatus.PENDING && r.getDay().plusDays(EXPIRY_DAYS).isBefore(dir.getToday())) {
                r.setStatus(RequestStatus.EXPIRED);
                count++;
                Person m = dir.find(r.getMentorId());
                if (m instanceof Mentor) promoteFromWaitlist((Mentor) m);
            }
        }
        return count;
    }

    public String cleanupFor(String personId) {
        String id = personId.trim();
        Set<String> freed = new LinkedHashSet<>();
        ArrayList<String> messages = new ArrayList<>();
        for (MentorshipRequest r : dir.getRequests()) {
            boolean asStudent = r.getStudentId().equals(id);
            if (!isOpen(r) || (!asStudent && !r.getMentorId().equals(id))) continue;
            if (asStudent && r.getStatus() != RequestStatus.WAITLISTED) {
                Person m = dir.find(r.getMentorId());
                if (m instanceof Mentor && r.getStatus() == RequestStatus.ACCEPTED) {
                    ((Mentor) m).setActiveMentees(((Mentor) m).getActiveMentees() - 1);
                }
                freed.add(r.getMentorId());
            }
            r.setStatus(RequestStatus.EXPIRED);
        }
        for (String mentorId : freed) {
            Person m = dir.find(mentorId);
            if (m instanceof Mentor) {
                String message = promoteFromWaitlist((Mentor) m);
                if (!message.isEmpty()) messages.add(message);
            }
        }
        return String.join("\n", messages);
    }

    public MentorshipRequest findRequest(int id) {
        return dir.getRequests().stream().filter(r -> r.getId() == id).findFirst().orElse(null);
    }

    public MentorshipRequest[] forMentor(String mentorId) {
        return dir.getRequests().stream()
                .filter(r -> r.getMentorId().equals(mentorId))
                .toArray(MentorshipRequest[]::new);
    }
}
