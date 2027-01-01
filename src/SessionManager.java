import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class SessionManager {
    public static final int MIN_ENDORSEMENTS = 3;
    public static final int MIN_SESSIONS = 2;
    private DirectoryManager dir;

    public SessionManager(DirectoryManager dir) {
        this.dir = dir;
    }

    public String logSession(int requestId, String topic, int rating) {
        MentorshipRequest req = null;
        for (MentorshipRequest r : dir.getRequests()) {
            if (r.getId() == requestId) req = r;
        }
        if (req == null || req.getStatus() != RequestStatus.ACCEPTED) return "Sessions can only be logged for ACCEPTED requests.";
        if (rating < 1 || rating > 5) return "Rating must be between 1 and 5.";
        dir.addSession(new Session(requestId, dir.getToday(), topic, rating));
        String message = "Session logged.";
        Person m = dir.find(req.getMentorId());
        Person s = dir.find(req.getStudentId());
        if (s instanceof Student) ((Student) s).addSession();
        if (m instanceof Mentor) {
            Mentor mentor = (Mentor) m;
            String before = mentor.getBadge();
            mentor.addRating(rating);
            if (!mentor.getBadge().equals(before)) {
                message += " *** " + mentor.getName() + " just earned the " + mentor.getBadge() + " badge! ***";
            }
        }
        return message;
    }

    public String endorse(String fromId, String toId, String skillName) {
        if (fromId.equals(toId)) return "You cannot endorse yourself.";
        Person from = dir.find(fromId);
        Person to = dir.find(toId);
        if (from == null || to == null) return "Both IDs must exist.";
        Skill skill = to.findSkill(skillName);
        if (skill == null) return to.getName() + " does not list that skill.";
        if (!skill.endorse(fromId)) return "You already endorsed this skill.";
        return "Endorsed " + to.getName() + " for " + skill.getName() + " (" + skill.getEndorsements() + " total).";
    }

    public String promotionStatus(Student s) {
        return "Endorsements: " + s.totalEndorsements() + "/" + MIN_ENDORSEMENTS
                + " | Sessions attended: " + s.getCompletedSessions() + "/" + MIN_SESSIONS;
    }

    public String promote(String studentId) {
        Person p = dir.find(studentId);
        if (!(p instanceof Student)) return "Only students can be promoted.";
        Student s = (Student) p;
        if (s.totalEndorsements() < MIN_ENDORSEMENTS || s.getCompletedSessions() < MIN_SESSIONS) {
            return "Not ready yet. " + promotionStatus(s);
        }
        boolean open = dir.getRequests().stream().anyMatch(r -> r.getStudentId().equals(s.getId())
                && (r.getStatus() == RequestStatus.PENDING || r.getStatus() == RequestStatus.ACCEPTED
                || r.getStatus() == RequestStatus.WAITLISTED));
        if (open) return "Finish your open requests before becoming a mentor.";
        Mentor m = new Mentor(s.getId(), s.getName(), s.getEmail(), "", 2);
        m.copySkillsFrom(s);
        dir.replacePerson(m);
        return "Congratulations " + s.getName() + "! You are now a MENTOR (capacity 2).";
    }

    public List<Session> historyForMentor(String mentorId) {
        Set<Integer> ids = dir.getRequests().stream()
                .filter(r -> r.getMentorId().equals(mentorId))
                .map(MentorshipRequest::getId)
                .collect(Collectors.toSet());
        return dir.getSessions().stream()
                .filter(x -> ids.contains(x.getRequestId()))
                .collect(Collectors.toList());
    }

    public String historyText(String mentorId) {
        List<Session> history = historyForMentor(mentorId);
        if (history.isEmpty()) return "No sessions logged yet.";
        double average = history.stream().mapToInt(Session::getRating).average().orElse(0);
        return history.stream().map(Session::toString).collect(Collectors.joining("\n"))
                + "\nSessions: " + history.size() + " | Average rating: " + String.format("%.1f", average);
    }
}
