package g2.campussystem.scheduling;

import g2.campussystem.shared.DuplicateIdException;
import g2.campussystem.shared.NotFoundException;
import java.util.List;
import java.util.Optional;

/** Storage contract for courses; implemented by the scheduling module. */
public interface CourseRepository {

    /** @throws DuplicateIdException if the id is already stored */
    void add(Course course);

    /** @throws NotFoundException if the id is unknown */
    void update(Course course);

    /** @throws NotFoundException if the id is unknown */
    void remove(String id);

    Optional<Course> findById(String id);

    /** Defensive copy; mutations do not affect stored courses. */
    List<Course> findAll();

    boolean contains(String id);
}
