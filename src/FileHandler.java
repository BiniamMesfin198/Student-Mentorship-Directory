import java.io.File;
import java.io.PrintWriter; 
import java.util.Scanner;

/**
 * Saves everything to one text file and loads it back.
 * Writing uses PrintWriter (like System.out, but to a file) and reading uses
 * Scanner (like reading the keyboard, but from a file). Both need try/catch.
 */
public class FileHandler {

    /** @return true if the data was saved */
    public static boolean save(DirectoryManager dir, String fileName) {
        try {
            PrintWriter out = new PrintWriter(fileName);
            out.println("T#" + dir.getToday() + "#END");
            for (int i = 0; i < dir.getPersonCount(); i++) out.println(dir.getPerson(i).toFileLine() + "#END");
            for (int i = 0; i < dir.getRequestCount(); i++) out.println(dir.getRequest(i).toFileLine() + "#END");
            for (int i = 0; i < dir.getSessionCount(); i++) out.println(dir.getSession(i).toFileLine() + "#END");
            out.close();
            return true;
        } catch (Exception e) {
            System.out.println("Could not save: " + e.getMessage());
            return false;
        }
    }

    /** @return false if the file does not exist or could not be read */
    public static boolean load(DirectoryManager dir, String fileName) {
        File file = new File(fileName);
        if (!file.exists()) return false;
        try {
            Scanner in = new Scanner(file);
            dir.clearAll();
            while (in.hasNextLine()) {
                String line = in.nextLine().trim();
                if (line.length() == 0) continue;
                String[] p = line.split("#");       // the closing #END keeps empty fields from being lost
                if (p[0].equals("T")) {
                    dir.setToday(Integer.parseInt(p[1]));
                } else if (p[0].equals("S")) {
                    Student s = new Student(p[1], p[2], p[3], Integer.parseInt(p[4]));
                    s.setGoalSkill(p[5]);
                    s.setCompletedSessions(Integer.parseInt(p[6]));
                    s.skillsFromFile(p[7]);
                    dir.addPerson(s);
                } else if (p[0].equals("M")) {
                    Mentor m = new Mentor(p[1], p[2], p[3], p[4], Integer.parseInt(p[5]));
                    m.setActiveMentees(Integer.parseInt(p[6]));
                    m.setTotalRating(Integer.parseInt(p[7]));
                    m.setRatingCount(Integer.parseInt(p[8]));
                    m.setCompletedSessions(Integer.parseInt(p[9]));
                    m.skillsFromFile(p[10]);
                    dir.addPerson(m);
                } else if (p[0].equals("R")) {
                    dir.addRequest(new MentorshipRequest(Integer.parseInt(p[1]), p[2], p[3], p[4],
                            parseStatus(p[5]), Integer.parseInt(p[6])));
                } else if (p[0].equals("L")) {
                    dir.addSession(new Session(Integer.parseInt(p[1]), Integer.parseInt(p[2]), p[3], Integer.parseInt(p[4])));
                }
            }
            in.close();
            return true;
        } catch (Exception e) {
            System.out.println("Could not read the data file: " + e.getMessage());
            return false;
        }
    }

    /** Finds the enum constant whose name matches the text (uses the values() array of the enum). */
    private static RequestStatus parseStatus(String text) {
        RequestStatus[] all = RequestStatus.values();
        for (int i = 0; i < all.length; i++) {
            if (all[i].toString().equals(text)) return all[i];
        }
        return RequestStatus.EXPIRED;
    }
}
