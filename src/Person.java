import java.util.ArrayList;

/**
 * Abstract parent of Student and Mentor. Holds what every person in the
 * directory has: ID, name, email and a list of skills.
 */
public abstract class Person {
    private String id;
    private String name;
    private String email;
    private ArrayList skills = new ArrayList();

    public Person(String id, String name, String email) {
        this.id = Skill.clean(id);
        this.name = Skill.clean(name);
        this.email = Skill.clean(email).toLowerCase();
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = Skill.clean(name); }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = Skill.clean(email).toLowerCase(); }

    public int getSkillCount() { return skills.size(); }
    public Skill getSkill(int index) { return (Skill) skills.get(index); }

    public Skill findSkill(String skillName) {
        for (int i = 0; i < skills.size(); i++) {
            Skill s = (Skill) skills.get(i);
            if (s.getName().equalsIgnoreCase(skillName.trim())) return s;
        }
        return null;
    }

    public int getSkillLevel(String skillName) {
        Skill s = findSkill(skillName);
        if (s == null) return 0;
        return s.getLevel();
    }

    /** Adds a new skill, or changes the level if the skill already exists. */
    public void addOrUpdateSkill(String skillName, int level) {
        Skill s = findSkill(skillName);
        if (s == null) skills.add(new Skill(skillName, level));
        else s.setLevel(level);
    }

    /** Overloaded version: adds an existing Skill object (keeps its endorsements). */
    public void addOrUpdateSkill(Skill skill) {
        skills.add(skill);
    }

    public int totalEndorsements() {
        int total = 0;
        for (int i = 0; i < skills.size(); i++) total += ((Skill) skills.get(i)).getEndorsements();
        return total;
    }

    public String skillsToFile() {
        String text = "";
        for (int i = 0; i < skills.size(); i++) {
            if (i > 0) text += ",";
            text += ((Skill) skills.get(i)).toFileString();
        }
        return text;
    }

    public void skillsFromFile(String text) {
        skills.clear();
        if (text.length() == 0) return;
        String[] parts = text.split(",");
        for (int i = 0; i < parts.length; i++) skills.add(Skill.fromFileString(parts[i]));
    }

    public String skillsToText() {
        if (skills.size() == 0) return "(none yet)";
        String text = "";
        for (int i = 0; i < skills.size(); i++) {
            if (i > 0) text += ", ";
            text += ((Skill) skills.get(i)).toString();
        }
        return text;
    }

    /** Two people are equal when they have the same ID (overrides Object.equals). */
    public boolean equals(Object other) {
        if (other instanceof Person) {
            return id.equals(((Person) other).getId());
        }
        return false;
    }

    public String toString() {
        return getRole() + " " + id + " - " + name;
    }

    // Each subclass answers these differently (polymorphism).
    public abstract String getRole();
    public abstract String toFileLine();
    public abstract String describe();
}
