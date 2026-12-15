package g2.campussystem.scheduling;

import g2.campussystem.shared.DomainChecks;

/** A student who can be enrolled in courses by the {@link CourseScheduler}. */
public class Student {

    private final String id;
    private final String name;

    public Student(String id, String name) {
        this.id = DomainChecks.requireText(id, "id");
        this.name = DomainChecks.requireText(name, "name");
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return name + " (" + id + ")";
    }
}
