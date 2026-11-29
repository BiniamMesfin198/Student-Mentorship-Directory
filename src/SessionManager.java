/**
 * Session logging, ratings, endorsements and student-to-mentor promotion.
 */
public class SessionManager {
    public static final int MIN_ENDORSEMENTS = 3;
    public static final int MIN_SESSIONS = 2;
    private DirectoryManager dir;

    public SessionManager(DirectoryManager dir) {
        this.dir = dir;
    }

    public String logSession(int requestId, String topic, int rating) {
        MentorshipRequest req = null;
        for (int i = 0; i < dir.getRequestCount(); i++) {
            if (dir.getRequest(i).getId() == requestId) req = dir.getRequest(i);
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
        Mentor m = new Mentor(s.getId(), s.getName(), s.getEmail());
        for (int i = 0; i < s.getSkillCount(); i++) {
            m.addOrUpdateSkill(s.getSkill(i));        // keeps skills and endorsements
        }
        dir.replacePerson(m);
        return "Congratulations " + s.getName() + "! You are now a MENTOR (capacity 2).";
    }
}
