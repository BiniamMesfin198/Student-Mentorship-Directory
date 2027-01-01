import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;

public class TestRunner {
    private static int passed = 0;
    private static int failed = 0;
    private static final StringBuilder log = new StringBuilder();

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            log.append("PASS  ").append(name).append('\n');
        } else {
            failed++;
            log.append("FAIL  ").append(name).append('\n');
        }
    }

    public static String runAll() {
        passed = 0;
        failed = 0;
        log.setLength(0);
        testRegistrationValidation();
        testIdValidation();
        testSaveLoadSpecialCharacters();
        testLegacyV1File();
        testRequestLimitAndDuplicates();
        testExpiryOnRealClock();
        testWaitlistOrder();
        testWaitlistNotStuck();
        testMatchScores();
        testRoadmapOrder();
        testBadges();
        testSessionsAndHistory();
        testAdminLogin();
        testEndorseAndPromotion();
        testBugFixes();
        log.append("-----\n").append(passed + failed).append(" checks: ")
                .append(passed).append(" passed, ").append(failed).append(" failed")
                .append(failed == 0 ? " - ALL OK" : " - FIX THE FAILURES ABOVE").append('\n');
        return log.toString();
    }

    public static void main(String[] args) {
        System.out.print(runAll());
        System.exit(failed == 0 ? 0 : 1);
    }

    private static void testRegistrationValidation() {
        DirectoryManager dir = new DirectoryManager();
        SeedData.load(dir);
        check("duplicate ID refused",
                dir.addPerson(new Student("S001", "Other One", "other@sit.edu", 1)) != null);
        check("duplicate email refused",
                dir.addPerson(new Student("S999", "Other One", "abel@sit.edu", 1)) != null);
        check("bad email format refused (no @ / dot)",
                dir.addPerson(new Student("S998", "Bad Mail", "not-an-email", 1)) != null);
        check("good email accepted",
                dir.addPerson(new Student("S997", "New One", "new.one@sit.edu", 2)) == null);
    }

    private static void testIdValidation() {
        DirectoryManager dir = new DirectoryManager();
        SeedData.load(dir);
        check("ID containing the file separator | refused",
                dir.addPerson(new Student("s|9", "Pipe Id", "pipe@sit.edu", 1)) != null);
        check("IDs containing , ; : refused (they would break the skill lines)",
                dir.addPerson(new Student("s,1", "Comma Id", "comma@sit.edu", 1)) != null
                        && dir.addPerson(new Student("s;1", "Semi Id", "semi@sit.edu", 1)) != null
                        && dir.addPerson(new Student("s:1", "Colon Id", "colon@sit.edu", 1)) != null);
        check("normal ID still accepted",
                dir.addPerson(new Student("S2020", "Normal Id", "normal@sit.edu", 2)) == null);
        try {
            SessionManager sm = new SessionManager(dir);
            sm.endorse("S2020", "S001", "Java Basics");
            FileHandler.save(dir, "test_ids.txt");
            DirectoryManager back = new DirectoryManager();
            FileHandler.load(back, "test_ids.txt");
            check("saved file without | IDs reloads cleanly", back.find("S2020") != null);
            check("endorsement survives save+load exactly once",
                    back.find("S001") != null && back.find("S001").totalEndorsements() == 1);
            java.nio.file.Files.deleteIfExists(Paths.get("test_ids.txt"));
        } catch (Exception e) {
            check("ID file round-trip throws no exception", false);
        }
    }

    private static void testSaveLoadSpecialCharacters() {
        DirectoryManager dir = new DirectoryManager();
        Student s = new Student("S201", "Ab#1, Ali:;X |weird", "weird@sit.edu", 2);
        s.setGoalSkill("C++ ; advanced | stuff");
        s.addOrUpdateSkill("C#, F# ; mix|pipe", 4);
        dir.addPerson(s);
        Mentor m = new Mentor("M201", "Ment:;or | #1", "mx@sit.edu", "Mon; Tue | #3", 1);
        m.addOrUpdateSkill("C#, F# ; mix|pipe", 5);
        dir.addPerson(m);
        dir.addRequest(new MentorshipRequest("S201", "M201", "topic # , : ; | mix", dir.getToday()));
        try {
            FileHandler.save(dir, "test_special.txt");
            DirectoryManager back = new DirectoryManager();
            FileHandler.load(back, "test_special.txt");
            Student ls = (Student) back.find("S201");
            Mentor lm = (Mentor) back.find("M201");
            check("name with # , : ; | survives save+load",
                    ls != null && "Ab#1, Ali:;X |weird".equals(ls.getName()));
            check("goal with special characters survives",
                    ls != null && "C++ ; advanced | stuff".equals(ls.getGoalSkill()));
            check("skill name with special characters survives",
                    ls != null && !ls.getSkills().isEmpty()
                            && "C#, F# ; mix|pipe".equals(ls.getSkills().get(0).getName()));
            check("availability with special characters survives",
                    lm != null && "Mon; Tue | #3".equals(lm.getAvailability()));
            check("request topic with special characters survives",
                    back.getRequests().size() == 1
                            && "topic # , : ; | mix".equals(back.getRequests().get(0).getTopic()));
            Files.deleteIfExists(Paths.get("test_special.txt"));
        } catch (Exception e) {
            check("save/load round-trip throws no exception", false);
        }
    }

    private static void testLegacyV1File() {
        DirectoryManager dir = new DirectoryManager();
        try {
            java.nio.file.Files.writeString(Paths.get("test_legacy.txt"),
                    "T|2026-12-20\n"
                    + "S|S001|Abel Kebede|abel@sit.edu|1|Java OOP|0|Java Basics:2:\n"
                    + "M|M001|Hana Tesfaye|hana@sit.edu|Mon-Wed evenings|2|0|15|3|3|Java OOP:5:,Java Basics:5:\n"
                    + "R|1|S001|M001|Java OOP|PENDING|2026-12-20\n"
                    + "L|1|2026-12-21|Polymorphism|4\n");
            FileHandler.load(dir, "test_legacy.txt");
            check("legacy V1 file loads", dir.find("S001") != null && dir.find("M001") != null);
            check("legacy raw names are read as-is", "Abel Kebede".equals(dir.find("S001").getName()));
            check("legacy pending request and session survive", dir.getRequests().size() == 1
                    && dir.getRequests().get(0).getStatus() == RequestStatus.PENDING
                    && dir.getSessions().size() == 1);
            check("legacy stored date becomes the clock offset", dir.getToday().equals(LocalDate.parse("2026-12-20")));
            java.nio.file.Files.deleteIfExists(Paths.get("test_legacy.txt"));
        } catch (Exception e) {
            check("legacy V1 load throws no exception", false);
        }
    }

    private static void testRequestLimitAndDuplicates() {
        DirectoryManager dir = new DirectoryManager();
        SeedData.load(dir);
        RequestManager rm = new RequestManager(dir);
        Student abel = (Student) dir.find("S001");
        check("request sent", rm.sendRequest("S001", "M001", "Java OOP").startsWith("Request #"));
        check("duplicate open request to the same mentor refused",
                rm.sendRequest("S001", "M001", "Java OOP").contains("already have an open request"));
        Mentor m4 = new Mentor("M004", "Extra Mentor", "extra@sit.edu", "Anytime", 2);
        m4.addOrUpdateSkill("Git", 5);
        dir.addPerson(m4);
        Mentor m5 = new Mentor("M005", "Fifth Mentor", "fifth@sit.edu", "Anytime", 2);
        m5.addOrUpdateSkill("Docker", 5);
        dir.addPerson(m5);
        rm.sendRequest("S001", "M002", "HTML");
        rm.sendRequest("S001", "M003", "Python");
        rm.sendRequest("S001", "M004", "Git");
        check("request beyond the limit of 3 open requests refused",
                rm.sendRequest("S001", "M005", "Docker").contains("limit"));
        int firstId = dir.getRequests().get(0).getId();
        rm.respond("M001", firstId, true);
        rm.closeMentorship(firstId);
        int htmlId = dir.getRequests().get(1).getId();
        rm.respond("M002", htmlId, true);
        rm.closeMentorship(htmlId);
        check("after closing mentorships a new request is allowed",
                rm.sendRequest("S001", "M001", "Java OOP").startsWith("Request #"));
    }

    private static void testExpiryOnRealClock() {
        check("clock uses the real system date (offset 0)", new DirectoryManager().getToday().equals(LocalDate.now()));
        DirectoryManager dir = new DirectoryManager();
        SeedData.load(dir);
        RequestManager rm = new RequestManager(dir);
        rm.sendRequest("S001", "M001", "Java OOP");
        MentorshipRequest r = dir.getRequests().get(0);
        check("new request is PENDING", r.getStatus() == RequestStatus.PENDING);
        dir.advanceDays(7);
        check("not expired exactly on day 7", rm.expireOldRequests() == 0);
        dir.advanceDays(1);
        check("expired after more than 7 days",
                rm.expireOldRequests() == 1 && r.getStatus() == RequestStatus.EXPIRED);
    }

    private static void testWaitlistOrder() {
        DirectoryManager dir = new DirectoryManager();
        SeedData.load(dir);
        RequestManager rm = new RequestManager(dir);
        rm.sendRequest("S001", "M001", "Java OOP");
        rm.sendRequest("S002", "M001", "Java OOP");
        MentorshipRequest r1 = dir.getRequests().get(0);
        MentorshipRequest r2 = dir.getRequests().get(1);
        rm.respond("M001", r1.getId(), true);
        rm.respond("M001", r2.getId(), true);
        rm.sendRequest("S003", "M001", "Java OOP");
        MentorshipRequest w1 = dir.getRequests().get(2);
        rm.sendRequest("S004", "M001", "Java OOP");
        MentorshipRequest w2 = dir.getRequests().get(3);
        check("full mentor puts the request on WAITLISTED", w1.getStatus() == RequestStatus.WAITLISTED);
        rm.closeMentorship(r1.getId());
        check("waiting list is FIFO: first waiter promoted first",
                w1.getStatus() == RequestStatus.PENDING && w2.getStatus() == RequestStatus.WAITLISTED);
        rm.closeMentorship(r2.getId());
        check("next closing promotes the second waiter", w2.getStatus() == RequestStatus.PENDING);
    }

    private static void testWaitlistNotStuck() {
        DirectoryManager dir = new DirectoryManager();
        SeedData.load(dir);
        RequestManager rm = new RequestManager(dir);
        rm.sendRequest("S001", "M001", "Java OOP");
        rm.sendRequest("S002", "M001", "Java OOP");
        MentorshipRequest r1 = dir.getRequests().get(0);
        MentorshipRequest r2 = dir.getRequests().get(1);
        rm.respond("M001", r1.getId(), true);
        rm.respond("M001", r2.getId(), true);
        rm.sendRequest("S003", "M001", "Java OOP");
        rm.sendRequest("S004", "M001", "Java OOP");
        MentorshipRequest w1 = dir.getRequests().get(2);
        MentorshipRequest w2 = dir.getRequests().get(3);
        rm.closeMentorship(r1.getId());
        rm.respond("M001", w1.getId(), false);
        check("declining a promoted waiter promotes the next one",
                w1.getStatus() == RequestStatus.DECLINED && w2.getStatus() == RequestStatus.PENDING);

        DirectoryManager dir2 = new DirectoryManager();
        SeedData.load(dir2);
        RequestManager rm2 = new RequestManager(dir2);
        rm2.sendRequest("S001", "M001", "Java OOP");
        rm2.sendRequest("S002", "M001", "Java OOP");
        MentorshipRequest a1 = dir2.getRequests().get(0);
        MentorshipRequest a2 = dir2.getRequests().get(1);
        rm2.respond("M001", a1.getId(), true);
        rm2.respond("M001", a2.getId(), true);
        rm2.sendRequest("S003", "M001", "Java OOP");
        rm2.sendRequest("S004", "M001", "Java OOP");
        MentorshipRequest w3 = dir2.getRequests().get(2);
        MentorshipRequest w4 = dir2.getRequests().get(3);
        dir2.deletePerson("S001");
        rm2.cleanupFor("S001");
        check("deleting an accepted student promotes the first waiter",
                w3.getStatus() == RequestStatus.PENDING && w4.getStatus() == RequestStatus.WAITLISTED);

        DirectoryManager dir3 = new DirectoryManager();
        SeedData.load(dir3);
        RequestManager rm3 = new RequestManager(dir3);
        rm3.sendRequest("S001", "M001", "Java OOP");
        rm3.sendRequest("S002", "M001", "Java OOP");
        MentorshipRequest b1 = dir3.getRequests().get(0);
        MentorshipRequest b2 = dir3.getRequests().get(1);
        rm3.respond("M001", b1.getId(), true);
        rm3.respond("M001", b2.getId(), true);
        rm3.sendRequest("S003", "M001", "Java OOP");
        rm3.sendRequest("S004", "M001", "Java OOP");
        MentorshipRequest w5 = dir3.getRequests().get(2);
        MentorshipRequest w6 = dir3.getRequests().get(3);
        rm3.closeMentorship(b1.getId());
        dir3.advanceDays(8);
        rm3.expireOldRequests();
        check("expiring a promoted waiter promotes the next one",
                w5.getStatus() == RequestStatus.EXPIRED && w6.getStatus() == RequestStatus.PENDING);
    }

    private static void testMatchScores() {
        DirectoryManager dir = new DirectoryManager();
        SeedData.load(dir);
        MatchEngine engine = new MatchEngine(dir);
        Student abel = (Student) dir.find("S001");
        Mentor extra = new Mentor("M004", "Second Java Mentor", "second@sit.edu", "Anytime", 5);
        extra.addOrUpdateSkill("Java OOP", 3);
        dir.addPerson(extra);
        ArrayList<Mentor> ranked = engine.rankMentors(abel);
        check("only mentors with the goal skill are ranked",
                ranked.stream().allMatch(m -> m.getSkillLevel("Java OOP") > 0));
        boolean sorted = true;
        for (int i = 1; i < ranked.size(); i++) {
            if (engine.getMatcher().score(abel, ranked.get(i - 1)) < engine.getMatcher().score(abel, ranked.get(i))) {
                sorted = false;
            }
        }
        check("ranked list is sorted by score descending", sorted && ranked.size() == 2);
        check("mentor without the goal skill scores 0",
                engine.getMatcher().score(abel, (Mentor) dir.find("M003")) == 0);
        check("explain() gives the score breakdown",
                engine.getMatcher().explain(abel, (Mentor) dir.find("M001")).contains("skill"));
        double before = engine.getMatcher().score(abel, (Mentor) dir.find("M001"));
        engine.setMatcher(new WeightedMatcher("Skill-first", 60, 20, 10, 10));
        check("switching the matcher changes the score",
                engine.getMatcher().score(abel, (Mentor) dir.find("M001")) != before);
    }

    private static void testRoadmapOrder() {
        DirectoryManager dir = new DirectoryManager();
        SeedData.load(dir);
        MatchEngine engine = new MatchEngine(dir);
        Student abel = (Student) dir.find("S001");
        ArrayList<String> steps = engine.buildRoadmap(abel);
        String joined = String.join(" || ", steps);
        check("roadmap puts prerequisites first",
                joined.indexOf("Programming Logic") >= 0
                        && joined.indexOf("Programming Logic") < joined.indexOf("Java Basics")
                        && joined.indexOf("Java Basics") < joined.indexOf("Java OOP"));
        Student kidist = (Student) dir.find("S004");
        check("skills at level 3+ are marked as already known",
                String.join("\n", engine.buildRoadmap(kidist)).contains("already known"));
    }

    private static void testBadges() {
        Mentor m = new Mentor("M301", "Badge Test", "badge@sit.edu", "Anytime", 5);
        m.addRating(5); m.addRating(5);
        check("2 sessions avg 5.0 earn BRONZE", "BRONZE".equals(m.getBadge()));
        m.addRating(5); m.addRating(4);
        check("4 sessions avg >= 4.0 earn SILVER", "SILVER".equals(m.getBadge()));
        m.addRating(5); m.addRating(5); m.addRating(5);
        check("6+ sessions avg >= 4.5 earn GOLD", "GOLD".equals(m.getBadge()));
        Mentor low = new Mentor("M302", "Low Ratings", "low@sit.edu", "Anytime", 5);
        low.addRating(1); low.addRating(1);
        check("2 bad sessions earn no badge", "none yet".equals(low.getBadge()));
        check("nextGoal explains what is missing", BadgeCalculator.nextGoal(low).contains("Bronze"));
    }

    private static void testSessionsAndHistory() {
        DirectoryManager dir = new DirectoryManager();
        SeedData.load(dir);
        RequestManager rm = new RequestManager(dir);
        SessionManager sm = new SessionManager(dir);
        check("session refused without an ACCEPTED request",
                sm.logSession(999, "Nothing", 5).contains("ACCEPTED"));
        rm.sendRequest("S001", "M001", "Java OOP");
        MentorshipRequest r = dir.getRequests().get(0);
        rm.respond("M001", r.getId(), true);
        check("session logged for an accepted request",
                sm.logSession(r.getId(), "Polymorphism", 5).contains("Session logged"));
        check("rating bounds enforced", sm.logSession(r.getId(), "Again", 9).contains("between 1 and 5"));
        check("mentor session history shows the logged topic", sm.historyText("M001").contains("Polymorphism"));
        check("history of a mentor without sessions is empty", sm.historyForMentor("M002").isEmpty());
    }

    private static void testBugFixes() {
        DirectoryManager dir = new DirectoryManager();
        SeedData.load(dir);
        RequestManager rm = new RequestManager(dir);
        Mentor m = (Mentor) dir.find("M001");
        rm.sendRequest("S001", "M001", "Java Basics");
        rm.sendRequest("S002", "M001", "Java Basics");
        m.setActiveMentees(2);
        rm.sendRequest("S003", "M001", "Java Basics");
        rm.sendRequest("S004", "M001", "Java Basics");
        m.setActiveMentees(0);
        dir.advanceDays(8);
        rm.expireOldRequests();
        check("two expiries promote two waiting students", rm.waitingCount("M001") == 0);

        dir = new DirectoryManager();
        SeedData.load(dir);
        rm = new RequestManager(dir);
        m = (Mentor) dir.find("M001");
        m.setActiveMentees(2);
        rm.sendRequest("S001", "M001", "Java Basics");
        rm.sendRequest("S002", "M001", "Java Basics");
        m.setActiveMentees(1);
        rm.promoteFromWaitlist(m);
        rm.sendRequest("S003", "M001", "Java Basics");
        check("new student cannot jump the queue", rm.waitingCount("M001") == 2);
        dir.deletePerson("S001");
        rm.cleanupFor("S001");
        check("deleting a pending student moves the queue", rm.waitingCount("M001") == 1);
        check("deleted ID with history cannot be reused",
                dir.register(new Student("S001", "New", "new@sit.edu", 1)) != null);
        check("last admin is protected", dir.isLastAdmin("A001"));

        dir = new DirectoryManager();
        SeedData.load(dir);
        rm = new RequestManager(dir);
        rm.sendRequest("S004", "M001", "Data Structures");
        check("no promotion with an open student request",
                new SessionManager(dir).promote("S004").startsWith("Finish"));

        boolean rejected = false;
        try {
            java.nio.file.Path f = Files.createTempFile("bad", ".txt");
            Files.writeString(f, "V2|0\nS|S1|QQ==|bad-email|1||0|\n");
            try {
                FileHandler.load(new DirectoryManager(), f.toString());
            } catch (FileHandler.PersistenceException e) {
                rejected = true;
            }
        } catch (java.io.IOException e) {
            rejected = false;
        }
        check("invalid saved record is reported, not dropped", rejected);
    }

    private static void testAdminLogin() {
        DirectoryManager dir = new DirectoryManager();
        SeedData.load(dir);
        Administrator admin = (Administrator) dir.find("A001");
        check("admin exists in the seed data", admin != null);
        check("correct password accepted", admin != null && admin.checkPassword("admin123"));
        check("wrong password refused", admin != null && !admin.checkPassword("letmein"));
        check("password never stored in plain text", admin != null && !admin.getPasswordHash().equals("admin123"));
    }

    private static void testEndorseAndPromotion() {
        DirectoryManager dir = new DirectoryManager();
        SeedData.load(dir);
        SessionManager sm = new SessionManager(dir);
        check("self-endorsement refused", sm.endorse("S004", "S004", "Python").contains("cannot endorse yourself"));
        check("new endorsement works", sm.endorse("S003", "S004", "Python").contains("Endorsed"));
        check("double endorsement from the same person blocked",
                sm.endorse("S003", "S004", "Python").contains("already endorsed"));
        check("student with 3 endorsements and 2 sessions is promoted", sm.promote("S004").contains("now a MENTOR"));
        Person promoted = dir.find("S004");
        check("promoted person is a Mentor and keeps the skills",
                promoted instanceof Mentor && promoted.getSkillLevel("Python") == 3);
        check("student without enough endorsements refused", sm.promote("S001").contains("Not ready"));
    }
}
