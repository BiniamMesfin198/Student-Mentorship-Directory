public class Student extends Person {
    private int experience;
    private String goalSkill = "";
    private int completedSessions;

    public Student(String id, String name, String email, int experience) {
        super(id, name, email);
        this.experience = Math.max(1, Math.min(5, experience));
    }

    public int getExperience() { return experience; }
    public void setExperience(int e) { experience = Math.max(1, Math.min(5, e)); }
    public String getGoalSkill() { return goalSkill; }
    public void setGoalSkill(String g) { goalSkill = Skill.clean(g); }
    public int getCompletedSessions() { return completedSessions; }
    public void setCompletedSessions(int c) { completedSessions = c; }
    public void addSession() { completedSessions++; }

    @Override public String goalOrAvailability() { return goalSkill.isEmpty() ? "-" : goalSkill; }
    @Override public String summary() { return "exp " + experience + "/5 | sessions " + completedSessions; }

    @Override public String getRole() { return "Student"; }

    @Override
    public String toFileLine() {
        return "S|" + getId() + "|" + FileHandler.enc(getName()) + "|" + getEmail() + "|" + experience + "|"
                + FileHandler.enc(goalSkill) + "|" + completedSessions + "|" + skillsToFile();
    }

    @Override
    public String describe() {
        return "[Student] " + getId() + " - " + getName() + " (" + getEmail() + ")\n"
                + "   Experience: " + experience + "/5 | Goal: " + (goalSkill.isEmpty() ? "(not set)" : goalSkill)
                + " | Sessions attended: " + completedSessions + "\n   Skills: " + skillsToText();
    }
}
