import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class ReportGenerator {

    private static Map<String, Long> demandCounts(DirectoryManager dir) {
        return dir.getRequests().stream()
                .collect(Collectors.groupingBy(r -> r.getTopic().toLowerCase(),
                        LinkedHashMap::new, Collectors.counting()));
    }

    private static ArrayList<Map.Entry<String, Long>> sortedDemand(DirectoryManager dir) {
        return demandCounts(dir).entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public static String mostRequested(DirectoryManager dir) {
        StringBuilder sb = new StringBuilder("--- Most requested skills ---\n");
        ArrayList<Map.Entry<String, Long>> list = sortedDemand(dir);
        if (list.isEmpty()) return sb.append("No requests yet.\n").toString();
        for (Map.Entry<String, Long> e : list) {
            sb.append(String.format("%-20s %d request(s)%n", e.getKey(), e.getValue()));
        }
        return sb.toString();
    }

    public static String demandVsSupply(DirectoryManager dir) {
        StringBuilder sb = new StringBuilder("--- Skill demand vs mentor supply ---\n");
        sb.append(String.format("%-20s %-8s %-8s %s%n", "Skill", "Demand", "Mentors", "Status"));
        for (Map.Entry<String, Long> e : sortedDemand(dir)) {
            int supply = 0;
            for (Mentor m : dir.getMentors()) if (m.getSkillLevel(e.getKey()) > 0) supply++;
            String status = supply == 0 ? "NO MENTORS - recruit!"
                    : (e.getValue() > supply * 2 ? "Short of mentors" : "OK");
            sb.append(String.format("%-20s %-8d %-8d %s%n", e.getKey(), e.getValue(), supply, status));
        }
        return sb.toString();
    }

    public static String activitySummary(DirectoryManager dir, RequestManager rm) {
        Map<RequestStatus, Long> counts = dir.getRequests().stream()
                .collect(Collectors.groupingBy(MentorshipRequest::getStatus, Collectors.counting()));
        long active = counts.getOrDefault(RequestStatus.ACCEPTED, 0L);
        long pending = counts.getOrDefault(RequestStatus.PENDING, 0L);
        long waiting = counts.getOrDefault(RequestStatus.WAITLISTED, 0L);
        long completed = counts.getOrDefault(RequestStatus.COMPLETED, 0L);
        long expired = counts.getOrDefault(RequestStatus.EXPIRED, 0L);
        long declined = counts.getOrDefault(RequestStatus.DECLINED, 0L);
        return "--- Activity ---\nStudents: " + dir.getStudents().size() + " | Mentors: " + dir.getMentors().size()
                + " | Admins: " + dir.getAdministrators().size()
                + "\nActive mentorships: " + active + " | Pending: " + pending + " | Waiting list: " + waiting
                + "\nCompleted: " + completed + " | Declined: " + declined + " | Expired: " + expired
                + "\nSessions logged: " + dir.getSessions().size() + "\n";
    }

    public static String leaderboard(DirectoryManager dir) {
        StringBuilder sb = new StringBuilder("--- Mentor leaderboard ---\n");
        ArrayList<Mentor> list = dir.getMentors().stream()
                .sorted(Comparator.comparingDouble(
                        (Mentor m) -> m.getAverageRating() * m.getCompletedSessions()).reversed())
                .collect(Collectors.toCollection(ArrayList::new));
        int rank = 1;
        for (Mentor m : list) {
            sb.append(String.format("%d. %-12s badge: %-9s sessions: %d  avg: %.1f%n", rank++, m.getName(),
                    m.getBadge(), m.getCompletedSessions(), m.getAverageRating()));
        }
        return sb.toString();
    }

    public static String allReports(DirectoryManager dir, RequestManager rm) {
        return activitySummary(dir, rm) + "\n" + mostRequested(dir) + "\n"
                + demandVsSupply(dir) + "\n" + leaderboard(dir);
    }

    public static Path exportToFile(DirectoryManager dir, RequestManager rm, String baseName) throws IOException {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
        Path out = Paths.get(baseName + "_report_" + LocalDateTime.now().format(fmt) + ".txt");
        String content = "SIT Student Skills & Mentorship Directory - reports\n"
                + "Exported: " + LocalDateTime.now().withNano(0) + "\n\n"
                + allReports(dir, rm);
        Files.writeString(out, content, StandardCharsets.UTF_8);
        return out;
    }
}
