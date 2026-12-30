import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

public class DirectoryManager {
    private HashMap<String, Person> people = new LinkedHashMap<>();
    private ArrayList<MentorshipRequest> requests = new ArrayList<>();
    private ArrayList<Session> sessions = new ArrayList<>();

    private int dayOffset = 0;

    public LocalDate getToday() {
        return LocalDate.now().plusDays(dayOffset);
    }

    public void advanceDays(int n) { dayOffset += n; }
    public int getDayOffset() { return dayOffset; }
    public void setDayOffset(int offset) { dayOffset = offset; }

    public List<MentorshipRequest> getRequests() { return Collections.unmodifiableList(requests); }
    public List<Session> getSessions() { return Collections.unmodifiableList(sessions); }
    public void addRequest(MentorshipRequest r) { requests.add(r); }
    public void addSession(Session s) { sessions.add(s); }
    public Collection<Person> getAllPeople() { return Collections.unmodifiableCollection(people.values()); }

    public String addPerson(Person p) {
        if (p.getId().isEmpty() || p.getName().isEmpty()) return "ID and name cannot be empty.";
        for (char c : p.getId().toCharArray()) {
            if (c == '|' || c == ',' || c == ';' || c == ':') {
                return "ID cannot contain any of the characters , ; : | (they would break the saved file).";
            }
        }
        if (!Person.isValidEmail(p.getEmail())) {
            return "Email \"" + p.getEmail() + "\" is not valid (it needs a name@domain.tld shape).";
        }
        if (people.containsKey(p.getId())) return "ID " + p.getId() + " is already used.";
        for (Person other : people.values()) {
            if (other.getEmail().equals(p.getEmail())) return "Email " + p.getEmail() + " is already registered.";
        }
        people.put(p.getId(), p);
        return null;
    }

    public String register(Person p) {
        String id = p.getId();
        boolean used = find(id) == null
                && (requests.stream().anyMatch(r -> r.getStudentId().equals(id) || r.getMentorId().equals(id))
                || people.values().stream().anyMatch(o -> o.getSkills().stream().anyMatch(s -> s.endorsedBy(id))));
        return used ? "ID " + id + " belonged to a deleted profile. Choose another." : addPerson(p);
    }

    public boolean isLastAdmin(String id) {
        return find(id) instanceof Administrator && getAdministrators().size() == 1;
    }

    public Person find(String id) { return people.get(id.trim()); }

    public Optional<Person> findById(String id) { return Optional.ofNullable(find(id)); }

    public boolean deletePerson(String id) { return people.remove(id.trim()) != null; }

    public void replacePerson(Person p) { people.put(p.getId(), p); }

    public ArrayList<Mentor> getMentors() {
        return people.values().stream()
                .filter(p -> p instanceof Mentor)
                .map(p -> (Mentor) p)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public ArrayList<Student> getStudents() {
        return people.values().stream()
                .filter(p -> p instanceof Student)
                .map(p -> (Student) p)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public ArrayList<Administrator> getAdministrators() {
        return people.values().stream()
                .filter(p -> p instanceof Administrator)
                .map(p -> (Administrator) p)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public ArrayList<Person> searchBySkill(String keyword) {
        String k = keyword.trim().toLowerCase();
        return people.values().stream()
                .filter(p -> p.getSkills().stream().anyMatch(s -> s.getName().toLowerCase().contains(k)))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public void clearAll() {
        people.clear();
        requests.clear();
        sessions.clear();
    }
}
