/**
 * Admin reports: demand, supply, activity and the mentor leaderboard.
 * Every method prints its report directly.
 */
public class ReportGenerator {

    public static void printActivity(DirectoryManager dir) {
        int accepted = 0, pending = 0, waiting = 0, completed = 0, expired = 0, declined = 0;
        for (int i = 0; i < dir.getRequestCount(); i++) {
            switch (dir.getRequest(i).getStatus()) {
                case ACCEPTED: accepted++; break;
                case PENDING: pending++; break;
                case WAITLISTED: waiting++; break;
                case COMPLETED: completed++; break;
                case EXPIRED: expired++; break;
                case DECLINED: declined++; break;
            }
        }
        System.out.println("--- Activity ---");
        System.out.println("Students: " + dir.getStudents().length + " | Mentors: " + dir.getMentors().length);
        System.out.println("Active mentorships: " + accepted + " | Pending: " + pending + " | Waiting list: " + waiting);
        System.out.println("Completed: " + completed + " | Declined: " + declined + " | Expired: " + expired);
        System.out.println("Sessions logged: " + dir.getSessionCount());
    }

    /** Counts requests per topic. Returns the topic names; counts go into the array passed in. */
    private static String[] countTopics(DirectoryManager dir, int[] counts) {
        String[] topics = new String[dir.getRequestCount()];
        int used = 0;
        for (int i = 0; i < dir.getRequestCount(); i++) {
            String topic = dir.getRequest(i).getTopic();
            int found = -1;
            for (int j = 0; j < used; j++) {
                if (topics[j].equalsIgnoreCase(topic)) found = j;
            }
            if (found >= 0) {
                counts[found]++;
            } else {
                topics[used] = topic;
                counts[used] = 1;
                used++;
            }
        }
        // selection sort, most requested first (both arrays move together)
        for (int i = 0; i < used - 1; i++) {
            int best = i;
            for (int j = i + 1; j < used; j++) {
                if (counts[j] > counts[best]) best = j;
            }
            int tempCount = counts[i];
            counts[i] = counts[best];
            counts[best] = tempCount;
            String tempTopic = topics[i];
            topics[i] = topics[best];
            topics[best] = tempTopic;
        }
        String[] result = new String[used];
        for (int i = 0; i < used; i++) result[i] = topics[i];
        return result;
    }

    public static void printMostRequested(DirectoryManager dir) {
        System.out.println("--- Most requested skills ---");
        int[] counts = new int[dir.getRequestCount()];
        String[] topics = countTopics(dir, counts);
        if (topics.length == 0) System.out.println("No requests yet.");
        for (int i = 0; i < topics.length; i++) {
            System.out.printf("%-20s %d request(s)%n", topics[i], counts[i]);
        }
    }

    public static void printDemandVsSupply(DirectoryManager dir) {
        System.out.println("--- Skill demand vs mentor supply ---");
        System.out.printf("%-20s %-8s %-8s %s%n", "Skill", "Demand", "Mentors", "Status");
        int[] counts = new int[dir.getRequestCount()];
        String[] topics = countTopics(dir, counts);
        for (int i = 0; i < topics.length; i++) {
            int supply = 0;
            for (Mentor m : dir.getMentors()) {
                if (m.getSkillLevel(topics[i]) > 0) supply++;
            }
            String status = "OK";
            if (supply == 0) status = "NO MENTORS - recruit!";
            else if (counts[i] > supply * 2) status = "Short of mentors";
            System.out.printf("%-20s %-8d %-8d %s%n", topics[i], counts[i], supply, status);
        }
    }

    public static void printLeaderboard(DirectoryManager dir) {
        Mentor[] list = dir.getMentors();
        // selection sort by (average rating x sessions), highest first
        for (int i = 0; i < list.length - 1; i++) {
            int best = i;
            for (int j = i + 1; j < list.length; j++) {
                if (strength(list[j]) > strength(list[best])) best = j;
            }
            Mentor temp = list[i];
            list[i] = list[best];
            list[best] = temp;
        }
        System.out.println("--- Mentor leaderboard ---");
        for (int i = 0; i < list.length; i++) {
            System.out.printf("%d. %-12s badge: %-9s sessions: %d  avg: %.1f%n", i + 1, list[i].getName(),
                    list[i].getBadge(), list[i].getCompletedSessions(), list[i].getAverageRating());
        }
    }

    private static double strength(Mentor m) {
        return m.getAverageRating() * m.getCompletedSessions();
    }
}
