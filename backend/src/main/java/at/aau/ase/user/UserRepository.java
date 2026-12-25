package at.aau.ase.user;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    /** Case-insensitive search in the full name. LOCATE is used because it has no wildcard characters. */
    @Query("""
            SELECT u FROM User u
            WHERE u.id <> :excludedId
              AND LOCATE(LOWER(:name), LOWER(CONCAT(u.firstName, ' ', u.lastName))) > 0
            ORDER BY u.firstName, u.lastName, u.id
            """)
    List<User> searchByName(String name, Long excludedId, Limit limit);
}
