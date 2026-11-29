/**
 * A learner who wants a mentor.
 */
public class Student extends Person {
    private int experience;          // 1 (beginner) to 5 (advanced)
    private String goalSkill = "";
    private int completedSessions;   // sessions attended as a mentee

    public Student(String id, String name, String email, int experience) {
        super(id, name, email);
        setExperience(experience);
    }

    /** Cascading constructor: a new student starts as a beginner. */
    public Student(String id, String name, String email) {
        this(id, name, email, 1);
    }

    public int getExperience() { return experience; }

    public void setExperience(int experience) {
        if (experience < 1) experience = 1;
        if (experience > 5) experience = 5;
        this.experience = experience;
    }

    public String getGoalSkill() { return goalSkill; }
    public void setGoalSkill(String goalSkill) { this.goalSkill = Skill.clean(goalSkill); }
    public int getCompletedSessions() { return completedSessions; }
    public void setCompletedSessions(int completedSessions) { this.completedSessions = completedSessions; }
    public void addSession() { completedSessions++; }

    public String getRole() { return "Student"; }

    public String toFileLine() {
        return "S#" + getId() + "#" + getName() + "#" + getEmail() + "#" + experience + "#"
                + goalSkill + "#" + completedSessions + "#" + skillsToFile();
    }

    public String describe() {
        String goal = goalSkill;
        if (goal.length() == 0) goal = "(not set)";
        return "[Student] " + getId() + " - " + getName() + " (" + getEmail() + ")\n"
                + "   Experience: " + experience + "/5 | Goal: " + goal
                + " | Sessions attended: " + completedSessions + "\n   Skills: " + skillsToText();
    }
}
