public interface Matchable {
    double score(Student s, Mentor m);
    String explain(Student s, Mentor m);
    String getLabel();

    default boolean canMentor(Student s, Mentor m) {
        return m.getSkillLevel(s.getGoalSkill()) > 0;
    }
}
