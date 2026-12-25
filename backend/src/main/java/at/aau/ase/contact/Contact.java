package at.aau.ase.contact;

import at.aau.ase.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Relation between two users: first a request, after confirmation an accepted contact.
 */
@Entity
@Table(name = "contacts")
public class Contact {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** User who sent the request. */
    @ManyToOne(optional = false)
    @JoinColumn(name = "requester_id", nullable = false)
    private User requester;

    /** User who has to answer the request. */
    @ManyToOne(optional = false)
    @JoinColumn(name = "addressee_id", nullable = false)
    private User addressee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ContactStatus status;

    /** Conversation of the two users, null until the request is accepted. */
    @Column(name = "conversation_id")
    private Long conversationId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Contact() {
        // required by (jakarta)) Java Persistence API
    }

    public Contact(User requester, User addressee) {
        this.requester = requester;
        this.addressee = addressee;
        this.status = ContactStatus.PENDING;
        this.createdAt = Instant.now();
    }

    /** Turns the request into an accepted contact with its own conversation. */
    public void accept(Long newConversationId) {
        this.status = ContactStatus.ACCEPTED;
        this.conversationId = newConversationId;
    }

    public boolean isPending() {
        return status == ContactStatus.PENDING;
    }

    /** True if the user is the one who sent the request. */
    public boolean isRequestedBy(Long userId) {
        return requester.getId().equals(userId);
    }

    /** True if the user is the one who received the request. */
    public boolean isAddressedTo(Long userId) {
        return addressee.getId().equals(userId);
    }

    public Long getId() {
        return id;
    }

    public User getRequester() {
        return requester;
    }

    public User getAddressee() {
        return addressee;
    }

    public ContactStatus getStatus() {
        return status;
    }

    public Long getConversationId() {
        return conversationId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
