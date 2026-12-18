package g2.campussystem.resources;

import g2.campussystem.shared.DuplicateIdException;
import g2.campussystem.shared.NotFoundException;
import g2.campussystem.shared.Resource;
import java.util.List;
import java.util.Optional;

/**
 * Defines the storage contract for resources. The resources module provides
 * the concrete implementation of this interface.
 */
public interface ResourceRepository {

    /**
     * Adds a new resource to the store.
     *
     * @throws DuplicateIdException if the id is already stored
     */
    void add(Resource resource);

    /**
     * Replaces the stored resource that has the same id.
     *
     * @throws NotFoundException if the id is unknown
     */
    void update(Resource resource);

    /**
     * Removes the resource with the given id.
     *
     * @throws NotFoundException if the id is unknown
     */
    void remove(String id);

    Optional<Resource> findById(String id);

    /**
     * Returns a defensive copy of all stored resources, so mutations to the
     * returned list do not affect the stored resources.
     */
    List<Resource> findAll();

    boolean contains(String id);
}
