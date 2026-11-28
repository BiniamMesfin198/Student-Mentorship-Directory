/**
 * Demo data so the program is never empty on the first run.
 */
public class SeedData {

    public static void load(DirectoryManager dir) {
        Mentor hana = new Mentor("M001", "Hana Tesfaye", "hana@sit.edu", "Mon-Wed evenings", 2);
        hana.addOrUpdateSkill("Java OOP", 5);
        hana.addOrUpdateSkill("Java Basics", 5);
        hana.addOrUpdateSkill("Data Structures", 4);
        hana.addRating(5);
        hana.addRating(5);
        hana.addRating(4);

        Mentor dawit = new Mentor("M002", "Dawit Bekele", "dawit@sit.edu", "Weekends", 3);
        dawit.addOrUpdateSkill("Web Development", 5);
        dawit.addOrUpdateSkill("HTML", 5);
        dawit.addOrUpdateSkill("CSS", 4);
        dawit.addOrUpdateSkill("JavaScript", 4);
        dawit.addRating(4);
        dawit.addRating(3);

        Mentor selam = new Mentor("M003", "Selam Girma", "selam@sit.edu", "Tue/Thu afternoons", 2);
        selam.addOrUpdateSkill("Python", 5);
        selam.addOrUpdateSkill("Programming Logic", 5);
        selam.addOrUpdateSkill("Java Basics", 3);
        selam.addOrUpdateSkill("Machine Learning", 3);

        dir.addPerson(hana);
        dir.addPerson(dawit);
        dir.addPerson(selam);

        Student abel = new Student("S001", "Abel Kebede", "abel@sit.edu", 1);
        abel.setGoalSkill("Java OOP");
        abel.addOrUpdateSkill("Java Basics", 2);

        Student meron = new Student("S002", "Meron Alemu", "meron@sit.edu", 2);
        meron.setGoalSkill("Web Development");
        meron.addOrUpdateSkill("HTML", 3);

        Student yonas = new Student("S003", "Yonas Haile", "yonas@sit.edu", 1);
        yonas.setGoalSkill("Machine Learning");

        Student kidist = new Student("S004", "Kidist Worku", "kidist@sit.edu", 3);
        kidist.setGoalSkill("Data Structures");
        kidist.addOrUpdateSkill("Java OOP", 3);
        kidist.addOrUpdateSkill("Python", 3);
        kidist.setCompletedSessions(2);
        kidist.findSkill("Python").endorse("S001");
        kidist.findSkill("Python").endorse("S002");
        kidist.findSkill("Java OOP").endorse("S003");

        dir.addPerson(abel);
        dir.addPerson(meron);
        dir.addPerson(yonas);
        dir.addPerson(kidist);
    }
}
