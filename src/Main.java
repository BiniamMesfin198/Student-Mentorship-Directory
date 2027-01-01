import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Scanner;

public class Main {
    private static final String DATA_FILE = "directory_data.txt";
    private static final Scanner in = new Scanner(System.in);
    private static final DirectoryManager dir = new DirectoryManager();
    private static RequestManager requests;
    private static SessionManager sessions;
    private static MatchEngine engine;

    public static void main(String[] args) {
        String notice = AppSupport.loadOrSeed(dir, DATA_FILE);
        if (!notice.isEmpty()) System.out.println(notice);
        requests = new RequestManager(dir);
        sessions = new SessionManager(dir);
        engine = new MatchEngine(dir);

        System.out.println("=== SIT Student Skills & Mentorship Directory ===");
        boolean running = true;
        while (running) {
            int expired = requests.expireOldRequests();
            if (expired > 0) System.out.println("(" + expired + " unanswered request(s) expired automatically)");
            showMenu();
            int choice = readInt("Choose: ", 0, 20);
            System.out.println();
            switch (choice) {
                case 1: registerStudent(); break;
                case 2: registerMentor(); break;
                case 3: addSkill(); break;
                case 4: searchSkill(); break;
                case 5: viewProfile(); break;
                case 6: findMentors(); break;
                case 7: roadmap(); break;
                case 8: sendRequest(); break;
                case 9: mentorInbox(); break;
                case 10: closeMentorship(); break;
                case 11: logSession(); break;
                case 12: endorse(); break;
                case 13: promotion(); break;
                case 14: mentorHistory(); break;
                case 15: adminArea(); break;
                case 16: deleteProfile(); break;
                case 17: advanceTime(); break;
                case 18: switchMatcher(); break;
                case 19: runSelfTests(); break;
                case 20: save(); break;
                case 0: running = false; break;
            }
        }
        save();
        System.out.println("Goodbye!");
    }

    private static void showMenu() {
        System.out.println("\n[Date: " + dir.getToday() + (dir.getDayOffset() == 0
                ? "" : " (+" + dir.getDayOffset() + " test days)") + "]");
        System.out.println(" 1. Register student        11. Log session + rate");
        System.out.println(" 2. Register mentor         12. Endorse a skill");
        System.out.println(" 3. Add/update a skill      13. Promotion check (student -> mentor)");
        System.out.println(" 4. Search by skill         14. Mentor session history");
        System.out.println(" 5. View profile + badge    15. Admin area (login + export)");
        System.out.println(" 6. Find my best mentors    16. Delete profile");
        System.out.println(" 7. Learning roadmap        17. Skip ahead in time (test expiry)");
        System.out.println(" 8. Send mentorship request 18. Switch matching style");
        System.out.println(" 9. Mentor inbox (answer)   19. Run self-tests");
        System.out.println("10. Close a mentorship      20. Save now      0. Save & exit");
    }

    private static String ask(String prompt) {
        System.out.print(prompt);
        if (!in.hasNextLine()) {
            System.out.println();
            save();
            System.exit(0);
        }
        return in.nextLine().trim();
    }

    private static int readInt(String prompt, int min, int max) {
        while (true) {
            String text = ask(prompt);
            try {
                int n = Integer.parseInt(text);
                if (n >= min && n <= max) return n;
            } catch (NumberFormatException e) {  }
            System.out.println("Please enter a number from " + min + " to " + max + ".");
        }
    }

    private static Student askStudent() {
        Person p = dir.find(ask("Your student ID: "));
        if (p instanceof Student) return (Student) p;
        System.out.println("No student with that ID.");
        return null;
    }

    private static Mentor askMentor(String prompt) {
        Person p = dir.find(ask(prompt));
        if (p instanceof Mentor) return (Mentor) p;
        System.out.println("No mentor with that ID.");
        return null;
    }

