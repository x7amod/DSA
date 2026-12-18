package g2.campussystem.scheduling;

import g2.campussystem.shared.DuplicateIdException;
import g2.campussystem.shared.NotFoundException;
import java.util.List;
import java.util.Optional;

/**
 * Defines the storage contract for courses. The scheduling module provides the
 * concrete implementation of this interface.
 */
public interface CourseRepository {

    /**
     * Adds a new course to the store.
     *
     * @throws DuplicateIdException if the id is already stored
     */
    void add(Course course);

    /**
     * Replaces the stored course that has the same id.
     *
     * @throws NotFoundException if the id is unknown
     */
    void update(Course course);

    /**
     * Removes the course with the given id.
     *
     * @throws NotFoundException if the id is unknown
     */
    void remove(String id);

    Optional<Course> findById(String id);

    /**
     * Returns a defensive copy of all stored courses, so mutations to the
     * returned list do not affect the stored courses.
     */
    List<Course> findAll();

    boolean contains(String id);
}
