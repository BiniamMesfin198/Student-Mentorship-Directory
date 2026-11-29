import java.util.ArrayList;

/**
 * One skill on a profile: its name, a level from 1 to 5, and the IDs of the
 * people who endorsed it.
 */
public class Skill {
    private String name;
    private int level;
    private ArrayList endorsers = new ArrayList();   // IDs (Strings) of people who endorsed this skill

    public Skill(String name, int level) {
        this.name = clean(name);
        setLevel(level);
    }

    /**
     * Removes the characters that the save file uses as separators.
     *
     * @param text the text typed by the user
     * @return the same text without # , : ; | characters
     */
    public static String clean(String text) {
        String result = text.trim();
        String bad = "#,:;|";
        for (int i = 0; i < bad.length(); i++) {
            result = result.replace(bad.charAt(i), ' ');
        }
        return result.trim();
    }

    public String getName() { return name; }
    public int getLevel() { return level; }

    public void setLevel(int level) {
        if (level < 1) level = 1;
        if (level > 5) level = 5;
        this.level = level;
    }

    public int getEndorsements() { return endorsers.size(); }

    /**
     * Adds an endorsement.
     *
     * @param fromId ID of the person endorsing
     * @return false if this person already endorsed the skill
     */
    public boolean endorse(String fromId) {
        if (endorsers.contains(fromId)) return false;
        endorsers.add(fromId);
        return true;
    }

    public String toFileString() {
        String text = name + ":" + level + ":";
        for (int i = 0; i < endorsers.size(); i++) {
            if (i > 0) text += ";";
            text += (String) endorsers.get(i);
        }
        return text;
    }

    public static Skill fromFileString(String text) {
        String[] parts = text.split(":");
        Skill s = new Skill(parts[0], Integer.parseInt(parts[1]));
        if (parts.length > 2) {
            String[] ids = parts[2].split(";");
            for (int i = 0; i < ids.length; i++) s.endorsers.add(ids[i]);
        }
        return s;
    }

    public String toString() {
        return name + " (level " + level + "/5, " + getEndorsements() + " endorsements)";
    }
}
