package at.aau.ase.notification;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findTop50ByRecipientIdOrderByCreatedAtDescIdDesc(Long recipientId);

    Optional<Notification> findFirstByRecipientIdAndTypeAndReferenceIdAndReadFalse(
            Long recipientId, NotificationType type, Long referenceId);

    /** Marks one notification as read; the recipient check protects notifications of other users. */
    @Modifying
    @Query("UPDATE Notification n SET n.read = true WHERE n.id = :id AND n.recipientId = :recipientId")
    void markRead(Long id, Long recipientId);

    @Modifying
    @Query("UPDATE Notification n SET n.read = true WHERE n.recipientId = :recipientId AND n.read = false")
    void markAllRead(Long recipientId);

    /** Marks all notifications about one object as read, e.g. when its conversation is opened. */
    @Modifying
    @Query("""
            UPDATE Notification n SET n.read = true
            WHERE n.recipientId = :recipientId AND n.type = :type
              AND n.referenceId = :referenceId AND n.read = false
            """)
    void markReadByReference(Long recipientId, NotificationType type, Long referenceId);
}
