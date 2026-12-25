package at.aau.ase.contact;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ContactRepository extends JpaRepository<Contact, Long> {

    /** All requests and contacts of the user in both directions, newest first. */
    @Query("""
            SELECT c FROM Contact c JOIN FETCH c.requester JOIN FETCH c.addressee
            WHERE c.requester.id = :userId OR c.addressee.id = :userId
            ORDER BY c.createdAt DESC, c.id DESC
            """)
    List<Contact> findAllOf(Long userId);

    /** Checks both directions, because a pair of users can only have one contact. */
    @Query("""
            SELECT COUNT(c) > 0 FROM Contact c
            WHERE (c.requester.id = :userId AND c.addressee.id = :otherUserId)
               OR (c.requester.id = :otherUserId AND c.addressee.id = :userId)
            """)
    boolean existsBetween(Long userId, Long otherUserId);

    /** Locks the row, so a request that is answered twice at the same time is processed only once. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Contact c WHERE c.id = :id")
    Optional<Contact> findForUpdate(Long id);
}
