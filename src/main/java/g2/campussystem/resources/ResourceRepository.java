package g2.campussystem.resources;

import g2.campussystem.shared.DuplicateIdException;
import g2.campussystem.shared.NotFoundException;
import g2.campussystem.shared.Resource;
import java.util.List;
import java.util.Optional;

/** Storage contract for resources; implemented by the resources module. */
public interface ResourceRepository {

    /** @throws DuplicateIdException if the id is already stored */
    void add(Resource resource);

    /** @throws NotFoundException if the id is unknown */
    void update(Resource resource);

    /** @throws NotFoundException if the id is unknown */
    void remove(String id);

    Optional<Resource> findById(String id);

    /** Defensive copy; mutations do not affect stored resources. */
    List<Resource> findAll();

    boolean contains(String id);
}
