import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class GuiLauncher {
    private static final String DATA_FILE = "directory_data.txt";
    private static final DirectoryManager dir = new DirectoryManager();
    private static RequestManager requests;
    private static SessionManager sessions;
    private static MatchEngine engine;

    private static final Color HEADER_BG = new Color(0x08313A);
    private static final Color HEADER_ACCENT = new Color(0xE25523);
    private static final Color HEADER_TEXT = new Color(0xFFFFFF);
    private static final Color HEADER_SUBTEXT = new Color(0xB9CFD4);
    private static final Color SIDE_BG = new Color(0xF4F6F7);
    private static final Color STRIPE = new Color(0xEDF3F5);
    private static final Color SECTION_TEXT = new Color(0x114C57);

    private static JFrame frame;
    private static DefaultTableModel model;
    private static JTextArea log;

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
        }
        requests = new RequestManager(dir);
        sessions = new SessionManager(dir);
        engine = new MatchEngine(dir);
        loadData();
        String snapshot = null;
        for (int i = 0; i < args.length - 1; i++) {
            if ("--snapshot".equals(args[i])) snapshot = args[i + 1];
        }
        final String snap = snapshot;
        SwingUtilities.invokeLater(() -> buildUi(snap));
    }

    private static void loadData() {
        String notice = AppSupport.loadOrSeed(dir, DATA_FILE);
        if (!notice.isEmpty()) note(notice);
        requests.rebuildWaitlists();
        requests.expireOldRequests();
    }

    private static void buildUi(String snapshotPath) {
        frame = new JFrame("SIT Student Skills & Mentorship Directory (GUI)");
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent e) { saveAndExit(); }
        });
        frame.setSize(1050, 660);
        frame.setLocationRelativeTo(null);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(HEADER_BG);
        header.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        JLabel title = new JLabel("SIT Student Skills & Mentorship Directory");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 19f));
        title.setForeground(HEADER_TEXT);
        JLabel subtitle = new JLabel("Students, mentors and admins in one place");
        subtitle.setFont(subtitle.getFont().deriveFont(Font.PLAIN, 12f));
        subtitle.setForeground(HEADER_SUBTEXT);
        JPanel headerText = new JPanel();
        headerText.setOpaque(false);
        headerText.setLayout(new BoxLayout(headerText, BoxLayout.Y_AXIS));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        headerText.add(title);
        headerText.add(subtitle);
        header.add(headerText, BorderLayout.CENTER);
        JPanel accent = new JPanel();
        accent.setBackground(HEADER_ACCENT);
        accent.setPreferredSize(new Dimension(0, 4));
        header.add(accent, BorderLayout.SOUTH);

        String[] columns = {"ID", "Name", "Role", "Goal / Availability", "Key info", "Email"};
        model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable table = new JTable(model);
        table.setRowHeight(24);
        table.setShowGrid(true);
        table.setGridColor(new Color(0xDCE4E7));
        table.getTableHeader().setReorderingAllowed(false);
        table.setDefaultRenderer(Object.class, new ZebraRenderer());
        refreshTable();

        log = new JTextArea();
        log.setEditable(false);
        log.setLineWrap(true);
        log.setWrapStyleWord(true);
        JScrollPane logScroll = new JScrollPane(log);
        logScroll.setPreferredSize(new Dimension(1000, 150));
        logScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Activity log",
                TitledBorder.LEFT, TitledBorder.TOP));

        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(SIDE_BG);
        side.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        side.setPreferredSize(new Dimension(215, 620));
        side.add(section("DIRECTORY"));
        side.add(button("Refresh table", GuiLauncher::refreshTable));
        side.add(button("Register student", GuiLauncher::registerStudent));
        side.add(button("Register mentor", GuiLauncher::registerMentor));
        side.add(button("Add / update skill", GuiLauncher::addSkill));
        side.add(button("Search by skill", GuiLauncher::searchSkill));
        side.add(section("MATCHING"));
        side.add(button("Set learning goal", GuiLauncher::setGoal));
        side.add(button("Find my best mentors", GuiLauncher::findMentors));
        side.add(button("Learning roadmap", GuiLauncher::roadmap));
        side.add(section("MENTORSHIP"));
        side.add(button("Send mentorship request", GuiLauncher::sendRequest));
        side.add(button("Mentor inbox (answer)", GuiLauncher::mentorInbox));
        side.add(button("Close a mentorship", GuiLauncher::closeMentorship));
        side.add(section("GROWTH"));
        side.add(button("Log session + rate", GuiLauncher::logSession));
        side.add(button("My session history", GuiLauncher::mentorHistory));
        side.add(button("Endorse a skill", GuiLauncher::endorse));
        side.add(button("Promotion check", GuiLauncher::promotion));
        side.add(section("ADMIN & DATA"));
        side.add(button("Admin reports (login)", GuiLauncher::adminReports));
        side.add(button("Save now", GuiLauncher::saveNow));
        side.add(button("Save & exit", GuiLauncher::saveAndExit));
        side.add(Box.createVerticalGlue());

        JScrollPane sideScroll = new JScrollPane(side);
        sideScroll.setBorder(null);
        sideScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sideScroll.getVerticalScrollBar().setUnitIncrement(16);

        frame.add(header, BorderLayout.NORTH);
        frame.add(sideScroll, BorderLayout.WEST);
        frame.add(new JScrollPane(table), BorderLayout.CENTER);
        frame.add(logScroll, BorderLayout.SOUTH);
        frame.setVisible(true);
        note("Loaded " + dir.getAllPeople().size() + " people. Today: " + dir.getToday());
        if (snapshotPath != null) snapshot(snapshotPath);
    }

    private static class ZebraRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                boolean foc, int row, int col) {
            Component c = super.getTableCellRendererComponent(t, v, sel, foc, row, col);
            if (!sel) c.setBackground(row % 2 == 0 ? Color.WHITE : STRIPE);
            return c;
        }
    }

    private static JLabel section(String text) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 11f));
        l.setForeground(SECTION_TEXT);
        l.setBorder(BorderFactory.createEmptyBorder(12, 2, 4, 2));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private static JButton button(String text, Runnable action) {
        JButton b = new JButton(text);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        b.addActionListener(e -> {
            try {
                action.run();
            } catch (DialogCancelledException c) {
                note("Cancelled.");
            } catch (Exception ex) {
                error("Problem: " + ex.getMessage());
            }
        });
        return b;
    }

    private static void snapshot(String path) {
        try {
            frame.repaint();
            Thread.sleep(300);
            BufferedImage img = (BufferedImage) frame.getContentPane().createImage(
                    frame.getContentPane().getWidth(), frame.getContentPane().getHeight());
            frame.getContentPane().paintAll(img.getGraphics());
            ImageIO.write(img, "png", new File(path));
            System.out.println("Snapshot saved to " + path);
        } catch (Exception e) {
            System.out.println("Snapshot failed: " + e.getMessage());
        }
    }

    private static void saveAndExit() {
        saveNow();
        System.exit(0);
    }

    private static String ask(String message) {
        String v = JOptionPane.showInputDialog(frame, message);
        return v == null ? "" : v.trim();
    }

    private static int askInt(String message, int min, int max) {
        while (true) {
            String v = JOptionPane.showInputDialog(frame, message + " (" + min + "-" + max + "):");
            if (v == null) {
                throw new DialogCancelledException();
            }
            try {
                int n = Integer.parseInt(v.trim());
                if (n >= min && n <= max) return n;
            } catch (NumberFormatException e) {  }
            error("Please enter a number from " + min + " to " + max + ".");
        }
    }

    private static class DialogCancelledException extends RuntimeException { }

    private static void say(String message) {
        JOptionPane.showMessageDialog(frame, message);
    }

    private static void error(String message) {
        JOptionPane.showMessageDialog(frame, message, "Problem", JOptionPane.ERROR_MESSAGE);
    }

    private static void note(String text) {
        if (log == null) {
            System.out.println(text);
            return;
        }
        log.append(text + "\n");
        log.setCaretPosition(log.getDocument().getLength());
    }

    private static String askOrCancel(String message) {
        String v = JOptionPane.showInputDialog(frame, message);
        if (v == null) throw new DialogCancelledException();
        return v.trim();
    }

    private static Student askStudent() {
        Person p = dir.find(askOrCancel("Your student ID:"));
        if (p instanceof Student) return (Student) p;
        error("No student with that ID.");
        return null;
    }

    private static Mentor askMentor() {
        Person p = dir.find(askOrCancel("Your mentor ID:"));
        if (p instanceof Mentor) return (Mentor) p;
        error("No mentor with that ID.");
        return null;
    }

    private static void refreshTable() {
        requests.expireOldRequests();
        model.setRowCount(0);
        for (Person p : dir.getAllPeople()) {
            model.addRow(new String[]{p.getId(), p.getName(), p.getRole(),
                    p.goalOrAvailability(), p.summary(), p.getEmail()});
        }
    }

    private static void registerStudent() {
        Student s = new Student(ask("New ID (e.g. S010):"), ask("Full name:"),
                ask("Email (e.g. name@sit.edu):"), askInt("Experience level", 1, 5));
        s.setGoalSkill(ask("Learning goal skill (e.g. Java OOP):"));
        String err = dir.register(s);
        if (err == null) {
            say("Welcome, " + s.getName() + "!");
            refreshTable();
        } else {
            error("Could not register: " + err);
        }
    }

    private static void registerMentor() {
        Mentor m = new Mentor(ask("New ID (e.g. M010):"), ask("Full name:"),
                ask("Email (e.g. name@sit.edu):"), ask("Availability (e.g. Weekends):"),
                askInt("Max mentees at once", 1, 10));
        String err = dir.register(m);
        if (err == null) {
            say("Mentor registered. Use 'Add / update skill' to list expertise.");
            refreshTable();
        } else {
            error("Could not register: " + err);
        }
    }

    private static void addSkill() {
        Person p = dir.find(ask("Your ID:"));
        if (p == null) { error("ID not found."); return; }
        String skill = ask("Skill name:");
        if (skill.isEmpty()) return;
        p.addOrUpdateSkill(skill, askInt("Level", 1, 5));
        say("Saved. Skills: " + p.skillsToText());
        refreshTable();
    }

    private static void searchSkill() {
        ArrayList<Person> found = dir.searchBySkill(ask("Skill or topic to search:"));
        if (found.isEmpty()) { say("Nobody lists that skill yet."); return; }
        StringBuilder sb = new StringBuilder(found.size() + " person(s) found:\n\n");
        for (Person p : found) sb.append(p.describe()).append("\n\n");
        note(sb.toString());
    }

    private static void setGoal() {
        Student s = askStudent();
        if (s == null) return;
        String goal = askOrCancel("New goal skill:");
        if (goal.isEmpty()) return;
        s.setGoalSkill(goal);
        note("Goal of " + s.getName() + " is now " + s.getGoalSkill() + ".");
        refreshTable();
    }

    private static void findMentors() {
        Student s = askStudent();
        if (s == null) return;
        if (s.getGoalSkill().isEmpty()) s.setGoalSkill(ask("You have no goal yet. Goal skill:"));
        note(AppSupport.rankingText(engine, s));
    }

    private static void roadmap() {
        Student s = askStudent();
        if (s == null) return;
        if (s.getGoalSkill().isEmpty()) { error("Set a goal with 'Set learning goal' first."); return; }
        note(AppSupport.roadmapText(engine, s));
    }

    private static void sendRequest() {
        Student s = askStudent();
        if (s == null) return;
        String mentorId = askOrCancel("Mentor ID:");
        String topic = askOrCancel("Topic (blank = your goal \"" + s.getGoalSkill() + "\"):");
        if (topic.isEmpty()) topic = s.getGoalSkill();
        String result = requests.sendRequest(s.getId(), mentorId, topic);
        say(result);
        refreshTable();
    }

    private static void mentorInbox() {
        Mentor m = askMentor();
        if (m == null) return;
        StringBuilder sb = new StringBuilder();
        for (MentorshipRequest r : requests.forMentor(m.getId())) sb.append(r).append('\n');
        if (sb.length() == 0) { say("Inbox empty."); return; }
        note("Inbox of " + m.getName() + ":\n" + sb);
        String id = ask("Request number to answer (blank to skip):");
        if (id.isEmpty()) return;
        int num;
        try {
            num = Integer.parseInt(id);
        } catch (NumberFormatException e) {
            error("Not a valid request number.");
            return;
        }
        int go = JOptionPane.showConfirmDialog(frame, "Accept request #" + num + " ?",
                "Answer request", JOptionPane.YES_NO_OPTION);
        if (go == JOptionPane.CLOSED_OPTION) { note("Left unanswered."); return; }
        say(requests.respond(m.getId(), num, go == JOptionPane.YES_OPTION));
        refreshTable();
    }

    private static void closeMentorship() {
        int id;
        try {
            id = Integer.parseInt(askOrCancel("Request number:"));
        } catch (NumberFormatException e) {
            error("Not a valid request number.");
            return;
        }
        say(requests.closeMentorship(id));
        refreshTable();
    }

    private static void logSession() {
        int id;
        try {
            id = Integer.parseInt(askOrCancel("Request number of the mentorship:"));
        } catch (NumberFormatException e) {
            error("Not a valid request number.");
            return;
        }
        String topic = askOrCancel("Session topic:");
        int rating = askInt("Rating for the mentor", 1, 5);
        say(sessions.logSession(id, topic, rating));
        refreshTable();
    }

    private static void mentorHistory() {
        Mentor m = askMentor();
        if (m == null) return;
        note(sessions.historyText(m.getId()));
    }

    private static void endorse() {
        String from = ask("Your ID:");
        String to = ask("ID of the person you endorse:");
        String skill = ask("Skill name:");
        say(sessions.endorse(from, to, skill));
        refreshTable();
    }

    private static void promotion() {
        Student s = askStudent();
        if (s == null) return;
        String status = sessions.promotionStatus(s);
        int go = JOptionPane.showConfirmDialog(frame, status + "\n\nTry to become a mentor now?",
                "Promotion check", JOptionPane.YES_NO_OPTION);
        if (go == JOptionPane.YES_OPTION) say(sessions.promote(s.getId()));
        refreshTable();
    }

    private static void adminReports() {
        String id = ask("Admin ID (demo: A001):");
        if (!(dir.find(id) instanceof Administrator)) {
            error("No administrator with that ID. Reports are for admins only.");
            return;
        }
        Administrator admin = (Administrator) dir.find(id);
        if (!admin.checkPassword(ask("Password:"))) {
            error("Wrong password. Access denied.");
            return;
        }
        note("Admin " + admin.getName() + " opened the reports.\n\n" + ReportGenerator.allReports(dir, requests));
        int go = JOptionPane.showConfirmDialog(frame, "Export all reports to a text file?",
                "Export", JOptionPane.YES_NO_OPTION);
        if (go == JOptionPane.YES_OPTION) {
            try {
                Path out = ReportGenerator.exportToFile(dir, requests, "sit_reports");
                say("Exported to " + out.toAbsolutePath());
            } catch (Exception e) {
                error("Export failed: " + e.getMessage());
            }
        }
    }

    private static void saveNow() {
        try {
            FileHandler.save(dir, DATA_FILE);
            note("Data saved to " + DATA_FILE + ".");
        } catch (FileHandler.PersistenceException e) {
            error("Could not save: " + e.getMessage());
        }
    }
}
