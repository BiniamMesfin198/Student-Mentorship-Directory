import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashSet;
import java.util.stream.Collectors;

public class Skill {
    private String name;
    private int level;
    private HashSet<String> endorsers = new HashSet<>();

    public Skill(String name, int level) {
        this.name = clean(name);
        this.level = Math.max(1, Math.min(5, level));
    }

    public static String clean(String s) {
        return s == null ? "" : s.trim();
    }

    public String getName() { return name; }
    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = Math.max(1, Math.min(5, level)); }
    public int getEndorsements() { return endorsers.size(); }
    public boolean endorse(String fromId) { return endorsers.add(fromId); }
    public boolean endorsedBy(String personId) { return endorsers.contains(personId); }

    public String toFileString() {
        return Base64.getEncoder().encodeToString(name.getBytes(StandardCharsets.UTF_8))
                + ":" + level + ":" + String.join(";", endorsers);
    }

    public static Skill fromFileString(String text, boolean decodeFields) {
        String[] p = text.split(":", -1);
        String nameField = decodeFields ? FileHandler.dec(p[0]) : p[0];
        Skill s = new Skill(nameField, Integer.parseInt(p[1]));
        if (p.length > 2 && !p[2].isEmpty()) {
            for (String e : p[2].split(";")) s.endorsers.add(e);
        }
        return s;
    }

    public static Skill fromFileString(String text) {
        return fromFileString(text, true);
    }

    @Override
    public String toString() {
        return name + " (level " + level + "/5, " + getEndorsements() + " endorsements)";
    }
}
