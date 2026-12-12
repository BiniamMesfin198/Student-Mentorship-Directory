import java.util.ArrayList;  

/**
 * Holds all the data: people, requests, sessions and the current program day.
 * The lists are plain ArrayLists, so items are cast back when taken out.
 */
public class DirectoryManager {
    private ArrayList people = new ArrayList();
    private ArrayList requests = new ArrayList();
    private ArrayList sessions = new ArrayList();
    private int today = 1;     // program day counter, the clock of our system

    public int getToday() { return today; }
    public void setToday(int today) { this.today = today; }
    public void advanceDays(int n) { today += n; }

    // ---------- people ----------
    public int getPersonCount() { return people.size(); }
    public Person getPerson(int index) { return (Person) people.get(index); }

    /** @return null on success, or the reason it failed */
    public String addPerson(Person p) {
        if (p.getId().length() == 0 || p.getName().length() == 0) return "ID and name cannot be empty.";
        for (int i = 0; i < people.size(); i++) {
            Person other = getPerson(i);
            if (other.getId().equals(p.getId())) return "ID " + p.getId() + " is already used.";
            if (other.getEmail().equals(p.getEmail())) return "Email " + p.getEmail() + " is already registered.";
        }
        people.add(p);
        return null;
    }

    public Person find(String id) {
        for (int i = 0; i < people.size(); i++) {
            if (getPerson(i).getId().equals(id.trim())) return getPerson(i);
        }
        return null;
    }

    public boolean deletePerson(String id) {
        for (int i = 0; i < people.size(); i++) {
            if (getPerson(i).getId().equals(id.trim())) {
                people.remove(i);
                return true;
            }
        }
        return false;
    }

    /** Puts a new object (for example a Mentor) in the place of the person with the same ID. */
    public void replacePerson(Person p) {
        for (int i = 0; i < people.size(); i++) {
            if (getPerson(i).equals(p)) {
                people.remove(i);
                people.add(i, p);
                return;
            }
        }
    }

    public Mentor[] getMentors() {
        int count = 0;
        for (int i = 0; i < people.size(); i++) {
            if (getPerson(i) instanceof Mentor) count++;
        }
        Mentor[] result = new Mentor[count];
        int k = 0;
        for (int i = 0; i < people.size(); i++) {
            if (getPerson(i) instanceof Mentor) {
                result[k] = (Mentor) getPerson(i);
                k++;
            }
        }
        return result;
    }

    public Student[] getStudents() {
        int count = 0;
        for (int i = 0; i < people.size(); i++) {
            if (getPerson(i) instanceof Student) count++;
        }
        Student[] result = new Student[count];
        int k = 0;
        for (int i = 0; i < people.size(); i++) {
            if (getPerson(i) instanceof Student) {
                result[k] = (Student) getPerson(i);
                k++;
            }
        }
        return result;
    }

    /** Matches part of a skill name, so "java" finds "Java OOP" and "Java Basics". */
    public Person[] searchBySkill(String keyword) {
        String word = keyword.trim().toLowerCase();
        int count = 0;
        for (int i = 0; i < people.size(); i++) {
            if (hasSkillContaining(getPerson(i), word)) count++;
        }
        Person[] found = new Person[count];
        int k = 0;
        for (int i = 0; i < people.size(); i++) {
            if (hasSkillContaining(getPerson(i), word)) {
                found[k] = getPerson(i);
                k++;
            }
        }
        return found;
    }

    private boolean hasSkillContaining(Person p, String word) {
        for (int j = 0; j < p.getSkillCount(); j++) {
            if (p.getSkill(j).getName().toLowerCase().indexOf(word) >= 0) return true;
        }
        return false;
    }

    // ---------- requests ----------
    public int getRequestCount() { return requests.size(); }
    public MentorshipRequest getRequest(int index) { return (MentorshipRequest) requests.get(index); }
    public void addRequest(MentorshipRequest r) { requests.add(r); }

    // ---------- sessions ----------
    public int getSessionCount() { return sessions.size(); }
    public Session getSession(int index) { return (Session) sessions.get(index); }
    public void addSession(Session s) { sessions.add(s); }

    public void clearAll() {
        people.clear();
        requests.clear();
        sessions.clear();
    }
}
