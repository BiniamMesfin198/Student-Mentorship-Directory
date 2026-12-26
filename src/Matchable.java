/**
 * Anything that can score how well a mentor fits a student. (Owner: Member 2)
 * Beyond-class construct: a default method — an interface method with a ready-made
 * body that every implementing class inherits, so the "has the skill?" rule is
 * written once instead of in every matcher.
 */
public interface Matchable {
    double score(Student s, Mentor m);          // 0-100
    String explain(Student s, Mentor m);        // human-readable breakdown
    String getLabel();

    /** Shared eligibility rule: the mentor must actually list the student's goal skill. */
    default boolean canMentor(Student s, Mentor m) {
        return m.getSkillLevel(s.getGoalSkill()) > 0;
    }
}