    private static void registerStudent() {
        String id = ask("New ID (e.g. S010): ");
        String name = ask("Full name: ");
        String email = ask("Email (e.g. name@sit.edu): ");
        int exp = readInt("Experience level 1-5: ", 1, 5);
        Student s = new Student(id, name, email, exp);
        s.setGoalSkill(ask("Learning goal skill (e.g. Java OOP): "));
        String err = dir.register(s);
        System.out.println(err == null ? "Welcome, " + name + "!" : "Could not register: " + err);
    }

    private static void registerMentor() {
        String id = ask("New ID (e.g. M010): ");
        String name = ask("Full name: ");
        String email = ask("Email (e.g. name@sit.edu): ");
        String avail = ask("Availability (e.g. Weekends): ");
        int max = readInt("Max mentees at once (1-10): ", 1, 10);
        String err = dir.register(new Mentor(id, name, email, avail, max));
        System.out.println(err == null ? "Mentor registered. Add your skills with option 3." : "Could not register: " + err);
    }

    private static void addSkill() {
        Person p = dir.find(ask("Your ID: "));
        if (p == null) { System.out.println("ID not found."); return; }
        String skill = ask("Skill name: ");
        if (skill.isEmpty()) return;
        p.addOrUpdateSkill(skill, readInt("Level 1-5: ", 1, 5));
        System.out.println("Saved. Skills: " + p.skillsToText());
    }

    private static void searchSkill() {
        ArrayList<Person> found = dir.searchBySkill(ask("Skill or topic to search: "));
        if (found.isEmpty()) System.out.println("Nobody lists that skill yet.");
        for (Person p : found) System.out.println(p.describe());
    }

    private static void viewProfile() {
        Person p = dir.find(ask("ID: "));
        if (p == null) { System.out.println("ID not found."); return; }
        System.out.println(p.describe());
        if (p instanceof Mentor) {
            Mentor m = (Mentor) p;
            System.out.println("   Next badge goal: " + BadgeCalculator.nextGoal(m)
                    + " | Waiting list: " + requests.waitingCount(m.getId()));
        }
    }

    private static void findMentors() {
        Student s = askStudent();
        if (s == null) return;
        String goal = ask("Goal skill (blank keeps \"" + s.getGoalSkill() + "\"): ");
        if (!goal.isEmpty()) s.setGoalSkill(goal);
        System.out.print(AppSupport.rankingText(engine, s));
    }

    private static void roadmap() {
        Student s = askStudent();
        if (s == null) return;
        if (s.getGoalSkill().isEmpty()) { System.out.println("Set a goal first (option 6)."); return; }
        System.out.print(AppSupport.roadmapText(engine, s));
    }

    private static void sendRequest() {
        Student s = askStudent();
        if (s == null) return;
        String mentorId = ask("Mentor ID: ");
        String topic = ask("Topic (default: your goal \"" + s.getGoalSkill() + "\"): ");
        if (topic.isEmpty()) topic = s.getGoalSkill();
        System.out.println(requests.sendRequest(s.getId(), mentorId, topic));
    }

    private static void mentorInbox() {
        Mentor m = askMentor("Your mentor ID: ");
        if (m == null) return;
        boolean any = false;
        for (MentorshipRequest r : requests.forMentor(m.getId())) {
            System.out.println(r);
            any = true;
        }
        if (!any) { System.out.println("Inbox empty."); return; }
        String id = ask("Request number to answer (blank to skip): ");
        if (id.isEmpty()) return;
        try {
            int num = Integer.parseInt(id);
            String a;
            while (true) {
                a = ask("Accept? (y/n): ").toLowerCase();
                if (a.equals("y") || a.equals("n")) break;
                System.out.println("Please answer y (accept) or n (decline).");
            }
            System.out.println(requests.respond(m.getId(), num, a.equals("y")));
        } catch (NumberFormatException e) {
            System.out.println("Not a valid number.");
        }
    }

    private static void closeMentorship() {
        try {
            System.out.println(requests.closeMentorship(Integer.parseInt(ask("Request number: "))));
        } catch (NumberFormatException e) {
            System.out.println("Not a valid number.");
        }
    }

