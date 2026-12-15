import java.util.Scanner;
 
/**
 * Menu-driven console application: Student Skills and Mentorship Directory.
 * Run with "java Main" to continue where you stopped, or "java Main reset"
 * to start again from the demo data.
 **/
public class Main {
    private static final String DATA_FILE = "directory_data.txt";
    private static Scanner scan = new Scanner(System.in);
    private static DirectoryManager dir = new DirectoryManager();
    private static RequestManager requests = new RequestManager(dir);
    private static SessionManager sessions = new SessionManager(dir);
    private static MatchEngine engine = new MatchEngine(dir);

    public static void main(String[] args) {
        boolean reset = args.length > 0 && args[0].equalsIgnoreCase("reset");
        if (reset || !FileHandler.load(dir, DATA_FILE)) {
            dir.clearAll();
            SeedData.load(dir);
            System.out.println("(Demo data loaded. Try student S001 or mentor M001.)");
        }

        System.out.println("=== SIT Student Skills & Mentorship Directory ===");
        boolean running = true;
        while (running) {
            int expired = requests.expireOldRequests();
            if (expired > 0) System.out.println("(" + expired + " unanswered request(s) expired automatically)");
            showMenu();
            int choice = readInt("Choose: ", 0, 18);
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
                case 14: adminReports(); break;
                case 15: deleteProfile(); break;
                case 16: advanceTime(); break;
                case 17: switchMatcher(); break;
                case 18: save(); break;
                case 0: running = false; break;
            }
        }
        save();
        System.out.println("Goodbye!");
    }

    private static void showMenu() {
        System.out.println("\n[Day " + dir.getToday() + "]");
        System.out.println(" 1. Register student        10. Close a mentorship");
        System.out.println(" 2. Register mentor         11. Log session + rate");
        System.out.println(" 3. Add/update a skill      12. Endorse a skill");
        System.out.println(" 4. Search by skill         13. Promotion check (student -> mentor)");
        System.out.println(" 5. View profile + badge    14. Admin reports");
        System.out.println(" 6. Find my best mentors    15. Delete profile");
        System.out.println(" 7. Learning roadmap        16. Skip ahead in time (test expiry)");
        System.out.println(" 8. Send mentorship request 17. Switch matching style");
        System.out.println(" 9. Mentor inbox (answer)   18. Save now      0. Save & exit");
    }

    // ---------- input helpers ----------
    private static String ask(String prompt) {
        System.out.print(prompt);
        return scan.nextLine().trim();
    }

    /** True if the text is made only of digits (so Integer.parseInt will not fail). */
    private static boolean isNumber(String text) {
        if (text.length() == 0 || text.length() > 9) return false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c < '0' || c > '9') return false;
        }
        return true;
    }

    private static int readInt(String prompt, int min, int max) {
        while (true) {
            String text = ask(prompt);
            if (isNumber(text)) {
                int n = Integer.parseInt(text);
                if (n >= min && n <= max) return n;
            }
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

    // ---------- features ----------
    private static void registerStudent() {
        String id = ask("New ID (e.g. S010): ");
        String name = ask("Full name: ");
        String email = ask("Email: ");
        int experience = readInt("Experience level 1-5: ", 1, 5);
        Student s = new Student(id, name, email, experience);
        s.setGoalSkill(ask("Learning goal skill (e.g. Java OOP): "));
        String error = dir.addPerson(s);
        if (error == null) System.out.println("Welcome, " + s.getName() + "!");
        else System.out.println("Could not register: " + error);
    }

    private static void registerMentor() {
        String id = ask("New ID (e.g. M010): ");
        String name = ask("Full name: ");
        String email = ask("Email: ");
        String availability = ask("Availability (e.g. Weekends): ");
        int max = readInt("Max mentees at once (1-10): ", 1, 10);
        String error = dir.addPerson(new Mentor(id, name, email, availability, max));
        if (error == null) System.out.println("Mentor registered. Add your skills with option 3.");
        else System.out.println("Could not register: " + error);
    }

    private static void addSkill() {
        Person p = dir.find(ask("Your ID: "));
        if (p == null) {
            System.out.println("ID not found.");
            return;
        }
        String skill = Skill.clean(ask("Skill name: "));
        if (skill.length() == 0) return;
        p.addOrUpdateSkill(skill, readInt("Level 1-5: ", 1, 5));
        System.out.println("Saved. Skills: " + p.skillsToText());
    }

    private static void searchSkill() {
        Person[] found = dir.searchBySkill(ask("Skill or topic to search: "));
        if (found.length == 0) System.out.println("Nobody lists that skill yet.");
        for (Person p : found) System.out.println(p.describe());
    }

    private static void viewProfile() {
        Person p = dir.find(ask("ID: "));
        if (p == null) {
            System.out.println("ID not found.");
            return;
        }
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
        if (s.getGoalSkill().length() == 0) s.setGoalSkill(ask("You have no goal yet. Goal skill: "));
        Mentor[] ranked = engine.rankMentors(s);
        System.out.println("Matching style: " + engine.getMatcher().getLabel() + " | Goal: " + s.getGoalSkill());
        if (ranked.length == 0) System.out.println("No mentor has this skill yet. The admins will see your demand!");
        for (int i = 0; i < ranked.length; i++) {
            Mentor m = ranked[i];
            System.out.printf("%d. %s (%s) - MATCH %.1f%%  [%s]%n   %s%n", i + 1, m.getName(), m.getId(),
                    engine.getMatcher().score(s, m), m.getBadge(), engine.getMatcher().explain(s, m));
        }
    }

    private static void roadmap() {
        Student s = askStudent();
        if (s == null) return;
        if (s.getGoalSkill().length() == 0) {
            System.out.println("Set a goal first (option 6).");
            return;
        }
        System.out.println("Roadmap to: " + s.getGoalSkill());
        engine.printRoadmap(s);
    }

    private static void sendRequest() {
        Student s = askStudent();
        if (s == null) return;
        String mentorId = ask("Mentor ID: ");
        String topic = ask("Topic (default: your goal \"" + s.getGoalSkill() + "\"): ");
        if (topic.length() == 0) topic = s.getGoalSkill();
        System.out.println(requests.sendRequest(s.getId(), mentorId, topic));
    }

    private static void mentorInbox() {
        Mentor m = askMentor("Your mentor ID: ");
        if (m == null) return;
        MentorshipRequest[] inbox = requests.forMentor(m.getId());
        if (inbox.length == 0) {
            System.out.println("Inbox empty.");
            return;
        }
        for (MentorshipRequest r : inbox) System.out.println(r);
        String text = ask("Request number to answer (blank to skip): ");
        if (text.length() == 0) return;
        if (!isNumber(text)) {
            System.out.println("Not a valid number.");
            return;
        }
        String answer = ask("Accept? (y/n): ");
        System.out.println(requests.respond(m.getId(), Integer.parseInt(text), answer.equalsIgnoreCase("y")));
    }

    private static void closeMentorship() {
        String text = ask("Request number: ");
        if (!isNumber(text)) {
            System.out.println("Not a valid number.");
            return;
        }
        System.out.println(requests.closeMentorship(Integer.parseInt(text)));
    }

    private static void logSession() {
        String text = ask("Request number of the mentorship: ");
        if (!isNumber(text)) {
            System.out.println("Not a valid number.");
            return;
        }
        String topic = ask("Session topic: ");
        int rating = readInt("Rating for the mentor 1-5: ", 1, 5);
        System.out.println(sessions.logSession(Integer.parseInt(text), topic, rating));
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

    private static void adminReports() {
        ReportGenerator.printActivity(dir);
        System.out.println();
        ReportGenerator.printMostRequested(dir);
        System.out.println();
        ReportGenerator.printDemandVsSupply(dir);
        System.out.println();
        ReportGenerator.printLeaderboard(dir);
    }

    private static void deleteProfile() {
        String id = ask("ID to delete: ");
        if (!ask("Really delete " + id + "? (y/n): ").equalsIgnoreCase("y")) return;
        if (dir.deletePerson(id)) {
            requests.cleanupFor(id);
            System.out.println("Profile deleted.");
        } else {
            System.out.println("ID not found.");
        }
    }

    private static void advanceTime() {
        int days = readInt("Skip how many days (1-60)? ", 1, 60);
        dir.advanceDays(days);
        System.out.println("It is now day " + dir.getToday() + ".");
    }

    private static void switchMatcher() {
        System.out.println("1. Balanced (skill 40, level gap 20, free capacity 20, rating 20)");
        System.out.println("2. Skill-first (skill 60, level gap 20, free capacity 10, rating 10)");
        System.out.println("3. Free-mentor-first (skill 30, level gap 15, free capacity 40, rating 15)");
        int choice = readInt("Choose: ", 1, 3);
        if (choice == 1) engine.setMatcher(new WeightedMatcher("Balanced", 40, 20, 20, 20));
        else if (choice == 2) engine.setMatcher(new WeightedMatcher("Skill-first", 60, 20, 10, 10));
        else engine.setMatcher(new WeightedMatcher("Free-mentor-first", 30, 15, 40, 15));
        System.out.println("Now using: " + engine.getMatcher().getLabel());
    }

    private static void save() {
        if (FileHandler.save(dir, DATA_FILE)) System.out.println("Data saved to " + DATA_FILE + ".");
    }
}
