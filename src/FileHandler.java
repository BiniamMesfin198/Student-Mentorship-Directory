import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

public class FileHandler {

    public static class PersistenceException extends Exception {
        private static final long serialVersionUID = 1L;

        public PersistenceException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    public static String enc(String raw) {
        return Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    public static String dec(String field) {
        try {
            return new String(Base64.getDecoder().decode(field), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return field;
        }
    }

    public static void save(DirectoryManager dir, String fileName) throws PersistenceException {
        Path target = Paths.get(fileName);
        Path tmp = Paths.get(fileName + ".tmp");
        try {
            StringBuilder sb = new StringBuilder();
            sb.append("V2|").append(dir.getDayOffset()).append('\n');
            for (Person p : dir.getAllPeople()) sb.append(p.toFileLine()).append('\n');
            for (MentorshipRequest r : dir.getRequests()) sb.append(r.toFileLine()).append('\n');
            for (Session s : dir.getSessions()) sb.append(s.toFileLine()).append('\n');
            Files.write(tmp, sb.toString().getBytes(StandardCharsets.UTF_8));
            if (Files.exists(target)) {
                Files.copy(target, Paths.get(fileName + ".bak"), StandardCopyOption.REPLACE_EXISTING);
            }
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new PersistenceException("Could not save to " + fileName, e);
        }
    }

    public static boolean load(DirectoryManager dir, String fileName) throws PersistenceException {
        Path f = Paths.get(fileName);
        if (!Files.exists(f)) return false;
        dir.clearAll();
        try (BufferedReader in = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
            String line;
            boolean v2 = false;
            boolean firstLine = true;
            while ((line = in.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] p = line.split("\\|", -1);
                if (firstLine) {
                    firstLine = false;
                    if (p[0].equals("V2")) {
                        v2 = true;
                        dir.setDayOffset(Integer.parseInt(p[1]));
                        continue;
                    }
                }
                if (p[0].equals("T")) {
                    dir.setDayOffset((int) ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(p[1])));
                    continue;
                }
                switch (p[0]) {
                    case "S": {
                        Student s = new Student(p[1], v2 ? dec(p[2]) : p[2], p[3], Integer.parseInt(p[4]));
                        s.setGoalSkill(v2 ? dec(p[5]) : p[5]);
                        s.setCompletedSessions(Integer.parseInt(p[6]));
                        s.skillsFromFile(p[7], v2);
                        add(dir, s);
                        break;
                    }
                    case "M": {
                        Mentor m = new Mentor(p[1], v2 ? dec(p[2]) : p[2], p[3], v2 ? dec(p[4]) : p[4],
                                Integer.parseInt(p[5]));
                        m.setActiveMentees(Integer.parseInt(p[6]));
                        m.setTotalRating(Integer.parseInt(p[7]));
                        m.setRatingCount(Integer.parseInt(p[8]));
                        m.setCompletedSessions(Integer.parseInt(p[9]));
                        m.skillsFromFile(p[10], v2);
                        add(dir, m);
                        break;
                    }
                    case "A": {
                        Administrator a = Administrator.fromFile(p[1], v2 ? dec(p[2]) : p[2], p[3], p[4]);
                        add(dir, a);
                        break;
                    }
                    case "R":
                        dir.addRequest(new MentorshipRequest(Integer.parseInt(p[1]), p[2], p[3],
                                v2 ? dec(p[4]) : p[4], RequestStatus.valueOf(p[5]), LocalDate.parse(p[6])));
                        break;
                    case "L":
                        dir.addSession(new Session(Integer.parseInt(p[1]), LocalDate.parse(p[2]),
                                v2 ? dec(p[3]) : p[3], Integer.parseInt(p[4])));
                        break;
                    default:
                        break;
                }
            }
            return true;
        } catch (IOException e) {
            throw new PersistenceException("Could not read " + fileName, e);
        } catch (RuntimeException e) {
            String kept = quarantine(f);
            String extra = kept.isEmpty() ? "" : "; the original file was kept as " + kept;
            throw new PersistenceException("Corrupted data in " + fileName + " (" + e.getMessage() + ")" + extra, e);
        }
    }

    private static void add(DirectoryManager dir, Person p) {
        String error = dir.addPerson(p);
        if (error != null) throw new IllegalStateException("record " + p.getId() + ": " + error);
    }

    private static String quarantine(Path f) {
        String kept = f.toString() + ".corrupt-" + System.currentTimeMillis();
        try {
            Files.move(f, Paths.get(kept), StandardCopyOption.REPLACE_EXISTING);
            return kept;
        } catch (IOException e) {
            return "";
        }
    }
}