    private static void logSession() {
        try {
            int id = Integer.parseInt(ask("Request number of the mentorship: "));
            String topic = ask("Session topic: ");
            int rating = readInt("Rating for the mentor 1-5: ", 1, 5);
            System.out.println(sessions.logSession(id, topic, rating));
        } catch (NumberFormatException e) {
            System.out.println("Not a valid number.");
        }
    }

    private static void endorse() {
        String from = ask("Your ID: ");
        String to = ask("ID of the person you endorse: ");
        String skill = ask("Skill name: ");
        System.out.println(sessions.endorse(from, to, skill));
    }

    private static void promotion() {
        Student s = askStudent();
        if (s == null) return;
        System.out.println(sessions.promotionStatus(s));
        if (ask("Try to become a mentor now? (y/n): ").equalsIgnoreCase("y")) {
            System.out.println(sessions.promote(s.getId()));
        }
    }

    private static void mentorHistory() {
        Mentor m = askMentor("Your mentor ID: ");
        if (m == null) return;
        System.out.println(sessions.historyText(m.getId()));
    }

    private static void adminArea() {
        String id = ask("Admin ID (demo: A001): ");
        if (!(dir.find(id) instanceof Administrator)) {
            System.out.println("No administrator with that ID. Reports are for admins only.");
            return;
        }
        Administrator admin = (Administrator) dir.find(id);
        if (!admin.checkPassword(ask("Password: "))) {
            System.out.println("Wrong password. Access denied.");
            return;
        }
        System.out.println("Welcome, " + admin.getName() + "!");
        System.out.println(ReportGenerator.allReports(dir, requests));
        if (ask("Export all reports to a text file? (y/n): ").equalsIgnoreCase("y")) {
            try {
                Path out = ReportGenerator.exportToFile(dir, requests, "sit_reports");
                System.out.println("Exported to " + out.toAbsolutePath() + ".");
            } catch (Exception e) {
                System.out.println("Export failed: " + e.getMessage());
            }
        }
    }

    private static void deleteProfile() {
        String adminId = ask("Admin ID (needed to delete): ");
        Person a = dir.find(adminId);
        if (!(a instanceof Administrator) || !((Administrator) a).checkPassword(ask("Password: "))) {
            System.out.println("Access denied.");
            return;
        }
        String id = ask("ID to delete: ");
        if (dir.isLastAdmin(id)) {
            System.out.println("The last administrator cannot be deleted.");
            return;
        }
        if (!ask("Really delete " + id + "? (y/n): ").equalsIgnoreCase("y")) return;
        if (dir.deletePerson(id)) {
            String promo = requests.cleanupFor(id);
            System.out.println("Profile deleted." + (promo.isEmpty() ? "" : "\n" + promo));
        } else {
            System.out.println("ID not found.");
        }
    }

    private static void advanceTime() {
        int days = readInt("Skip how many days (1-60)? ", 1, 60);
        dir.advanceDays(days);
        System.out.println("It is now " + dir.getToday() + " (+" + dir.getDayOffset() + " test days).");
    }

    private static void switchMatcher() {
        System.out.println("1. Balanced (skill 40, level gap 20, free capacity 20, rating 20)");
        System.out.println("2. Skill-first (skill 60, level gap 20, free capacity 10, rating 10)");
        System.out.println("3. Free-mentor-first (skill 30, level gap 15, free capacity 40, rating 15)");
        int c = readInt("Choose: ", 1, 3);
        if (c == 1) engine.setMatcher(new WeightedMatcher("Balanced", 40, 20, 20, 20));
        else if (c == 2) engine.setMatcher(new WeightedMatcher("Skill-first", 60, 20, 10, 10));
        else engine.setMatcher(new WeightedMatcher("Free-mentor-first", 30, 15, 40, 15));
        System.out.println("Now using: " + engine.getMatcher().getLabel());
    }

    private static void runSelfTests() {
        System.out.println(TestRunner.runAll());
    }

    private static void save() {
        try {
            FileHandler.save(dir, DATA_FILE);
            System.out.println("Data saved to " + DATA_FILE + " (backup: " + DATA_FILE + ".bak).");
        } catch (FileHandler.PersistenceException e) {
            System.out.println("Could not save: " + e.getMessage());
        }
    }
}
